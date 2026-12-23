package dev.zohaib.demo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import dev.zohaib.adkit.AdHost
import dev.zohaib.adkit.AdKit
import dev.zohaib.adkit.AppOpenKit
import dev.zohaib.adkit.ConsentKit
import dev.zohaib.adkit.ConsentResult
import dev.zohaib.adkit.InterstitialKit
import dev.zohaib.adkit.Outcome
import dev.zohaib.adkit.RewardedInterstitialKit
import dev.zohaib.adkit.RewardedKit

data class LogEntry(val time: String, val format: String, val message: String, val color: Color)

/** App-wide demo state. The kits never hold a screen, so one instance can outlive them. */
class PlaygroundState {
    val log = mutableStateListOf<LogEntry>()

    val interstitial = InterstitialKit(TestIds.INTERSTITIAL, cooldownMs = 30_000)
    val rewarded = RewardedKit(TestIds.REWARDED)
    val rewardedInterstitial = RewardedInterstitialKit(TestIds.REWARDED_INTERSTITIAL, cooldownMs = 30_000)
    val appOpen = AppOpenKit(TestIds.APP_OPEN, cooldownMs = 15_000) { record("App open", it) }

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

    private var consentRequested = false
    private var started = false
    private var rewardedViews = 0

    /** Runs the consent flow once per launch and starts the SDK when ads are allowed. */
    fun requestConsent(host: AdHost) {
        if (consentRequested) return
        consentRequested = true
        if (ConsentKit.canRequestAds()) startAds()
        // Demo only: always show the EEA consent form. Remove debugEea in production.
        ConsentKit.gather(host, debugEea = true) { result ->
            consent = result
            add("Consent", if (result.canRequestAds) "Ads allowed" else "Waiting for consent",
                if (result.canRequestAds) Palette.Mint else Palette.Amber)
            if (result.canRequestAds) startAds()
        }
    }

    private fun startAds() {
        if (started) return
        started = true
        AdKit.startSdk {
            sdkReady = true
            add("SDK", "Ready on $platformName", Palette.Mint)
            interstitial.preload()
            rewarded.preload()
            rewardedInterstitial.preload()
            appOpen.start()
        }
    }

    fun refresh() {
        if (!sdkReady) return
        interstitial.preload()
        rewarded.preload()
        rewardedInterstitial.preload()
        appOpen.preload()
    }

    fun finishLevel(host: AdHost) {
        interstitial.showOrContinue(host, "level-$level") { outcome ->
            lastInterstitial = outcome
            record("Interstitial", outcome)
            level++
        }
    }

    fun watchForCoins(host: AdHost) {
        rewarded.showOrContinue(host, "reward-${++rewardedViews}",
            onReward = {
                coins += 10
                add("Rewarded", "+10 coins", Palette.Violet)
            }) { outcome ->
            lastRewarded = outcome
            record("Rewarded", outcome)
        }
    }

    fun playBonus(host: AdHost) {
        bonusIntro = false
        rewardedInterstitial.showOrContinue(host, "bonus-$bonusRound",
            onReward = {
                coins += 25
                add("Bonus", "+25 coins", Palette.Violet)
            }) { outcome ->
            lastBonus = outcome
            record("Rewarded interstitial", outcome)
            bonusRound++
        }
    }

    fun skipBonus() {
        bonusIntro = false
        add("Rewarded interstitial", "User opted out", Palette.Muted)
    }

    fun toggleAppOpen(enabled: Boolean) {
        appOpenEnabled = enabled
        appOpen.enabled = enabled
    }

    private fun record(format: String, outcome: Outcome) = add(format, outcome.name, outcome.color())

    private fun add(format: String, message: String, color: Color) {
        log.add(0, LogEntry(clockTime(), format, message, color))
        if (log.size > 30) log.removeAt(log.lastIndex)
    }
}

/** One state for the whole process, created after the platform is ready. */
object Demo {
    val state by lazy { PlaygroundState() }
}

fun Outcome.color() = when (this) {
    Outcome.DISMISSED -> Palette.Mint
    Outcome.COOLDOWN -> Palette.Amber
    Outcome.NOT_READY, Outcome.EXPIRED -> Palette.Sky
    Outcome.FAILED -> Palette.Coral
    Outcome.INACTIVE -> Palette.Muted
}
