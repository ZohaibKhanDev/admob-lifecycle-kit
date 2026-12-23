package dev.zohaib.adkit

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared engine behind every full-screen format: single-flight loading, local expiry,
 * cooldown, duplicate-key protection, exactly-once delivery and a cross-format lock.
 */
open class FullScreenAdKit internal constructor(
    private val format: AdKitFormat,
    private val unitId: String,
    cooldownMs: Long,
    private val maxAgeMs: Long,
    private val loader: AdLoader
) {
    private val gate = BreakGate(cooldownMs, maxAgeMs)
    private val state = MutableStateFlow(AdStatus.IDLE)

    /** Current loading state. Collect it from Compose or a lifecycle-aware scope. */
    val status: StateFlow<AdStatus> = state.asStateFlow()

    private var cached: LoadedAd? = null
    private var loadedAt: Long? = null
    private var closed = false
    private var loadGeneration = 0

    init { require(unitId.isNotBlank()) }

    /** True when a fresh ad is cached and can be shown now. */
    val isReady: Boolean
        get() = cached != null && loadedAt?.let { monotonicMillis() - it < maxAgeMs } == true

    /** Loads an ad unless one is loading, showing or still fresh. Call after consent and SDK init. */
    fun preload() {
        checkMainThread()
        if (closed || gate.busy || state.value == AdStatus.LOADING || isReady) return
        cached = null
        loadedAt = null
        state.value = AdStatus.LOADING
        val generation = ++loadGeneration
        try {
            loader.load(format, unitId, object : AdLoadCallback {
                override fun onLoaded(ad: LoadedAd) {
                    if (closed || generation != loadGeneration) return
                    cached = ad
                    loadedAt = monotonicMillis()
                    state.value = AdStatus.READY
                }

                override fun onFailed(message: String) {
                    if (closed || generation != loadGeneration) return
                    state.value = AdStatus.LOAD_FAILED
                }
            })
        } catch (error: RuntimeException) {
            state.value = AdStatus.LOAD_FAILED
        }
    }

    internal fun begin(
        host: AdHost,
        key: String,
        onReward: (Reward) -> Unit,
        onContinue: (Outcome) -> Unit
    ) {
        checkMainThread()
        if (closed) {
            onContinue(Outcome.INACTIVE)
            return
        }
        val usable = !FullScreenLock.showing && host.canPresentAds()
        val token = gate.begin(key, monotonicMillis(), usable, loadedAt, onContinue)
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
            gate.finish(token, outcome, monotonicMillis())
            preload()
        }
        try {
            ad.show(host, object : ShowCallbacks {
                override fun onDismissed() = complete(Outcome.DISMISSED)
                override fun onFailedToShow(message: String) = complete(Outcome.FAILED)
                override fun onReward(type: String, amount: Int) {
                    if (!closed && !finished) onReward(Reward(type, amount))
                }
            })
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
}
