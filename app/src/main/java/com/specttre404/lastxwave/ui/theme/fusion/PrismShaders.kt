package com.specttre404.lastxwave.ui.theme.fusion

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb
import org.intellij.lang.annotations.Language

/**
 * Harmonious Prism 2027 Shader Stack (API 33+ AGSL RuntimeShader with Compose Brush fallback).
 *
 * Strictly zero idle GPU burn: ambient prism mesh cross-fades ONLY on track/seed change,
 * anti-banding luminance micro-grain runs at 2.5% opacity, and specular refraction rims
 * clamp cleanly in sRGB/Display bounds so light/HDR surfaces never blow out.
 */
object PrismShaders {

    /** 2.5% anti-banding triangular-PDF luminance grain for smooth dark/tinted gradients. */
    @Language("AGSL")
    const val MICRO_GRAIN_AGSL = """
        uniform float2 iResolution;
        half4 main(float2 fragCoord) {
            float n1 = fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715))));
            float n2 = fract(41.1234567 * fract(dot(fragCoord + 13.7, float2(0.09123, 0.01743))));
            float grain = ((n1 + n2 - 1.0) * 0.5) * 0.025;
            return half4(half3(grain), half(abs(grain) * 1.4));
        }
    """

    /** Calibrated specular refraction rim shader for detached floating chrome (Tier 1 / Tier 2). */
    @Language("AGSL")
    const val SPECULAR_RIM_AGSL = """
        uniform float2 iResolution;
        uniform float iIsDark;
        uniform float iIsOled;
        uniform half4 iAccent;
        half4 main(float2 fragCoord) {
            float2 uv = fragCoord / max(iResolution, float2(1.0, 1.0));
            float topRim = smoothstep(0.18, 0.0, uv.y);
            float diagBand = smoothstep(0.62, 0.0, abs((uv.x * 0.8 + uv.y * 0.6) - 0.36));
            float sheenAlpha = mix(0.38, mix(0.14, 0.18, step(0.5, iIsOled)), step(0.5, iIsDark));
            float rimAlpha = mix(0.62, mix(0.22, 0.28, step(0.5, iIsOled)), step(0.5, iIsDark));
            float a = clamp(topRim * rimAlpha + diagBand * sheenAlpha * 0.32, 0.0, 0.45);
            half3 rgb = mix(half3(1.0), iAccent.rgb, 0.16);
            return half4(rgb * half(a), half(a));
        }
    """

    fun isAgslAvailable(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun createMicroGrainBrush(size: Size): ShaderBrush? {
        if (!isAgslAvailable() || size.width <= 1f || size.height <= 1f) return null
        return runCatching {
            val shader = RuntimeShader(MICRO_GRAIN_AGSL)
            shader.setFloatUniform("iResolution", size.width, size.height)
            ShaderBrush(shader)
        }.getOrNull()
    }

    fun createSpecularRimBrush(
        size: Size,
        isDark: Boolean,
        isOled: Boolean,
        accent: Color,
    ): Brush {
        if (size.width <= 1f || size.height <= 1f) {
            return safeVerticalGradient(0f to Color.Transparent, 1f to Color.Transparent, startY = 0f, endY = 1f)
        }
        if (isAgslAvailable()) {
            val shaderBrush = runCatching {
                val shader = RuntimeShader(SPECULAR_RIM_AGSL)
                shader.setFloatUniform("iResolution", size.width, size.height)
                shader.setFloatUniform("iIsDark", if (isDark) 1f else 0f)
                shader.setFloatUniform("iIsOled", if (isOled) 1f else 0f)
                shader.setColorUniform("iAccent", accent.toClampedSrgb().toArgb())
                ShaderBrush(shader)
            }.getOrNull()
            if (shaderBrush != null) return shaderBrush
        }
        val topAlpha = reflectionPeakAlpha(isDark = isDark, isOled = isOled)
        return safeLinearGradient(
            colors = listOf(
                Color.White.copy(alpha = topAlpha),
                accent.toClampedSrgb().copy(alpha = topAlpha * 0.28f),
                Color.Transparent,
            ),
            start = Offset.Zero,
            end = Offset(size.width * 0.85f, size.height),
        )
    }

    /**
     * Surface-calibrated diagonal sheen peak alpha:
     * Tinted Light = 0.38 -> 0.0, Tinted Charcoal = 0.14 -> 0.0, Obsidian OLED = 0.18 -> 0.0.
     */
    fun reflectionPeakAlpha(isDark: Boolean, isOled: Boolean): Float = when {
        isOled -> 0.18f
        isDark -> 0.14f
        else -> 0.38f
    }

    /**
     * Fallback static ambient prism brush (event-driven cross-fade on track/seed change).
     */
    fun ambientMeshFallbackBrush(
        size: Size,
        primary: Color,
        secondary: Color,
        isDark: Boolean,
    ): Brush {
        val w = maxOf(1f, size.width)
        val h = maxOf(1f, size.height)
        val pAlpha = if (isDark) 0.22f else 0.14f
        val sAlpha = if (isDark) 0.14f else 0.10f
        return safeLinearGradient(
            colors = listOf(
                primary.toClampedSrgb().copy(alpha = pAlpha),
                Color.Transparent,
                secondary.toClampedSrgb().copy(alpha = sAlpha),
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h),
        )
    }
}
