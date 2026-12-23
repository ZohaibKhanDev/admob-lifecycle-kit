package dev.zohaib.adkit.compose

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import dev.zohaib.adkit.AdStatus
import dev.zohaib.adkit.BannerListener
import dev.zohaib.adkit.IosAdKit

@Composable
actual fun AdBanner(unitId: String, modifier: Modifier, onStatus: (AdStatus) -> Unit) {
    val status by rememberUpdatedState(onStatus)
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val width = maxWidth.value.toDouble()
        val bridge = IosAdKit.installedBridge
        val height = remember(width) { bridge.bannerHeight(width) }
        LaunchedEffect(Unit) { status(AdStatus.LOADING) }
        UIKitView(
            modifier = Modifier.width(width.toFloat().dp).height(height.toFloat().dp),
            factory = {
                bridge.createBanner(unitId, width, object : BannerListener {
                    override fun onLoaded() = status(AdStatus.READY)
                    override fun onFailed(message: String) = status(AdStatus.LOAD_FAILED)
                })
            },
            onRelease = { status(AdStatus.CLOSED) }
        )
    }
}
