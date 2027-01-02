package com.specttre404.lastxwave.ui.player

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import com.specttre404.lastxwave.data.lyrics.LyricLine
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassPreset
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlassOverlayBackdrop
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome
import com.specttre404.lastxwave.ui.theme.fusion.safeLinearGradient
import com.specttre404.lastxwave.ui.theme.fusion.safeVerticalGradient
import com.specttre404.lastxwave.ui.theme.fusion.toClampedSrgb
import java.io.File
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class LyricCardStyle(val displayName: String) {
    MINIMALIST_DARK("Stealth OLED"),
    DYNAMIC_GRADIENT("Prism Aura"),
    GLASSMORPHIC("Crystal Glass"),
}

enum class LyricCardAspectRatio(
    val id: String,
    val label: String,
    val ratio: Float,
    val exportWidth: Int,
    val exportHeight: Int,
) {
    STORY_9_16("story_9_16", "9:16 Story", 9f / 16f, 1080, 1920),
    SQUARE_1_1("square_1_1", "1:1 Square", 1f, 1080, 1080),
    FEED_4_5("feed_4_5", "4:5 Feed", 4f / 5f, 1080, 1350),
}

/**
 * Pure deterministic waveform generator returning [barCount] normalized bars in `[0.15f, 1.0f]`.
 */
fun generateDeterministicWaveformBars(seedKey: String, barCount: Int = 36): List<Float> {
    val count = barCount.coerceIn(8, 96)
    var hash = 2166136261u
    val safeSeed = seedKey.ifBlank { "lastxwave" }
    for (ch in safeSeed) {
        hash = (hash xor ch.code.toUInt()) * 16777619u
    }
    return List(count) { i ->
        val mix = ((hash xor (i.toUInt() * 2654435761u)).toLong() and 0x7FFF_FFFFL).toDouble()
        val wave = abs(sin(i * 0.43 + (mix % 100) * 0.0628))
        val detail = ((mix % 1000) / 1000.0)
        val raw = 0.18 + wave * 0.56 + detail * 0.26
        raw.toFloat().coerceIn(0.15f, 1.0f)
    }
}

/**
 * Guarantees a software `Bitmap.Config.ARGB_8888` copy so `android.graphics.Canvas`
 * never throws `Software rendering doesn't support hardware bitmaps` on Android 15–18.
 */
fun toSoftwareArgb8888(bitmap: Bitmap?): Bitmap? {
    if (bitmap == null || bitmap.isRecycled) return null
    if (bitmap.config == Bitmap.Config.ARGB_8888) return bitmap
    return runCatching { bitmap.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()
}

@Composable
fun LyricCardPreview(
    style: LyricCardStyle,
    selectedLinesText: List<String>,
    songTitle: String,
    artistName: String,
    artworkBitmap: Bitmap?,
    aspectRatio: LyricCardAspectRatio = LyricCardAspectRatio.FEED_4_5,
    showBrandStamp: Boolean = true,
    showWaveformStrip: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val quoteText = selectedLinesText.joinToString("\n").ifBlank { "Tap bars below to mint your quote card" }
    val primaryColor = MaterialTheme.colorScheme.primary.toClampedSrgb()
    val tertiaryColor = MaterialTheme.colorScheme.tertiary.toClampedSrgb()
    val bars = remember(songTitle, artistName, quoteText) {
        generateDeterministicWaveformBars("$songTitle|$artistName|$quoteText", 36)
    }

    val bgModifier = when (style) {
        LyricCardStyle.MINIMALIST_DARK -> Modifier
            .background(Color(0xFF06070A))
        LyricCardStyle.DYNAMIC_GRADIENT -> Modifier
            .background(
                safeVerticalGradient(
                    colors = listOf(
                        primaryColor,
                        tertiaryColor.copy(alpha = 0.92f),
                        Color(0xFF0A0D16),
                    ),
                ),
            )
        LyricCardStyle.GLASSMORPHIC -> Modifier
            .background(
                safeLinearGradient(
                    colors = listOf(
                        Color(0xFF1A1F33),
                        primaryColor.copy(alpha = 0.35f),
                        Color(0xFF0B0E17),
                    ),
                ),
            )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .aspectRatio(aspectRatio.ratio, matchHeightConstraintsFirst = aspectRatio == LyricCardAspectRatio.STORY_9_16)
            .clip(RoundedCornerShape(24.dp))
            .then(bgModifier)
            .padding(20.dp),
    ) {
        val innerModifier = if (style == LyricCardStyle.GLASSMORPHIC) {
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(18.dp)
        } else {
            Modifier.fillMaxSize()
        }

        Column(
            modifier = innerModifier,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.FormatQuote,
                    contentDescription = null,
                    tint = if (style == LyricCardStyle.DYNAMIC_GRADIENT) Color.White.copy(alpha = 0.92f) else primaryColor,
                    modifier = Modifier.size(30.dp),
                )
                if (showBrandStamp) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.35f),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f)),
                    ) {
                        Text(
                            text = "LastXWave",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                fontSize = 9.sp,
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Text(
                text = quoteText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (aspectRatio == LyricCardAspectRatio.SQUARE_1_1) 16.sp else 18.sp,
                    lineHeight = if (aspectRatio == LyricCardAspectRatio.SQUARE_1_1) 23.sp else 26.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (showWaveformStrip) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp),
                    ) {
                        val barW = (size.width / (bars.size * 1.55f)).coerceAtLeast(2f)
                        val gap = (size.width - barW * bars.size) / (bars.size - 1).coerceAtLeast(1)
                        bars.forEachIndexed { i, amp ->
                            val bh = (size.height * amp).coerceAtLeast(3f)
                            val x = i * (barW + gap)
                            val y = (size.height - bh) / 2f
                            drawRoundRect(
                                color = if (i % 3 == 0) Color.White.copy(alpha = 0.90f) else primaryColor.copy(alpha = 0.82f),
                                topLeft = Offset(x, y),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (artworkBitmap != null && !artworkBitmap.isRecycled) {
                        Image(
                            bitmap = artworkBitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = songTitle.ifBlank { "Untitled Spin" },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = artistName.ifBlank { "Unknown Artist" },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LyricCardSheet(
    lyricsLines: List<LyricLine>,
    plainLyrics: String?,
    songTitle: String,
    artistName: String,
    artworkUrl: String?,
    forceDark: Boolean = false,
    initialSelectedLines: List<String> = emptyList(),
    onDismiss: () -> Unit,
) {
    com.specttre404.lastxwave.ui.common.PrismCardForgeSheet(
        content = com.specttre404.lastxwave.ui.common.PrismCardContent(
            title = songTitle,
            artist = artistName,
            artworkUrl = artworkUrl,
            lyricLines = lyricsLines,
            plainLyrics = plainLyrics,
            initialSelectedLines = initialSelectedLines,
        ),
        initialTab = com.specttre404.lastxwave.ui.common.CardFrameTab.LYRIC,
        onDismiss = onDismiss,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
@Suppress("UNUSED", "UNUSED_PARAMETER")
private fun LegacyLyricCardSheetUnused(
    lyricsLines: List<LyricLine>,
    plainLyrics: String?,
    songTitle: String,
    artistName: String,
    artworkUrl: String?,
    forceDark: Boolean = false,
    initialSelectedLines: List<String> = emptyList(),
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val displayLines: List<String> = remember(lyricsLines, plainLyrics) {
        if (lyricsLines.isNotEmpty()) {
            lyricsLines.map { it.text }.filter { it.isNotBlank() && it != "♪" }
        } else if (!plainLyrics.isNullOrBlank()) {
            plainLyrics.lines().map { it.trim() }.filter { it.isNotBlank() }
        } else {
            emptyList()
        }
    }

    var selectedIndices by remember(initialSelectedLines, displayLines) {
        val preselected = if (initialSelectedLines.isNotEmpty()) {
            val wanted = initialSelectedLines.map { it.trim() }.toSet()
            displayLines.indices.filter { displayLines[it].trim() in wanted }.take(6).toSet()
        } else {
            emptySet()
        }
        mutableStateOf(if (preselected.isNotEmpty()) preselected else displayLines.indices.take(2).toSet())
    }
    var selectedStyle by remember { mutableStateOf(LyricCardStyle.DYNAMIC_GRADIENT) }
    var selectedAspect by remember { mutableStateOf(LyricCardAspectRatio.FEED_4_5) }
    var showBrandStamp by remember { mutableStateOf(true) }
    var showWaveformStrip by remember { mutableStateOf(true) }
    var loadedArtwork by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(artworkUrl) {
        if (!artworkUrl.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val request = ImageRequest.Builder(context)
                        .data(artworkUrl)
                        .allowHardware(false)
                        .build()
                    val result = context.imageLoader.execute(request)
                    val bmp = (result as? SuccessResult)?.image?.toBitmap()
                    toSoftwareArgb8888(bmp)
                }.getOrNull()?.let { loaded ->
                    loadedArtwork = loaded
                }
            }
        }
    }

    val selectedTextLines = displayLines.filterIndexed { index, _ -> index in selectedIndices }
    val primaryArgb = MaterialTheme.colorScheme.primary.toClampedSrgb().toArgb()
    val tertiaryArgb = MaterialTheme.colorScheme.tertiary.toClampedSrgb().toArgb()
    val isDark = forceDark || com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme.current || com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) Color(0xFF0E1118) else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.liquidGlassChrome(
            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            LocalLiquidGlass.current,
            LiquidGlassPreset.ContextMenu,
            LocalLiquidGlassOverlayBackdrop.current,
        ),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme provides isDark,
            androidx.compose.material3.LocalContentColor provides if (isDark) Color.White else MaterialTheme.colorScheme.onSurface,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            Icons.Filled.FormatQuote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = "Lyric Card Forge",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "${selectedIndices.size} / 6 bars",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    LyricCardPreview(
                        style = selectedStyle,
                        selectedLinesText = selectedTextLines,
                        songTitle = songTitle,
                        artistName = artistName,
                        artworkBitmap = loadedArtwork,
                        aspectRatio = selectedAspect,
                        showBrandStamp = showBrandStamp,
                        showWaveformStrip = showWaveformStrip,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Card Drip", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LyricCardStyle.entries.forEach { style ->
                            val isSelected = selectedStyle == style
                            Surface(
                                onClick = { selectedStyle = style },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)) {
                                    Text(
                                        text = style.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Pulse Waveform Strip", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Switch(checked = showWaveformStrip, onCheckedChange = { showWaveformStrip = it })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("LastXWave Brand Stamp", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Switch(checked = showBrandStamp, onCheckedChange = { showBrandStamp = it })
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Pick Bars (up to 6 lines)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(170.dp),
                    ) {
                        if (displayLines.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "No bars pulled yet for this spin",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                displayLines.forEachIndexed { index, lineText ->
                                    val isSelected = index in selectedIndices
                                    Surface(
                                        onClick = {
                                            if (isSelected) {
                                                selectedIndices = selectedIndices - index
                                            } else if (selectedIndices.size < 6) {
                                                selectedIndices = selectedIndices + index
                                            } else {
                                                Toast.makeText(context, "Max 6 bars locked", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else Color.Transparent,
                                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                                contentDescription = null,
                                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = lineText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                val bmp = renderLyricCardBitmapSoftware(
                                    style = selectedStyle,
                                    aspectRatio = selectedAspect,
                                    selectedLinesText = selectedTextLines,
                                    songTitle = songTitle,
                                    artistName = artistName,
                                    artworkBitmap = loadedArtwork,
                                    primaryColorArgb = primaryArgb,
                                    tertiaryColorArgb = tertiaryArgb,
                                    showBrandStamp = showBrandStamp,
                                    showWaveformStrip = showWaveformStrip,
                                )
                                shareLyricCardBitmap(
                                    context = context,
                                    bitmap = bmp,
                                    songTitle = songTitle,
                                    artistName = artistName,
                                    selectedText = selectedTextLines.joinToString("\n"),
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Drop Card")
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val bmp = renderLyricCardBitmapSoftware(
                                    style = selectedStyle,
                                    aspectRatio = selectedAspect,
                                    selectedLinesText = selectedTextLines,
                                    songTitle = songTitle,
                                    artistName = artistName,
                                    artworkBitmap = loadedArtwork,
                                    primaryColorArgb = primaryArgb,
                                    tertiaryColorArgb = tertiaryArgb,
                                    showBrandStamp = showBrandStamp,
                                    showWaveformStrip = showWaveformStrip,
                                )
                                saveLyricCardBitmapToPictures(context = context, bitmap = bmp)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Stash PNG")
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/**
 * Pure software `android.graphics.Canvas` card renderer.
 * Zero detached `ComposeView`, zero `ViewTreeLifecycleOwner` crashes, zero hardware-bitmap crashes,
 * zero `Shader.detectColorSpace` crashes.
 */
private suspend fun renderLyricCardBitmapSoftware(
    style: LyricCardStyle,
    aspectRatio: LyricCardAspectRatio,
    selectedLinesText: List<String>,
    songTitle: String,
    artistName: String,
    artworkBitmap: Bitmap?,
    primaryColorArgb: Int,
    tertiaryColorArgb: Int,
    showBrandStamp: Boolean,
    showWaveformStrip: Boolean,
): Bitmap = withContext(Dispatchers.Default) {
    val w = aspectRatio.exportWidth.coerceIn(540, 1440)
    val h = aspectRatio.exportHeight.coerceIn(540, 2560)
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(out)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    val bgShader = when (style) {
        LyricCardStyle.MINIMALIST_DARK -> LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(0xFF06070A.toInt(), 0xFF10131C.toInt()),
            null, Shader.TileMode.CLAMP,
        )
        LyricCardStyle.DYNAMIC_GRADIENT -> LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(primaryColorArgb, tertiaryColorArgb, 0xFF0A0D16.toInt()),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP,
        )
        LyricCardStyle.GLASSMORPHIC -> LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(0xFF1A1F33.toInt(), blendArgb(0xFF141827.toInt(), primaryColorArgb, 0.35f), 0xFF0B0E17.toInt()),
            null, Shader.TileMode.CLAMP,
        )
    }
    paint.shader = bgShader
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
    paint.shader = null

    val pad = w * 0.08f
    if (style == LyricCardStyle.GLASSMORPHIC) {
        val innerRect = RectF(pad * 0.72f, pad * 0.72f, w - pad * 0.72f, h - pad * 0.72f)
        paint.color = 0x18FFFFFF
        canvas.drawRoundRect(innerRect, 56f, 56f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = 0x44FFFFFF
        canvas.drawRoundRect(innerRect, 56f, 56f, paint)
        paint.style = Paint.Style.FILL
    }

    // Header quote glyph + optional LastXWave stamp
    val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (style == LyricCardStyle.DYNAMIC_GRADIENT) 0xEEFFFFFF.toInt() else primaryColorArgb
        textSize = w * 0.13f
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    canvas.drawText("“", pad, pad + quotePaint.textSize * 0.72f, quotePaint)

    if (showBrandStamp) {
        val badgeText = "LastXWave"
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val tw = badgePaint.measureText(badgeText)
        val bh = 54f
        val bx = w - pad - tw - 44f
        val by = pad + 12f
        paint.color = 0x55000000
        canvas.drawRoundRect(RectF(bx, by, bx + tw + 44f, by + bh), bh / 2f, bh / 2f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = 0x44FFFFFF
        canvas.drawRoundRect(RectF(bx, by, bx + tw + 44f, by + bh), bh / 2f, bh / 2f, paint)
        paint.style = Paint.Style.FILL
        canvas.drawText(badgeText, bx + 22f, by + bh * 0.68f, badgePaint)
    }

    // Centered lyrics block
    val quoteBody = selectedLinesText.joinToString("\n").ifBlank { "Pure Sound. Zero Noise." }
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = when (aspectRatio) {
            LyricCardAspectRatio.SQUARE_1_1 -> 52f
            LyricCardAspectRatio.FEED_4_5 -> 58f
            LyricCardAspectRatio.STORY_9_16 -> 64f
        }
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val textWidth = (w - pad * 2).toInt().coerceAtLeast(100)
    val layout = StaticLayout.Builder.obtain(quoteBody, 0, quoteBody.length, bodyPaint, textWidth)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setLineSpacing(14f, 1.0f)
        .setMaxLines(8)
        .build()
    val footerReserve = if (showWaveformStrip) 290f else 210f
    val headerReserve = pad + 150f
    val availH = (h - headerReserve - footerReserve).coerceAtLeast(120f)
    val textTop = headerReserve + (availH - layout.height).coerceAtLeast(0f) * 0.45f
    canvas.save()
    canvas.translate(pad, textTop)
    layout.draw(canvas)
    canvas.restore()

    // Optional deterministic pulse waveform strip
    val footerTop = h - pad - 120f
    if (showWaveformStrip) {
        val bars = generateDeterministicWaveformBars("$songTitle|$artistName|$quoteBody", 36)
        val waveTop = footerTop - 88f
        val waveH = 60f
        val waveW = w - pad * 2
        val barW = (waveW / (bars.size * 1.55f)).coerceAtLeast(6f)
        val gap = (waveW - barW * bars.size) / (bars.size - 1).coerceAtLeast(1)
        bars.forEachIndexed { i, amp ->
            val bh = (waveH * amp).coerceAtLeast(10f)
            val x = pad + i * (barW + gap)
            val y = waveTop + (waveH - bh) / 2f
            paint.color = if (i % 3 == 0) 0xE6FFFFFF.toInt() else (primaryColorArgb and 0x00FFFFFF) or (0xD0 shl 24)
            canvas.drawRoundRect(RectF(x, y, x + barW, y + bh), barW / 2f, barW / 2f, paint)
        }
    }

    // Footer artwork + metadata
    val artSize = 112f
    val safeArt = toSoftwareArgb8888(artworkBitmap)
    val artRect = RectF(pad, footerTop, pad + artSize, footerTop + artSize)
    if (safeArt != null) {
        canvas.save()
        val clipPath = android.graphics.Path().apply {
            addRoundRect(artRect, 24f, 24f, android.graphics.Path.Direction.CW)
        }
        canvas.clipPath(clipPath)
        canvas.drawBitmap(safeArt, null, artRect, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        canvas.restore()
    } else {
        paint.color = 0x33FFFFFF
        canvas.drawRoundRect(artRect, 24f, 24f, paint)
    }

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 40f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCCFFFFFF.toInt()
        textSize = 32f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val metaX = pad + artSize + 28f
    val maxMetaW = (w - pad - metaX).coerceAtLeast(80f)
    val clippedTitle = android.text.TextUtils.ellipsize(songTitle.ifBlank { "Untitled Spin" }, titlePaint, maxMetaW, android.text.TextUtils.TruncateAt.END).toString()
    val clippedArtist = android.text.TextUtils.ellipsize(artistName.ifBlank { "Unknown Artist" }, artistPaint, maxMetaW, android.text.TextUtils.TruncateAt.END).toString()
    canvas.drawText(clippedTitle, metaX, footerTop + 48f, titlePaint)
    canvas.drawText(clippedArtist, metaX, footerTop + 92f, artistPaint)

    out
}

private fun blendArgb(c1: Int, c2: Int, ratio: Float): Int {
    val t = ratio.coerceIn(0f, 1f)
    val inv = 1f - t
    val r = (((c1 shr 16) and 0xFF) * inv + ((c2 shr 16) and 0xFF) * t).toInt().coerceIn(0, 255)
    val g = (((c1 shr 8) and 0xFF) * inv + ((c2 shr 8) and 0xFF) * t).toInt().coerceIn(0, 255)
    val b = ((c1 and 0xFF) * inv + (c2 and 0xFF) * t).toInt().coerceIn(0, 255)
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}

private fun shareLyricCardBitmap(
    context: Context,
    bitmap: Bitmap,
    songTitle: String,
    artistName: String,
    selectedText: String,
) {
    runCatching {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, "lyric_card_${System.currentTimeMillis()}.png")
        file.outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val caption = if (selectedText.isNotBlank()) "“$selectedText” — $songTitle by $artistName\nDropped via LastXWave" else "$songTitle — $artistName\nDropped via LastXWave"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Drop Lyric Card").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure { e ->
        Toast.makeText(context, "Card drop blocked: ${e.message ?: "unknown"}", Toast.LENGTH_SHORT).show()
    }
}

private fun saveLyricCardBitmapToPictures(
    context: Context,
    bitmap: Bitmap,
) {
    runCatching {
        val filename = "LastXWave_LyricCard_${System.currentTimeMillis()}.png"
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LastXWave")
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            Toast.makeText(context, "Stashed in Pictures/LastXWave", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Couldn't stash PNG", Toast.LENGTH_SHORT).show()
        }
    }.onFailure { e ->
        Toast.makeText(context, "Stash error: ${e.message ?: "unknown"}", Toast.LENGTH_SHORT).show()
    }
}
