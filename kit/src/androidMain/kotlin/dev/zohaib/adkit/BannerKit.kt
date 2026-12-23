package dev.zohaib.adkit

import android.content.Context
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

/** Lifecycle-aware anchored adaptive banners. */
object BannerKit {

    /**
     * Creates and loads an anchored adaptive banner that pauses, resumes and destroys itself
     * with [owner]. Pass an Activity [context]. In Compose, wrap it in `AndroidView`.
     */
    fun adaptive(
        context: Context,
        owner: LifecycleOwner,
        unitId: String,
        widthDp: Int = context.resources.configuration.screenWidthDp,
        onStatus: (AdStatus) -> Unit = {},
        request: () -> AdRequest = { AdRequest.Builder().build() }
    ): AdView {
        checkMainThread()
        require(unitId.isNotBlank())
        val view = AdView(context)
        view.adUnitId = unitId
        view.setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp))
        view.adListener = object : AdListener() {
            override fun onAdLoaded() = onStatus(AdStatus.READY)
            override fun onAdFailedToLoad(error: LoadAdError) = onStatus(AdStatus.LOAD_FAILED)
        }
        owner.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) = view.resume()
            override fun onPause(owner: LifecycleOwner) = view.pause()
            override fun onDestroy(owner: LifecycleOwner) {
                owner.lifecycle.removeObserver(this)
                view.destroy()
                onStatus(AdStatus.CLOSED)
            }
        })
        onStatus(AdStatus.LOADING)
        view.loadAd(request())
        return view
    }
}
