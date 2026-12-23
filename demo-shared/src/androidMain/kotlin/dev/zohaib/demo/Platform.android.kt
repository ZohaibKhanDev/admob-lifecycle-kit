package dev.zohaib.demo

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import dev.zohaib.adkit.AdHost
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

actual object TestIds {
    actual val APP_OPEN = "ca-app-pub-3940256099942544/9257395921"
    actual val BANNER = "ca-app-pub-3940256099942544/9214589741"
    actual val INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
    actual val REWARDED = "ca-app-pub-3940256099942544/5224354917"
    actual val REWARDED_INTERSTITIAL = "ca-app-pub-3940256099942544/5354046379"
}

@Composable
actual fun currentAdHost(): AdHost = LocalActivity.current as ComponentActivity

actual fun clockTime(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

actual val platformName = "Android"
