package dev.zohaib.adkit

import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback

/** Google Mobile Ads loader for Android. [request] builds the AdRequest for every load. */
class AndroidAdLoader(
    context: Context,
    private val request: () -> AdRequest = { AdRequest.Builder().build() }
) : AdLoader {
    private val app = context.applicationContext

    override fun load(format: AdKitFormat, unitId: String, callback: AdLoadCallback) {
        val req = request()
        when (format) {
            AdKitFormat.INTERSTITIAL -> InterstitialAd.load(app, unitId, req, object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) = callback.onLoaded(Shown(ad::setFullScreenContentCallback) { host, _ -> ad.show(host) })
                override fun onAdFailedToLoad(error: LoadAdError) = callback.onFailed(error.message)
            })
            AdKitFormat.REWARDED -> RewardedAd.load(app, unitId, req, object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) = callback.onLoaded(Shown(ad::setFullScreenContentCallback) { host, cb ->
                    ad.show(host) { item -> cb.onReward(item.type, item.amount) }
                })
                override fun onAdFailedToLoad(error: LoadAdError) = callback.onFailed(error.message)
            })
            AdKitFormat.REWARDED_INTERSTITIAL -> RewardedInterstitialAd.load(app, unitId, req, object : RewardedInterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedInterstitialAd) = callback.onLoaded(Shown(ad::setFullScreenContentCallback) { host, cb ->
                    ad.show(host) { item -> cb.onReward(item.type, item.amount) }
                })
                override fun onAdFailedToLoad(error: LoadAdError) = callback.onFailed(error.message)
            })
            AdKitFormat.APP_OPEN -> AppOpenAd.load(app, unitId, req, object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) = callback.onLoaded(Shown(ad::setFullScreenContentCallback) { host, _ -> ad.show(host) })
                override fun onAdFailedToLoad(error: LoadAdError) = callback.onFailed(error.message)
            })
        }
    }

    private class Shown(
        private val attach: (FullScreenContentCallback) -> Unit,
        private val present: (AdHost, ShowCallbacks) -> Unit
    ) : LoadedAd {
        override fun show(host: AdHost, callbacks: ShowCallbacks) {
            attach(object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() = callbacks.onDismissed()
                override fun onAdFailedToShowFullScreenContent(error: AdError) = callbacks.onFailedToShow(error.message)
            })
            present(host, callbacks)
        }
    }
}
