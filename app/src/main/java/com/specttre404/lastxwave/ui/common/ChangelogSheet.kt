package com.specttre404.lastxwave.ui.common

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ChangelogCategory(
    val title: String,
    val highlights: List<String>,
)

object ChangelogRegistry {

    const val CURRENT_VERSION_TAG = "2.8"

    fun cleanDisplayVersion(rawVersion: String): String = rawVersion.trim().removePrefix("v").removePrefix("V").substringBefore("-").substringBefore("+").trim().ifBlank { "2.8" }

    val LATEST_DROP_LOG = listOf(
        ChangelogCategory(
            title = "v2.8 — Antigravity × Updated Harmonious Prism, Pro Audio & Sovereign Seal",
            highlights = listOf(
                "Canary / Nightly / Dev Rig (Android 15–18 & Android Canary, minSdk 35, compileSdk 37.2, targetSdk 37, NDK 31, Gradle 9.10-Nightly, AGP 9.7.0-alpha02, Kotlin 2.5.20-Beta1, M3 1.6.0-alpha03, Media3 1.12.0-rc02, Room 3.1.0-rc01, Coroutines 1.12.0-rc01, Okio 3.19.0, MediaRouter 1.9.1, Haze 2.3.0, OkHttp 5.5.1, Oboe 1.11.2, libFLAC 1.5.0, TagLib 2.3.2, 16 KB ELF).",
                "V2.8F–G Optics, Icons, Lyrics & Press-Kit Seal: re-engineered 9-OS Harmonious Prism DNA (22/20/14/11/9/8/6/5/5 = 100%), 7 custom ic_prism_* transport icons across all 5 surfaces, all 6 fixed Lyrics motion modes, 5-stop calibrated UI Density Scale (0.86×–1.16×), zero-alloc Srgb Tap Caustic Ripples (max 3, 520 ms, 0% idle burn), tight 1-screen About sheet hub + 3-Era Signal Log (LastWaveX → Ananta Dhvani → LastXWave), and zero-release-bloat cloud ARM64 press-kit harvester.",
                "100% AlgoSpeak-Only Native Voice & full Antigravity rebrand across app, docs, SVGs & offline showcase.",
                "V2.8A Startup & ColorSpace Rescue: repaired launcher aliases, R8 Full Mode JNI/@Serializable keeps, Room 3 self-heal, SafeColorSpaceGradients eliminating frame-1 mixed-ColorSpace crashes, unified DoH/Proxy + OkHttp 5.5.1 cache/redaction, libsoxr IR resampling, lock-free double-buffer convolver & automated AlgoSpeak lint.",
                "V2.8B Pro-Audio C++20 Rig: 16-band lock-free Parametric EQ + AutoEQ .txt importer, dual-path Balance/Mono/Channel-Swap/Phase-Invert, Vinyl Varispeed Lock, 2 AM Night Rig compressor, Tube Warmth + Sub-Bass Harmonics, Honest Bit-Perfect Signal-Path Rig, Crossfade Curves + Album Gapless Guard, Micro-Fade & Per-Track Start/End Trim.",
                "V2.8C Updated Harmonious Prism, Drop Cards & System Stage: repaired Clarity, Chroma Intensity, Glass Tint Balance, Translucent Styles & Specular Reflections, outward Light↔Dark Venom Symbiote (props Vishal Kaithoju), 4-Icon Drip, empty Start Feed rescue, fixed software ARGB_8888 Lyric Card (9:16/1:1/4:5 + waveform strip), Exclusive Personalized Track Drop Card Studio, 1-tap System Output Switcher, 3 QS Tiles, 4 Dynamic Shortcuts, Media-Button Remapper, Mix Pins, Infinite Radio + Reboot Queue Persistence, LRCLIB Top-5 Swapper, Dual-LRC & Edge-to-Edge OLED Stage Visualizer.",
                "V2.8D Offline Power & Adaptive Rig: Smart Dynamic Rule Crates, local .cue FLAC parser, keyless Hi-Res Cover Art + TagLib 2.3.2 editor, universal .m3u8/.xspf/.csv SAF export, Library Hygiene Cleaner, Download Queue Policy (Wi-Fi/battery/Sovereign gate + 1..4 concurrency + reorder), Offline Pulse Recap Heatmap card, AES-256-GCM .lxw encrypted backup vault, Sovereign Offline Kill-Switch, Font Family switcher, Foldable Two-Pane Player (widthDp >= 720) & live PrismWheelPicker controls (Sleep Cut, Pitch, Pre-Delay).",
            ),
        ),
        ChangelogCategory(
            title = "v2.7 — Foundation, Pro Audio Studio, Offline Power & Vault Security",
            highlights = listOf(
                "Strict 100% AlgoSpeak-only across every screen, sheet & doc — zero Standard English toggle; completed 3-monolith modular splits.",
                "Real C++20 partitioned FFT convolution reverb + 5 procedural stereo room IRs, pre-delay/wet-dry & soft-knee boost, Oboe 1.11.2 offload/flushFromFrame/ADPF, per-output device profiles, ReplayGain/LUFS, Bass Haptics & live DSP audio meters.",
                "Ringtone Studio looping fade-applied preview + Alarm/Notification targets, A–B loop, double-tap art seek, track-row swipes, queue history/undo/dedupe, Sleep Timer shake/face-down, and full AETHER lyrics mastery (.lrc/.ttml, TagLib embed, mixed RTL/LTR).",
                "Haze 2.3.0 squircle/rim/edge/merge glass & performance mode, M3 1.6 carousel parallax, 4-icon dynamic picker, HSL/Hex accent wheel, Local Device Music Scanner & Folder Browser, TagLib 2.3.2 Tag Editor, multi-select, Nav 3 deep links, pinned crates, weekly auto-backup (keep 5) & smart cache quotas.",
                "Native Android 15 BiometricPrompt vault lock, Incognito Ghost mode, pure-OkHttp RFC 8484 DoH & HTTP/SOCKS5 proxy, OkHttp 5.5.1 ECH, Tink AEAD DataStore, Media3 1.12 provenance, 6-category SponsorBlock + mm:ss fluff saved, Ghosted Snoops ring log & Slop Quarantine with 1-tap un-ghost.",
            ),
        ),
        ChangelogCategory(
            title = "v2.5 — Prism Ascension, Android 15–18 & Outward Symbiote",
            highlights = listOf(
                "Bumped natively to Android 15 through Android 18 & Android Canary (minSdk 35) — purged pre-API-33 RemoteViews, legacy storage permissions, unused ktor-client-cio, and desugaring bloat.",
                "Rebuilt Dark -> Light Symbiote transition as a silky outward burst from your tap origin with clamped frame dt and zero-GC rewind() paths.",
                "Upgraded Harmonious Prism diagonal glass reflections, Explore Genres Light/Dark contrast, persistent Bass Haptics & Sleep Timer 10s fade-out, Auto Speed / OST / Lo-Fi / Slowed + Reverb sheet, SponsorBlock selfpromo skip pill, and tracker-scrubbed Share links.",
            ),
        ),
        ChangelogCategory(
            title = "v2.4 — Symbiote 1:1, Plush Icons & Algo-Proof Polish",
            highlights = listOf(
                "Cooked exact flush-rim 1:1 Symbiote liquid theme morph on the existing Theme switcher with zero-GC draw caching.",
                "Sculpted plush rounded Harmonious Prism transport icons synced across Full Player, MiniPlayer, Lyrics controls, Notification, and Lockscreen.",
                "Fixed Android 12+ splash safe-zone icon, zero-overlap AETHER Constellations & multi-line Ink Path lyrics, ironclad non-Latin Romaji guard, libFLAC duration headers, 31-band looping HearPrint, and USB DAC key-release consumption.",
            ),
        ),
        ChangelogCategory(
            title = "v2.1 — Stability, Free ListenBrainz & Keyless Metadata",
            highlights = listOf(
                "Integrated 100% free ListenBrainz scrobbling (zero developer API key needed) and keyless TheAudioDB & YouTube Music artist metadata fallbacks.",
                "Hardened playback stability with eager stream resolution, 15s loader timeout, progress ticker self-healing, and consecutive auto-skip circuit breaker.",
                "Injected synced lyrics ergonomics with 150ms vocal-onset lead, floating 'Resume auto-scroll' pill, and zero-idle frame battery optimization.",
            ),
        ),
        ChangelogCategory(
            title = "Audio Engine & Playback",
            highlights = listOf(
                "Upgraded C++20 Oboe DSP with 15-band EQ, AutoEQ, MBC Night Mode, 3D Spatial HRTF, WSOLA Pitch/Key Lock, Hearing Guard, and fast 12s stream failover with 403/410 recovery.",
            ),
        ),
        ChangelogCategory(
            title = "True Audio Telemetry",
            highlights = listOf(
                "Replaced static badges with live ExoPlayer & DAC telemetry displaying real codec, bitrate, sample rate, and bit depth.",
            ),
        ),
        ChangelogCategory(
            title = "Full Player & Controls",
            highlights = listOf(
                "Rebuilt non-overlapping Now Playing architecture with 4 distinct layouts, 4 dynamic song-colored seekbars, 4 synchronized lyrics engines, 5-button transport with tactile haptics, and an 11-tool unique-icon utility dock including Quick 5-Band EQ and Sleep Timer.",
            ),
        ),
        ChangelogCategory(
            title = "Optics & 120/240Hz Motion",
            highlights = listOf(
                "Moved ambient Light/Dark backgrounds, continuous 2π player backdrops, seekbars, and cold-start reveal to zero-recomposition draw-phase rendering with synchronized Surface Optics controls.",
            ),
        ),
        ChangelogCategory(
            title = "Security, Privacy & Shields",
            highlights = listOf(
                "Cooked local OkHttp Ad & Tracker Shield to un-alive trackers, strip URL junk, redact secrets from diagnostics, protect API 33+ clipboard copies, and ghost synthetic slop.",
            ),
        ),
        ChangelogCategory(
            title = "Interface, Feed & Context Menus",
            highlights = listOf(
                "Redesigned Feed greeting with WCAG AA+ festive contrast, 12-tile editorial Search genres, zero-overlap Track Options sheet with native sharing, and purged legacy widgets.",
            ),
        ),
        ChangelogCategory(
            title = "System, External APIs & Diagnostics",
            highlights = listOf(
                "Wired BYOK External API Providers (Gemini, OpenAI, Claude, Ollama, Custom) in Tink AEAD-256 vault, added In-App Direct APK Updater, and built the Overall App Health Checker.",
            ),
        ),
    )

    fun shouldShowChangelogPopup(context: Context, versionName: String): Boolean {
        val prefs = context.getSharedPreferences("lastwave_changelog_prefs", Context.MODE_PRIVATE)
        val lastSeen = prefs.getString("last_seen_changelog", "")
        return lastSeen != cleanDisplayVersion(versionName)
    }

    fun markChangelogSeen(context: Context, versionName: String) {
        context.getSharedPreferences("lastwave_changelog_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("last_seen_changelog", cleanDisplayVersion(versionName))
            .apply()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangelogSheet(
    versionName: String = "2.8",
    onDismiss: () -> Unit,
) {
    val isPitchBlack = com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val cleanVersion = ChangelogRegistry.cleanDisplayVersion(versionName)

    val handleDismiss = {
        ChangelogRegistry.markChangelogSeen(context, cleanVersion)
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = handleDismiss,
        sheetState = sheetState,
        containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Column {
                    Text(
                        "Updated Path & Drop Log (v$cleanVersion)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "LastXWave $cleanVersion · Active Canary Release Ledger",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            ChangelogRegistry.LATEST_DROP_LOG.forEach { category ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.25f) else Color.Transparent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            category.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        category.highlights.forEach { highlight ->
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    "• ",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    highlight,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isPitchBlack) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = handleDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("Locked In", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
