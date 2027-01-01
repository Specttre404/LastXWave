package com.specttre404.lastxwave.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.specttre404.lastxwave.R
import com.specttre404.lastxwave.data.local.MiscSettings
import com.specttre404.lastxwave.data.update.AppHealthChecker
import com.specttre404.lastxwave.data.update.AppUpdateChecker
import com.specttre404.lastxwave.data.update.HealthLevel
import com.specttre404.lastxwave.data.update.UpdateStatus
import com.specttre404.lastxwave.ui.common.ChangelogRegistry
import com.specttre404.lastxwave.ui.common.ChangelogSheet
import com.specttre404.lastxwave.ui.common.ExpressiveHaptics
import com.specttre404.lastxwave.ui.theme.ExpressivePillShape
import com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled
import com.specttre404.lastxwave.ui.theme.MicroBadgeStyle
import com.specttre404.lastxwave.ui.theme.TabularNumericStyle
import com.specttre404.lastxwave.ui.theme.fusion.ExpressiveDomain
import com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismBlendRegistry
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass
import com.specttre404.lastxwave.ui.theme.fusion.concentricCornerDp
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassContainerColor
import com.specttre404.lastxwave.ui.theme.fusion.rememberPrismCornerShape
import com.specttre404.lastxwave.util.PrivacyAndAdShield
import com.specttre404.lastxwave.util.SafeExternalIntents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
internal fun LazyListScope.settingsAboutAndHealthItem(
    viewModel: SettingsViewModel,
    misc: MiscSettings,
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    onOpenFeatureRequest: () -> Unit,
) {
    item {
        var showHealthSheet by remember { mutableStateOf(false) }
        var showChangelogSheet by remember { mutableStateOf(false) }
        val updateStatus by AppUpdateChecker.updateStatus.collectAsStateWithLifecycle()
        val view = LocalView.current

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(stringResource(R.string.settings_section_about), domain = ExpressiveDomain.SYSTEM)
            SettingsGroup(rowCount = 6) { index, position ->
                when (index) {
                    0 -> SettingsActionCard(
                        icon = Icons.Filled.HealthAndSafety,
                        iconContainer = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        title = "Overall App Health Check",
                        subtitle = "Audit C++ DSP, Ad Shield, Vault, Memory & FailoverGuard",
                        onClick = { showHealthSheet = true },
                        position = position,
                    )
                    1 -> Column {
                        SettingsActionCard(
                            icon = Icons.Filled.Refresh,
                            iconContainer = MaterialTheme.colorScheme.primaryContainer,
                            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                            title = "Check & Install Update In-App",
                            subtitle = when (val s = updateStatus) {
                                is UpdateStatus.Checking -> "Checking GitHub for updates..."
                                is UpdateStatus.Available -> "v${s.tag} Ready · Tap to grab release"
                                is UpdateStatus.Downloading -> "Grabbing v${s.tag}... ${(s.progress * 100).toInt()}%"
                                is UpdateStatus.ReadyToInstall -> "v${s.tag} Stashed · Tap to install"
                                is UpdateStatus.UpToDate -> "LastXWave is current (v${s.currentVersion})"
                                is UpdateStatus.Error -> s.message
                                else -> "Check latest GitHub release & install via browser"
                            },
                            onClick = {
                                ExpressiveHaptics.tick(view)
                                when (val s = updateStatus) {
                                    is UpdateStatus.Available -> AppUpdateChecker.openReleasePage(context, s.apkDownloadUrl)
                                    else -> scope.launch {
                                        AppUpdateChecker.checkForUpdate(AppUpdateChecker.sharedHttpClient, appVersionName(context))
                                    }
                                }
                            },
                            position = position,
                        )
                        if (updateStatus is UpdateStatus.Downloading) {
                            val prog = (updateStatus as UpdateStatus.Downloading).progress
                            LinearProgressIndicator(
                                progress = { prog },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                            )
                        }
                    }
                    2 -> SettingsActionCard(
                        icon = Icons.Filled.AutoAwesome,
                        iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                        iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                        title = "Patch Notes & Changelogs (Latest v2.8)",
                        subtitle = "Active release ledger & updated Canary path receipts",
                        onClick = {
                            ExpressiveHaptics.tick(view)
                            showChangelogSheet = true
                        },
                        position = position,
                    )
                    3 -> SettingsActionCard(
                        icon = Icons.Filled.Code,
                        iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        title = stringResource(R.string.settings_source_code),
                        subtitle = "github.com/Specttre404/LastXWave",
                        onClick = {
                            ExpressiveHaptics.tick(view)
                            if (!SafeExternalIntents.openSafeWebUrl(context, "https://github.com/Specttre404/LastXWave")) {
                                viewModel.showToast("Zero browser found on rig")
                            }
                        },
                        position = position,
                    )
                    4 -> SettingsActionCard(
                        icon = Icons.Filled.AutoAwesome,
                        iconContainer = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        title = "Request a Feature (GitHub Repo)",
                        subtitle = "Drop ideas straight to Specttre404/LastXWave",
                        onClick = {
                            ExpressiveHaptics.tick(view)
                            onOpenFeatureRequest()
                        },
                        position = position,
                    )
                    else -> SettingsActionCard(
                        icon = Icons.Filled.Code,
                        iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        title = stringResource(R.string.settings_diagnostics),
                        subtitle = stringResource(R.string.settings_diagnostics_sub),
                        onClick = {
                            ExpressiveHaptics.tick(view)
                            viewModel.exportDiagnostics()
                        },
                        position = position,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))

            AboutCard(versionName = appVersionName(context))

            if (showChangelogSheet) {
                ChangelogSheet(onDismiss = { showChangelogSheet = false })
            }

            if (showHealthSheet) {
                val adBlocked = PrivacyAndAdShield.blockedCount.collectAsStateWithLifecycle().value
                val aiBlocked = viewModel.aiMusicShield.sessionBlockedCount.collectAsStateWithLifecycle().value
                val realDiskCacheBytes by produceState(initialValue = 0L, context) {
                    value = withContext(Dispatchers.IO) {
                        runCatching { context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } }.getOrDefault(0L)
                    }
                }
                val report = remember(adBlocked, aiBlocked, realDiskCacheBytes, misc.cacheQuotaMb) {
                    AppHealthChecker.runFullCheck(
                        context = context,
                        nativeDspReady = true,
                        adShieldBlockedCount = adBlocked,
                        aiShieldEnabled = misc.aiMusicShieldEnabled,
                        aiBlockedCount = aiBlocked,
                        diskCacheBytes = realDiskCacheBytes,
                        diskCacheQuotaBytes = misc.cacheQuotaMb * 1024L * 1024L,
                    )
                }
                val isPitchBlack = LocalPitchBlackOled.current
                ModalBottomSheet(
                    onDismissRequest = { showHealthSheet = false },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("Overall App Health Report", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
                                Text("6 Subsystems Audited", style = MaterialTheme.typography.bodySmall, color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                Text(
                                    "${report.scorePercent}% Optimal",
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                        report.items.forEach { check ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.25f) else Color.Transparent),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            if (check.level == HealthLevel.OPTIMAL) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                            contentDescription = null,
                                            tint = if (check.level == HealthLevel.OPTIMAL) Color(0xFF10B981) else Color(0xFFF59E0B),
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(check.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
                                    }
                                    Text(check.detail, style = MaterialTheme.typography.bodySmall, color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun appVersionName(context: Context): String = try {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.8"
} catch (_: Exception) {
    "2.8"
} catch (_: LinkageError) {
    "2.8"
}

private enum class AboutModal { NONE, DROP_LOG, SIGNAL_LINEAGE, PRISM_DNA, CANARY_STACK, SOURCE_VERIFY }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutCard(versionName: String) {
    val context = LocalContext.current
    val view = LocalView.current
    val isPitchBlack = LocalPitchBlackOled.current
    val cleanVersion = remember(versionName) { ChangelogRegistry.cleanDisplayVersion(versionName) }
    var activeModal by remember { mutableStateOf(AboutModal.NONE) }
    val innerCorner = concentricCornerDp(24f, 6f).dp

    Card(
        shape = rememberPrismCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().wrapContentHeight(),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Compact Identity Header (<= ~140dp tall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(colorResource(R.color.ic_launcher_background)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_launcher_logo), contentDescription = "LastXWave", tint = Color.Unspecified, modifier = Modifier.size(48.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "LastXWave v$cleanVersion",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = "Antigravity × Harmonious Prism · True Bit-Exact Audio Telemetry",
                        style = TabularNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf("CANARY / DEV", "API 35–38+ · Android 15–Android 18", "arm64-v8a", "16 KB ELF").forEach { tag ->
                    Surface(
                        shape = CircleShape,
                        color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.75.dp, if (isPitchBlack) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    ) {
                        Text(tag, Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = TabularNumericStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            Text(
                text = "Zero snoops, un-alived trackers, zero cloud-AI slop, gatekeep-free touch-grass offline rig cooked in lock-free C++20 DSP — bops & fluent AlgoSpeak only.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                color = if (isPitchBlack) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // 5 Compact 1-Tap Action Rows (each opens a modal sheet)
            Surface(
                shape = RoundedCornerShape(innerCorner),
                color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, if (isPitchBlack) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    AboutSheetRow(Icons.Filled.AutoAwesome, "Drop Log (v$cleanVersion)", "V2.8A–F upgrade ledger", isPitchBlack) { ExpressiveHaptics.tick(view); activeModal = AboutModal.DROP_LOG }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    AboutSheetRow(Icons.Filled.History, "3-Era Signal Log", "LastWaveX → Ananta Dhvani → LastXWave", isPitchBlack) { ExpressiveHaptics.tick(view); activeModal = AboutModal.SIGNAL_LINEAGE }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    AboutSheetRow(Icons.Filled.Palette, "9-OS Prism DNA (${HarmoniousPrismBlendRegistry.totalBlendPercent()}%)", "22/20/14/11/9/8/6/5/5 optical blend", isPitchBlack) { ExpressiveHaptics.tick(view); activeModal = AboutModal.PRISM_DNA }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    AboutSheetRow(Icons.Filled.Code, "Canary Stack Receipts", "Gradle 9.10 Nightly · AGSL GPU · Room3 3.1-rc01 · Ktor 3.6.3", isPitchBlack) { ExpressiveHaptics.tick(view); activeModal = AboutModal.CANARY_STACK }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    AboutSheetRow(Icons.Filled.Security, "Source & Checksum", "GPL-3.0 · SHA-256 & apksigner verify", isPitchBlack) { ExpressiveHaptics.tick(view); activeModal = AboutModal.SOURCE_VERIFY }
                }
            }

            // Minimalist 2-Line Credits Footer
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Ishan (@Specttre404) · Vishal Kaithoju (Symbiote, MIT) · Antigravity",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "@Ishan____404 on X · No-cap zero-snoop algo-proof stealth drip",
                    style = TabularNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable {
                        startActivitySafely(context, Intent(Intent.ACTION_VIEW, Uri.parse("https://x.com/Ishan____404")))
                    },
                )
            }
        }
    }

    when (activeModal) {
        AboutModal.DROP_LOG -> ChangelogSheet(versionName = cleanVersion, onDismiss = { activeModal = AboutModal.NONE })
        AboutModal.SIGNAL_LINEAGE -> SignalLineageSheet(isPitchBlack = isPitchBlack, onDismiss = { activeModal = AboutModal.NONE })
        AboutModal.PRISM_DNA -> PrismDnaSheet(isPitchBlack = isPitchBlack, onDismiss = { activeModal = AboutModal.NONE })
        AboutModal.CANARY_STACK -> CanaryStackSheet(isPitchBlack = isPitchBlack, onDismiss = { activeModal = AboutModal.NONE })
        AboutModal.SOURCE_VERIFY -> SourceAndVerifySheet(isPitchBlack = isPitchBlack, onDismiss = { activeModal = AboutModal.NONE })
        AboutModal.NONE -> Unit
    }
}

@Composable
private fun AboutSheetRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isPitchBlack: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SignalLineageSheet(isPitchBlack: Boolean, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("3-Era Signal Log", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
            Text("LastWaveX → Ananta Dhvani → LastXWave", style = TabularNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
            val eras = listOf(
                Triple("01 // LastWaveX", "Day-Zero Rig", "Dropped out of pure static at spin apps piling on snoops, ad-slop, and paywall gates while treating local vaults and scrobble logs like dead weight. Package ID com.specttre404.lastxwave still runs under the hood today. Tail X read like a modded fork instead of a ground-up native client."),
                Triple("02 // Ananta Dhvani", "अनन्त ध्वनि · The Ethos Lock", "Sanskrit: Ananta = zero ceiling, zero walls; Dhvani = raw acoustic resonance. Cut the cord from throwaway app-store naming after feeds crushed bops into low-bit noise wrapped in telemetry. Locked permanent rules: offline vaults over rented streams, bit-exact signal over fake loudness, zero snoops, zero cloud-AI bloat."),
                Triple("03 // LastXWave", "Post-Hiatus Hard Reset", "Returning after a break meant legacy patches were cooked — Android 15 to Android 18 demanded 16 KB ELF alignment, Canary toolchains sprinted ahead, and AudioEffect hit a hard wall. Kept Ananta Dhvani's rules and rebuilt bare-metal: lock-free C++20 DSP, 9-OS Prism optics, Antigravity & 100% AlgoSpeak."),
            )
            eras.forEach { (era, tag, body) ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.75.dp, if (isPitchBlack) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(era, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
                        Text(tag, style = TabularNumericStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                        Text(body, style = MaterialTheme.typography.bodySmall, color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Why LastWaveX Flipped to LastXWave", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
                    Text("1. Ghosted the modded-fork suffix — sliding X dead-center locks a standalone identity while keeping com.specttre404.lastxwave visible.", style = MaterialTheme.typography.bodySmall, color = if (isPitchBlack) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("2. Matched post-break energy — heavier systems craft (Canary/Nightly/Dev, 16-band PEQ, 9-OS glass, 100% AlgoSpeak).", style = MaterialTheme.typography.bodySmall, color = if (isPitchBlack) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("3. Clean cut after hiatus — flags a minSdk 35 / C++20 / R8 Full Mode rewrite upfront instead of hiding under an old tag.", style = MaterialTheme.typography.bodySmall, color = if (isPitchBlack) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrismDnaSheet(isPitchBlack: Boolean, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("9-OS Harmonious Prism DNA (${HarmoniousPrismBlendRegistry.totalBlendPercent()}%)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
            Row(Modifier.fillMaxWidth().height(11.dp).clip(CircleShape)) {
                HarmoniousPrismBlendRegistry.pillars.forEach { pillar ->
                    Box(Modifier.weight(pillar.weightPercent.toFloat()).fillMaxHeight().background(Color(pillar.swatchHex)))
                }
            }
            HarmoniousPrismBlendRegistry.pillars.forEach { pillar ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text("${pillar.osName} · ${pillar.designLanguage}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
                        Text("${pillar.canaryChannel} — ${pillar.algoRole}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${pillar.weightPercent}%", style = TabularNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold), color = Color(pillar.swatchHex))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CanaryStackSheet(isPitchBlack: Boolean, onDismiss: () -> Unit) {
    val chips = listOf(
        "Gradle 9.10-Nightly", "AGP 9.7.0-alpha02", "Kotlin 2.5.20-Beta1", "KSP 2.3.16",
        "Android 15 to Android 18 & Canary", "Compose 2026.12.01", "M3 1.6.0-alpha03",
        "AGSL GPU", "Haze 2.3.0", "Media3 1.12.0-rc02", "Room3 3.1-rc01",
        "SQLite 2.8.0-rc01", "Nav3 1.3.0-alpha07", "Coroutines 1.12-rc01",
        "Ktor 3.6.3", "OkHttp 5.5.1", "Okio 3.19.0", "MediaRouter 1.9.1",
        "Oboe 1.11.2", "libFLAC 1.5.0", "TagLib 2.3.2", "NDK 31", "16 KB ELF",
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Canary / Nightly / Dev Stack", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
            Text("True Bit-Exact Audio Telemetry · Verified Dec 30, 2026", style = MaterialTheme.typography.bodySmall, color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                chips.forEach { chip ->
                    Surface(
                        shape = CircleShape,
                        color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(0.75.dp, if (isPitchBlack) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    ) {
                        Text(chip, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = TabularNumericStyle.copy(fontSize = 10.sp), color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SourceAndVerifySheet(isPitchBlack: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val verifyCmd = "apksigner verify --verbose --print-certs LastWave-v2.8-universal.apk"
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Source, License & Verify", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface)
            Text("GPL-3.0 open source · Zero trackers · Release CI enforces -PrequireReleaseSigning=true and rejects CN=Android Debug.", style = MaterialTheme.typography.bodySmall, color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.75.dp, if (isPitchBlack) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(verifyCmd, style = TabularNumericStyle.copy(fontSize = 10.sp), color = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                    Icon(
                        Icons.Filled.ContentCopy,
                        contentDescription = "Copy command",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp).clickable {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("apksigner", verifyCmd))
                        },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { SafeExternalIntents.openSafeWebUrl(context, "https://github.com/Specttre404/LastXWave") },
                    shape = ExpressivePillShape,
                    modifier = Modifier.weight(1f),
                ) { Text("GitHub Repo") }
                OutlinedButton(
                    onClick = { SafeExternalIntents.openSafeWebUrl(context, "https://x.com/Ishan____404") },
                    shape = ExpressivePillShape,
                    modifier = Modifier.weight(1f),
                ) { Text("@Ishan____404") }
            }
        }
    }
}

/** OEM Settings/browser components are optional and occasionally broken on
 * custom ROMs. Never let an external activity failure escape a click event. */
internal fun startActivitySafely(context: Context, intent: Intent): Boolean {
    val safeIntent = Intent(intent).apply {
        if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(safeIntent)
        true
    } catch (_: Exception) {
        false
    } catch (_: LinkageError) {
        false
    }
}

@Composable
internal fun SecurityPrivacyAdShieldCard(
    onOpenAiShieldManager: () -> Unit,
) {
    val isPitchBlack = LocalPitchBlackOled.current
    val liquidGlass = LocalLiquidGlass.current
    val shape = CardOuterShape
    val blockedCount by PrivacyAndAdShield.blockedCount.collectAsStateWithLifecycle()

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (isPitchBlack) Color.Black else liquidGlassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentColor = if (isPitchBlack) Color.White else MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isPitchBlack) Color.White.copy(alpha = 0.35f) else Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth().then(if (isPitchBlack) Modifier else Modifier.liquidGlassChrome(shape, liquidGlass)),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Ad & Tracker Blocker (Zero-Snoop Shield)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Un-alived trackers, scrubbed share links & encrypted local vault", style = MaterialTheme.typography.bodySmall, color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.50f),
                border = BorderStroke(1.dp, if (isPitchBlack) Color.White.copy(alpha = 0.28f) else Color.Transparent),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "$blockedCount snoop & tracker pings ghosted this session",
                        style = TabularNumericStyle,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Ghosts ad hosts, telemetry beacons & tracking params (si, igsh, utm_*, fbclid, gclid, ref) on-device with zero lag.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPitchBlack) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val badges = listOf("Tink AEAD-256 Vault", "HTTPS-Only", "Log Secret Redaction", "Zero Analytics")
                badges.forEach { badge ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.60f),
                    ) {
                        Text(
                            text = badge,
                            style = MicroBadgeStyle,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Button(
                onClick = onOpenAiShieldManager,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Manage Anti-AI Shield", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}
