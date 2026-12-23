package dev.zohaib.adkit

import android.app.Activity
import android.content.Context
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/** Result of a consent check: request ads only when [canRequestAds] is true. */
data class ConsentResult(val canRequestAds: Boolean, val error: String?)

/** Thin wrapper around Google's User Messaging Platform (GDPR / US state privacy). */
object ConsentKit {

    /**
     * Updates consent information and shows the consent form if one is required.
     * Call from your first Activity on every launch, then initialize Mobile Ads when
     * [ConsentResult.canRequestAds] is true.
     *
     * @param debugEea treat this device as in the EEA. Debug builds only.
     * @param testDeviceIds hashed IDs from logcat, needed for [debugEea] on physical devices.
     */
    fun gather(
        activity: Activity,
        debugEea: Boolean = false,
        testDeviceIds: List<String> = emptyList(),
        onDone: (ConsentResult) -> Unit
    ) {
        checkMainThread()
        val info = UserMessagingPlatform.getConsentInformation(activity)
        val params = ConsentRequestParameters.Builder().apply {
            if (debugEea || testDeviceIds.isNotEmpty()) {
                val debug = ConsentDebugSettings.Builder(activity)
                if (debugEea) debug.setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
                testDeviceIds.forEach(debug::addTestDeviceHashedId)
                setConsentDebugSettings(debug.build())
            }
        }.build()
        info.requestConsentInfoUpdate(activity, params, {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { error ->
                onDone(ConsentResult(info.canRequestAds(), error?.message))
            }
        }, { error ->
            onDone(ConsentResult(info.canRequestAds(), error.message))
        })
    }

    /** True when consent from a previous session already allows requesting ads. */
    fun canRequestAds(context: Context): Boolean =
        UserMessagingPlatform.getConsentInformation(context).canRequestAds()

    /** True when your app must offer a privacy options entry point (for example in Settings). */
    fun privacyOptionsRequired(context: Context): Boolean =
        UserMessagingPlatform.getConsentInformation(context).privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    /** Shows the privacy options form so the user can change their choice. */
    fun showPrivacyOptions(activity: Activity, onDone: (error: String?) -> Unit = {}) =
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error -> onDone(error?.message) }

    /** Clears stored consent. Testing only. */
    fun reset(context: Context) = UserMessagingPlatform.getConsentInformation(context).reset()
}
