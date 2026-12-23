package dev.zohaib.demo

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.ads.MobileAds
import dev.zohaib.adkit.InterstitialKit
import dev.zohaib.adkit.Outcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class QuizModel(app: Application) : AndroidViewModel(app) {
    val ads = InterstitialKit(app, "ca-app-pub-3940256099942544/1033173712", 30_000)
    var round by mutableIntStateOf(0)
    var answer by mutableStateOf<String?>(null)
    var result by mutableStateOf<Outcome?>(null)
    var initialized by mutableStateOf(false)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            MobileAds.initialize(app) {
                viewModelScope.launch {
                    initialized = true
                    ads.preload()
                }
            }
        }
    }

    fun finish(host: ComponentActivity) {
        if (result == null && answer != null && initialized) {
            ads.showOrContinue(host, "quiz-$round") { result = it }
        }
    }

    override fun onCleared() = ads.close()
}

class MainActivity : ComponentActivity() {
    private val model by viewModels<QuizModel>()

    override fun onResume() {
        super.onResume()
        if (model.initialized) model.ads.preload()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val status by model.ads.status.collectAsState()
            val mint = Color(0xFF83F2C0)
            MaterialTheme(colorScheme = darkColorScheme(primary = mint)) {
                Column(
                    Modifier.fillMaxSize().background(Color(0xFF101926))
                        .safeDrawingPadding().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("QUIZ BREAK   /   ANDROID", color = mint)
                    Spacer(Modifier.weight(1f))
                    val result = model.result
                    if (result == null) {
                        Text("Which type always has a current value?", style = MaterialTheme.typography.headlineLarge)
                        for (choice in listOf("Flow", "StateFlow", "Channel")) {
                            val selected = choice == model.answer
                            OutlinedButton(
                                onClick = { model.answer = choice },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) mint else Color.Transparent,
                                    contentColor = if (selected) Color.Black else Color.White
                                )
                            ) { Text(choice) }
                        }
                        Button(
                            onClick = { model.finish(this@MainActivity) },
                            enabled = model.initialized && model.answer != null &&
                                status != InterstitialKit.Status.SHOWING,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Finish quiz") }
                    } else {
                        Text(if (model.answer == "StateFlow") "Correct!" else "It’s StateFlow.",
                            style = MaterialTheme.typography.headlineLarge)
                        Text("StateFlow holds a value you can read through its value property.")
                        Text("Ad outcome · $result", color = mint)
                        Button(onClick = {
                            model.round++
                            model.result = null
                            model.answer = null
                        }) { Text("Try again") }
                    }
                    Spacer(Modifier.weight(1f))
                    Text("Google test ad   ·   $status   ·   30s cooldown")
                    if (status == InterstitialKit.Status.LOAD_FAILED) {
                        TextButton(onClick = { model.ads.preload() }) { Text("Retry preload") }
                    }
                }
            }
        }
    }
}
