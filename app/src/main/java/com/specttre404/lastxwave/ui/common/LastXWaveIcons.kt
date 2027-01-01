package com.specttre404.lastxwave.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Share
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom sculpted plush-rounded Harmonious Prism transport icons (24×24 viewport).
 * Zero legacy 2014 Material path stubs — shared identically across Full Player, MiniPlayer,
 * Lyrics controls, Notification shade, and Lockscreen controls.
 */
object LastXWaveIcons {
    val Play: ImageVector = ImageVector.Builder(
        name = "Play",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.White)) {
            // Plush soft-rounded organic triangle, optically centered
            moveTo(6.8f, 6.6f)
            curveTo(6.8f, 4.9f, 8.65f, 3.85f, 10.12f, 4.70f)
            lineTo(18.18f, 9.90f)
            curveTo(19.55f, 10.75f, 19.55f, 13.25f, 18.18f, 14.10f)
            lineTo(10.12f, 19.30f)
            curveTo(8.65f, 20.15f, 6.8f, 19.10f, 6.8f, 17.40f)
            close()
        }
    }.build()

    val Pause: ImageVector = ImageVector.Builder(
        name = "Pause",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.White)) {
            // Left stadium pill capsule (x = 5.4..9.8, y = 4.6..19.4, r = 2.2)
            moveTo(7.6f, 4.6f)
            curveTo(8.815f, 4.6f, 9.8f, 5.585f, 9.8f, 6.8f)
            lineTo(9.8f, 17.2f)
            curveTo(9.8f, 18.415f, 8.815f, 19.4f, 7.6f, 19.4f)
            curveTo(6.385f, 19.4f, 5.4f, 18.415f, 5.4f, 17.2f)
            lineTo(5.4f, 6.8f)
            curveTo(5.4f, 5.585f, 6.385f, 4.6f, 7.6f, 4.6f)
            close()
            // Right stadium pill capsule (x = 14.2..18.6, y = 4.6..19.4, r = 2.2)
            moveTo(16.4f, 4.6f)
            curveTo(17.615f, 4.6f, 18.6f, 5.585f, 18.6f, 6.8f)
            lineTo(18.6f, 17.2f)
            curveTo(18.6f, 18.415f, 17.615f, 19.4f, 16.4f, 19.4f)
            curveTo(15.185f, 19.4f, 14.2f, 18.415f, 14.2f, 17.2f)
            lineTo(14.2f, 6.8f)
            curveTo(14.2f, 5.585f, 15.185f, 4.6f, 16.4f, 4.6f)
            close()
        }
    }.build()

    val SkipPrevious: ImageVector = ImageVector.Builder(
        name = "SkipPrevious",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.White)) {
            // Rounded-cap slim pillar (x = 4.6..7.2, y = 5.4..18.6)
            moveTo(5.9f, 5.4f)
            curveTo(6.62f, 5.4f, 7.2f, 5.98f, 7.2f, 6.7f)
            lineTo(7.2f, 17.3f)
            curveTo(7.2f, 18.02f, 6.62f, 18.6f, 5.9f, 18.6f)
            curveTo(5.18f, 18.6f, 4.6f, 18.02f, 4.6f, 17.3f)
            lineTo(4.6f, 6.7f)
            curveTo(4.6f, 5.98f, 5.18f, 5.4f, 5.9f, 5.4f)
            close()
            // Plush soft-curved left-pointing triangle (x = 8.4..19.4)
            moveTo(19.4f, 7.3f)
            curveTo(19.4f, 5.8f, 17.7f, 4.9f, 16.4f, 5.7f)
            lineTo(9.2f, 10.5f)
            curveTo(8.0f, 11.3f, 8.0f, 12.7f, 9.2f, 13.5f)
            lineTo(16.4f, 18.3f)
            curveTo(17.7f, 19.1f, 19.4f, 18.2f, 19.4f, 16.7f)
            close()
        }
    }.build()

    val SkipNext: ImageVector = ImageVector.Builder(
        name = "SkipNext",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.White)) {
            // Plush soft-curved right-pointing triangle (x = 4.6..15.6)
            moveTo(4.6f, 7.3f)
            curveTo(4.6f, 5.8f, 6.3f, 4.9f, 7.6f, 5.7f)
            lineTo(14.8f, 10.5f)
            curveTo(16.0f, 11.3f, 16.0f, 12.7f, 14.8f, 13.5f)
            lineTo(7.6f, 18.3f)
            curveTo(6.3f, 19.1f, 4.6f, 18.2f, 4.6f, 16.7f)
            close()
            // Rounded-cap slim pillar (x = 16.8..19.4, y = 5.4..18.6)
            moveTo(18.1f, 5.4f)
            curveTo(18.82f, 5.4f, 19.4f, 5.98f, 19.4f, 6.7f)
            lineTo(19.4f, 17.3f)
            curveTo(19.4f, 18.02f, 18.82f, 18.6f, 18.1f, 18.6f)
            curveTo(17.38f, 18.6f, 16.8f, 18.02f, 16.8f, 17.3f)
            lineTo(16.8f, 6.7f)
            curveTo(16.8f, 5.98f, 17.38f, 5.4f, 18.1f, 5.4f)
            close()
        }
    }.build()

    val LikeFilled: ImageVector = ImageVector.Builder(
        name = "LikeFilled",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 20.6f)
            curveTo(11.4f, 20.6f, 10.8f, 20.38f, 10.35f, 19.98f)
            curveTo(5.8f, 15.95f, 2.6f, 12.78f, 2.6f, 8.75f)
            curveTo(2.6f, 5.72f, 4.92f, 3.4f, 7.82f, 3.4f)
            curveTo(9.52f, 3.4f, 11.08f, 4.22f, 12f, 5.55f)
            curveTo(12.92f, 4.22f, 14.48f, 3.4f, 16.18f, 3.4f)
            curveTo(19.08f, 3.4f, 21.4f, 5.72f, 21.4f, 8.75f)
            curveTo(21.4f, 12.78f, 18.2f, 15.95f, 13.65f, 19.98f)
            curveTo(13.2f, 20.38f, 12.6f, 20.6f, 12f, 20.6f)
            close()
        }
    }.build()

    val LikeOutline: ImageVector = ImageVector.Builder(
        name = "LikeOutline",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2.0f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(12f, 19.8f)
            curveTo(11.45f, 19.8f, 10.92f, 19.6f, 10.5f, 19.22f)
            curveTo(6.35f, 15.52f, 3.4f, 12.6f, 3.4f, 8.85f)
            curveTo(3.4f, 6.2f, 5.45f, 4.15f, 8.0f, 4.15f)
            curveTo(9.62f, 4.15f, 11.1f, 4.95f, 12f, 6.22f)
            curveTo(12.9f, 4.95f, 14.38f, 4.15f, 16.0f, 4.15f)
            curveTo(18.55f, 4.15f, 20.6f, 6.2f, 20.6f, 8.85f)
            curveTo(20.6f, 12.6f, 17.65f, 15.52f, 13.5f, 19.22f)
            curveTo(13.08f, 19.6f, 12.55f, 19.8f, 12f, 19.8f)
            close()
        }
    }.build()

    val Shuffle: ImageVector = ImageVector.Builder(
        name = "Shuffle",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2.0f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(3.6f, 16.8f)
            curveTo(7.6f, 16.8f, 9.2f, 13.6f, 12f, 11.6f)
            curveTo(14.6f, 9.7f, 16.4f, 7.2f, 19.8f, 7.2f)
            moveTo(3.6f, 7.2f)
            curveTo(7.2f, 7.2f, 8.7f, 9.3f, 10.4f, 10.7f)
            moveTo(13.7f, 13.4f)
            curveTo(15.5f, 14.9f, 17.0f, 16.8f, 19.8f, 16.8f)
            moveTo(17.6f, 4.8f)
            lineTo(20.2f, 7.2f)
            lineTo(17.6f, 9.6f)
            moveTo(17.6f, 14.4f)
            lineTo(20.2f, 16.8f)
            lineTo(17.6f, 19.2f)
        }
    }.build()

    val Repeat: ImageVector = ImageVector.Builder(
        name = "Repeat",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2.0f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(4.4f, 10.6f)
            curveTo(4.4f, 7.95f, 6.55f, 5.8f, 9.2f, 5.8f)
            lineTo(18.8f, 5.8f)
            moveTo(16.4f, 3.4f)
            lineTo(19.0f, 5.8f)
            lineTo(16.4f, 8.2f)
            moveTo(19.6f, 13.4f)
            curveTo(19.6f, 16.05f, 17.45f, 18.2f, 14.8f, 18.2f)
            lineTo(5.2f, 18.2f)
            moveTo(7.6f, 15.8f)
            lineTo(5.0f, 18.2f)
            lineTo(7.6f, 20.6f)
        }
    }.build()

    val RepeatOne: ImageVector = ImageVector.Builder(
        name = "RepeatOne",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2.0f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(4.4f, 10.6f)
            curveTo(4.4f, 7.95f, 6.55f, 5.8f, 9.2f, 5.8f)
            lineTo(18.8f, 5.8f)
            moveTo(16.4f, 3.4f)
            lineTo(19.0f, 5.8f)
            lineTo(16.4f, 8.2f)
            moveTo(19.6f, 13.4f)
            curveTo(19.6f, 16.05f, 17.45f, 18.2f, 14.8f, 18.2f)
            lineTo(5.2f, 18.2f)
            moveTo(7.6f, 15.8f)
            lineTo(5.0f, 18.2f)
            lineTo(7.6f, 20.6f)
            // Centered rounded "1" badge
            moveTo(11.1f, 10.4f)
            lineTo(12.2f, 9.5f)
            lineTo(12.2f, 14.5f)
        }
    }.build()

    val Queue: ImageVector = Icons.AutoMirrored.Rounded.QueueMusic
    val Lyrics: ImageVector = Icons.Rounded.FormatQuote
    val Equalizer: ImageVector = Icons.Rounded.GraphicEq
    val Share: ImageVector = Icons.Rounded.Share
}
