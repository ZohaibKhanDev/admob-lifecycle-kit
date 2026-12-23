package dev.zohaib.demo

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.ads.MobileAds
import dev.zohaib.adkit.ConsentResult
import dev.zohaib.adkit.InterstitialKit
import dev.zohaib.adkit.Outcome
import dev.zohaib.adkit.RewardedInterstitialKit
import dev.zohaib.adkit.RewardedKit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PlaygroundModel(app: Application) : AndroidViewModel(app) {
    private val demo = app as DemoApp

    val interstitial = InterstitialKit(app, TestIds.INTERSTITIAL, cooldownMs = 30_000)
    val rewarded = RewardedKit(app, TestIds.REWARDED)
    val rewardedInterstitial = RewardedInterstitialKit(app, TestIds.REWARDED_INTERSTITIAL, cooldownMs = 30_000)
    val appOpen get() = demo.appOpen
    val log get() = demo.log

    var sdkReady by mutableStateOf(false)
        private set
    var consent by mutableStateOf<ConsentResult?>(null)
        private set
    var coins by mutableIntStateOf(120)
        private set
    var level by mutableIntStateOf(1)
        private set
    var bonusRound by mutableIntStateOf(1)
        private set
    var bonusIntro by mutableStateOf(false)
    var appOpenEnabled by mutableStateOf(true)
        private set
    var lastInterstitial by mutableStateOf<Outcome?>(null)
        private set
    var lastRewarded by mutableStateOf<Outcome?>(null)
        private set
    var lastBonus by mutableStateOf<Outcome?>(null)
        private set

    private var started = false
    private var rewardedViews = 0

    fun onConsent(result: ConsentResult) {
        consent = result
        demo.add("Consent", if (result.canRequestAds) "Ads allowed" else "Waiting for consent",
            if (result.canRequestAds) Palette.Mint else Palette.Amber)
        if (result.canRequestAds) startAds()
    }

    fun startAds() {
        if (started) return
        started = true
        viewModelScope.launch(Dispatchers.IO) {
            MobileAds.initialize(getApplication()) {
                viewModelScope.launch {
                    sdkReady = true
                    demo.add("SDK", "Mobile Ads initialized", Palette.Mint)
                    interstitial.preload()
                    rewarded.preload()
                    rewardedInterstitial.preload()
                    appOpen.start()
                }
            }
        }
    }

    fun refresh() {
        if (!sdkReady) return
        interstitial.preload()
        rewarded.preload()
        rewardedInterstitial.preload()
        appOpen.preload()
    }

    fun finishLevel(host: ComponentActivity) {
        interstitial.showOrContinue(host, "level-$level") { outcome ->
            lastInterstitial = outcome
            demo.record("Interstitial", outcome)
            level++
        }
    }

    fun watchForCoins(host: ComponentActivity) {
        rewarded.showOrContinue(host, "reward-${++rewardedViews}",
            onReward = {
                coins += 10
                demo.add("Rewarded", "+10 coins", Palette.Violet)
            }) { outcome ->
            lastRewarded = outcome
            demo.record("Rewarded", outcome)
        }
    }

    fun playBonus(host: ComponentActivity) {
        bonusIntro = false
        rewardedInterstitial.showOrContinue(host, "bonus-$bonusRound",
            onReward = { coins += 25; demo.add("Bonus", "+25 coins", Palette.Violet) }) { outcome ->
            lastBonus = outcome
            demo.record("Rewarded interstitial", outcome)
            bonusRound++
        }
    }

    fun skipBonus() {
        bonusIntro = false
        demo.add("Rewarded interstitial", "User opted out", Palette.Muted)
    }

    fun toggleAppOpen(enabled: Boolean) {
        appOpenEnabled = enabled
        appOpen.enabled = enabled
    }

    override fun onCleared() {
        interstitial.close()
        rewarded.close()
        rewardedInterstitial.close()
    }
}
