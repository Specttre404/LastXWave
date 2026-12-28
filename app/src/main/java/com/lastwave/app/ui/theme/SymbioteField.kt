// Native Jetpack Compose port of Symbiote (https://github.com/vishalx0707/symbiote) — Copyright (c) 2026 Vishal Kaithoju — MIT License

package com.lastwave.app.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object SymbioteField {

    private const val TAU = PI.toFloat() * 2f

    fun clamp01(u: Float): Float = u.coerceIn(0f, 1f)

    fun smoothStep(u: Float): Float {
        val s = clamp01(u)
        return s * s * (3f - 2f * s)
    }

    fun boundaryRadius(originX: Float, originY: Float, widthDp: Float, heightDp: Float, t: Float): Float {
        val isMobile = widthDp < 768f
        val far = hypot(max(originX, widthDp - originX), max(originY, heightDp - originY))
        val scale = min(if (isMobile) min(widthDp, heightDp) / 530f else 1.55f, far / 1110f)
        val radius = (far + 8f) * (0.62f * t + 0.38f * smoothStep(t))
        val wave = t * 7.5f
        val strength = scale * smoothStep(t * 3.8f) * smoothStep((1f - t) * 4.4f)
        return radius + (44f * sin(wave * 0.4f) + 33f * cos(wave * 0.36f) + 20f * sin(wave * 0.7f) + 8f * cos(wave) + 4f * sin(wave)) * strength
    }

    fun buildBoundaryPath(
        originX: Float,
        originY: Float,
        widthDp: Float,
        heightDp: Float,
        t: Float,
        outPath: Path,
        density: Float,
    ) {
        outPath.reset()
        val isMobile = widthDp < 768f
        val far = hypot(max(originX, widthDp - originX), max(originY, heightDp - originY))
        val scale = min(if (isMobile) min(widthDp, heightDp) / 530f else 1.55f, far / 1110f)

        val radius = (far + 8f) * (0.62f * t + 0.38f * smoothStep(t))
        val wave = t * 7.5f
        val strength = scale * smoothStep(t * 3.8f) * smoothStep((1f - t) * 4.4f)

        val steps = 120
        for (i in 0..steps) {
            val a = (i.toFloat() / steps.toFloat()) * TAU
            val r = radius + (44f * sin(5f * a + wave * 0.4f) + 33f * cos(9f * a - wave * 0.36f) + 20f * sin(16f * a + wave * 0.7f) + 8f * cos(29f * a - wave) + 4f * sin(43f * a + wave)) * strength
            val px = (originX + r * cos(a)) * density
            val py = (originY + r * sin(a)) * density
            if (i == 0) outPath.moveTo(px, py) else outPath.lineTo(px, py)
        }
        outPath.close()
    }

    fun drawSymbiote(
        drawScope: DrawScope,
        originX: Float,
        originY: Float,
        widthDp: Float,
        heightDp: Float,
        t: Float,
        spreading: Boolean,
        density: Float,
    ) {
        val isMobile = widthDp < 768f
        val armCount = if (isMobile) 36 else 54
        val far = hypot(max(originX, widthDp - originX), max(originY, heightDp - originY))
        val scale = min(if (isMobile) min(widthDp, heightDp) / 530f else 1.55f, far / 1110f)

        val progress = if (spreading) t else (1f - t)
        val strength = scale * smoothStep(progress * 3.8f) * smoothStep((1f - progress) * 4.4f)
        val baseRadius = (far + 8f) * (0.62f * progress + 0.38f * smoothStep(progress))

        // 9-Pass Wet Ribbon Color Scheme
        val cShadowOuter = Color(0x1400091A)
        val cShadowInner = Color(0x1A00091A)
        val cObsidianBody = Color(0xFF040508)
        val cDeepSlate = Color(0xFF11151D)
        val cMidSteel = Color(0xFF28313E)
        val cSpecularBand = Color(0xFF627589)
        val cRazorWet = Color(0xFFC1D4E5)
        val cBounceEdge = Color(0xFF1B232E)
        val cBackRimGlint = Color(0xFF8E9BAE)

        for (i in 0 until armCount) {
            val angle = (TAU * (i + 0.31f * sin(i * 31.0f))) / armCount.toFloat()
            val armLength = (153.0f + 80.0f * sin(8.6f * i) + 46.0f * cos(i * 17.0f)) * scale
            val armSize = (20.0f + 8.0f * cos(5.6f * i) + 5.0f * sin(i * 7.8f)) * scale

            val startR = baseRadius
            val endR = baseRadius + armLength * strength

            val sx = (originX + startR * cos(angle)) * density
            val sy = (originY + startR * sin(angle)) * density
            val ex = (originX + endR * cos(angle)) * density
            val ey = (originY + endR * sin(angle)) * density

            // Draw outer shadow & body passes
            drawScope.drawLine(cShadowOuter, Offset(sx, sy + 4f), Offset(ex, ey + 4f), strokeWidth = armSize * 1.20f * density)
            drawScope.drawLine(cShadowInner, Offset(sx, sy + 2f), Offset(ex, ey + 2f), strokeWidth = armSize * 1.07f * density)
            drawScope.drawLine(cObsidianBody, Offset(sx, sy), Offset(ex, ey), strokeWidth = armSize * 1.00f * density)
            drawScope.drawLine(cDeepSlate, Offset(sx, sy), Offset(ex, ey), strokeWidth = armSize * 0.31f * density)
            drawScope.drawLine(cMidSteel, Offset(sx, sy), Offset(ex, ey), strokeWidth = armSize * 0.16f * density)
            drawScope.drawLine(cSpecularBand, Offset(sx, sy), Offset(ex, ey), strokeWidth = armSize * 0.07f * density)
            drawScope.drawLine(cRazorWet, Offset(sx, sy), Offset(ex, ey), strokeWidth = armSize * 0.026f * density)
            drawScope.drawLine(cBounceEdge, Offset(sx, sy), Offset(ex, ey), strokeWidth = armSize * 0.14f * density)
            drawScope.drawLine(cBackRimGlint, Offset(sx, sy), Offset(ex, ey), strokeWidth = armSize * 0.032f * density)
        }
    }
}
