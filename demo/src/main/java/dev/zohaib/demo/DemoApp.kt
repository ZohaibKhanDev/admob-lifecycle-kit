package dev.zohaib.demo

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.Color
import dev.zohaib.adkit.AppOpenKit
import dev.zohaib.adkit.Outcome
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Google's public test ad units. Replace with your own for production. */
object TestIds {
    const val APP_OPEN = "ca-app-pub-3940256099942544/9257395921"
    const val BANNER = "ca-app-pub-3940256099942544/9214589741"
    const val INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
    const val REWARDED = "ca-app-pub-3940256099942544/5224354917"
    const val REWARDED_INTERSTITIAL = "ca-app-pub-3940256099942544/5354046379"
}

data class LogEntry(val time: String, val format: String, val message: String, val color: Color)

class DemoApp : Application() {
    val log = mutableStateListOf<LogEntry>()
    lateinit var appOpen: AppOpenKit
        private set

    override fun onCreate() {
        super.onCreate()
        appOpen = AppOpenKit(this, TestIds.APP_OPEN, cooldownMs = 15_000) { outcome ->
            record("App open", outcome)
        }
    }

    fun record(format: String, outcome: Outcome) = add(format, outcome.name, outcome.color())

    fun add(format: String, message: String, color: Color = Palette.Muted) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        log.add(0, LogEntry(time, format, message, color))
        if (log.size > 30) log.removeAt(log.lastIndex)
    }
}

fun Outcome.color() = when (this) {
    Outcome.DISMISSED -> Palette.Mint
    Outcome.COOLDOWN -> Palette.Amber
    Outcome.NOT_READY, Outcome.EXPIRED -> Palette.Sky
    Outcome.FAILED -> Palette.Coral
    Outcome.INACTIVE -> Palette.Muted
}
