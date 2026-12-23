package dev.zohaib.adkit

import platform.Foundation.NSNotification
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSThread
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationState
import platform.UIKit.UIApplicationWillEnterForegroundNotification
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.darwin.NSObjectProtocol

actual typealias AdHost = UIViewController

internal actual fun monotonicMillis(): Long = (NSProcessInfo.processInfo.systemUptime * 1000).toLong()

internal actual fun checkMainThread() = check(NSThread.isMainThread) { "AdKit must be called on the main thread" }

internal actual fun AdHost.canPresentAds(): Boolean =
    viewIfLoaded?.window != null &&
        presentedViewController == null &&
        UIApplication.sharedApplication.applicationState == UIApplicationState.UIApplicationStateActive

internal actual fun platformLoader(): AdLoader = IosAdKit.requireBridge()

internal actual fun platformStartSdk(onReady: () -> Unit) =
    IosAdKit.requireBridge().startSdk(object : CompletionCallback {
        override fun onComplete() = onReady()
    })

/** The top-most view controller of the key window, or null before the UI exists. */
internal fun topViewController(): UIViewController? {
    val window = UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { scene -> scene.windows.filterIsInstance<UIWindow>() }
        .firstOrNull { it.keyWindow }
    var controller = window?.rootViewController
    while (controller?.presentedViewController != null) controller = controller.presentedViewController
    return controller
}

internal actual class ForegroundWatcher actual constructor(
    private val onForeground: (AdHost) -> Unit
) {
    private val observers = mutableListOf<NSObjectProtocol>()
    private var pending = false

    actual fun start() {
        val center = NSNotificationCenter.defaultCenter
        observers += center.addObserverForName(
            UIApplicationWillEnterForegroundNotification, null, NSOperationQueue.mainQueue
        ) { _: NSNotification? -> pending = true }
        observers += center.addObserverForName(
            UIApplicationDidBecomeActiveNotification, null, NSOperationQueue.mainQueue
        ) { _: NSNotification? ->
            if (pending && !FullScreenLock.showing) {
                pending = false
                topViewController()?.let(onForeground)
            }
        }
    }

    actual fun stop() {
        observers.forEach { NSNotificationCenter.defaultCenter.removeObserver(it) }
        observers.clear()
        pending = false
    }
}
