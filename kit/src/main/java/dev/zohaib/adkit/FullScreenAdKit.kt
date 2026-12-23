package dev.zohaib.adkit

import android.app.Activity
import android.content.Context
import android.os.SystemClock.elapsedRealtime
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared engine behind every full-screen format: single-flight loading, local expiry,
 * cooldown, duplicate-key protection, exactly-once delivery and a cross-format lock.
 */
abstract class FullScreenAdKit<A : Any> internal constructor(
    context: Context,
    private val unitId: String,
    cooldownMs: Long,
    private val maxAgeMs: Long,
    private val request: () -> AdRequest
) {
    internal val app: Context = context.applicationContext
    private val gate = BreakGate(cooldownMs, maxAgeMs)
    private val state = MutableStateFlow(AdStatus.IDLE)

    /** Current loading state. Collect it from Compose or a lifecycle-aware scope. */
    val status: StateFlow<AdStatus> = state.asStateFlow()

    private var cached: A? = null
    private var loadedAt: Long? = null
    private var closed = false

    init { require(unitId.isNotBlank()) }

    internal abstract fun load(unitId: String, request: AdRequest, loaded: (A) -> Unit, failed: () -> Unit)
    internal abstract fun attach(ad: A, callback: FullScreenContentCallback)
    internal abstract fun present(ad: A, host: Activity, reward: (Reward) -> Unit)

    /** True when a fresh ad is cached and can be shown now. */
    val isReady: Boolean
        get() = cached != null && loadedAt?.let { elapsedRealtime() - it < maxAgeMs } == true

    /** Loads an ad unless one is loading, showing or still fresh. Call after consent and SDK init. */
    fun preload() {
        checkMainThread()
        if (closed || gate.busy || state.value == AdStatus.LOADING || isReady) return
        cached = null
        loadedAt = null
        state.value = AdStatus.LOADING
        try {
            load(unitId, request(),
                loaded = { ad ->
                    if (!closed) {
                        cached = ad
                        loadedAt = elapsedRealtime()
                        state.value = AdStatus.READY
                    }
                },
                failed = { if (!closed) state.value = AdStatus.LOAD_FAILED })
        } catch (error: RuntimeException) {
            state.value = AdStatus.LOAD_FAILED
        }
    }

    internal fun begin(
        host: Activity,
        key: String,
        active: Boolean,
        onReward: (Reward) -> Unit,
        onContinue: (Outcome) -> Unit
    ) {
        checkMainThread()
        if (closed) {
            onContinue(Outcome.INACTIVE)
            return
        }
        val usable = active && !FullScreenLock.showing && !host.isFinishing &&
            !host.isDestroyed && !host.isChangingConfigurations
        val token = gate.begin(key, elapsedRealtime(), usable, loadedAt, onContinue)
        if (token == null) {
            if (usable) preload()
            return
        }
        val ad = checkNotNull(cached)
        cached = null
        loadedAt = null
        state.value = AdStatus.SHOWING
        FullScreenLock.showing = true
        var finished = false
        fun complete(outcome: Outcome) {
            if (finished) return
            finished = true
            FullScreenLock.showing = false
            if (closed) return
            state.value = AdStatus.IDLE
            gate.finish(token, outcome, elapsedRealtime())
            preload()
        }
        attach(ad, object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = complete(Outcome.DISMISSED)
            override fun onAdFailedToShowFullScreenContent(error: AdError) = complete(Outcome.FAILED)
        })
        try {
            present(ad, host) { reward -> if (!closed && !finished) onReward(reward) }
        } catch (error: RuntimeException) {
            if (finished) throw error
            complete(Outcome.FAILED)
        }
    }

    /** Cancels pending delivery and stops loading. Create a new instance to start again. */
    open fun close() {
        checkMainThread()
        closed = true
        gate.clear()
        cached = null
        loadedAt = null
        state.value = AdStatus.CLOSED
    }

    internal companion object {
        const val HOUR = 60 * 60_000L
    }
}
