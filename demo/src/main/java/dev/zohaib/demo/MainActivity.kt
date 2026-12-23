package dev.zohaib.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.zohaib.adkit.AdStatus
import dev.zohaib.adkit.BannerKit
import dev.zohaib.adkit.ConsentKit
import dev.zohaib.adkit.Outcome
import kotlinx.coroutines.delay

object Palette {
    val Background = Color(0xFF0A0F1C)
    val Surface = Color(0xFF121A2B)
    val SurfaceHigh = Color(0xFF1A2438)
    val Stroke = Color(0xFF243049)
    val Text = Color(0xFFF1F5F9)
    val Muted = Color(0xFF8A96AD)
    val Mint = Color(0xFF5EEAD4)
    val Sky = Color(0xFF60A5FA)
    val Violet = Color(0xFFA78BFA)
    val Amber = Color(0xFFFBBF24)
    val Coral = Color(0xFFFB7185)
}

class MainActivity : ComponentActivity() {
    private val model by viewModels<PlaygroundModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        if (ConsentKit.canRequestAds(this)) model.startAds()
        if (savedInstanceState == null) {
            ConsentKit.gather(this, debugEea = BuildConfig.DEBUG) { model.onConsent(it) }
        }
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Palette.Mint, onPrimary = Color(0xFF04201B),
                    background = Palette.Background, surface = Palette.Surface,
                    onSurface = Palette.Text, onBackground = Palette.Text
                )
            ) { Playground(model, this) }
        }
    }

    override fun onResume() {
        super.onResume()
        model.refresh()
    }
}

@Composable
private fun Playground(model: PlaygroundModel, host: ComponentActivity) {
    val interstitial by model.interstitial.status.collectAsState()
    val rewarded by model.rewarded.status.collectAsState()
    val bonus by model.rewardedInterstitial.status.collectAsState()
    val appOpen by model.appOpen.status.collectAsState()
    var banner by remember { mutableStateOf(AdStatus.IDLE) }

    Scaffold(
        containerColor = Palette.Background,
        bottomBar = { if (model.sdkReady) BannerSlot { banner = it } }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { TopBar(model, host) }
            item { Hero(model) }
            item { SectionTitle("Ad formats", "5 formats · Google test units") }
            item {
                FormatCard(
                    icon = Icons.Rounded.PlayArrow, tint = Palette.Sky,
                    title = "Interstitial", subtitle = "Natural breaks · 30 s cooldown",
                    status = interstitial, outcome = model.lastInterstitial,
                    action = "Finish level ${model.level}", enabled = model.sdkReady
                ) { model.finishLevel(host) }
            }
            item {
                FormatCard(
                    icon = Icons.Rounded.Star, tint = Palette.Violet,
                    title = "Rewarded", subtitle = "User opts in · +10 coins",
                    status = rewarded, outcome = model.lastRewarded,
                    action = "Watch ad for +10 coins", enabled = rewarded == AdStatus.READY
                ) { model.watchForCoins(host) }
            }
            item {
                FormatCard(
                    icon = Icons.Rounded.Favorite, tint = Palette.Coral,
                    title = "Rewarded interstitial", subtitle = "Intro with opt-out · +25 coins",
                    status = bonus, outcome = model.lastBonus,
                    action = "Play bonus round ${model.bonusRound}", enabled = model.sdkReady
                ) { model.bonusIntro = true }
            }
            item { AppOpenCard(model, appOpen) }
            item {
                FormatCard(
                    icon = Icons.Rounded.List, tint = Palette.Amber,
                    title = "Adaptive banner", subtitle = "Anchored · lifecycle aware",
                    status = banner, outcome = null, action = null, enabled = false
                ) {}
            }
            item { SectionTitle("Live log", "Every outcome, as it happens") }
            item { LogCard(model) }
        }
    }

    if (model.bonusIntro) BonusIntro(onSkip = model::skipBonus) { model.playBonus(host) }
}

@Composable
private fun TopBar(model: PlaygroundModel, host: ComponentActivity) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(Palette.Mint, Palette.Sky))),
            contentAlignment = Alignment.Center
        ) { Text("Ad", color = Palette.Background, fontWeight = FontWeight.Black) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("AdKit Playground", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text("AdMob Lifecycle Kit · v1.1.0", color = Palette.Muted, fontSize = 12.sp)
        }
        val context = LocalContext.current
        if (model.consent != null && ConsentKit.privacyOptionsRequired(context)) {
            IconButton(onClick = { ConsentKit.showPrivacyOptions(host) }) {
                Icon(Icons.Rounded.Lock, "Privacy options", tint = Palette.Muted)
            }
        }
    }
}

@Composable
private fun Hero(model: PlaygroundModel) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF113B3A), Color(0xFF16254A), Color(0xFF2A1B4A))
                )
            )
            .border(1.dp, Palette.Stroke, RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Wallet", color = Palette.Muted, fontSize = 13.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Star, null, tint = Palette.Amber, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(8.dp))
                val coins by animateIntAsCount(model.coins)
                Text("$coins", fontSize = 40.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.width(6.dp))
                Text("coins", color = Palette.Muted, modifier = Modifier.padding(top = 14.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(
                    if (model.sdkReady) "SDK ready" else "Starting SDK…",
                    if (model.sdkReady) Palette.Mint else Palette.Amber
                )
                val consent = model.consent
                Pill(
                    when {
                        consent == null -> "Checking consent…"
                        consent.canRequestAds -> "Consent ✓"
                        else -> "No consent"
                    },
                    if (consent?.canRequestAds == true) Palette.Mint else Palette.Amber
                )
                Pill("Test ads", Palette.Sky)
            }
        }
    }
}

@Composable
private fun animateIntAsCount(target: Int): State<Int> {
    val value = remember { mutableIntStateOf(target) }
    LaunchedEffect(target) {
        while (value.intValue != target) {
            value.intValue += if (target > value.intValue) 1 else -1
            delay(18)
        }
    }
    return value
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(Modifier.padding(top = 8.dp)) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(subtitle, color = Palette.Muted, fontSize = 13.sp)
    }
}

@Composable
private fun FormatCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    status: AdStatus,
    outcome: Outcome?,
    action: String?,
    enabled: Boolean,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.Surface)
            .border(1.dp, Palette.Stroke, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { Icon(icon, null, tint = tint) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(subtitle, color = Palette.Muted, fontSize = 12.sp)
            }
            if (trailing != null) trailing() else StatusChip(status)
        }
        AnimatedVisibility(outcome != null, enter = fadeIn() + expandVertically()) {
            if (outcome != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Last outcome", color = Palette.Muted, fontSize = 12.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        outcome.name, color = outcome.color(), fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        if (action != null) {
            Button(
                onClick = onClick, enabled = enabled,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tint, contentColor = Palette.Background,
                    disabledContainerColor = Palette.SurfaceHigh, disabledContentColor = Palette.Muted
                )
            ) { Text(action, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun AppOpenCard(model: PlaygroundModel, status: AdStatus) {
    FormatCard(
        icon = Icons.Rounded.Home, tint = Palette.Mint,
        title = "App open", subtitle = "On return · 15 s cooldown",
        status = status, outcome = null, action = null, enabled = false,
        trailing = {
            Column(horizontalAlignment = Alignment.End) {
                StatusChip(status)
                Spacer(Modifier.height(6.dp))
                Switch(
                    checked = model.appOpenEnabled, onCheckedChange = model::toggleAppOpen,
                    colors = SwitchDefaults.colors(checkedTrackColor = Palette.Mint)
                )
            }
        }
    ) {}
}

@Composable
private fun StatusChip(status: AdStatus) {
    val color by animateColorAsState(
        when (status) {
            AdStatus.READY -> Palette.Mint
            AdStatus.LOADING -> Palette.Amber
            AdStatus.SHOWING -> Palette.Violet
            AdStatus.LOAD_FAILED -> Palette.Coral
            AdStatus.IDLE, AdStatus.CLOSED -> Palette.Muted
        }, label = "status"
    )
    val pulse = rememberInfiniteTransition(label = "pulse")
    val alpha by pulse.animateFloat(
        1f, 0.3f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "alpha"
    )
    Row(
        Modifier.clip(CircleShape).background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(7.dp).alpha(if (status == AdStatus.LOADING) alpha else 1f)
                .clip(CircleShape).background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(status.name.replace('_', ' '), color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Pill(text: String, color: Color) {
    Text(
        text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(CircleShape).background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

@Composable
private fun LogCard(model: PlaygroundModel) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.Surface)
            .border(1.dp, Palette.Stroke, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (model.log.isEmpty()) {
            Text("Nothing yet. Tap a format above.", color = Palette.Muted, fontSize = 13.sp)
        }
        model.log.take(10).forEach { entry ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(entry.time, color = Palette.Muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.size(8.dp).clip(CircleShape).background(entry.color))
                Spacer(Modifier.width(8.dp))
                Text(entry.format, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Text(entry.message, color = entry.color, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun BannerSlot(onStatus: (AdStatus) -> Unit) {
    val owner = LocalLifecycleOwner.current
    Box(
        Modifier.fillMaxWidth().background(Palette.Surface).navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(factory = { context ->
            BannerKit.adaptive(context, owner, TestIds.BANNER, onStatus = onStatus)
        })
    }
}

@Composable
private fun BonusIntro(onSkip: () -> Unit, onPlay: () -> Unit) {
    var seconds by remember { mutableIntStateOf(3) }
    LaunchedEffect(Unit) {
        while (seconds > 0) {
            delay(1000)
            seconds--
        }
        onPlay()
    }
    AlertDialog(
        onDismissRequest = onSkip,
        containerColor = Palette.SurfaceHigh,
        icon = { Icon(Icons.Rounded.Favorite, null, tint = Palette.Coral) },
        title = { Text("Bonus round") },
        text = { Text("Watch a short ad to earn 25 coins. Starting in $seconds…") },
        confirmButton = { TextButton(onClick = onPlay) { Text("Play now") } },
        dismissButton = { TextButton(onClick = onSkip) { Text("No thanks", color = Palette.Muted) } }
    )
}
