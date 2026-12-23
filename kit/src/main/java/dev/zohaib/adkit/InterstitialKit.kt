package dev.zohaib.adkit

import android.app.Activity
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/** Interstitials at natural breaks. Own one instance per ViewModel; call on the main thread after consent. */
class InterstitialKit(
    context: Context,
    unitId: String,
    cooldownMs: Long = 90_000L,
    request: () -> AdRequest = { AdRequest.Builder().build() }
) : FullScreenAdKit<InterstitialAd>(context, unitId, cooldownMs, BreakGate.MAX_AGE, request) {

    /** Use a unique key per logical break. Capture ViewModel state only in [onContinue]. */
    fun showOrContinue(host: ComponentActivity, key: String, onContinue: (Outcome) -> Unit) =
        begin(host, key, host.lifecycle.currentState == Lifecycle.State.RESUMED, {}, onContinue)

    override fun load(unitId: String, request: AdRequest, loaded: (InterstitialAd) -> Unit, failed: () -> Unit) =
        InterstitialAd.load(app, unitId, request, object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) = loaded(ad)
            override fun onAdFailedToLoad(error: LoadAdError) = failed()
        })

    override fun attach(ad: InterstitialAd, callback: FullScreenContentCallback) {
        ad.fullScreenContentCallback = callback
    }

    override fun present(ad: InterstitialAd, host: Activity, reward: (Reward) -> Unit) = ad.show(host)
}
