// Native Jetpack Compose port of Symbiote (https://github.com/vishalx0707/symbiote) — Copyright (c) 2026 Vishal Kaithoju — MIT License

package com.lastwave.app.ui.theme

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

    // Precomputed unscaled arm descriptors (`strength` already contains `scale`)
    internal val armAngle = FloatArray(armCount)
    internal val armSeed = FloatArray(armCount)
    internal val armDx = FloatArray(armCount)
    internal val armDy = FloatArray(armCount)
    internal val armLength = FloatArray(armCount)
    internal val armSize = FloatArray(armCount)
    internal val armSpeed = FloatArray(armCount)
    internal val armSide = FloatArray(armCount)

    // Precomputed boundary segment descriptors
    private val segAngle = FloatArray(segments)
    private val segDx = FloatArray(segments)
    private val segDy = FloatArray(segments)

    init {
        for (i in 0 until armCount) {
            val angle = (TAU * (i + 0.31f * sin(i * 31f))) / armCount
            armAngle[i] = angle
            armSeed[i] = 3.71f * i
            armDx[i] = cos(angle)
            armDy[i] = sin(angle)
            armLength[i] = 153f + 80f * sin(8.6f * i) + 46f * cos(i * 17f)
            armSize[i] = 20f + 8f * cos(5.6f * i) + 5f * sin(i * 7.8f)
            armSpeed[i] = 17f + 4f * sin(i * 7f)
            armSide[i] = if (i % 2 != 0) 1f else -1f
        }
        val invSegments = 1f / segments.toFloat()
        for (i in 0 until segments) {
            val angle = i.toFloat() * invSegments * TAU
            segAngle[i] = angle
            segDx[i] = cos(angle)
            segDy[i] = sin(angle)
        }
    }

    // Zero-GC reusable scratch buffers
    private val maxPoints = maxOf(segments, rootSteps + trunkSteps + 1, forkSteps + 1)
    private val px = FloatArray(maxPoints)
    private val py = FloatArray(maxPoints)
    private val pr = FloatArray(maxPoints)
    private val pPhase = FloatArray(maxPoints)
    private val nx = FloatArray(maxPoints)
    private val ny = FloatArray(maxPoints)
    private val pLight = FloatArray(maxPoints)
    private val pGlint = FloatArray(maxPoints)
    private val ribbonPath = Path()
    private val sideSigns = floatArrayOf(1f, -1f)

    private fun ribbon(
        scope: DrawScope,
        count: Int,
        density: Float,
        color: Color,
        offset: Float,
        closed: Boolean,
        widthFn: (Int) -> Float,
    ) {
        if (count <= 0) return
        ribbonPath.rewind()
        var started = false
        val limit = if (closed) count else count - 1
        for (side in sideSigns) {
            for (j in 0..limit) {
                val n = if (closed) j % count else min(j, count - 1)
                val idx = if (side > 0f) n else count - 1 - n
                val half = widthFn(idx)
                val d = pr[idx] * (offset + side * half)
                val vx = (px[idx] + nx[idx] * d) * density
                val vy = (py[idx] + ny[idx] * d) * density
                if (!started) {
                    ribbonPath.moveTo(vx, vy)
                    started = true
                } else {
                    ribbonPath.lineTo(vx, vy)
                }
            }
        }
        ribbonPath.close()
        scope.drawPath(ribbonPath, color = color)
    }

    private fun coat(scope: DrawScope, count: Int, density: Float, closed: Boolean) {
        if (count < 2) return
        if (!closed && count >= 3) {
            for (pass in 0..1) {
                var prevX = px[0]
                var prevY = py[0]
                for (i in 1 until count - 1) {
                    val curX = px[i]
                    val curY = py[i]
                    val nextX = px[i + 1]
                    val nextY = py[i + 1]
                    px[i] = (prevX + 2f * curX + nextX) * 0.25f
                    py[i] = (prevY + 2f * curY + nextY) * 0.25f
                    prevX = curX
                    prevY = curY
                }
            }
        }

        for (i in 0 until count) {
            val iNext = if (closed) (i + 1) % count else min(i + 1, count - 1)
            val iPrev = if (closed) (i - 1 + count) % count else max(i - 1, 0)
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
        ribbon(scope, count, density, cBackRimGlint, 0.70f, closed) { idx ->
            0.032f * smoothStep(0.75f - pLight[idx] + 0.32f * cos(pPhase[idx]))
        }
    }

    /** Exact 1:1 `symbiote.js` page-locked lateral sway function. */
    private fun trailOffset(distance: Float, seed: Float, strength: Float, bend: Float): Float {
        val u = distance / max(scale, 0.001f)
        return (
            25f * sin(u * 0.025f + seed) +
                10f * cos(u * 0.049f + seed * 3f) +
                22f * sin(u * 0.014f - seed)
            ) * strength * bend
    }

    internal fun sampleTrail(
        dist: Float,
        armIndex: Int,
        wave: Float,
        strength: Float,
    ): Pair<Float, Float> {
        val dx = armDx[armIndex]
        val dy = armDy[armIndex]
        val seed = armSeed[armIndex]
        val bend = 0.55f + 0.45f * sin(wave * 0.4f)
        val off = trailOffset(dist, seed, strength, bend)
        return (originX + dx * dist - dy * off) to (originY + dy * dist + dx * off)
    }

    companion object {
        private const val TAU = PI.toFloat() * 2f

        private val cShadowOuter = Color(0x1400091A)
        private val cShadowInner = Color(0x1A00091A)
        private val cObsidianBody = Color(0xFF040508)
        private val cDeepSlate = Color(0xFF11151D)
        private val cMidSteel = Color(0xFF28313E)
        private val cSpecularBand = Color(0xFF627589)
        private val cRazorWet = Color(0xFFC1D4E5)
        private val cBounceEdge = Color(0xFF1B232E)
        private val cBackRimGlint = Color(0xFF8E9BAE)

        fun clamp01(u: Float): Float = u.coerceIn(0f, 1f)

        fun smoothStep(u: Float): Float {
            val s = clamp01(u)
            return s * s * (3f - 2f * s)
        }

        fun boundaryWaveDisp(a: Float, wave: Float): Float =
            44f * sin(5f * a + wave * 0.4f) +
                33f * cos(9f * a - wave * 0.36f) +
                20f * sin(16f * a + wave * 0.7f) +
                8f * cos(29f * a - wave) +
                4f * sin(43f * a + wave)

        fun boundaryRadius(originX: Float, originY: Float, widthDp: Float, heightDp: Float, t: Float): Float {
            val p = clamp01(t)
            val isMobile = widthDp < 768f
            val far = hypot(max(originX, widthDp - originX), max(originY, heightDp - originY))
            val scale = min(if (isMobile) min(widthDp, heightDp) / 530f else 1.55f, far / 1110f)
            val radius = (far + 8f) * (0.62f * p + 0.38f * smoothStep(p))
            val wave = p * 7.5f
            val strength = scale * smoothStep(p * 3.8f) * smoothStep((1f - p) * 4.4f)
            return radius + boundaryWaveDisp(0f, wave) * strength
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
            if (widthDp < 1f || heightDp < 1f || density <= 0f) return
            val p = clamp01(t)
            val isMobile = widthDp < 768f
            val far = hypot(max(originX, widthDp - originX), max(originY, heightDp - originY))
            val scale = min(if (isMobile) min(widthDp, heightDp) / 530f else 1.55f, far / 1110f)

            val radius = (far + 8f) * (0.62f * p + 0.38f * smoothStep(p))
            val wave = p * 7.5f
            val strength = scale * smoothStep(p * 3.8f) * smoothStep((1f - p) * 4.4f)

            val steps = if (isMobile) 160 else 352
            val invSteps = 1f / steps.toFloat()
            for (i in 0 until steps) {
                val a = i.toFloat() * invSteps * TAU
                val r = radius + boundaryWaveDisp(a, wave) * strength
                val vx = (originX + r * cos(a)) * density
                val vy = (originY + r * sin(a)) * density
                if (i == 0) outPath.moveTo(vx, vy) else outPath.lineTo(vx, vy)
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

    /**
     * Renders the clipped snapshot boundary and 9-pass wet obsidian symbiote in a single pass.
     *
     * [t] is always the dark-coverage fraction in `[0, 1]`:
     *  - Light -> Dark (`spreading = true`): caller advances `t` from `0f -> 1f`.
     *  - Dark -> Light (`spreading = false`): caller retracts `t` from `1f -> 0f`.
     */
    fun render(
        scope: DrawScope,
        t: Float,
        spreading: Boolean,
        density: Float,
        outBoundaryPath: Path,
        onDrawClippedSnapshot: () -> Unit,
    ) {
        if (widthDp < 1f || heightDp < 1f || density <= 0f) return
        val progress = clamp01(t)
        val strength = scale * smoothStep(progress * 3.8f) * smoothStep((1f - progress) * 4.4f)
        val radius = (far + 8f) * (0.62f * progress + 0.38f * smoothStep(progress))
        val wave = progress * 7.5f
        val bend = 0.55f + 0.45f * sin(PI.toFloat() * progress)

        outBoundaryPath.rewind()
        for (i in 0 until segments) {
            val a = segAngle[i]
            val r = radius + boundaryWaveDisp(a, wave) * strength
            val bx = originX + r * segDx[i]
            val by = originY + r * segDy[i]
            px[i] = bx
            py[i] = by
            pr[i] = strength * (11f + 4f * sin(23f * a + wave) + 3f * cos(7f * a - wave))
            pPhase[i] = 5f * a + wave

            val vx = bx * density
            val vy = by * density
            if (i == 0) outBoundaryPath.moveTo(vx, vy) else outBoundaryPath.lineTo(vx, vy)
        }
        outBoundaryPath.close()

        onDrawClippedSnapshot()

        if (strength < 0.01f) return

        coat(scope, segments, density, closed = true)

        val pad = 90f * scale
        val invForkSteps = 1f / forkSteps.toFloat()
        val invRootSteps = 1f / rootSteps.toFloat()
        val invTrunkSteps = 1f / trunkSteps.toFloat()

        for (i in 0 until armCount) {
            val angle = armAngle[i]
            val seed = armSeed[i]
            val dx = armDx[i]
            val dy = armDy[i]
            val side = armSide[i]
            val baseLen = armLength[i]
            val speed = armSpeed[i]

            val cycle = progress * speed + seed
            val grip = smoothStep(0.5f + 0.5f * sin(cycle))
            val pull = if (spreading) 1f else 0.88f + 0.34f * smoothStep(0.45f + 0.65f * sin(cycle - 1f))
            val baseR = radius + boundaryWaveDisp(angle, wave) * strength
            val startTrail = trailOffset(baseR, seed, strength, bend)
            val reach = strength * (baseLen * (0.74f + 0.32f * grip) + 14f * sin(cycle * 0.63f)) * pull
            val thickness = (armSize[i] * strength * (0.91f - 0.24f * grip)) / sqrt(pull)

            val baseX = originX + dx * baseR
            val baseY = originY + dy * baseR
            val endDist = baseR + reach
            val endOff = trailOffset(endDist, seed, strength, bend) +
                strength * (11f * sin(cycle - 5f) + 18f * side * cos(cycle * 0.52f - 6f))
            val endX = originX + dx * endDist - dy * endOff
            val endY = originY + dy * endDist + dx * endOff

            // Only cull when both base and tip lie outside the same viewport margin
            if (
                max(baseX, endX) < -pad ||
                min(baseX, endX) > widthDp + pad ||
                max(baseY, endY) < -pad ||
                min(baseY, endY) > heightDp + pad
            ) {
                continue
            }

            // Forked filaments pass drawn relative to trunk center(origin + u * span)
            val forks = if (baseLen > (if (isMobile) 205f else 140f)) 2 else 1
            for (j in 0 until forks) {
                val origin = if (j == 1) 0.53f else 0.25f
                val sign = if (j == 1) -side else side
                val split = seed + j * 2f + wave * 1.43f
                val span = 0.53f + 0.2f * sin(split)
                val forkWidth = thickness * (if (j == 1) 0.16f else 0.25f)

                for (idx in 0..forkSteps) {
                    val u = idx.toFloat() * invForkSteps
                    val centerU = (origin + u * span).coerceAtMost(1f)
                    val fDist = baseR + reach * centerU
                    val fCenterOff = trailOffset(fDist, seed, strength, bend) -
                        startTrail * (1f - smoothStep(centerU * 1.4f)) +
                        strength * centerU * (11f * sin(cycle - 5f * centerU) + 18f * side * cos(cycle * 0.52f - 6f * centerU))
                    val spread = sign * strength * u * (49f + 22f * sin(split + 4f * u) + 13f * sin(seed - u * 9f))
                    val totalOff = fCenterOff + spread
                    px[idx] = originX + dx * fDist - dy * totalOff
                    py[idx] = originY + dy * fDist + dx * totalOff
                    pr[idx] = forkWidth * (1f - u).pow(1.25f)
                    pPhase[idx] = split + u * 3f
                }
                coat(scope, forkSteps + 1, density, closed = false)
            }

            // Submerged root pass (flush with rim at v = 0)
            var ptr = 0
            for (step in rootSteps downTo 1) {
                val v = step.toFloat() * invRootSteps
                val rDist = baseR - 58f * strength * v
                val rOff = (trailOffset(rDist, seed, strength, bend) - startTrail) * 0.56f
                px[ptr] = originX + dx * rDist - dy * rOff
                py[ptr] = originY + dy * rDist + dx * rOff
                pr[ptr] = thickness * (1f - smoothStep(v))
                pPhase[ptr] = seed + v
                ptr++
            }

            // Trunk pass (flush with rim at u = 0)
            for (step in 0..trunkSteps) {
                val u = step.toFloat() * invTrunkSteps
                val tDist = baseR + reach * u
                val tOff = trailOffset(tDist, seed, strength, bend) -
                    startTrail * (1f - smoothStep(u * 1.4f)) +
                    strength * u * (11f * sin(cycle - 5f * u) + 18f * side * cos(cycle * 0.52f - 6f * u))
                val taper = 0.72f * (1f - u).pow(2f) + 0.28f * (1f - u) + 0.08f
                val bulge = sin(u * PI.toFloat() * 3f) * 0.12f
                val tip = 0.11f * grip * smoothStep((u - 0.84f) * 9f)
                px[ptr] = originX + dx * tDist - dy * tOff
                py[ptr] = originY + dy * tDist + dx * tOff
                pr[ptr] = thickness * (taper * (1f + bulge) + tip) * sqrt(clamp01((1f - u) * 18f))
                pPhase[ptr] = seed + u * 4f
                ptr++
            }
            coat(scope, ptr, density, closed = false)
        }
    }
}
