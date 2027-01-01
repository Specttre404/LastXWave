package com.specttre404.lastxwave.ui.theme.fusion

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb
import org.intellij.lang.annotations.Language

object AgslShaderEngine {

    fun isAgslSupported(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    }

    @Language("AGSL")
    const val FLUID_MESH_AGSL = """
        uniform float2 iResolution;
        uniform float iPhase;
        uniform half4 iPrimary;
        uniform half4 iAccent;
        uniform half4 iBase;
        uniform float iIntensity;

        half4 main(float2 fragCoord) {
            float2 uv = fragCoord / iResolution;
            float p = iPhase;
            
            float wave1 = sin(uv.x * 3.14159 + p) * cos(uv.y * 3.14159 + p);
            float wave2 = cos(uv.x * 6.28318 - p) * sin(uv.y * 6.28318 + p * 2.0);
            float mixFactor = clamp(0.5 + 0.5 * (wave1 + wave2 * 0.5), 0.0, 1.0);
            
            half4 col = mix(iPrimary, iAccent, mixFactor * iIntensity);
            col = mix(iBase, col, clamp(col.a * iIntensity, 0.0, 0.85));
            float igNoise = fract(52.9829189 * fract(dot(fragCoord, float2(0.06711056, 0.00583715))));
            float dither = (igNoise - 0.5) / 255.0;
            col.rgb = clamp(col.rgb + half3(dither), half3(0.0), half3(1.0));
            return col;
        }
    """

    @Language("AGSL")
    const val LIQUID_GLASS_AGSL = """
        uniform float2 iResolution;
        uniform float iClarity;
        uniform float iIsDark;
        uniform half4 iTint;

        half4 main(float2 fragCoord) {
            float2 uv = fragCoord / iResolution;
            float sheenStrength = mix(0.48, 0.14 * (0.4 + iClarity * 0.6), step(0.5, iIsDark));
            half h = half(smoothstep(0.35, 0.0, uv.y) * sheenStrength);
            half s = half(smoothstep(0.65, 1.0, uv.y) * 0.12);

            // Premultiplied Porter-Duff SrcOver: highlight over iTint, then subtle bottom shade
            half4 highlightPremul = half4(h, h, h, h);
            half4 col = highlightPremul + iTint * (1.0 - h);
            col.rgb *= (1.0 - s);
            col.rgb = min(col.rgb, half3(col.a));
            return col;
        }
    """

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createBrushFromShader(shader: RuntimeShader): ShaderBrush = ShaderBrush(shader)

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createFluidMeshShader(): RuntimeShader? {
        if (!isAgslSupported()) return null
        return runCatching { RuntimeShader(FLUID_MESH_AGSL) }.getOrNull()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun updateFluidMeshUniforms(
        shader: RuntimeShader,
        width: Float,
        height: Float,
        phase: Float,
        primary: Color,
        accent: Color,
        base: Color,
        intensity: Float = 1f,
    ): Boolean {
        if (width <= 0f || height <= 0f || !width.isFinite() || !height.isFinite()) return false
        return runCatching {
            shader.setFloatUniform("iResolution", width, height)
            shader.setFloatUniform("iPhase", phase)
            shader.setColorUniform("iPrimary", primary.toArgb())
            shader.setColorUniform("iAccent", accent.toArgb())
            shader.setColorUniform("iBase", base.toArgb())
            shader.setFloatUniform("iIntensity", intensity)
            true
        }.getOrDefault(false)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun updateFluidMeshBrush(
        shader: RuntimeShader,
        width: Float,
        height: Float,
        phase: Float,
        primary: Color,
        accent: Color,
        base: Color,
        intensity: Float = 1f,
    ): ShaderBrush? {
        if (!updateFluidMeshUniforms(shader, width, height, phase, primary, accent, base, intensity)) return null
        return runCatching { ShaderBrush(shader) }.getOrNull()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createFluidMeshBrush(
        width: Float,
        height: Float,
        phase: Float,
        primary: Color,
        accent: Color,
        base: Color,
        intensity: Float = 1f,
    ): ShaderBrush? {
        val shader = createFluidMeshShader() ?: return null
        return updateFluidMeshBrush(shader, width, height, phase, primary, accent, base, intensity)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createLiquidGlassShader(): RuntimeShader? {
        if (!isAgslSupported()) return null
        return runCatching { RuntimeShader(LIQUID_GLASS_AGSL) }.getOrNull()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun updateLiquidGlassUniforms(
        shader: RuntimeShader,
        width: Float,
        height: Float,
        clarity: Float,
        isDark: Boolean,
        tint: Color,
    ): Boolean {
        if (width <= 0f || height <= 0f || !width.isFinite() || !height.isFinite()) return false
        return runCatching {
            shader.setFloatUniform("iResolution", width, height)
            shader.setFloatUniform("iClarity", clarity)
            shader.setFloatUniform("iIsDark", if (isDark) 1f else 0f)
            shader.setColorUniform("iTint", tint.toArgb())
            true
        }.getOrDefault(false)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun updateLiquidGlassBrush(
        shader: RuntimeShader,
        width: Float,
        height: Float,
        clarity: Float,
        isDark: Boolean,
        tint: Color,
    ): ShaderBrush? {
        if (!updateLiquidGlassUniforms(shader, width, height, clarity, isDark, tint)) return null
        return runCatching { ShaderBrush(shader) }.getOrNull()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createLiquidGlassBrush(
        width: Float,
        height: Float,
        clarity: Float,
        isDark: Boolean,
        tint: Color,
    ): ShaderBrush? {
        val shader = createLiquidGlassShader() ?: return null
        return updateLiquidGlassBrush(shader, width, height, clarity, isDark, tint)
    }
}
