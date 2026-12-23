package dev.zohaib.adkit

import android.os.Looper

/** Loading state of an ad unit, observable through each kit's `status`. */
enum class AdStatus { IDLE, LOADING, READY, SHOWING, LOAD_FAILED, CLOSED }

/** A reward granted by a rewarded or rewarded interstitial ad. */
data class Reward(val type: String, val amount: Int)

/** Only one full-screen ad may be on screen at a time, across all kits. */
internal object FullScreenLock {
    var showing = false
}

internal fun checkMainThread() =
    check(Looper.myLooper() == Looper.getMainLooper()) { "AdKit must be called on the main thread" }
