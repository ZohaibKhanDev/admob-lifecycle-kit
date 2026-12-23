package dev.zohaib.demo

import androidx.compose.runtime.Composable
import androidx.compose.ui.uikit.LocalUIViewController
import dev.zohaib.adkit.AdHost
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter

actual object TestIds {
    actual val APP_OPEN = "ca-app-pub-3940256099942544/5575463023"
    actual val BANNER = "ca-app-pub-3940256099942544/2435281174"
    actual val INTERSTITIAL = "ca-app-pub-3940256099942544/4411468910"
    actual val REWARDED = "ca-app-pub-3940256099942544/1712485313"
    actual val REWARDED_INTERSTITIAL = "ca-app-pub-3940256099942544/6978759866"
}

@Composable
actual fun currentAdHost(): AdHost = LocalUIViewController.current

private val formatter = NSDateFormatter().apply { dateFormat = "HH:mm:ss" }

actual fun clockTime(): String = formatter.stringFromDate(NSDate())

actual val platformName = "iOS"
