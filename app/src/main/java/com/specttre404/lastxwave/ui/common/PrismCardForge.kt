@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.specttre404.lastxwave.ui.common

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorSpace
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.specttre404.lastxwave.data.lyrics.OfflineRomanizer
import com.specttre404.lastxwave.ui.player.LyricCardAspectRatio
import com.specttre404.lastxwave.ui.player.PrismSeekbarMath
import com.specttre404.lastxwave.ui.player.PrismSeekbarStyle
import com.specttre404.lastxwave.ui.player.generateDeterministicWaveformBars
import com.specttre404.lastxwave.ui.player.toSoftwareArgb8888
import com.specttre404.lastxwave.ui.theme.ContrastUtils
import com.specttre404.lastxwave.ui.theme.LocalIsDarkTheme
import com.specttre404.lastxwave.ui.theme.TabularNumericStyle
import com.specttre404.lastxwave.ui.theme.fusion.EyeComfortMode
import com.specttre404.lastxwave.ui.theme.fusion.LiquidGlassPreset
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlass
import com.specttre404.lastxwave.ui.theme.fusion.LocalLiquidGlassOverlayBackdrop
import com.specttre404.lastxwave.ui.theme.fusion.PrismSurfaceTone
import com.specttre404.lastxwave.ui.theme.fusion.PrismThemeEngine
import com.specttre404.lastxwave.ui.theme.fusion.liquidGlassChrome
import com.specttre404.lastxwave.ui.theme.fusion.toClampedSrgb
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class CardPolarity(val label: String) {
    PRISM_LIGHT("Prism Light"),
    PRISM_DARK("Prism Dark"),
}

enum class CardMaterialFinish(val label: String) {
    TONAL_PRISM("Tonal Prism"),
    REFRACTED_GLASS("Refracted Glass"),
}

enum class CardFrameTab(val label: String) {
    TRACK("Track Frame"),
    LYRIC("Lyric Frame"),
}

enum class CardLyricTypeStyle(val label: String) {
    EDITORIAL("Editorial"),
    BOLD("Bold"),
    MONO("Mono"),
}

enum class CardLyricAlign(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
}

data class PrismCardPalette(
    val bgStart: Color,
    val bgEnd: Color,
    val cardFill: Color,
    val ink: Color,
    val inkMuted: Color,
    val accentFill: Color,
    val onAccent: Color,
    val accentInk: Color,
    val specularRim: Color,
    val swatches: List<Color>,
)

data class PrismCardForgeConfig(
    val activeTab: CardFrameTab = CardFrameTab.TRACK,
    val polarity: CardPolarity = CardPolarity.PRISM_DARK,
    val finish: CardMaterialFinish = CardMaterialFinish.REFRACTED_GLASS,
    val aspectRatio: LyricCardAspectRatio = LyricCardAspectRatio.FEED_4_5,
    val showDotMatrixHeader: Boolean = false,
    val eyeComfortWarmPaper: Boolean = false,
    val showSwatchStrip: Boolean = true,
    val showCodecBadge: Boolean = true,
    val showAcousticCrest: Boolean = true,
    val showSeekbarSnapshot: Boolean = true,
    val showWaveform: Boolean = true,
    val showRomanization: Boolean = true,
    val showTimestampSpan: Boolean = true,
    val lyricAlign: CardLyricAlign = CardLyricAlign.LEFT,
    val lyricTypeStyle: CardLyricTypeStyle = CardLyricTypeStyle.EDITORIAL,
)

data class PrismCardContent(
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUrl: String? = null,
    val codecBadge: String? = null,
    val lufs: Float? = null,
    val bitPerfect: Boolean = false,
    val mixerRateHz: Int = 48_000,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val seekbarStyle: PrismSeekbarStyle = PrismSeekbarStyle.ANDROID_18_M3E,
    val lyricLines: List<LyricLine> = emptyList(),
    val plainLyrics: String? = null,
    val initialSelectedLines: List<String> = emptyList(),
)

/**
 * Pure JVM-testable contrast, typography-fitting, FileProvider & telemetry math
 * powering both Track Frame and Lyric Frame exports.
 */
object PrismCardForgeMath {

    fun fileProviderAuthority(packageName: String): String = "$packageName.fileprovider"

    fun resolveCardPalette(
        polarity: CardPolarity,
        seedArgb: Int,
        eyeComfortWarm: Boolean,
    ): PrismCardPalette {
        val seedHex = "#%06X".format(seedArgb and 0xFFFFFF)
        val hue = PrismThemeEngine.hueFromHex(seedHex, 198f)
        val tone = if (polarity == CardPolarity.PRISM_LIGHT) PrismSurfaceTone.PRISM_LIGHT else PrismSurfaceTone.PRISM_DARK
        val enginePalette = PrismThemeEngine.buildPalette(
            tone = tone,
            systemIsDark = polarity == CardPolarity.PRISM_DARK,
            seedHueDeg = hue,
            tintChroma = 0.62f,
            monochrome = false,
            eyeComfortMode = if (eyeComfortWarm) EyeComfortMode.WARM else EyeComfortMode.OFF,
            dotMatrixEnabled = false,
        )
        val bgStart = enginePalette.bg
        val bgEnd = if (polarity == CardPolarity.PRISM_LIGHT) enginePalette.s2 else enginePalette.s1
        val cardFill = if (polarity == CardPolarity.PRISM_LIGHT) enginePalette.s1 else enginePalette.s2
        val safeInk = if (ContrastUtils.contrastRatio(enginePalette.ink, bgStart) >= 4.5f) {
            enginePalette.ink
        } else {
            if (polarity == CardPolarity.PRISM_LIGHT) Color(0xFF09090B) else Color(0xFFF4F4F6)
        }
        val safeMuted = if (ContrastUtils.contrastRatio(enginePalette.inkMuted, bgEnd) >= 4.5f) {
            enginePalette.inkMuted
        } else {
            safeInk.copy(alpha = 0.86f)
        }
        val swatches = listOf(
            PrismThemeEngine.hslToSrgb(hue, 0.72f, if (polarity == CardPolarity.PRISM_LIGHT) 0.44f else 0.62f),
            PrismThemeEngine.hslToSrgb((hue + 38f) % 360f, 0.62f, if (polarity == CardPolarity.PRISM_LIGHT) 0.50f else 0.66f),
            PrismThemeEngine.hslToSrgb((hue + 178f) % 360f, 0.48f, if (polarity == CardPolarity.PRISM_LIGHT) 0.42f else 0.58f),
            enginePalette.s3,
        )
        return PrismCardPalette(
            bgStart = bgStart,
            bgEnd = bgEnd,
            cardFill = cardFill,
            ink = safeInk,
            inkMuted = safeMuted,
            accentFill = enginePalette.accentFill,
            onAccent = enginePalette.onAccent,
            accentInk = enginePalette.accentInk,
            specularRim = enginePalette.specularRim,
            swatches = swatches,
        )
    }

    /**
     * Dynamically scales lyric font size so 1–6 lines never clip mid-word across 1:1, 4:5, 9:16.
     */
    fun computeFittedLyricFontSp(
        lines: List<String>,
        aspectRatio: LyricCardAspectRatio,
    ): Float {
        val count = lines.size.coerceIn(1, 6)
        val totalChars = lines.sumOf { it.length }.coerceAtLeast(1)
        val base = when (aspectRatio) {
            LyricCardAspectRatio.SQUARE_1_1 -> 28f
            LyricCardAspectRatio.FEED_4_5 -> 32f
            LyricCardAspectRatio.STORY_9_16 -> 35f
        }
        val lineFactor = when (count) {
            1 -> 1.00f
            2 -> 0.90f
            3 -> 0.80f
            4 -> 0.72f
            5 -> 0.64f
            else -> 0.57f
        }
        val lengthPenalty = when {
            totalChars > 240 -> 0.70f
            totalChars > 180 -> 0.78f
            totalChars > 120 -> 0.87f
            totalChars > 75 -> 0.94f
            else -> 1.00f
        }
        return (base * lineFactor * lengthPenalty).coerceIn(13f, 35f)
    }

    fun formatTimestamp(ms: Long): String {
        val safeSec = (ms.coerceAtLeast(0L) / 1000L)
        val m = safeSec / 60L
        val s = safeSec % 60L
        return "%02d:%02d".format(m, s)
    }

    fun formatLyricTimestampSpan(startMs: Long?, endMs: Long?): String? {
        val s = startMs?.takeIf { it > 0L } ?: return null
        val e = endMs?.takeIf { it > s }
        return if (e != null) "[${formatTimestamp(s)} – ${formatTimestamp(e)}]" else "[${formatTimestamp(s)}]"
    }

    fun clampSelectedLyricIndices(indices: Set<Int>, lineCount: Int): List<Int> =
        indices.filter { it in 0 until lineCount }.sorted().take(6)

    fun extractDisplayLines(lyricLines: List<LyricLine>, plainLyrics: String?): List<LyricLine> {
        val synced = lyricLines.filter { it.text.isNotBlank() && it.text.trim() != "♪" }
        if (synced.isNotEmpty()) return synced
        return plainLyrics.orEmpty()
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { LyricLine(timeMs = 0L, text = it) }
    }

    fun formatHardwareTruthLine(
        codecBadge: String?,
        lufs: Float?,
        bitPerfect: Boolean,
        mixerRateHz: Int,
    ): String {
        val parts = mutableListOf<String>()
        val cleanCodec = codecBadge?.trim()?.takeIf { it.isNotBlank() } ?: "OPUS • 48kHz"
        parts += cleanCodec
        if (lufs != null && lufs.isFinite()) {
            parts += "${"%.1f".format(lufs)} LUFS"
        }
        parts += if (bitPerfect) "BIT-PERFECT" else "RESAMPLED (${(mixerRateHz / 1000).coerceAtLeast(44)}kHz)"
        return parts.joinToString(" • ")
    }
}

@Composable
private fun AcousticCrestMark(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.11f
        val cy = h * 0.54f
        val radii = listOf(0.20f, 0.36f, 0.52f)
        radii.forEachIndexed { idx, frac ->
            val rx = w * frac * 0.85f
            val ry = h * frac * 0.90f
            drawArc(
                color = tint.copy(alpha = (1f - idx * 0.18f).coerceAtLeast(0.45f)),
                startAngle = 210f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(w * 0.5f - rx, cy - ry * 0.55f),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        drawCircle(color = tint, radius = w * 0.08f, center = Offset(w * 0.5f, h * 0.66f))
    }
}

@Composable
private fun PrismCardLivePreview(
    config: PrismCardForgeConfig,
    content: PrismCardContent,
    palette: PrismCardPalette,
    artworkBitmap: Bitmap?,
    selectedLines: List<LyricLine>,
    romanizedMap: Map<String, String>,
    modifier: Modifier = Modifier,
) {
    val bars = remember(content.title, content.artist) {
        generateDeterministicWaveformBars("${content.title}|${content.artist}", 36)
    }
    val progressFrac = PrismSeekbarMath.progressFraction(content.positionMs, content.durationMs)
    val startMs = selectedLines.firstOrNull()?.timeMs?.takeIf { it > 0L }
    val endMs = selectedLines.lastOrNull()?.let { l -> if (l.durationMs > 0L) l.timeMs + l.durationMs else l.timeMs }
    val timestampSpan = if (config.showTimestampSpan) PrismCardForgeMath.formatLyricTimestampSpan(startMs, endMs) else null
    val isGlass = config.finish == CardMaterialFinish.REFRACTED_GLASS

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 350.dp)
            .aspectRatio(
                ratio = config.aspectRatio.ratio,
                matchHeightConstraintsFirst = config.aspectRatio == LyricCardAspectRatio.STORY_9_16,
            )
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(colors = listOf(palette.bgStart, palette.bgEnd)))
            .then(
                if (isGlass) {
                    Modifier.border(1.dp, palette.specularRim, RoundedCornerShape(24.dp))
                } else Modifier,
            ),
    ) {
        if (config.showDotMatrixHeader) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                val step = 10.dp.toPx()
                val r = 1.dp.toPx()
                var x = step * 0.5f
                while (x < size.width) {
                    var y = step * 0.5f
                    while (y < size.height) {
                        drawCircle(palette.ink.copy(alpha = 0.08f), r, Offset(x, y))
                        y += step
                    }
                    x += step
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp)
                .then(
                    if (isGlass) {
                        Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.cardFill.copy(alpha = if (config.polarity == CardPolarity.PRISM_LIGHT) 0.58f else 0.52f))
                            .padding(14.dp)
                    } else Modifier,
                ),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: crest + optional codec/timestamp pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (config.activeTab == CardFrameTab.TRACK && config.showCodecBadge) {
                    val pillText = PrismCardForgeMath.formatHardwareTruthLine(
                        codecBadge = content.codecBadge,
                        lufs = content.lufs,
                        bitPerfect = content.bitPerfect,
                        mixerRateHz = content.mixerRateHz,
                    )
                    Surface(shape = CircleShape, color = palette.accentFill.copy(alpha = 0.16f)) {
                        Text(
                            text = pillText,
                            style = TabularNumericStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                            color = palette.accentInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                } else if (config.activeTab == CardFrameTab.LYRIC && timestampSpan != null) {
                    Text(
                        text = timestampSpan,
                        style = TabularNumericStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = palette.accentInk,
                    )
                } else {
                    Spacer(Modifier.width(8.dp))
                }
                if (config.showAcousticCrest) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        AcousticCrestMark(tint = palette.accentInk, modifier = Modifier.size(16.dp))
                        Text(
                            text = "LastXWave",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.4.sp),
                            color = palette.ink,
                        )
                    }
                }
            }

            if (config.activeTab == CardFrameTab.TRACK) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (config.aspectRatio == LyricCardAspectRatio.SQUARE_1_1) 128.dp else 150.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(palette.cardFill),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (artworkBitmap != null && !artworkBitmap.isRecycled) {
                            Image(
                                bitmap = artworkBitmap.asImageBitmap(),
                                contentDescription = content.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = palette.accentInk, modifier = Modifier.size(46.dp))
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = content.title.ifBlank { "Untitled Spin" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        val sub = if (!content.album.isNullOrBlank()) "${content.artist} • ${content.album}" else content.artist
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                // Lyric Frame body
                val lyricTexts = selectedLines.map { it.text }.ifEmpty { listOf("Select 1 to 6 lines below") }
                val fittedSp = PrismCardForgeMath.computeFittedLyricFontSp(lyricTexts, config.aspectRatio) * 0.56f
                val fontFam = when (config.lyricTypeStyle) {
                    CardLyricTypeStyle.MONO -> FontFamily.Monospace
                    CardLyricTypeStyle.EDITORIAL -> FontFamily.Serif
                    CardLyricTypeStyle.BOLD -> FontFamily.SansSerif
                }
                val fw = if (config.lyricTypeStyle == CardLyricTypeStyle.BOLD) FontWeight.Black else FontWeight.SemiBold
                val align = if (config.lyricAlign == CardLyricAlign.CENTER) TextAlign.Center else TextAlign.Start

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = if (config.lyricAlign == CardLyricAlign.CENTER) Alignment.CenterHorizontally else Alignment.Start,
                ) {
                    lyricTexts.take(6).forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = fontFam,
                                fontWeight = fw,
                                fontSize = fittedSp.coerceIn(10.5f, 17f).sp,
                                lineHeight = (fittedSp.coerceIn(10.5f, 17f) * 1.28f).sp,
                            ),
                            color = palette.ink,
                            textAlign = align,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        val rom = if (config.showRomanization) romanizedMap[line.trim()] else null
                        if (!rom.isNullOrBlank()) {
                            Text(
                                text = rom,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 10.sp,
                                ),
                                color = palette.inkMuted,
                                textAlign = align,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            // Bottom footer: seekbar/waveform (Track) or track header (Lyric) + swatch strip
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (config.activeTab == CardFrameTab.TRACK && config.showSeekbarSnapshot) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                            val cy = size.height * 0.5f
                            val w = size.width
                            val px = w * progressFrac.coerceIn(0f, 1f)
                            drawLine(palette.inkMuted.copy(alpha = 0.28f), Offset(0f, cy), Offset(w, cy), 3.dp.toPx(), StrokeCap.Round)
                            if (content.seekbarStyle == PrismSeekbarStyle.ANDROID_18_M3E && px > 4f) {
                                val p = androidx.compose.ui.graphics.Path()
                                p.moveTo(0f, cy)
                                var x = 0f
                                while (x <= px) {
                                    val y = cy + sin(x * 0.16f) * 2.4.dp.toPx()
                                    p.lineTo(x, y)
                                    x += 3f
                                }
                                drawPath(p, palette.accentInk, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                            } else if (content.seekbarStyle == PrismSeekbarStyle.NOTHING_OS_5) {
                                val count = 24
                                for (i in 0 until count) {
                                    val cx = (i / (count - 1f)) * w
                                    drawCircle(
                                        color = if (cx <= px) palette.accentInk else palette.inkMuted.copy(alpha = 0.25f),
                                        radius = 1.6.dp.toPx(),
                                        center = Offset(cx, cy),
                                    )
                                }
                            } else {
                                drawLine(palette.accentInk, Offset(0f, cy), Offset(px, cy), 3.dp.toPx(), StrokeCap.Round)
                            }
                            drawCircle(palette.accentInk, 4.dp.toPx(), Offset(px.coerceIn(4f, w - 4f), cy))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(PrismCardForgeMath.formatTimestamp(content.positionMs), style = TabularNumericStyle.copy(fontSize = 8.sp), color = palette.inkMuted)
                            Text(PrismCardForgeMath.formatTimestamp(content.durationMs), style = TabularNumericStyle.copy(fontSize = 8.sp), color = palette.inkMuted)
                        }
                    }
                } else if (config.activeTab == CardFrameTab.TRACK && config.showWaveform) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(18.dp)) {
                        val gap = size.width / bars.size
                        bars.forEachIndexed { idx, amp ->
                            val bh = size.height * amp
                            drawRoundRect(
                                color = if (idx < bars.size * progressFrac) palette.accentInk else palette.inkMuted.copy(alpha = 0.35f),
                                topLeft = Offset(idx * gap + gap * 0.2f, (size.height - bh) * 0.5f),
                                size = Size(gap * 0.55f, bh),
                                cornerRadius = CornerRadius(4f, 4f),
                            )
                        }
                    }
                }

                if (config.activeTab == CardFrameTab.LYRIC) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(palette.cardFill),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (artworkBitmap != null && !artworkBitmap.isRecycled) {
                                Image(artworkBitmap.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Icon(Icons.Filled.MusicNote, null, tint = palette.accentInk, modifier = Modifier.size(16.dp))
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(content.title.ifBlank { "Untitled Spin" }, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(content.artist, style = MaterialTheme.typography.labelSmall, color = palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (config.showSwatchStrip) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        palette.swatches.forEach { sw ->
                            Box(modifier = Modifier.weight(1f).height(5.dp).clip(CircleShape).background(sw))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Offscreen high-DPI sRGB PNG renderer (`1440×1440`, `1440×1800`, `1080×1920`).
 */
suspend fun renderPrismCardBitmap(
    config: PrismCardForgeConfig,
    content: PrismCardContent,
    palette: PrismCardPalette,
    artworkBitmap: Bitmap?,
    selectedLines: List<LyricLine>,
    romanizedMap: Map<String, String>,
): Bitmap = withContext(Dispatchers.Default) {
    val w = config.aspectRatio.exportWidth
    val h = config.aspectRatio.exportHeight
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888, true, ColorSpace.get(ColorSpace.Named.SRGB))
    val canvas = AndroidCanvas(bmp)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), palette.bgStart.toArgb(), palette.bgEnd.toArgb(), Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    // Anti-banding luminance micro-grain (2% subtle deterministic dots)
    val grainPaint = Paint().apply { color = palette.ink.copy(alpha = 0.025f).toArgb() }
    var gx = 24f
    while (gx < w) {
        var gy = 24f
        while (gy < h) {
            if (((gx.toInt() * 31 + gy.toInt() * 17) and 7) == 0) {
                canvas.drawCircle(gx, gy, 1.4f, grainPaint)
            }
            gy += 48f
        }
        gx += 48f
    }

    val pad = (w * 0.075f)
    val innerRect = RectF(pad, pad, w - pad, h - pad)
    if (config.finish == CardMaterialFinish.REFRACTED_GLASS) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardFill.copy(alpha = 0.56f).toArgb()
        }
        canvas.drawRoundRect(innerRect, 64f, 64f, fillPaint)
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = palette.specularRim.toArgb()
        }
        canvas.drawRoundRect(innerRect, 64f, 64f, rimPaint)
    }

    val innerPad = pad + 48f
    val contentW = (w - innerPad * 2f).toInt().coerceAtLeast(100)

    if (config.showDotMatrixHeader) {
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.ink.copy(alpha = 0.08f).toArgb() }
        var dx = pad + 24f
        while (dx < w - pad - 24f) {
            var dy = pad + 24f
            while (dy < pad + 170f) {
                canvas.drawCircle(dx, dy, 3.2f, dotPaint)
                dy += 34f
            }
            dx += 34f
        }
    }

    // Header: Non-X Acoustic Crest + LastXWave
    val textInk = palette.ink.toArgb()
    val mutedInk = palette.inkMuted.toArgb()
    val accentInk = palette.accentInk.toArgb()

    if (config.showAcousticCrest) {
        val crestPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
            color = accentInk
        }
        val cx = w - innerPad - 220f
        val cy = innerPad + 28f
        listOf(16f, 28f, 40f).forEach { r ->
            canvas.drawArc(RectF(cx - r, cy - r * 0.6f, cx + r, cy + r * 1.4f), 210f, 120f, false, crestPaint)
        }
        canvas.drawCircle(cx, cy + 16f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentInk })
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textInk
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("LastXWave", cx + 48f, cy + 14f, brandPaint)
    }

    if (config.activeTab == CardFrameTab.TRACK) {
        if (config.showCodecBadge) {
            val pill = PrismCardForgeMath.formatHardwareTruthLine(content.codecBadge, content.lufs, content.bitPerfect, content.mixerRateHz)
            val pillPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentInk
                textSize = 26f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            canvas.drawText(pill, innerPad, innerPad + 40f, pillPaint)
        }
        val artSize = (w * 0.56f)
        val artLeft = (w - artSize) * 0.5f
        val artTop = h * 0.20f
        val artRect = RectF(artLeft, artTop, artLeft + artSize, artTop + artSize)
        val clipPath = Path().apply { addRoundRect(artRect, 56f, 56f, Path.Direction.CW) }
        val safeArt = toSoftwareArgb8888(artworkBitmap)
        if (safeArt != null) {
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(safeArt, null, artRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
        } else {
            canvas.drawPath(clipPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardFill.toArgb() })
        }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textInk
            textSize = 62f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titleLayout = StaticLayout.Builder.obtain(content.title.ifBlank { "Untitled Spin" }, 0, content.title.ifBlank { "Untitled Spin" }.length, titlePaint, contentW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(innerPad, artTop + artSize + 64f)
        titleLayout.draw(canvas)
        canvas.restore()

        val sub = if (!content.album.isNullOrBlank()) "${content.artist} • ${content.album}" else content.artist
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 36f
        }
        val subLayout = StaticLayout.Builder.obtain(sub, 0, sub.length, subPaint, contentW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(1)
            .build()
        canvas.save()
        canvas.translate(innerPad, artTop + artSize + 64f + titleLayout.height + 16f)
        subLayout.draw(canvas)
        canvas.restore()

        val seekY = h - innerPad - (if (config.showSwatchStrip) 110f else 64f)
        if (config.showSeekbarSnapshot) {
            val frac = PrismSeekbarMath.progressFraction(content.positionMs, content.durationMs)
            val trackP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.inkMuted.copy(alpha = 0.28f).toArgb(); strokeWidth = 10f; strokeCap = Paint.Cap.ROUND }
            val activeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentInk; strokeWidth = 10f; strokeCap = Paint.Cap.ROUND }
            canvas.drawLine(innerPad, seekY, w - innerPad, seekY, trackP)
            val px = innerPad + contentW * frac
            canvas.drawLine(innerPad, seekY, px, seekY, activeP)
            canvas.drawCircle(px, seekY, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentInk })
            val timePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedInk; textSize = 26f; typeface = Typeface.MONOSPACE }
            canvas.drawText(PrismCardForgeMath.formatTimestamp(content.positionMs), innerPad, seekY + 40f, timePaint)
            val durStr = PrismCardForgeMath.formatTimestamp(content.durationMs)
            canvas.drawText(durStr, w - innerPad - timePaint.measureText(durStr), seekY + 40f, timePaint)
        }
    } else {
        val linesToDraw = selectedLines.map { it.text }.ifEmpty { listOf("Select 1 to 6 lines") }.take(6)
        val startMs = selectedLines.firstOrNull()?.timeMs?.takeIf { it > 0L }
        val endMs = selectedLines.lastOrNull()?.let { if (it.durationMs > 0L) it.timeMs + it.durationMs else it.timeMs }
        val span = if (config.showTimestampSpan) PrismCardForgeMath.formatLyricTimestampSpan(startMs, endMs) else null
        if (span != null) {
            val spPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = accentInk; textSize = 30f; typeface = Typeface.MONOSPACE }
            canvas.drawText(span, innerPad, innerPad + 40f, spPaint)
        }

        val fontPx = PrismCardForgeMath.computeFittedLyricFontSp(linesToDraw, config.aspectRatio) * 2.25f
        val tf = when (config.lyricTypeStyle) {
            CardLyricTypeStyle.MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            CardLyricTypeStyle.EDITORIAL -> Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            CardLyricTypeStyle.BOLD -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textInk; textSize = fontPx; typeface = tf }
        val romPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedInk; textSize = fontPx * 0.56f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC) }
        val layoutAlign = if (config.lyricAlign == CardLyricAlign.CENTER) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL

        var cursorY = h * 0.22f
        val maxBodyY = h - innerPad - 210f
        linesToDraw.forEach { text ->
            if (cursorY >= maxBodyY) return@forEach
            val sl = StaticLayout.Builder.obtain(text, 0, text.length, linePaint, contentW).setAlignment(layoutAlign).build()
            canvas.save(); canvas.translate(innerPad, cursorY); sl.draw(canvas); canvas.restore()
            cursorY += sl.height + 10f
            val rom = if (config.showRomanization) romanizedMap[text.trim()] else null
            if (!rom.isNullOrBlank() && cursorY < maxBodyY) {
                val rsl = StaticLayout.Builder.obtain(rom, 0, rom.length, romPaint, contentW).setAlignment(layoutAlign).build()
                canvas.save(); canvas.translate(innerPad, cursorY); rsl.draw(canvas); canvas.restore()
                cursorY += rsl.height + 14f
            }
            cursorY += 16f
        }

        // Compact header at bottom cleanly separated from lyric body
        val headerY = h - innerPad - 150f
        val thumbSize = 96f
        val thumbRect = RectF(innerPad, headerY, innerPad + thumbSize, headerY + thumbSize)
        val safeArt = toSoftwareArgb8888(artworkBitmap)
        if (safeArt != null) {
            val clipP = Path().apply { addRoundRect(thumbRect, 22f, 22f, Path.Direction.CW) }
            canvas.save(); canvas.clipPath(clipP); canvas.drawBitmap(safeArt, null, thumbRect, Paint(Paint.ANTI_ALIAS_FLAG)); canvas.restore()
        }
        val tPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = textInk; textSize = 36f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val aPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedInk; textSize = 28f }
        canvas.drawText(content.title.ifBlank { "Untitled Spin" }, innerPad + thumbSize + 24f, headerY + 42f, tPaint)
        canvas.drawText(content.artist, innerPad + thumbSize + 24f, headerY + 80f, aPaint)
    }

    if (config.showSwatchStrip) {
        val swY = h - innerPad - 18f
        val gap = 14f
        val swW = (contentW - gap * (palette.swatches.size - 1)) / palette.swatches.size
        palette.swatches.forEachIndexed { idx, sw ->
            val left = innerPad + idx * (swW + gap)
            canvas.drawRoundRect(RectF(left, swY, left + swW, swY + 14f), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sw.toArgb() })
        }
    }
    bmp
}

private fun writeCardToShareCache(context: Context, bitmap: Bitmap): File? = runCatching {
    val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
    val file = File(dir, "lastxwave_card_${System.currentTimeMillis()}.png")
    file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
    file
}.getOrNull()

private fun shareCardPng(context: Context, bitmap: Bitmap, caption: String) {
    val file = writeCardToShareCache(context, bitmap) ?: return
    val uri = FileProvider.getUriForFile(context, PrismCardForgeMath.fileProviderAuthority(context.packageName), file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, caption)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val _ = runCatching { context.startActivity(Intent.createChooser(intent, "Share Prism Card")) }
}

private fun copyCardPngToClipboard(context: Context, bitmap: Bitmap): Boolean = runCatching {
    val file = writeCardToShareCache(context, bitmap) ?: return@runCatching false
    val uri = FileProvider.getUriForFile(context, PrismCardForgeMath.fileProviderAuthority(context.packageName), file)
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return@runCatching false
    cm.setPrimaryClip(ClipData.newUri(context.contentResolver, "LastXWave Prism Card", uri))
    true
}.getOrDefault(false)

private fun saveCardPngToPictures(context: Context, bitmap: Bitmap): Boolean = runCatching {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "LastXWave_Card_${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LastXWave")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
    context.contentResolver.openOutputStream(uri)?.use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
    values.clear()
    values.put(MediaStore.Images.Media.IS_PENDING, 0)
    context.contentResolver.update(uri, values, null, null)
    true
}.getOrDefault(false)

@Composable
fun PrismCardForgeSheet(
    content: PrismCardContent,
    initialTab: CardFrameTab = CardFrameTab.TRACK,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val isAppDark = LocalIsDarkTheme.current
    var config by remember {
        mutableStateOf(
            PrismCardForgeConfig(
                activeTab = initialTab,
                polarity = if (isAppDark) CardPolarity.PRISM_DARK else CardPolarity.PRISM_LIGHT,
            ),
        )
    }
    var loadedArtwork by remember { mutableStateOf<Bitmap?>(null) }
    var isExporting by remember { mutableStateOf(false) }

    LaunchedEffect(content.artworkUrl) {
        val url = content.artworkUrl
        if (!url.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val req = ImageRequest.Builder(context)
                        .data(url)
                        .size(1024)
                        .allowHardware(false)
                        .build()
                    val result = context.imageLoader.execute(req)
                    toSoftwareArgb8888((result as? SuccessResult)?.image?.toBitmap())
                }.getOrNull()?.let { loadedArtwork = it }
            }
        }
    }

    val displayLines = remember(content.lyricLines, content.plainLyrics) {
        PrismCardForgeMath.extractDisplayLines(content.lyricLines, content.plainLyrics)
    }
    val romanizedMap = remember(displayLines) {
        OfflineRomanizer.precomputeBatch(displayLines.map { it.text })
    }
    var selectedIndices by remember(displayLines, content.initialSelectedLines) {
        val pre = if (content.initialSelectedLines.isNotEmpty()) {
            displayLines.mapIndexedNotNull { idx, l -> if (l.text in content.initialSelectedLines) idx else null }.take(6).toSet()
        } else {
            displayLines.indices.take(minOf(4, displayLines.size)).toSet()
        }
        mutableStateOf(pre)
    }
    val selectedLines = remember(displayLines, selectedIndices) {
        PrismCardForgeMath.clampSelectedLyricIndices(selectedIndices, displayLines.size).map { displayLines[it] }
    }

    val seedArgb = MaterialTheme.colorScheme.primary.toClampedSrgb().toArgb()
    val palette = remember(config.polarity, seedArgb, config.eyeComfortWarmPaper) {
        PrismCardForgeMath.resolveCardPalette(config.polarity, seedArgb, config.eyeComfortWarmPaper)
    }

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
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(if (config.activeTab == CardFrameTab.TRACK) Icons.Filled.GraphicEq else Icons.Filled.FormatQuote, null, tint = MaterialTheme.colorScheme.primary)
                    Text("PrismCardForge", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CardFrameTab.entries.forEach { tab ->
                        FilterChip(
                            selected = config.activeTab == tab,
                            onClick = { config = config.copy(activeTab = tab) },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PrismCardLivePreview(
                    config = config,
                    content = content,
                    palette = palette,
                    artworkBitmap = loadedArtwork,
                    selectedLines = selectedLines,
                    romanizedMap = romanizedMap,
                )
            }

            // Export actions in ergonomic bottom-third reach
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !isExporting,
                    onClick = {
                        isExporting = true
                        scope.launch {
                            val bmp = renderPrismCardBitmap(config, content, palette, loadedArtwork, selectedLines, romanizedMap)
                            withContext(Dispatchers.IO) {
                                shareCardPng(context, bmp, "${content.title} — ${content.artist} • LastXWave")
                            }
                            isExporting = false
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Share, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share PNG")
                }
                OutlinedButton(
                    enabled = !isExporting,
                    onClick = {
                        isExporting = true
                        scope.launch {
                            val bmp = renderPrismCardBitmap(config, content, palette, loadedArtwork, selectedLines, romanizedMap)
                            val ok = withContext(Dispatchers.IO) { saveCardPngToPictures(context, bmp) }
                    Toast.makeText(context, if (ok) "Stashed to Pictures/LastXWave" else "Stash failed", Toast.LENGTH_SHORT).show()
                    isExporting = false
                }
            },
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Filled.Download, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Stash PNG")
                }
                OutlinedButton(
                    enabled = !isExporting,
                    onClick = {
                        isExporting = true
                        scope.launch {
                            val bmp = renderPrismCardBitmap(config, content, palette, loadedArtwork, selectedLines, romanizedMap)
                            val ok = withContext(Dispatchers.IO) { copyCardPngToClipboard(context, bmp) }
                            Toast.makeText(context, if (ok) "PNG copied to clipboard" else "Copy failed", Toast.LENGTH_SHORT).show()
                            isExporting = false
                        }
                    },
                ) {
                    Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
                }
            }

            // Shared Polarity / Finish / Aspect Ratio Controls
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CardPolarity.entries.forEach { p ->
                    FilterChip(selected = config.polarity == p, onClick = { config = config.copy(polarity = p) }, label = { Text(p.label, style = MaterialTheme.typography.labelSmall) })
                }
                CardMaterialFinish.entries.forEach { f ->
                    FilterChip(selected = config.finish == f, onClick = { config = config.copy(finish = f) }, label = { Text(f.label, style = MaterialTheme.typography.labelSmall) })
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LyricCardAspectRatio.entries.forEach { ar ->
                    FilterChip(selected = config.aspectRatio == ar, onClick = { config = config.copy(aspectRatio = ar) }, label = { Text(ar.label, style = MaterialTheme.typography.labelSmall) })
                }
            }

            if (config.activeTab == CardFrameTab.LYRIC && displayLines.isNotEmpty()) {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CardLyricAlign.entries.forEach { a ->
                        FilterChip(selected = config.lyricAlign == a, onClick = { config = config.copy(lyricAlign = a) }, label = { Text(a.label, style = MaterialTheme.typography.labelSmall) })
                    }
                    CardLyricTypeStyle.entries.forEach { ts ->
                        FilterChip(selected = config.lyricTypeStyle == ts, onClick = { config = config.copy(lyricTypeStyle = ts) }, label = { Text(ts.label, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Text("Select 1–6 Lyric Lines (${selectedIndices.size}/6)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp).verticalScroll(rememberScrollState())) {
                    displayLines.forEachIndexed { idx, line ->
                        val picked = idx in selectedIndices
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (picked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedIndices = when {
                                        picked -> selectedIndices - idx
                                        selectedIndices.size < 6 -> selectedIndices + idx
                                        else -> selectedIndices
                                    }
                                },
                        ) {
                            Text(
                                text = line.text,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            // Aesthetic & Hardware-Truth Toggles
            CardToggleRow("Dot Matrix Header", config.showDotMatrixHeader) { config = config.copy(showDotMatrixHeader = it) }
            CardToggleRow("Eye-Comfort Warm Paper (art exempt)", config.eyeComfortWarmPaper) { config = config.copy(eyeComfortWarmPaper = it) }
            CardToggleRow("OKLCH Swatch Strip", config.showSwatchStrip) { config = config.copy(showSwatchStrip = it) }
            CardToggleRow("Acoustic Crest Stamp", config.showAcousticCrest) { config = config.copy(showAcousticCrest = it) }
            if (config.activeTab == CardFrameTab.TRACK) {
                CardToggleRow("Hardware-Truth Codec Pill", config.showCodecBadge) { config = config.copy(showCodecBadge = it) }
                CardToggleRow("9-OS Seekbar Snapshot", config.showSeekbarSnapshot) { config = config.copy(showSeekbarSnapshot = it) }
            } else {
                CardToggleRow("Schwa-Fixed Romanization", config.showRomanization) { config = config.copy(showRomanization = it) }
                CardToggleRow("Timestamp Span [mm:ss]", config.showTimestampSpan) { config = config.copy(showTimestampSpan = it) }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun CardToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
