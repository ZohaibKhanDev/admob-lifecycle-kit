package dev.zohaib.adkit

/**
 * Loads full-screen ads for one platform. The kit ships one for Android (Google Mobile Ads)
 * and a Swift implementation for iOS. Implement it yourself to plug in mediation or fakes.
 * Call every callback on the main thread.
 */
interface AdLoader {
    fun load(format: AdKitFormat, unitId: String, callback: AdLoadCallback)
}

interface AdLoadCallback {
    fun onLoaded(ad: LoadedAd)
    fun onFailed(message: String)
}

/** A loaded, unshown full-screen ad. [show] is called at most once. */
interface LoadedAd {
    fun show(host: AdHost, callbacks: ShowCallbacks)
}

interface ShowCallbacks {
    fun onDismissed()
    fun onFailedToShow(message: String)
    fun onReward(type: String, amount: Int)
}

object AdKit {
    /** The platform's default loader: Google Mobile Ads on Android, the installed bridge on iOS. */
    val loader: AdLoader get() = platformLoader()

    /** Initializes Mobile Ads once consent allows it. [onReady] runs on the main thread. */
    fun startSdk(onReady: () -> Unit) {
        checkMainThread()
        platformStartSdk(onReady)
    }
}
