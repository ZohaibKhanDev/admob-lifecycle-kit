package dev.zohaib.adkit

/**
 * The screen that presents full-screen ads and consent forms:
 * a `ComponentActivity` on Android and a `UIViewController` on iOS.
 */
expect open class AdHost

/** Milliseconds from a monotonic clock. */
internal expect fun monotonicMillis(): Long

internal expect fun checkMainThread()

/** True when [this] is visible, in the foreground and not presenting anything else. */
internal expect fun AdHost.canPresentAds(): Boolean

internal expect fun platformLoader(): AdLoader

internal expect fun platformStartSdk(onReady: () -> Unit)

/** Calls back with a host each time the app returns from the background. */
internal expect class ForegroundWatcher(onForeground: (AdHost) -> Unit) {
    fun start()
    fun stop()
}
