package dev.zohaib.adkit

/** Google User Messaging Platform consent (GDPR, US state privacy laws). */
expect object ConsentKit {
    /**
     * Updates consent information and shows the consent form if one is required.
     * Call on every launch, then start the SDK when [ConsentResult.canRequestAds] is true.
     *
     * @param debugEea treat this device as in the EEA. Debug builds only.
     * @param testDeviceIds hashed IDs from the logs, needed for [debugEea] on physical devices.
     */
    fun gather(
        host: AdHost,
        debugEea: Boolean = false,
        testDeviceIds: List<String> = emptyList(),
        onDone: (ConsentResult) -> Unit
    )

    /** True when consent from a previous session already allows requesting ads. */
    fun canRequestAds(): Boolean

    /** True when the app must offer a privacy options entry point. */
    fun privacyOptionsRequired(): Boolean

    /** Shows the privacy options form so the user can change their choice. */
    fun showPrivacyOptions(host: AdHost, onDone: (error: String?) -> Unit = {})

    /** Clears stored consent. Testing only. */
    fun reset()
}
