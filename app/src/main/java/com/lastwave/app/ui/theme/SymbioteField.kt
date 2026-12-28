// Native Jetpack Compose port of Symbiote (https://github.com/vishalx0707/symbiote) — Copyright (c) 2026 Vishal Kaithoju — MIT License

package com.lastwave.app.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class SymbioteField(
    val widthDp: Float,
    val heightDp: Float,
    val originX: Float,
    val originY: Float,
) {
    val isMobile = widthDp < 768f
    val far = hypot(max(originX, widthDp - originX), max(originY, heightDp - originY))
    val scale = min(if (isMobile) min(widthDp, heightDp) / 530f else 1.55f, far / 1110f)

    val armCount = if (isMobile) 36 else 54
    val segments = if (isMobile) 160 else 352
    val trunkSteps = if (isMobile) 26 else 48
    val forkSteps = if (isMobile) 12 else 22
    val rootSteps = if (isMobile) 6 else 12

    private val maxPoints = maxOf(segments + 1, rootSteps + trunkSteps + 2, forkSteps + 2)
    private val px = FloatArray(maxPoints)
    private val py = FloatArray(maxPoints)
    private val pr = FloatArray(maxPoints)
    private val pPhase = FloatArray(maxPoints)
    private val nx = FloatArray(maxPoints)
    private val ny = FloatArray(maxPoints)
    private val pLight = FloatArray(maxPoints)
    private val pGlint = FloatArray(maxPoints)

    private val ribbonPath = Path()

    private fun ribbon(
        scope: DrawScope,
        count: Int,
        density: Float,
        color: Color,
        offset: Float,
        closed: Boolean,
        widthFn: (Int) -> Float,
    ) {
        ribbonPath.reset()
        for (idx in 0..count) {
            val half = widthFn(idx) * 0.5f
            val d = pr[idx] * (offset + half) * density
            val vx = (px[idx] + nx[idx] * d) * density
            val vy = (py[idx] + ny[idx] * d) * density
            if (idx == 0) ribbonPath.moveTo(vx, vy) else ribbonPath.lineTo(vx, vy)
        }
        for (idx in count downTo 0) {
            val half = widthFn(idx) * 0.5f
            val d = pr[idx] * (offset - half) * density
            val vx = (px[idx] + nx[idx] * d) * density
            val vy = (py[idx] + ny[idx] * d) * density
            ribbonPath.lineTo(vx, vy)
        }
        if (closed) ribbonPath.close()
        scope.drawPath(ribbonPath, color = color)
    }

    private fun coat(scope: DrawScope, count: Int, density: Float, closed: Boolean) {
        if (!closed) {
            for (pass in 0..1) {
                var prevX = px[0]
                var prevY = py[0]
                for (i in 1 until count) {
                    val nextX = px[i + 1]
                    val nextY = py[i + 1]
                    val curX = px[i]
                    val curY = py[i]
                    px[i] = (prevX + 2f * curX + nextX) * 0.25f
                    py[i] = (prevY + 2f * curY + nextY) * 0.25f
                    prevX = curX
                    prevY = curY
                }
            }
        }

        for (i in 0..count) {
            val iNext = if (i < count) i + 1 else if (closed) 0 else count
            val iPrev = if (i > 0) i - 1 else if (closed) count else 0
            val dx = px[iNext] - px[iPrev]
            val dy = py[iNext] - py[iPrev]
            val len = hypot(dx, dy).coerceAtLeast(0.001f)
            val unx = -dy / len
            val uny = dx / len
            nx[i] = unx
            ny[i] = uny

            val facing = 0.55f * unx + 0.83f * uny
            val phase = pPhase[i]
            val light = smoothStep(0.57f + 0.48f * facing + 0.34f * sin(phase))
            val glint = smoothStep(2.8f * (light - 0.67f) + 0.27f * cos(1.7f * phase))
            pLight[i] = light
            pGlint[i] = glint
        }

        // 9-Pass Wet Ribbon Render Engine
        val cShadowOuter = Color(0x1400091A)
        val cShadowInner = Color(0x1A00091A)
        val cObsidianBody = Color(0xFF040508)
        val cDeepSlate = Color(0xFF11151D)
        val cMidSteel = Color(0xFF28313E)
        val cSpecularBand = Color(0xFF627589)
        val cRazorWet = Color(0xFFC1D4E5)
        val cBounceEdge = Color(0xFF1B232E)
        val cBackRimGlint = Color(0xFF8E9BAE)

        scope.translate(top = 2f * density) {
            ribbon(this, count, density, cShadowOuter, 0f, closed) { 1.20f }
            ribbon(this, count, density, cShadowInner, 0f, closed) { 1.07f }
        }

        ribbon(scope, count, density, cObsidianBody, 0f, closed) { 1.00f }
        ribbon(scope, count, density, cDeepSlate, -0.29f, closed) { idx -> 0.31f * pLight[idx] }
        ribbon(scope, count, density, cMidSteel, -0.44f, closed) { idx -> 0.16f * pLight[idx] }
        ribbon(scope, count, density, cSpecularBand, -0.49f, closed) { idx -> 0.07f * pGlint[idx] }
        ribbon(scope, count, density, cRazorWet, -0.51f, closed) { idx -> 0.026f * pGlint[idx] * pGlint[idx] }
        ribbon(scope, count, density, cBounceEdge, 0.69f, closed) { idx -> 0.14f * (1f - 0.8f * pLight[idx]) }
        ribbon(scope, count, density, cBackRimGlint, 0.70f, closed) { idx -> 0.032f * smoothStep(0.75f - pLight[idx] + 0.32f * cos(pPhase[idx])) }
    }

    private fun trail(distance: Float): Offset {
        val u = (distance / scale).coerceIn(0f, 1000f)
        val x = originX + 0.42f * u * sin(u * 0.017f)
        val y = originY + 0.38f * u * cos(u * 0.013f)
        return Offset(x, y)
    }

    companion object {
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
            val instance = SymbioteField(widthDp, heightDp, originX, originY)
            instance.render(drawScope, t, spreading, density, Path()) {}
        }
    }

    fun render(
        scope: DrawScope,
        t: Float,
        spreading: Boolean,
        density: Float,
        outBoundaryPath: Path,
        onDrawClippedSnapshot: () -> Unit,
    ) {
        val progress = if (spreading) t else (1f - t)
        val pulse = sin(PI.toFloat() * progress)
        val strength = scale * smoothStep(progress * 3.8f) * smoothStep((1f - progress) * 4.4f)
        val radius = (far + 8f) * (0.62f * progress + 0.38f * smoothStep(progress))
        val wave = progress * 7.5f

        buildBoundaryPath(originX, originY, widthDp, heightDp, progress, outBoundaryPath, density)

        for (i in 0..segments) {
            val a = (i.toFloat() / segments.toFloat()) * TAU
            val r = radius + (44f * sin(5f * a + wave * 0.4f) + 33f * cos(9f * a - wave * 0.36f) + 20f * sin(16f * a + wave * 0.7f) + 8f * cos(29f * a - wave) + 4f * sin(43f * a + wave)) * strength
            px[i] = originX + r * cos(a)
            py[i] = originY + r * sin(a)
            pr[i] = strength * (11f + 4f * sin(23f * a + wave) + 3f * cos(7f * a - wave))
            pPhase[i] = 5f * a + wave
        }

        onDrawClippedSnapshot()

        if (strength < 0.01f) return

        coat(scope, segments, density, closed = true)

        for (i in 0 until armCount) {
            val angle = (TAU * (i + 0.31f * sin(i * 31.0f))) / armCount.toFloat()
            val seed = 3.71f * i
            val length = (153.0f + 80.0f * sin(8.6f * i) + 46.0f * cos(i * 17.0f)) * scale
            val thickness = (20.0f + 8.0f * cos(5.6f * i) + 5.0f * sin(i * 7.8f)) * scale
            val speed = 17.0f + 4.0f * sin(i * 7.0f)

            val cycle = progress * speed + seed
            val grip = smoothStep(0.5f + 0.5f * sin(cycle))
            val pull = if (spreading) 1f else 0.88f + 0.34f * smoothStep(0.45f + 0.65f * sin(cycle - 1f))
            val reach = length * strength * pull

            val endPoint = trail(radius + reach)

            val isOutside = endPoint.x < -90f * scale || endPoint.x > widthDp + 90f * scale ||
                endPoint.y < -90f * scale || endPoint.y > heightDp + 90f * scale
            if (isOutside) continue

            // Forked filaments pass
            val forks = if (length > (if (isMobile) 205f else 140f)) 2 else 1
            for (j in 1..forks) {
                val forkOrigin = if (j == 1) 0.53f else 0.25f
                val sign = if (j % 2 != 0) 1f else -1f
                val split = seed + j * 2f + wave * 1.43f
                val span = 0.53f + 0.2f * sin(split)

                for (idx in 0..forkSteps) {
                    val u = idx.toFloat() / forkSteps.toFloat()
                    val fDist = radius + reach * (forkOrigin + (1f - forkOrigin) * u)
                    val fPoint = trail(fDist)
                    val sideOffset = sign * span * 24f * scale * sin(u * PI.toFloat())
                    px[idx] = fPoint.x + sideOffset * cos(angle + PI.toFloat() / 2f)
                    py[idx] = fPoint.y + sideOffset * sin(angle + PI.toFloat() / 2f)
                    pr[idx] = thickness * (if (j == 1) 0.16f else 0.25f) * (1f - u).pow(1.25f)
                    pPhase[idx] = split + u * 3f
                }
                coat(scope, forkSteps, density, closed = false)
            }

            // Submerged root & trunk pass
            var ptr = 0
            for (step in rootSteps downTo 1) {
                val v = step.toFloat() / rootSteps.toFloat()
                val rDist = radius - 58f * strength * v
                val rPoint = trail(rDist)
                px[ptr] = rPoint.x
                py[ptr] = rPoint.y
                pr[ptr] = thickness * (1f - smoothStep(v))
                pPhase[ptr] = seed + v
                ptr++
            }

            for (step in 0..trunkSteps) {
                val u = step.toFloat() / trunkSteps.toFloat()
                val tDist = radius + reach * u
                val tPoint = trail(tDist)
                val taper = 0.72f * (1f - u).pow(2f) + 0.28f * (1f - u) + 0.08f
                val bulge = sin(u * PI.toFloat() * 3f) * 0.12f
                val tip = 0.11f * grip * smoothStep((u - 0.84f) * 9f)
                px[ptr] = tPoint.x
                py[ptr] = tPoint.y
                pr[ptr] = thickness * (taper * (1f + bulge) + tip) * sqrt(clamp01((1f - u) * 18f))
                pPhase[ptr] = seed + u * 4f
                ptr++
            }
            coat(scope, ptr - 1, density, closed = false)
        }
    }
}
