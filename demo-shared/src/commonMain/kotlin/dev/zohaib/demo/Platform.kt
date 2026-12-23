package dev.zohaib.demo

import androidx.compose.runtime.Composable
import dev.zohaib.adkit.AdHost

/** Google's public test ad units for each platform. Replace with your own for production. */
expect object TestIds {
    val APP_OPEN: String
    val BANNER: String
    val INTERSTITIAL: String
    val REWARDED: String
    val REWARDED_INTERSTITIAL: String
}

/** The Activity (Android) or UIViewController (iOS) hosting this Compose UI. */
@Composable
expect fun currentAdHost(): AdHost

expect fun clockTime(): String

expect val platformName: String
