package com.specttre404.lastxwave.debug

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.specttre404.lastxwave.R
import com.specttre404.lastxwave.data.local.SettingsPreferences
import com.specttre404.lastxwave.data.local.ThemeMode
import com.specttre404.lastxwave.ui.theme.SymbioteToggleController
import com.specttre404.lastxwave.ui.theme.TabularNumericStyle
import com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismBackdrop
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass
import com.specttre404.lastxwave.ui.theme.fusion.concentricCornerDp
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassSource
import com.specttre404.lastxwave.ui.theme.fusion.safeLinearGradient
import com.specttre404.lastxwave.ui.theme.fusion.toClampedSrgb
import dev.chrisbanes.haze.HazeState
import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.sin

private enum class PressKitScene(val key: String) {
    OFF("off"),
    SHOT_1_FULL_PLAYER("shot1"),
    SHOT_2_PRO_AUDIO_RIG("shot2"),
    SHOT_3_SYNCED_LYRICS("shot3"),
    SHOT_4_FEED_LIGHT_CRYSTAL("shot4"),
    SHOT_5_SOVEREIGN_PRIVACY("shot5");

    companion object {
        fun fromKey(raw: String?): PressKitScene =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: SHOT_1_FULL_PLAYER
    }
}

/**
 * Debug-only press-kit host rendering the 5 universal store scenes inside the
 * real `MainActivity` + `LastWaveTheme` + `SymbioteThemeTransition` + `Haze 2.3.0`
 * GPU pipeline. Triggered exclusively when `DEBUG_PRESSKIT_SEED == true`.
 */
object PressKitSeedRegistry {
    private var activeScene by mutableStateOf(PressKitScene.OFF)
    private var flipCounter by mutableStateOf(0)
    private var requestedDark by mutableStateOf<Boolean?>(null)

    fun onLaunchIntent(context: Context, intent: Intent?) {
        if (intent == null || !intent.getBooleanExtra(PressKitSeedBridge.EXTRA_SEED_ENABLED, false)) return
        val sceneRaw = intent.getStringExtra(PressKitSeedBridge.EXTRA_SCENE)
        if (sceneRaw.equals("venom_to_light", ignoreCase = true)) {
            requestedDark = false
            flipCounter++
            if (activeScene == PressKitScene.OFF) activeScene = PressKitScene.SHOT_1_FULL_PLAYER
            return
        }
        if (sceneRaw.equals("venom_to_dark", ignoreCase = true)) {
            requestedDark = true
            flipCounter++
            if (activeScene == PressKitScene.OFF) activeScene = PressKitScene.SHOT_1_FULL_PLAYER
            return
        }
        val next = PressKitScene.fromKey(sceneRaw)
        activeScene = next
        requestedDark = (next != PressKitScene.SHOT_4_FEED_LIGHT_CRYSTAL)
        flipCounter++
    }

    @Composable
    fun OverlayHost(
        isDarkTheme: Boolean,
        symbioteController: SymbioteToggleController,
        settingsPreferences: SettingsPreferences,
        onSetThemeMode: (ThemeMode) -> Unit,
    ) {
        val scene = activeScene
        if (scene == PressKitScene.OFF) return

        val context = LocalContext.current
        val view = LocalView.current
        val bundle = remember(context) { PressKitDemoSeeder.buildSeedBundle(context) }
        val coverBitmap = remember(bundle) { bundle.coverBitmap.asImageBitmap() }
        val hazeState = remember { HazeState() }

        LaunchedEffect(bundle) {
            PressKitDemoSeeder.hydrateLiveStores(settingsPreferences, bundle)
        }

        LaunchedEffect(flipCounter, requestedDark) {
            val targetDark = requestedDark ?: return@LaunchedEffect
            val targetMode = if (targetDark) ThemeMode.DARK else ThemeMode.LIGHT
            if (targetDark == isDarkTheme) return@LaunchedEffect
            val origin = Offset(view.width * 0.5f, view.height * 0.52f)
            symbioteController.captureAndSetOrigin(view, origin) {
                onSetThemeMode(targetMode)
            }
        }

        val isLight = !isDarkTheme
        val ink = if (isLight) Color(0xFF0E131D) else Color(0xFFF3F6FC)
        val inkMuted = if (isLight) Color(0xFF475569) else Color(0xFF94A3B8)
        val accent = if (isLight) Color(0xFF0284C7) else Color(0xFF00D8EE)
        val cardFill = if (isLight) Color(0xD8FFFFFF) else Color(0xA60F172A)
        val cardBorder = if (isLight) Color(0x550F172A) else Color(0x40FFFFFF)

        Box(Modifier.fillMaxSize()) {
            HarmoniousPrismBackdrop(
                primaryColor = accent,
                secondaryColor = if (isLight) Color(0xFF6366F1) else Color(0xFF7C3AED),
                tertiaryColor = Color(0xFFF59E0B),
                isPlaying = true,
                interactiveTouch = false,
                modifier = Modifier.fillMaxSize().liquidGlassSource(hazeState),
            )

            Box(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                when (scene) {
                    PressKitScene.SHOT_1_FULL_PLAYER -> FullPlayerShot(bundle, coverBitmap, ink, inkMuted, accent, cardFill, cardBorder, hazeState)
                    PressKitScene.SHOT_2_PRO_AUDIO_RIG -> ProAudioRigShot(bundle, ink, inkMuted, accent, cardFill, cardBorder, hazeState)
                    PressKitScene.SHOT_3_SYNCED_LYRICS -> SyncedLyricsShot(bundle, coverBitmap, ink, inkMuted, accent, cardFill, cardBorder, hazeState)
                    PressKitScene.SHOT_4_FEED_LIGHT_CRYSTAL -> FeedLightCrystalShot(bundle, coverBitmap, ink, inkMuted, accent, cardFill, cardBorder, hazeState)
                    PressKitScene.SHOT_5_SOVEREIGN_PRIVACY -> SovereignPrivacyShot(bundle, ink, inkMuted, accent, cardFill, cardBorder, hazeState)
                    PressKitScene.OFF -> Unit
                }
            }
        }
    }
}

@Composable
private fun FullPlayerShot(
    bundle: PressKitSeedBundle,
    coverBitmap: androidx.compose.ui.graphics.ImageBitmap,
    ink: Color,
    inkMuted: Color,
    accent: Color,
    cardFill: Color,
    cardBorder: Color,
    hazeState: HazeState,
) {
    val liquidGlass = LocalLiquidGlass.current
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("LASTXWAVE · NOW SPINNING", style = TabularNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold), color = inkMuted)
            Surface(shape = CircleShape, color = cardFill, border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))) {
                Text("DARK PRISM", Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = TabularNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = accent)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth(0.90f).aspectRatio(1f),
            ) {
                Image(coverBitmap, contentDescription = bundle.heroTrack.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }

            Surface(
                shape = CircleShape,
                color = cardFill,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                modifier = Modifier.liquidGlassChrome(CircleShape, liquidGlass, backdrop = hazeState),
            ) {
                Text(
                    bundle.heroTrack.codecPill,
                    Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    style = TabularNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = accent,
                )
            }
        }

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(bundle.heroTrack.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${bundle.heroTrack.artist} · ${bundle.heroTrack.album}", style = MaterialTheme.typography.bodyMedium, color = inkMuted, maxLines = 1)
            }

            WavyProgressPreview(bundle.heroTrack.progress, accent, inkMuted)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(bundle.heroTrack.positionLabel, style = TabularNumericStyle.copy(fontSize = 11.sp), color = inkMuted)
                Text(bundle.heroTrack.durationLabel, style = TabularNumericStyle.copy(fontSize = 11.sp), color = inkMuted)
            }

            PrismDockRow(accent, ink, cardFill, cardBorder, hazeState, compact = false)
        }
    }
}

@Composable
private fun ProAudioRigShot(
    bundle: PressKitSeedBundle,
    ink: Color,
    inkMuted: Color,
    accent: Color,
    cardFill: Color,
    cardBorder: Color,
    hazeState: HazeState,
) {
    val liquidGlass = LocalLiquidGlass.current
    val innerCorner = concentricCornerDp(24f, 6f).dp
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("C++20 PRO-AUDIO RIG", style = TabularNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold), color = accent)
        Text("16-Band PEQ & Bit-Exact Path", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = ink)

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = cardFill,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth().liquidGlassChrome(RoundedCornerShape(24.dp), liquidGlass, backdrop = hazeState),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(bundle.peqProfile.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ink)
                    Surface(shape = CircleShape, color = accent.copy(alpha = 0.16f), border = BorderStroke(0.75.dp, accent)) {
                        Text("PREAMP ${bundle.peqProfile.preampDb} dB", Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = TabularNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = accent)
                    }
                }
                PeqCurveCanvas(bundle.peqProfile.bands.map { it.freqHz to it.gainDb }, accent, inkMuted)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("20 Hz", "200 Hz", "1 kHz", "5 kHz", "20 kHz").forEach {
                        Text(it, style = TabularNumericStyle.copy(fontSize = 9.sp), color = inkMuted)
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = cardFill,
            border = BorderStroke(1.dp, cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("HONEST SIGNAL-PATH TELEMETRY", style = TabularNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = accent)
                SignalHopRow("01 · Source", "FLAC · 96 kHz / 24-bit · Lossless", ink, inkMuted, innerCorner)
                SignalHopRow("02 · Engine", "C++20 Lock-Free PEQ · Oboe 1.11.2 · 16 KB ELF", ink, inkMuted, innerCorner)
                SignalHopRow("03 · Sink", "Direct Output · 30-Step HW Gain · 0 Resample", ink, inkMuted, innerCorner)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniStatCard("Tube Warmth", "24% Even", accent, ink, cardFill, cardBorder, Modifier.weight(1f))
            MiniStatCard("2 AM Night Rig", "RMS ON", accent, ink, cardFill, cardBorder, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniStatCard("Vinyl Varispeed", "Locked", accent, ink, cardFill, cardBorder, Modifier.weight(1f))
            MiniStatCard("Sub-Bass Harm.", "+1.8 dB", accent, ink, cardFill, cardBorder, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SyncedLyricsShot(
    bundle: PressKitSeedBundle,
    coverBitmap: androidx.compose.ui.graphics.ImageBitmap,
    ink: Color,
    inkMuted: Color,
    accent: Color,
    cardFill: Color,
    cardBorder: Color,
    hazeState: HazeState,
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(coverBitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)))
            Column(Modifier.weight(1f)) {
                Text(bundle.heroTrack.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ink, maxLines = 1)
                Text("${bundle.heroTrack.artist} · Dual-LRC Live Motion", style = TabularNumericStyle.copy(fontSize = 11.sp), color = accent)
            }
            Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        }

        Column(Modifier.fillMaxWidth().padding(vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
            bundle.lyrics.forEach { line ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        line.primary,
                        style = if (line.isActive) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = if (line.isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (line.isActive) accent else ink.copy(alpha = 0.42f),
                    )
                    Text(
                        line.secondary,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (line.isActive) ink.copy(alpha = 0.90f) else inkMuted.copy(alpha = 0.40f),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            WavyProgressPreview(0.62f, accent, inkMuted)
            PrismDockRow(accent, ink, cardFill, cardBorder, hazeState, compact = true)
        }
    }
}

@Composable
private fun FeedLightCrystalShot(
    bundle: PressKitSeedBundle,
    coverBitmap: androidx.compose.ui.graphics.ImageBitmap,
    ink: Color,
    inkMuted: Color,
    accent: Color,
    cardFill: Color,
    cardBorder: Color,
    hazeState: HazeState,
) {
    val liquidGlass = LocalLiquidGlass.current
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("LASTXWAVE · LIGHT CRYSTAL", style = TabularNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = accent)
                    Text("Fresh Rotation", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = ink)
                }
                Icon(Icons.Rounded.Search, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp))
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                bundle.smartCrates.forEach { (title, meta) ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cardFill,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.weight(1f).liquidGlassChrome(RoundedCornerShape(20.dp), liquidGlass, backdrop = hazeState),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("SMART CRATE", style = TabularNumericStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = accent)
                            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ink, maxLines = 1)
                            Text(meta, style = TabularNumericStyle.copy(fontSize = 10.sp), color = inkMuted)
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                bundle.feedTracks.forEach { t ->
                    Surface(shape = RoundedCornerShape(16.dp), color = cardFill, border = BorderStroke(0.75.dp, cardBorder), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Image(coverBitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
                            Column(Modifier.weight(1f)) {
                                Text(t.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${t.artist} · ${t.album}", style = MaterialTheme.typography.bodySmall, color = inkMuted, maxLines = 1)
                            }
                            Surface(shape = CircleShape, color = accent.copy(alpha = 0.14f)) {
                                Text(t.codecPill, Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = TabularNumericStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = accent)
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardFill,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().liquidGlassChrome(RoundedCornerShape(22.dp), liquidGlass, backdrop = hazeState),
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(coverBitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
                    Column(Modifier.weight(1f)) {
                        Text(bundle.heroTrack.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(bundle.heroTrack.artist, style = MaterialTheme.typography.labelSmall, color = inkMuted)
                    }
                    Icon(painterResource(R.drawable.ic_prism_pause), contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                    Icon(painterResource(R.drawable.ic_prism_skip_next), contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
                }
            }
            Surface(shape = CircleShape, color = cardFill, border = BorderStroke(1.dp, cardBorder), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 24.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = inkMuted, modifier = Modifier.size(22.dp))
                    Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, tint = inkMuted, modifier = Modifier.size(22.dp))
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = inkMuted, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SovereignPrivacyShot(
    bundle: PressKitSeedBundle,
    ink: Color,
    inkMuted: Color,
    accent: Color,
    cardFill: Color,
    cardBorder: Color,
    hazeState: HazeState,
) {
    val liquidGlass = LocalLiquidGlass.current
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("SOVEREIGN PRIVACY & VAULT", style = TabularNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold), color = accent)
        Text("Zero Snoops. Full Lockdown.", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = ink)

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cardFill,
            border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth().liquidGlassChrome(RoundedCornerShape(22.dp), liquidGlass, backdrop = hazeState),
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(28.dp))
                Column(Modifier.weight(1f)) {
                    Text("Sovereign Offline — LOCKED", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ink)
                    Text("Synchronous OkHttp kill-switch drops outbound packets cold", style = MaterialTheme.typography.bodySmall, color = inkMuted)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniStatCard("AES-256-GCM", ".lxw Vault", accent, ink, cardFill, cardBorder, Modifier.weight(1f))
            MiniStatCard("Pure-OkHttp DoH", "Cloudflare", accent, ink, cardFill, cardBorder, Modifier.weight(1f))
        }

        Surface(shape = RoundedCornerShape(22.dp), color = cardFill, border = BorderStroke(1.dp, cardBorder), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("GHOSTED SNOOPS RING LOG", style = TabularNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = accent)
                    Text("${bundle.blockedHosts.size} BLOCKED", style = TabularNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = Color(0xFF10B981))
                }
                bundle.blockedHosts.forEach { host ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(host, style = TabularNumericStyle.copy(fontSize = 12.sp), color = ink)
                        Text("403 GHOSTED", style = TabularNumericStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = Color(0xFFF59E0B))
                    }
                }
            }
        }

        Surface(shape = RoundedCornerShape(18.dp), color = cardFill, border = BorderStroke(0.75.dp, cardBorder), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Text("Android 15 BiometricPrompt · Tink AEAD · 0 Trackers · 0 Cloud AI", style = TabularNumericStyle.copy(fontSize = 10.sp), color = inkMuted)
            }
        }
    }
}

@Composable
private fun PrismDockRow(
    accent: Color,
    ink: Color,
    cardFill: Color,
    cardBorder: Color,
    hazeState: HazeState,
    compact: Boolean,
) {
    val liquidGlass = LocalLiquidGlass.current
    Surface(
        shape = CircleShape,
        color = cardFill,
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier.fillMaxWidth().liquidGlassChrome(CircleShape, liquidGlass, backdrop = hazeState),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 18.dp else 22.dp, vertical = if (compact) 10.dp else 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_prism_shuffle), contentDescription = null, tint = accent, modifier = Modifier.size(if (compact) 20.dp else 22.dp))
            Icon(painterResource(R.drawable.ic_prism_skip_previous), contentDescription = null, tint = ink, modifier = Modifier.size(if (compact) 24.dp else 28.dp))
            Box(
                Modifier.size(if (compact) 48.dp else 60.dp).clip(CircleShape).background(accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ic_prism_pause), contentDescription = null, tint = Color(0xFF061018), modifier = Modifier.size(if (compact) 24.dp else 30.dp))
            }
            Icon(painterResource(R.drawable.ic_prism_skip_next), contentDescription = null, tint = ink, modifier = Modifier.size(if (compact) 24.dp else 28.dp))
            Icon(painterResource(R.drawable.ic_prism_repeat_all), contentDescription = null, tint = accent, modifier = Modifier.size(if (compact) 20.dp else 22.dp))
        }
    }
}

@Composable
private fun WavyProgressPreview(progress: Float, accent: Color, inkMuted: Color) {
    val safeAccent = accent.toClampedSrgb()
    val safeMuted = inkMuted.copy(alpha = 0.35f).toClampedSrgb()
    Canvas(Modifier.fillMaxWidth().height(18.dp)) {
        val midY = size.height * 0.5f
        val activeX = size.width * progress.coerceIn(0f, 1f)
        val path = Path()
        var x = 0f
        while (x <= activeX) {
            val y = midY + sin((x / 22f) * PI).toFloat() * 4.2f
            if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
            x += 4f
        }
        drawPath(path, color = safeAccent, style = Stroke(width = 5f, cap = StrokeCap.Round))
        drawLine(safeMuted, Offset(activeX, midY), Offset(size.width, midY), strokeWidth = 4f, cap = StrokeCap.Round)
        drawCircle(safeAccent, radius = 8f, center = Offset(activeX, midY))
    }
}

@Composable
private fun PeqCurveCanvas(points: List<Pair<Float, Float>>, accent: Color, inkMuted: Color) {
    val safeAccent = accent.toClampedSrgb()
    val safeGrid = inkMuted.copy(alpha = 0.25f).toClampedSrgb()
    val safeFill = safeLinearGradient(listOf(safeAccent.copy(alpha = 0.28f), Color.Transparent.toClampedSrgb()))
    Canvas(Modifier.fillMaxWidth().height(170.dp).border(0.75.dp, safeGrid, RoundedCornerShape(14.dp))) {
        val midY = size.height * 0.5f
        drawLine(safeGrid, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 2f)
        val sorted = points.sortedBy { it.first }
        if (sorted.isEmpty()) return@Canvas
        val curve = Path()
        val fill = Path()
        val minLog = log10(20f)
        val maxLog = log10(20000f)
        sorted.forEachIndexed { idx, (freq, gain) ->
            val nx = ((log10(freq.coerceIn(20f, 20000f)) - minLog) / (maxLog - minLog)).coerceIn(0f, 1f)
            val ny = (0.5f - (gain / 12f) * 0.42f).coerceIn(0.08f, 0.92f)
            val px = nx * size.width
            val py = ny * size.height
            if (idx == 0) {
                curve.moveTo(px, py)
                fill.moveTo(px, size.height)
                fill.lineTo(px, py)
            } else {
                curve.lineTo(px, py)
                fill.lineTo(px, py)
            }
        }
        fill.lineTo(size.width, size.height)
        fill.close()
        drawPath(fill, brush = safeFill)
        drawPath(curve, color = safeAccent, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
    }
}

@Composable
private fun SignalHopRow(title: String, detail: String, ink: Color, inkMuted: Color, corner: androidx.compose.ui.unit.Dp) {
    Surface(shape = RoundedCornerShape(corner), color = Color.Transparent, border = BorderStroke(0.75.dp, inkMuted.copy(alpha = 0.28f)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(title, style = TabularNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = ink)
            Text(detail, style = TabularNumericStyle.copy(fontSize = 11.sp), color = inkMuted)
        }
    }
}

@Composable
private fun MiniStatCard(label: String, value: String, accent: Color, ink: Color, cardFill: Color, cardBorder: Color, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(18.dp), color = cardFill, border = BorderStroke(0.75.dp, cardBorder), modifier = modifier) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, style = TabularNumericStyle.copy(fontSize = 10.sp), color = accent, fontWeight = FontWeight.Bold)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = ink, textAlign = TextAlign.Start)
        }
    }
}
