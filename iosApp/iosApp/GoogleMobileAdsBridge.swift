// AdMob Lifecycle Kit — iOS bridge.
// Copy this file into your iOS app, add the GoogleMobileAds and UserMessagingPlatform
// Swift packages, and call IosAdKit.shared.install(bridge: GoogleMobileAdsBridge()) at launch.
// Replace `DemoShared` with the name of your Kotlin framework.

import GoogleMobileAds
import UIKit
import UserMessagingPlatform
import DemoShared

final class GoogleMobileAdsBridge: NSObject, IosAdsBridge {

    // MARK: SDK

    func startSdk(callback: CompletionCallback) {
        MobileAds.shared.start { _ in
            DispatchQueue.main.async { callback.onComplete() }
        }
    }

    // MARK: Full-screen ads

    func load(format: AdKitFormat, unitId: String, callback: AdLoadCallback) {
        let request = Request()
        func fail(_ error: Error?) {
            callback.onFailed(message: error?.localizedDescription ?? "No ad returned")
        }
        if format == .interstitial {
            InterstitialAd.load(with: unitId, request: request) { ad, error in
                guard let ad else { return fail(error) }
                callback.onLoaded(ad: PresentableAd(ad) { host, _ in ad.present(from: host) })
            }
        } else if format == .rewarded {
            RewardedAd.load(with: unitId, request: request) { ad, error in
                guard let ad else { return fail(error) }
                callback.onLoaded(ad: PresentableAd(ad) { host, callbacks in
                    ad.present(from: host) {
                        callbacks.onReward(type: ad.adReward.type, amount: Int32(truncating: ad.adReward.amount))
                    }
                })
            }
        } else if format == .rewardedInterstitial {
            RewardedInterstitialAd.load(with: unitId, request: request) { ad, error in
                guard let ad else { return fail(error) }
                callback.onLoaded(ad: PresentableAd(ad) { host, callbacks in
                    ad.present(from: host) {
                        callbacks.onReward(type: ad.adReward.type, amount: Int32(truncating: ad.adReward.amount))
                    }
                })
            }
        } else {
            AppOpenAd.load(with: unitId, request: request) { ad, error in
                guard let ad else { return fail(error) }
                callback.onLoaded(ad: PresentableAd(ad) { host, _ in ad.present(from: host) })
            }
        }
    }

    // MARK: Consent (UMP)

    func gatherConsent(host: UIViewController, debugEea: Bool, testDeviceIds: [String], callback: ConsentCallback) {
        let parameters = RequestParameters()
        if debugEea || !testDeviceIds.isEmpty {
            let debug = DebugSettings()
            if debugEea { debug.geography = .EEA }
            debug.testDeviceIdentifiers = testDeviceIds
            parameters.debugSettings = debug
        }
        ConsentInformation.shared.requestConsentInfoUpdate(with: parameters) { error in
            if let error {
                callback.onDone(canRequestAds: ConsentInformation.shared.canRequestAds, error: error.localizedDescription)
                return
            }
            ConsentForm.loadAndPresentIfRequired(from: host) { error in
                callback.onDone(canRequestAds: ConsentInformation.shared.canRequestAds, error: error?.localizedDescription)
            }
        }
    }

    func canRequestAds() -> Bool { ConsentInformation.shared.canRequestAds }

    func privacyOptionsRequired() -> Bool {
        ConsentInformation.shared.privacyOptionsRequirementStatus == .required
    }

    func showPrivacyOptions(host: UIViewController, callback: ConsentCallback) {
        ConsentForm.presentPrivacyOptionsForm(from: host) { error in
            callback.onDone(canRequestAds: ConsentInformation.shared.canRequestAds, error: error?.localizedDescription)
        }
    }

    func resetConsent() { ConsentInformation.shared.reset() }

    // MARK: Banners

    func bannerHeight(widthPoints: Double) -> Double {
        Double(currentOrientationAnchoredAdaptiveBanner(width: CGFloat(widthPoints)).size.height)
    }

    func createBanner(unitId: String, widthPoints: Double, listener: BannerListener) -> UIView {
        BannerContainer(unitId: unitId, width: CGFloat(widthPoints), listener: listener)
    }
}

/// Wraps a loaded ad. Keeps itself alive while on screen, because the SDK holds its delegate weakly.
private final class PresentableAd: NSObject, LoadedAd, FullScreenContentDelegate {
    private let ad: FullScreenPresentingAd
    private let present: (UIViewController, ShowCallbacks) -> Void
    private var callbacks: ShowCallbacks?
    private var keepAlive: PresentableAd?

    init(_ ad: FullScreenPresentingAd, present: @escaping (UIViewController, ShowCallbacks) -> Void) {
        self.ad = ad
        self.present = present
    }

    func show(host: UIViewController, callbacks: ShowCallbacks) {
        self.callbacks = callbacks
        keepAlive = self
        ad.fullScreenContentDelegate = self
        present(host, callbacks)
    }

    func adDidDismissFullScreenContent(_ ad: FullScreenPresentingAd) {
        callbacks?.onDismissed()
        finish()
    }

    func ad(_ ad: FullScreenPresentingAd, didFailToPresentFullScreenContentWithError error: Error) {
        callbacks?.onFailedToShow(message: error.localizedDescription)
        finish()
    }

    private func finish() {
        callbacks = nil
        keepAlive = nil
    }
}

/// Hosts an anchored adaptive banner and loads it once it is on screen.
private final class BannerContainer: UIView, BannerViewDelegate {
    private let banner: BannerView
    private let listener: BannerListener
    private var requested = false

    init(unitId: String, width: CGFloat, listener: BannerListener) {
        banner = BannerView(adSize: currentOrientationAnchoredAdaptiveBanner(width: width))
        self.listener = listener
        super.init(frame: .zero)
        banner.adUnitID = unitId
        banner.delegate = self
        banner.translatesAutoresizingMaskIntoConstraints = false
        addSubview(banner)
        NSLayoutConstraint.activate([
            banner.centerXAnchor.constraint(equalTo: centerXAnchor),
            banner.centerYAnchor.constraint(equalTo: centerYAnchor),
        ])
    }

    required init?(coder: NSCoder) { fatalError("init(coder:) is not supported") }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        guard let window, !requested else { return }
        requested = true
        banner.rootViewController = window.rootViewController
        banner.load(Request())
    }

    func bannerViewDidReceiveAd(_ bannerView: BannerView) { listener.onLoaded() }

    func bannerView(_ bannerView: BannerView, didFailToReceiveAdWithError error: Error) {
        listener.onFailed(message: error.localizedDescription)
    }
}
