package dev.zohaib.adkit

actual object ConsentKit {
    actual fun gather(
        host: AdHost,
        debugEea: Boolean,
        testDeviceIds: List<String>,
        onDone: (ConsentResult) -> Unit
    ) {
        checkMainThread()
        IosAdKit.requireBridge().gatherConsent(host, debugEea, testDeviceIds, object : ConsentCallback {
            override fun onDone(canRequestAds: Boolean, error: String?) = onDone(ConsentResult(canRequestAds, error))
        })
    }

    actual fun canRequestAds(): Boolean = IosAdKit.requireBridge().canRequestAds()

    actual fun privacyOptionsRequired(): Boolean = IosAdKit.requireBridge().privacyOptionsRequired()

    actual fun showPrivacyOptions(host: AdHost, onDone: (error: String?) -> Unit) =
        IosAdKit.requireBridge().showPrivacyOptions(host, object : ConsentCallback {
            override fun onDone(canRequestAds: Boolean, error: String?) = onDone(error)
        })

    actual fun reset() = IosAdKit.requireBridge().resetConsent()
}
