package dev.zohaib.adkit

import android.content.Context
import android.os.Looper
import android.os.SystemClock.elapsedRealtime
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Own one instance per ViewModel. Call on the main thread after consent. */
class InterstitialKit(
    context: Context,
    private val unitId: String,
    cooldownMs: Long = 90_000L,
    private val request: () -> AdRequest = { AdRequest.Builder().build() }
) {
    enum class Status { IDLE, LOADING, READY, SHOWING, LOAD_FAILED, CLOSED }

    private val app = context.applicationContext
    private val gate = BreakGate(cooldownMs)
    private val state = MutableStateFlow(Status.IDLE)
    val status = state.asStateFlow()
    private var cached: InterstitialAd? = null
    private var loadedAt: Long? = null
    private var closed = false

    init { require(unitId.isNotBlank()) }

    private fun checkThread() = check(Looper.myLooper() == Looper.getMainLooper())

    fun preload() {
        checkThread()
        if (closed || gate.busy || state.value == Status.LOADING) return
        loadedAt?.let { if (elapsedRealtime() - it < BreakGate.MAX_AGE) return }
        cached = null
        loadedAt = null
        state.value = Status.LOADING
        val listener = object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) {
                if (closed) return
                cached = ad
                loadedAt = elapsedRealtime()
                state.value = Status.READY
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                if (!closed) state.value = Status.LOAD_FAILED
            }
        }
        try {
            InterstitialAd.load(app, unitId, request(), listener)
        } catch (error: RuntimeException) {
            state.value = Status.LOAD_FAILED
        }
    }

    /** Use a unique key per logical break. Capture ViewModel state only in onContinue. */
    fun showOrContinue(host: ComponentActivity, key: String, onContinue: (Outcome) -> Unit) {
        checkThread()
        if (closed) {
            onContinue(Outcome.INACTIVE)
            return
        }
        val active = host.lifecycle.currentState == Lifecycle.State.RESUMED &&
            !host.isFinishing && !host.isDestroyed && !host.isChangingConfigurations
        val token = gate.begin(key, elapsedRealtime(), active, loadedAt, onContinue)
        if (token == null) {
            if (active) preload()
            return
        }
        val ad = checkNotNull(cached)
        cached = null
        loadedAt = null
        state.value = Status.SHOWING
        var finished = false
        fun complete(outcome: Outcome) {
            if (finished || closed) return
            finished = true
            state.value = Status.IDLE
            gate.finish(token, outcome, elapsedRealtime())
            preload()
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = complete(Outcome.DISMISSED)
            override fun onAdFailedToShowFullScreenContent(error: AdError) = complete(Outcome.FAILED)
        }
        try {
            ad.show(host)
        } catch (error: RuntimeException) {
            if (finished) throw error
            complete(Outcome.FAILED)
        }
    }

    fun close() {
        checkThread()
        closed = true
        gate.clear()
        cached = null
        loadedAt = null
        state.value = Status.CLOSED
    }
}
