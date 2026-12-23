package dev.zohaib.adkit

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd

/**
 * App open ads shown when the user brings the app back to the foreground.
 * Create one in your Application, then call [start] after consent and SDK init.
 * Never shows over another full-screen ad from this kit.
 */
class AppOpenKit(
    application: Application,
    unitId: String,
    cooldownMs: Long = 60_000L,
    request: () -> AdRequest = { AdRequest.Builder().build() },
    private val onOutcome: (Outcome) -> Unit = {}
) : FullScreenAdKit<AppOpenAd>(application, unitId, cooldownMs, 4 * FullScreenAdKit.HOUR, request),
    DefaultLifecycleObserver, Application.ActivityLifecycleCallbacks {

    private val application = application
    private var current: Activity? = null
    private var started = false
    private var opens = 0L

    /** Set to false to pause app open ads, for example during a purchase or sign-in flow. */
    var enabled = true

    /** Return true for activities that must never show an app open ad, such as a splash screen. */
    var skip: (Activity) -> Boolean = { false }

    /** Starts observing the foreground and preloads. Safe to call more than once. */
    fun start() {
        checkMainThread()
        if (started) return
        started = true
        application.registerActivityLifecycleCallbacks(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
        preload()
    }

    override fun onStart(owner: LifecycleOwner) {
        val activity = current ?: return
        if (!enabled || skip(activity)) return
        begin(activity, "app-open-${++opens}", true, {}, onOutcome)
    }

    override fun close() {
        if (started) {
            application.unregisterActivityLifecycleCallbacks(this)
            ProcessLifecycleOwner.get().lifecycle.removeObserver(this)
            started = false
        }
        current = null
        super.close()
    }

    override fun load(unitId: String, request: AdRequest, loaded: (AppOpenAd) -> Unit, failed: () -> Unit) =
        AppOpenAd.load(app, unitId, request, object : AppOpenAd.AppOpenAdLoadCallback() {
            override fun onAdLoaded(ad: AppOpenAd) = loaded(ad)
            override fun onAdFailedToLoad(error: LoadAdError) = failed()
        })

    override fun attach(ad: AppOpenAd, callback: FullScreenContentCallback) {
        ad.fullScreenContentCallback = callback
    }

    override fun present(ad: AppOpenAd, host: Activity, reward: (Reward) -> Unit) = ad.show(host)

    override fun onActivityStarted(activity: Activity) {
        if (!FullScreenLock.showing && activity.javaClass.name != AD_ACTIVITY) current = activity
    }

    override fun onActivityDestroyed(activity: Activity) {
        if (current === activity) current = null
    }

    override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit

    private companion object {
        const val AD_ACTIVITY = "com.google.android.gms.ads.AdActivity"
    }
}
