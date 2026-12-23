package dev.zohaib.adkit.compose

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.zohaib.adkit.AdStatus

/**
 * An anchored adaptive banner that fills the available width. It pauses, resumes and is
 * destroyed with its screen. Place it after consent and SDK start.
 */
@Composable
expect fun AdBanner(
    unitId: String,
    modifier: Modifier = Modifier,
    onStatus: (AdStatus) -> Unit = {}
)
