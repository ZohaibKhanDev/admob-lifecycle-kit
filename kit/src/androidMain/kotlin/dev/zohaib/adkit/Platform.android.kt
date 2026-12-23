package dev.zohaib.adkit

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.startup.Initializer
import com.google.android.gms.ads.MobileAds

actual typealias AdHost = ComponentActivity

internal actual fun monotonicMillis(): Long = SystemClock.elapsedRealtime()

internal actual fun checkMainThread() =
    check(Looper.myLooper() == Looper.getMainLooper()) { "AdKit must be called on the main thread" }

internal actual fun AdHost.canPresentAds(): Boolean =
    lifecycle.currentState == Lifecycle.State.RESUMED &&
        !isFinishing && !isDestroyed && !isChangingConfigurations

/** Holds the application context, captured at startup by [AdKitInitializer]. */
internal object AndroidContext {
    private var app: Application? = null

    fun set(context: Context) {
        app = context.applicationContext as Application
    }

    val application: Application
        get() = checkNotNull(app) {
            "AdKit has no context. Keep androidx.startup enabled or pass a Context to the kit."
        }
}

/** Captures the application context so kits work without an explicit init call. */
class AdKitInitializer : Initializer<Unit> {
    override fun create(context: Context) = AndroidContext.set(context)
    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}

internal actual fun platformLoader(): AdLoader = AndroidAdLoader(AndroidContext.application)

internal actual fun platformStartSdk(onReady: () -> Unit) {
    val app = AndroidContext.application
    val main = Handler(Looper.getMainLooper())
    Thread {
        MobileAds.initialize(app) { main.post(onReady) }
    }.start()
}

internal actual class ForegroundWatcher actual constructor(
    private val onForeground: (AdHost) -> Unit
) : DefaultLifecycleObserver, Application.ActivityLifecycleCallbacks {

    private val app get() = AndroidContext.application
    private val main = Handler(Looper.getMainLooper())
    private var armed = false
    private var pending = false

    actual fun start() {
        app.registerActivityLifecycleCallbacks(this)
        // Adding the observer replays ON_START for the current session; ignore that replay.
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
        armed = true
    }

    actual fun stop() {
        armed = false
        pending = false
        main.removeCallbacksAndMessages(null)
        ProcessLifecycleOwner.get().lifecycle.removeObserver(this)
        app.unregisterActivityLifecycleCallbacks(this)
    }

    override fun onStart(owner: LifecycleOwner) {
        if (armed) pending = true
    }

    override fun onActivityResumed(activity: Activity) {
        if (!pending || FullScreenLock.showing) return
        if (activity !is ComponentActivity || activity.javaClass.name == AD_ACTIVITY) return
        pending = false
        // This callback runs before the activity's own Lifecycle reaches RESUMED.
        // Wait one main-thread turn so the screen counts as ready to present.
        main.post { if (armed) onForeground(activity) }
    }

    override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit

    private companion object {
        const val AD_ACTIVITY = "com.google.android.gms.ads.AdActivity"
    }
}
