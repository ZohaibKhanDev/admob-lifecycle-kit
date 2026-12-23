package dev.zohaib.adkit

import android.app.Activity
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback

/**
 * Rewarded ads the user opts into. [showOrContinue] delivers the reward through `onReward`
 * (at most once, before dismissal) and always finishes with an [Outcome].
 */
class RewardedKit(
    context: Context,
    unitId: String,
    cooldownMs: Long = 0L,
    request: () -> AdRequest = { AdRequest.Builder().build() }
) : FullScreenAdKit<RewardedAd>(context, unitId, cooldownMs, FullScreenAdKit.HOUR, request) {

    fun showOrContinue(
        host: ComponentActivity,
        key: String,
        onReward: (Reward) -> Unit,
        onContinue: (Outcome) -> Unit
    ) = begin(host, key, host.lifecycle.currentState == Lifecycle.State.RESUMED, onReward, onContinue)

    override fun load(unitId: String, request: AdRequest, loaded: (RewardedAd) -> Unit, failed: () -> Unit) =
        RewardedAd.load(app, unitId, request, object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) = loaded(ad)
            override fun onAdFailedToLoad(error: LoadAdError) = failed()
        })

    override fun attach(ad: RewardedAd, callback: FullScreenContentCallback) {
        ad.fullScreenContentCallback = callback
    }

    override fun present(ad: RewardedAd, host: Activity, reward: (Reward) -> Unit) =
        ad.show(host) { item -> reward(Reward(item.type, item.amount)) }
}

/**
 * Rewarded interstitials shown at natural transitions. AdMob policy requires an intro screen
 * that lets the user opt out before you call [showOrContinue].
 */
class RewardedInterstitialKit(
    context: Context,
    unitId: String,
    cooldownMs: Long = 90_000L,
    request: () -> AdRequest = { AdRequest.Builder().build() }
) : FullScreenAdKit<RewardedInterstitialAd>(context, unitId, cooldownMs, FullScreenAdKit.HOUR, request) {

    fun showOrContinue(
        host: ComponentActivity,
        key: String,
        onReward: (Reward) -> Unit,
        onContinue: (Outcome) -> Unit
    ) = begin(host, key, host.lifecycle.currentState == Lifecycle.State.RESUMED, onReward, onContinue)

    override fun load(
        unitId: String,
        request: AdRequest,
        loaded: (RewardedInterstitialAd) -> Unit,
        failed: () -> Unit
    ) = RewardedInterstitialAd.load(app, unitId, request, object : RewardedInterstitialAdLoadCallback() {
        override fun onAdLoaded(ad: RewardedInterstitialAd) = loaded(ad)
        override fun onAdFailedToLoad(error: LoadAdError) = failed()
    })

    override fun attach(ad: RewardedInterstitialAd, callback: FullScreenContentCallback) {
        ad.fullScreenContentCallback = callback
    }

    override fun present(ad: RewardedInterstitialAd, host: Activity, reward: (Reward) -> Unit) =
        ad.show(host) { item -> reward(Reward(item.type, item.amount)) }
}
