package dev.zohaib.adkit.compose

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.zohaib.adkit.AdStatus
import dev.zohaib.adkit.BannerKit

@Composable
actual fun AdBanner(unitId: String, modifier: Modifier, onStatus: (AdStatus) -> Unit) {
    val owner = LocalLifecycleOwner.current
    val status by rememberUpdatedState(onStatus)
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { context -> BannerKit.adaptive(context, owner, unitId, onStatus = { status(it) }) }
    )
}
