package dev.zohaib.adkit

import platform.UIKit.UIView
import platform.UIKit.UIViewController

/**
 * Everything the kit needs from Google's iOS SDKs. Implement it in Swift with
 * GoogleMobileAds and UserMessagingPlatform (see `ios/GoogleMobileAdsBridge.swift`)
 * and pass it to [IosAdKit.install] when the app starts.
 */
interface IosAdsBridge : AdLoader {
    fun startSdk(callback: CompletionCallback)
    fun gatherConsent(host: UIViewController, debugEea: Boolean, testDeviceIds: List<String>, callback: ConsentCallback)
    fun canRequestAds(): Boolean
    fun privacyOptionsRequired(): Boolean
    fun showPrivacyOptions(host: UIViewController, callback: ConsentCallback)
    fun resetConsent()

    /** Creates an anchored adaptive banner for [widthPoints] and starts loading it. */
    fun createBanner(unitId: String, widthPoints: Double, listener: BannerListener): UIView

    /** Height of an anchored adaptive banner for [widthPoints]. */
    fun bannerHeight(widthPoints: Double): Double
}

interface CompletionCallback {
    fun onComplete()
}

interface ConsentCallback {
    fun onDone(canRequestAds: Boolean, error: String?)
}

interface BannerListener {
    fun onLoaded()
    fun onFailed(message: String)
}

object IosAdKit {
    private var bridge: IosAdsBridge? = null

    /** Call once at launch, before creating any kit. */
    fun install(bridge: IosAdsBridge) {
        this.bridge = bridge
    }

    internal fun requireBridge(): IosAdsBridge =
        checkNotNull(bridge) { "Call IosAdKit.install(bridge) at app launch before using AdKit." }

    /** The installed bridge, for platform code such as the Compose banner. */
    val installedBridge: IosAdsBridge get() = requireBridge()
}
