package dev.zohaib.adkit

/** Interstitials at natural breaks. Own one instance per screen state holder (ViewModel). */
class InterstitialKit(
    unitId: String,
    cooldownMs: Long = 90_000L,
    loader: AdLoader = AdKit.loader
) : FullScreenAdKit(AdKitFormat.INTERSTITIAL, unitId, cooldownMs, 55 * MINUTE, loader) {

    /** Use a unique key per logical break. Capture state-holder state only in [onContinue]. */
    fun showOrContinue(host: AdHost, key: String, onContinue: (Outcome) -> Unit) =
        begin(host, key, {}, onContinue)
}

/**
 * Rewarded ads the user opts into. `onReward` fires at most once, before the outcome,
 * and [showOrContinue] always finishes with an [Outcome].
 */
class RewardedKit(
    unitId: String,
    cooldownMs: Long = 0L,
    loader: AdLoader = AdKit.loader
) : FullScreenAdKit(AdKitFormat.REWARDED, unitId, cooldownMs, HOUR, loader) {

    fun showOrContinue(host: AdHost, key: String, onReward: (Reward) -> Unit, onContinue: (Outcome) -> Unit) =
        begin(host, key, onReward, onContinue)
}

/**
 * Rewarded interstitials at natural transitions. AdMob policy requires an intro screen
 * that lets the user opt out before you call [showOrContinue].
 */
class RewardedInterstitialKit(
    unitId: String,
    cooldownMs: Long = 90_000L,
    loader: AdLoader = AdKit.loader
) : FullScreenAdKit(AdKitFormat.REWARDED_INTERSTITIAL, unitId, cooldownMs, HOUR, loader) {

    fun showOrContinue(host: AdHost, key: String, onReward: (Reward) -> Unit, onContinue: (Outcome) -> Unit) =
        begin(host, key, onReward, onContinue)
}

/**
 * App open ads shown when the user returns from the background. Create one for the whole
 * app, then call [start] after consent and SDK init. Never shows over another full-screen ad.
 */
class AppOpenKit(
    unitId: String,
    cooldownMs: Long = 60_000L,
    loader: AdLoader = AdKit.loader,
    private val onOutcome: (Outcome) -> Unit = {}
) : FullScreenAdKit(AdKitFormat.APP_OPEN, unitId, cooldownMs, 4 * HOUR, loader) {

    /** Set to false to pause app open ads, for example during a purchase or sign-in flow. */
    var enabled = true

    /** Return true for screens that must never show an app open ad, such as a splash screen. */
    var skip: (AdHost) -> Boolean = { false }

    private val watcher = ForegroundWatcher(::onForeground)
    private var started = false
    private var opens = 0L

    /** Starts watching for returns to the foreground and preloads. Safe to call more than once. */
    fun start() {
        checkMainThread()
        if (started) return
        started = true
        watcher.start()
        preload()
    }

    private fun onForeground(host: AdHost) {
        if (!enabled || skip(host)) return
        begin(host, "app-open-${++opens}", {}, onOutcome)
    }

    override fun close() {
        if (started) {
            watcher.stop()
            started = false
        }
        super.close()
    }
}
