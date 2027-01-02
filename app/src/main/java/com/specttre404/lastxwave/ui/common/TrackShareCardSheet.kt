package com.specttre404.lastxwave.ui.common

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.specttre404.lastxwave.ui.player.LyricCardAspectRatio
import com.specttre404.lastxwave.ui.player.generateDeterministicWaveformBars
import com.specttre404.lastxwave.ui.player.toSoftwareArgb8888
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassPreset
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlassOverlayBackdrop
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome
import com.specttre404.lastxwave.ui.theme.fusion.safeLinearGradient
import com.specttre404.lastxwave.ui.theme.fusion.safeRadialGradient
import com.specttre404.lastxwave.ui.theme.fusion.toClampedSrgb
import com.specttre404.lastxwave.util.PrivacyAndAdShield
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ShareCardTheme(val label: String) {
    HARMONIOUS_PRISM("Prism Aura"),
    VINYL_COLLECTOR("Vinyl Sleeve"),
    STEALTH_MONOLITH("Stealth OLED"),
    FROSTED_GLASS("Crystal Glass"),
}

data class ShareCardTarget(
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUrl: String? = null,
    val videoId: String? = null,
    val codecBadge: String? = null,
)

data class ShareCardMetadata(
    val headline: String,
    val subline: String,
    val vibeLine: String,
    val codecBadge: String?,
    val cleanUrl: String?,
    val shareCaption: String,
)

val SHARE_CARD_VIBE_CHIPS = listOf(
    "No Skips",
    "3 AM Spin",
    "Lossless Heat",
    "On Repeat",
    "Hidden Gem",
)

/**
 * Pure deterministic caption & metadata builder for the Exclusive LastXWave Drop Card Studio.
 * Strips all tracking parameters from attached links via [PrivacyAndAdShield.stripTrackingParams].
 */
fun buildShareCardMetadata(
    track: ShareCardTarget,
    customNote: String,
    vibeTag: String?,
    includeCodecBadge: Boolean,
    includeCleanLink: Boolean,
): ShareCardMetadata {
    val cleanTitle = track.title.trim().ifBlank { "Untitled Spin" }
    val cleanArtist = track.artist.trim().ifBlank { "Unknown Artist" }
    val subline = if (!track.album.isNullOrBlank()) "$cleanArtist • ${track.album.trim()}" else cleanArtist
    val trimmedNote = customNote.trim()
    val vibeLine = buildString {
        if (!vibeTag.isNullOrBlank()) append(vibeTag.trim())
        if (trimmedNote.isNotBlank()) {
            if (isNotEmpty()) append(" · ")
            append(trimmedNote)
        }
    }
    val rawUrl = track.videoId?.trim()?.takeIf { it.isNotBlank() }?.let {
        "https://music.youtube.com/watch?v=$it"
    }
    val cleanUrl = if (includeCleanLink && rawUrl != null) {
        PrivacyAndAdShield.stripTrackingParams(rawUrl)
    } else null
    val codec = if (includeCodecBadge) track.codecBadge?.trim()?.takeIf { it.isNotBlank() } else null
    val shareCaption = buildString {
        append("$cleanTitle — $cleanArtist")
        if (vibeLine.isNotBlank()) append("\n$vibeLine")
        if (codec != null) append("  [$codec]")
        if (cleanUrl != null) append("\n$cleanUrl")
        append("\nDropped via LastXWave")
    }
    return ShareCardMetadata(
        headline = cleanTitle,
        subline = subline,
        vibeLine = vibeLine,
        codecBadge = codec,
        cleanUrl = cleanUrl,
        shareCaption = shareCaption,
    )
}

@Composable
private fun TrackShareCardPreview(
    theme: ShareCardTheme,
    aspectRatio: LyricCardAspectRatio,
    metadata: ShareCardMetadata,
    artworkBitmap: Bitmap?,
    showWaveform: Boolean,
    showSignatureStamp: Boolean,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary.toClampedSrgb()
    val tertiary = MaterialTheme.colorScheme.tertiary.toClampedSrgb()
    val bars = remember(metadata.headline, metadata.subline) {
        generateDeterministicWaveformBars("${metadata.headline}|${metadata.subline}", 36)
    }

    val bgModifier = when (theme) {
        ShareCardTheme.HARMONIOUS_PRISM -> Modifier.background(
            safeLinearGradient(colors = listOf(primary.copy(alpha = 0.85f), Color(0xFF0E1324), tertiary.copy(alpha = 0.72f))),
        )
        ShareCardTheme.VINYL_COLLECTOR -> Modifier.background(
            safeRadialGradient(colors = listOf(Color(0xFF28201E), Color(0xFF100E0F), Color(0xFF050507))),
        )
        ShareCardTheme.STEALTH_MONOLITH -> Modifier.background(Color(0xFF030406))
        ShareCardTheme.FROSTED_GLASS -> Modifier.background(
            safeLinearGradient(colors = listOf(Color(0xFF1E293B), primary.copy(alpha = 0.35f), Color(0xFF0A0F1C))),
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .aspectRatio(aspectRatio.ratio, matchHeightConstraintsFirst = aspectRatio == LyricCardAspectRatio.STORY_9_16)
            .clip(RoundedCornerShape(24.dp))
            .then(bgModifier)
            .then(
                if (theme == ShareCardTheme.STEALTH_MONOLITH) {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(24.dp))
                } else Modifier,
            )
            .padding(18.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (theme == ShareCardTheme.FROSTED_GLASS) {
                        Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = 0.09f))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
                            .padding(14.dp)
                    } else Modifier,
                ),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (metadata.codecBadge != null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.42f),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f)),
                    ) {
                        Text(
                            text = metadata.codecBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (showSignatureStamp) {
                    Text(
                        text = "LastXWave",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                        ),
                        color = Color.White.copy(alpha = 0.86f),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                val artShape = if (theme == ShareCardTheme.VINYL_COLLECTOR) CircleShape else RoundedCornerShape(18.dp)
                if (artworkBitmap != null && !artworkBitmap.isRecycled) {
                    Image(
                        bitmap = artworkBitmap.asImageBitmap(),
                        contentDescription = metadata.headline,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(if (aspectRatio == LyricCardAspectRatio.SQUARE_1_1) 128.dp else 156.dp)
                            .clip(artShape)
                            .border(2.dp, Color.White.copy(alpha = 0.28f), artShape),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(136.dp)
                            .clip(artShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = metadata.headline,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = metadata.subline,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (metadata.vibeLine.isNotBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = primary.copy(alpha = 0.28f),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.28f)),
                    ) {
                        Text(
                            text = metadata.vibeLine,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
                if (showWaveform) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(16.dp).padding(top = 4.dp)) {
                        val barW = (size.width / (bars.size * 1.55f)).coerceAtLeast(2f)
                        val gap = (size.width - barW * bars.size) / (bars.size - 1).coerceAtLeast(1)
                        bars.forEachIndexed { i, amp ->
                            val bh = (size.height * amp).coerceAtLeast(3f)
                            val x = i * (barW + gap)
                            val y = (size.height - bh) / 2f
                            drawRoundRect(
                                color = if (i % 3 == 0) Color.White.copy(alpha = 0.90f) else primary.copy(alpha = 0.82f),
                                topLeft = Offset(x, y),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TrackShareCardSheet(
    track: ShareCardTarget,
    onDismiss: () -> Unit,
) {
    PrismCardForgeSheet(
        content = PrismCardContent(
            title = track.title,
            artist = track.artist,
            album = track.album,
            artworkUrl = track.artworkUrl,
            codecBadge = track.codecBadge,
        ),
        initialTab = CardFrameTab.TRACK,
        onDismiss = onDismiss,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
@Suppress("UNUSED")
private fun LegacyTrackShareCardSheetUnused(
    track: ShareCardTarget,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var selectedTheme by remember { mutableStateOf(ShareCardTheme.HARMONIOUS_PRISM) }
    var selectedAspect by remember { mutableStateOf(LyricCardAspectRatio.FEED_4_5) }
    var selectedVibe by remember { mutableStateOf<String?>(SHARE_CARD_VIBE_CHIPS.first()) }
    var customNote by remember { mutableStateOf("") }
    var includeCodecBadge by remember { mutableStateOf(!track.codecBadge.isNullOrBlank()) }
    var showWaveform by remember { mutableStateOf(true) }
    var showSignatureStamp by remember { mutableStateOf(true) }
    var includeCleanLink by remember { mutableStateOf(!track.videoId.isNullOrBlank()) }
    var loadedArtwork by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(track.artworkUrl) {
        val url = track.artworkUrl
        if (!url.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val req = ImageRequest.Builder(context)
                        .data(url)
                        .allowHardware(false)
                        .build()
                    val result = context.imageLoader.execute(req)
                    val bmp = (result as? SuccessResult)?.image?.toBitmap()
                    toSoftwareArgb8888(bmp)
                }.getOrNull()?.let { loadedArtwork = it }
            }
        }
    }

    val metadata = remember(track, customNote, selectedVibe, includeCodecBadge, includeCleanLink) {
        buildShareCardMetadata(track, customNote, selectedVibe, includeCodecBadge, includeCleanLink)
    }
    val primaryArgb = MaterialTheme.colorScheme.primary.toClampedSrgb().toArgb()
    val tertiaryArgb = MaterialTheme.colorScheme.tertiary.toClampedSrgb().toArgb()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.liquidGlassChrome(
            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            LocalLiquidGlass.current,
            LiquidGlassPreset.ContextMenu,
            LocalLiquidGlassOverlayBackdrop.current,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("LastXWave Drop Card Studio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Mint a custom card with clean tracker-free links", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TrackShareCardPreview(
                    theme = selectedTheme,
                    aspectRatio = selectedAspect,
                    metadata = metadata,
                    artworkBitmap = loadedArtwork,
                    showWaveform = showWaveform,
                    showSignatureStamp = showSignatureStamp,
                )
            }

            Text("Card Drip Theme", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ShareCardTheme.entries.forEach { t ->
                    FilterChip(
                        selected = selectedTheme == t,
                        onClick = { selectedTheme = t },
                        label = { Text(t.label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Text("Frame Ratio", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LyricCardAspectRatio.entries.forEach { ar ->
                    FilterChip(
                        selected = selectedAspect == ar,
                        onClick = { selectedAspect = ar },
                        label = { Text(ar.label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Text("Vibe Stamp", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SHARE_CARD_VIBE_CHIPS.forEach { chip ->
                    FilterChip(
                        selected = selectedVibe == chip,
                        onClick = { selectedVibe = if (selectedVibe == chip) null else chip },
                        label = { Text(chip, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            OutlinedTextField(
                value = customNote,
                onValueChange = { if (it.length <= 64) customNote = it },
                label = { Text("Personal vibe line / dedication") },
                placeholder = { Text("Late-night rotation, certified earworm...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Show Audio Quality Badge", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = includeCodecBadge, onCheckedChange = { includeCodecBadge = it }, enabled = !track.codecBadge.isNullOrBlank())
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Pulse Waveform Strip", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = showWaveform, onCheckedChange = { showWaveform = it })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("LastXWave Signature Stamp", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = showSignatureStamp, onCheckedChange = { showSignatureStamp = it })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Attach Clean Link in Caption", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = includeCleanLink, onCheckedChange = { includeCleanLink = it }, enabled = !track.videoId.isNullOrBlank())
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        scope.launch {
                            val bmp = renderTrackShareCardBitmapSoftware(
                                theme = selectedTheme,
                                aspectRatio = selectedAspect,
                                metadata = metadata,
                                artworkBitmap = loadedArtwork,
                                primaryArgb = primaryArgb,
                                tertiaryArgb = tertiaryArgb,
                                showWaveform = showWaveform,
                                showSignatureStamp = showSignatureStamp,
                            )
                            shareCardBitmap(context, bmp, metadata.shareCaption)
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Drop Custom Card")
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val bmp = renderTrackShareCardBitmapSoftware(
                                theme = selectedTheme,
                                aspectRatio = selectedAspect,
                                metadata = metadata,
                                artworkBitmap = loadedArtwork,
                                primaryArgb = primaryArgb,
                                tertiaryArgb = tertiaryArgb,
                                showWaveform = showWaveform,
                                showSignatureStamp = showSignatureStamp,
                            )
                            stashCardPng(context, bmp)
                        }
                    },
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }

            if (!track.videoId.isNullOrBlank()) {
                OutlinedButton(
                    onClick = {
                        val cleanLink = PrivacyAndAdShield.stripTrackingParams("https://music.youtube.com/watch?v=${track.videoId}")
                        val text = "${metadata.headline} — ${track.artist}\n$cleanLink"
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(send, "Snag Clean Link").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }.onFailure {
                            Toast.makeText(context, "Couldn't open drop sheet", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Snag Clean Link Only")
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

private suspend fun renderTrackShareCardBitmapSoftware(
    theme: ShareCardTheme,
    aspectRatio: LyricCardAspectRatio,
    metadata: ShareCardMetadata,
    artworkBitmap: Bitmap?,
    primaryArgb: Int,
    tertiaryArgb: Int,
    showWaveform: Boolean,
    showSignatureStamp: Boolean,
): Bitmap = withContext(Dispatchers.Default) {
    val w = aspectRatio.exportWidth.coerceIn(540, 1440)
    val h = aspectRatio.exportHeight.coerceIn(540, 2560)
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(out)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    paint.shader = when (theme) {
        ShareCardTheme.HARMONIOUS_PRISM -> LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(primaryArgb, 0xFF0E1324.toInt(), tertiaryArgb),
            floatArrayOf(0f, 0.52f, 1f), Shader.TileMode.CLAMP,
        )
        ShareCardTheme.VINYL_COLLECTOR -> RadialGradient(
            w * 0.5f, h * 0.42f, w * 0.85f,
            intArrayOf(0xFF2E2220.toInt(), 0xFF100E0F.toInt(), 0xFF050507.toInt()),
            null, Shader.TileMode.CLAMP,
        )
        ShareCardTheme.STEALTH_MONOLITH -> null
        ShareCardTheme.FROSTED_GLASS -> LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(0xFF1E293B.toInt(), primaryArgb, 0xFF0A0F1C.toInt()),
            floatArrayOf(0f, 0.48f, 1f), Shader.TileMode.CLAMP,
        )
    }
    if (theme == ShareCardTheme.STEALTH_MONOLITH) {
        paint.color = 0xFF030406.toInt()
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
    paint.shader = null

    val pad = w * 0.08f
    if (theme == ShareCardTheme.FROSTED_GLASS) {
        val inner = RectF(pad * 0.7f, pad * 0.7f, w - pad * 0.7f, h - pad * 0.7f)
        paint.color = 0x1AFFFFFF
        canvas.drawRoundRect(inner, 56f, 56f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = 0x44FFFFFF
        canvas.drawRoundRect(inner, 56f, 56f, paint)
        paint.style = Paint.Style.FILL
    }

    // Header badge & signature
    metadata.codecBadge?.let { badge ->
        val bp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tw = bp.measureText(badge)
        val rect = RectF(pad, pad, pad + tw + 40f, pad + 52f)
        paint.color = 0x66000000
        canvas.drawRoundRect(rect, 26f, 26f, paint)
        canvas.drawText(badge, pad + 20f, pad + 35f, bp)
    }
    if (showSignatureStamp) {
        val sp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xDDFFFFFF.toInt()
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.09f
        }
        val sw = sp.measureText("LastXWave")
        canvas.drawText("LastXWave", w - pad - sw, pad + 36f, sp)
    }

    // Centered artwork (vinyl circle or rounded square)
    val artSize = minOf(w * 0.56f, h * 0.42f)
    val artLeft = (w - artSize) / 2f
    val artTop = (h * 0.16f).coerceAtLeast(pad + 86f)
    val artRect = RectF(artLeft, artTop, artLeft + artSize, artTop + artSize)
    val safeArt = toSoftwareArgb8888(artworkBitmap)
    canvas.save()
    val clipPath = android.graphics.Path().apply {
        if (theme == ShareCardTheme.VINYL_COLLECTOR) {
            addOval(artRect, android.graphics.Path.Direction.CW)
        } else {
            addRoundRect(artRect, 48f, 48f, android.graphics.Path.Direction.CW)
        }
    }
    canvas.clipPath(clipPath)
    if (safeArt != null) {
        canvas.drawBitmap(safeArt, null, artRect, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
    } else {
        paint.color = 0x26FFFFFF
        canvas.drawRect(artRect, paint)
    }
    canvas.restore()
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 4f
    paint.color = 0x55FFFFFF
    canvas.drawPath(clipPath, paint)
    paint.style = Paint.Style.FILL

    // Track title, artist, vibe stamp
    var cursorY = artTop + artSize + 86f
    val maxW = (w - pad * 2).toInt().coerceAtLeast(100)
    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 54f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val titleLayout = StaticLayout.Builder.obtain(metadata.headline, 0, metadata.headline.length, titlePaint, maxW)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setMaxLines(2)
        .build()
    canvas.save()
    canvas.translate(pad, cursorY - 40f)
    titleLayout.draw(canvas)
    canvas.restore()
    cursorY += titleLayout.height + 16f

    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCCFFFFFF.toInt()
        textSize = 36f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val subClipped = android.text.TextUtils.ellipsize(metadata.subline, subPaint, maxW.toFloat(), android.text.TextUtils.TruncateAt.END).toString()
    canvas.drawText(subClipped, (w - subPaint.measureText(subClipped)) / 2f, cursorY, subPaint)
    cursorY += 58f

    if (metadata.vibeLine.isNotBlank()) {
        val vp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val clippedVibe = android.text.TextUtils.ellipsize(metadata.vibeLine, vp, maxW - 60f, android.text.TextUtils.TruncateAt.END).toString()
        val vw = vp.measureText(clippedVibe)
        val vr = RectF((w - vw) / 2f - 28f, cursorY - 36f, (w + vw) / 2f + 28f, cursorY + 18f)
        paint.color = (primaryArgb and 0x00FFFFFF) or (0x55 shl 24)
        canvas.drawRoundRect(vr, 28f, 28f, paint)
        canvas.drawText(clippedVibe, (w - vw) / 2f, cursorY, vp)
    }

    if (showWaveform) {
        val bars = generateDeterministicWaveformBars("${metadata.headline}|${metadata.subline}", 36)
        val waveH = 56f
        val waveTop = h - pad - waveH
        val waveW = w - pad * 2
        val barW = (waveW / (bars.size * 1.55f)).coerceAtLeast(6f)
        val gap = (waveW - barW * bars.size) / (bars.size - 1).coerceAtLeast(1)
        bars.forEachIndexed { i, amp ->
            val bh = (waveH * amp).coerceAtLeast(10f)
            val x = pad + i * (barW + gap)
            val y = waveTop + (waveH - bh) / 2f
            paint.color = if (i % 3 == 0) 0xE6FFFFFF.toInt() else (primaryArgb and 0x00FFFFFF) or (0xCC shl 24)
            canvas.drawRoundRect(RectF(x, y, x + barW, y + bh), barW / 2f, barW / 2f, paint)
        }
    }

    out
}

private fun shareCardBitmap(context: Context, bitmap: Bitmap, caption: String) {
    runCatching {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, "drop_card_${System.currentTimeMillis()}.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Drop LastXWave Card").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure { e ->
        Toast.makeText(context, "Card drop blocked: ${e.message ?: "unknown"}", Toast.LENGTH_SHORT).show()
    }
}

private fun stashCardPng(context: Context, bitmap: Bitmap) {
    runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "LastXWave_DropCard_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LastXWave")
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            Toast.makeText(context, "Stashed in Pictures/LastXWave", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Couldn't stash PNG", Toast.LENGTH_SHORT).show()
        }
    }.onFailure { e ->
        Toast.makeText(context, "Stash error: ${e.message ?: "unknown"}", Toast.LENGTH_SHORT).show()
    }
}
