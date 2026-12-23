package dev.zohaib.adkit

/** How a break ended. Your flow should continue on every outcome. */
enum class Outcome { DISMISSED, FAILED, INACTIVE, COOLDOWN, NOT_READY, EXPIRED }

/** Loading state of an ad unit, observable through each kit's `status`. */
enum class AdStatus { IDLE, LOADING, READY, SHOWING, LOAD_FAILED, CLOSED }

/** A reward granted by a rewarded or rewarded interstitial ad. */
data class Reward(val type: String, val amount: Int)

/** Result of a consent check: request ads only when [canRequestAds] is true. */
data class ConsentResult(val canRequestAds: Boolean, val error: String?)

/** Full-screen ad formats a platform [AdLoader] must support. */
enum class AdKitFormat { INTERSTITIAL, REWARDED, REWARDED_INTERSTITIAL, APP_OPEN }

/** Only one full-screen ad may be on screen at a time, across all kits. */
internal object FullScreenLock {
    var showing = false
}

internal const val MINUTE = 60_000L
internal const val HOUR = 60 * MINUTE
