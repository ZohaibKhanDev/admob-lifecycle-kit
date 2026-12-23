package dev.zohaib.adkit

import android.content.Context
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

actual object ConsentKit {
    private fun info(context: Context = AndroidContext.application): ConsentInformation =
        UserMessagingPlatform.getConsentInformation(context)

    actual fun gather(
        host: AdHost,
        debugEea: Boolean,
        testDeviceIds: List<String>,
        onDone: (ConsentResult) -> Unit
    ) {
        checkMainThread()
        AndroidContext.set(host)
        val info = info(host)
        val params = ConsentRequestParameters.Builder().apply {
            if (debugEea || testDeviceIds.isNotEmpty()) {
                val debug = ConsentDebugSettings.Builder(host)
                if (debugEea) debug.setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
                testDeviceIds.forEach(debug::addTestDeviceHashedId)
                setConsentDebugSettings(debug.build())
            }
        }.build()
        info.requestConsentInfoUpdate(host, params, {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(host) { error ->
                onDone(ConsentResult(info.canRequestAds(), error?.message))
            }
        }, { error ->
            onDone(ConsentResult(info.canRequestAds(), error.message))
        })
    }

    actual fun canRequestAds(): Boolean = info().canRequestAds()

    actual fun privacyOptionsRequired(): Boolean =
        info().privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    actual fun showPrivacyOptions(host: AdHost, onDone: (error: String?) -> Unit) =
        UserMessagingPlatform.showPrivacyOptionsForm(host) { error -> onDone(error?.message) }

    actual fun reset() = info().reset()
}

/** Android overload that works before androidx.startup has run. */
fun ConsentKit.canRequestAds(context: Context): Boolean {
    AndroidContext.set(context)
    return canRequestAds()
}

/** Android overload that works before androidx.startup has run. */
fun ConsentKit.privacyOptionsRequired(context: Context): Boolean {
    AndroidContext.set(context)
    return privacyOptionsRequired()
}
