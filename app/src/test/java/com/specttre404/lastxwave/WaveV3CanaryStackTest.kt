package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.update.AppHealthChecker
import com.specttre404.lastxwave.data.update.AppUpdateChecker
import com.specttre404.lastxwave.data.update.HealthLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveV3CanaryStackTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testGradleWrapperAndVersionsToml() {
        val wrapperText = findFile("gradle/wrapper/gradle-wrapper.properties").readText()
        assertTrue("gradle-wrapper must target verified Gradle 9.10 Release Nightly", wrapperText.contains("gradle-9.10.0-20261225021112+0000-bin.zip"))

        val tomlText = findFile("gradle/libs.versions.toml").readText()
        assertTrue("libs.versions.toml must pin agp = 9.7.0-alpha03", tomlText.contains("agp = \"9.7.0-alpha03\""))
        assertTrue("libs.versions.toml must pin haze = 2.3.0", tomlText.contains("haze = \"2.3.0\""))
        assertTrue("libs.versions.toml must pin kotlin = 2.5.20-Beta1", tomlText.contains("kotlin = \"2.5.20-Beta1\""))
        assertTrue("libs.versions.toml must pin composeBom = 2026.12.01", tomlText.contains("composeBom = \"2026.12.01\""))
        assertTrue("libs.versions.toml must pin media3 = 1.12.0-rc02", tomlText.contains("media3 = \"1.12.0-rc02\""))
        assertTrue("libs.versions.toml must pin navigation3 = 1.3.0-alpha07", tomlText.contains("navigation3 = \"1.3.0-alpha07\""))
        assertTrue("libs.versions.toml must pin datastore = 1.4.0-alpha01", tomlText.contains("datastore = \"1.4.0-alpha01\""))
        assertTrue("libs.versions.toml must pin coil3 = 3.7.0", tomlText.contains("coil3 = \"3.7.0\""))
        assertTrue("libs.versions.toml must declare coil-network-httpengine", tomlText.contains("coil-network-httpengine"))
        assertTrue("libs.versions.toml must pin room = 3.1.0-rc01", tomlText.contains("room = \"3.1.0-rc01\""))
        assertTrue("libs.versions.toml must pin sqlite = 2.8.0-rc01", tomlText.contains("sqlite = \"2.8.0-rc01\""))
        assertTrue("libs.versions.toml must pin ktor = 3.6.3", tomlText.contains("ktor = \"3.6.3\""))
        assertTrue("libs.versions.toml must declare ktor-client-okhttp", tomlText.contains("ktor-client-okhttp"))
        assertFalse("libs.versions.toml must not contain glance-appwidget", tomlText.contains("glance-appwidget"))
        assertFalse("libs.versions.toml must not contain com.squareup.retrofit2", tomlText.contains("com.squareup.retrofit2"))
    }

    @Test
    fun testAppBuildGradleGuardrails() {
        val buildText = findFile("app/build.gradle.kts").readText()
        assertTrue("app/build.gradle.kts must lock VERSION_21 for sourceCompatibility", buildText.contains("sourceCompatibility = JavaVersion.VERSION_21"))
        assertTrue("app/build.gradle.kts must lock VERSION_21 for targetCompatibility", buildText.contains("targetCompatibility = JavaVersion.VERSION_21"))
        assertTrue("app/build.gradle.kts must lock minSdk = 35", buildText.contains("minSdk = 35"))
        assertTrue("app/build.gradle.kts must implement coil-network-httpengine", buildText.contains("libs.coil.network.httpengine"))
        assertFalse("app/build.gradle.kts must not implement libs.retrofit", buildText.contains("libs.retrofit"))
    }

    @Test
    fun testCoilHttpEngineWiring() {
        val appText = findFile("src/main/java/com/specttre404/lastxwave/LastWaveApplication.kt").readText()
        assertTrue("LastWaveApplication must wire HttpEngineNetworkFetcherFactory", appText.contains("HttpEngineNetworkFetcherFactory"))
        assertTrue("LastWaveApplication must enable QUIC", appText.contains("setEnableQuic(true)"))
        assertTrue("LastWaveApplication must check UPSIDE_DOWN_CAKE", appText.contains("UPSIDE_DOWN_CAKE"))
        assertTrue("LastWaveApplication must use fallbackImageClient by lazy", appText.contains("fallbackImageClient by lazy"))
    }

    @Test
    fun testAgslEngineAndNoRetrofitImports() {
        val agslText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/AgslShaderEngine.kt").readText()
        assertTrue("AgslShaderEngine must use RuntimeShader", agslText.contains("RuntimeShader"))
        assertTrue("AgslShaderEngine must use ShaderBrush", agslText.contains("ShaderBrush"))
        assertTrue("AgslShaderEngine must check TIRAMISU", agslText.contains("TIRAMISU"))
        assertTrue("AgslShaderEngine must define createFluidMeshShader", agslText.contains("createFluidMeshShader"))
        assertTrue("AgslShaderEngine must import androidx.compose.ui.graphics.toArgb", agslText.contains("import androidx.compose.ui.graphics.toArgb"))
        assertTrue("AgslShaderEngine LIQUID_GLASS_AGSL must use step(0.5, iIsDark)", agslText.contains("step(0.5, iIsDark)"))
        assertFalse("AgslShaderEngine must not contain private fun Color.toArgb()", agslText.contains("private fun Color.toArgb()"))
        assertFalse("AgslShaderEngine must not contain non-integer p * 0.7", agslText.contains("p * 0.7"))
        assertFalse("AgslShaderEngine must not contain non-integer p * 0.8", agslText.contains("p * 0.8"))

        val backdropText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerBackgroundBackdrop.kt").readText()
        assertTrue("PlayerBackgroundBackdrop must use event-driven static cross-fade (0% idle GPU)", backdropText.contains("animateColorAsState") && !backdropText.contains("withFrameNanos"))

        val liquidGlassEngineText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/LiquidGlassEngine.kt").readText()
        assertTrue("LiquidGlassEngine must call AgslShaderEngine", liquidGlassEngineText.contains("AgslShaderEngine"))

        val extractorText = findFile("src/main/java/com/specttre404/lastxwave/data/music/YouTubeStreamExtractor.kt").readText()
        assertFalse("YouTubeStreamExtractor must have zero RustJsEngineBridge references", extractorText.contains("RustJsEngineBridge"))

        val settingsText = (findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText())
        assertTrue("SettingsScreen AboutCard must display AGSL GPU", settingsText.contains("AGSL GPU"))
        assertTrue("SettingsScreen AboutCard must display Room3 3.1-rc01", settingsText.contains("Room3 3.1-rc01"))
        assertTrue("SettingsScreen AboutCard must display Ktor 3.6.3", settingsText.contains("Ktor 3.6.3"))
        assertFalse("SettingsScreen must compute real diskCacheBytes (no hardcoded 10 MB)", settingsText.contains("diskCacheBytes = 10 * 1024 * 1024L"))
        assertFalse("SettingsScreen AboutCard must contain ZERO Rust rquickjs chips", settingsText.contains("Rust rquickjs"))
        assertFalse("SettingsScreen AboutCard must contain ZERO Rust UniFFI chips", settingsText.contains("Rust UniFFI"))

        val mainSourceDir = findFile("src/main/java")
        val files = mainSourceDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in files) {
            val content = file.readText()
            assertFalse("No file in main source can import retrofit2: ${file.path}", content.contains("import retrofit2."))
            assertFalse(
                "Forbidden AIGC/AI SDK string found in ${file.path}",
                content.contains("import com.google.ai.client.generativeai") ||
                    content.contains("import com.openai") ||
                    content.contains("import com.anthropic") ||
                    content.contains("import com.google.mlkit") ||
                    content.contains("AIGC") ||
                    content.contains("Generative AI"),
            )
        }
    }

    @Test
    fun testLastFmApiServiceCancellationSafety() {
        val apiText = findFile("src/main/java/com/specttre404/lastxwave/data/network/LastFmApiService.kt").readText()
        assertTrue("LastFmApiService must rethrow CancellationException", apiText.contains("CancellationException"))
    }

    @Test
    fun testV3PolishGuardrails() {
        val apiText = findFile("src/main/java/com/specttre404/lastxwave/data/network/LastFmApiService.kt").readText()
        assertTrue("LastFmApiService must rethrow IOException", apiText.contains("catch (e: IOException)"))

        val agslText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/AgslShaderEngine.kt").readText()
        assertTrue("AgslShaderEngine must use highlightPremul", agslText.contains("highlightPremul"))

        val proguardText = findFile("app/proguard-rules.pro").readText()
        assertTrue("proguard-rules.pro must keep coil3.ImageLoader", proguardText.contains("coil3.ImageLoader"))
        assertTrue("proguard-rules.pro must keep coil3.network", proguardText.contains("coil3.network"))
        assertTrue("proguard-rules.pro must keep io.ktor.client.engine.okhttp", proguardText.contains("io.ktor.client.engine.okhttp"))
        assertTrue("proguard-rules.pro must keep androidx.room3", proguardText.contains("androidx.room3"))
        assertTrue("proguard-rules.pro must keep com.specttre404.lastxwave.service.tiles", proguardText.contains("com.specttre404.lastxwave.service.tiles"))
        assertFalse("proguard-rules.pro must not contain io.coil_kt.coil3", proguardText.contains("io.coil_kt.coil3"))
        assertFalse("proguard-rules.pro must not contain androidx.glance", proguardText.contains("androidx.glance"))

        val settingsText = (findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() + findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText())
        assertTrue("SettingsScreen must use produceState for diskCacheBytes", settingsText.contains("produceState"))
        assertFalse("SettingsScreen must not contain Icon-Only Player Buttons switch", settingsText.contains("Icon-Only Player Buttons"))

        val sheetText = findFile("src/main/java/com/specttre404/lastxwave/ui/common/TrackContextMenuSheet.kt").readText()
        assertTrue("TrackContextMenuSheet must retain statusBarsPadding", sheetText.contains("statusBarsPadding()"))
        assertTrue("TrackContextMenuSheet must restore dragHandle = {", sheetText.contains("dragHandle = {"))
        assertFalse("TrackContextMenuSheet must not set dragHandle = null", sheetText.contains("dragHandle = null"))

        val updateText = findFile("src/main/java/com/specttre404/lastxwave/data/update/AppUpdateManager.kt").readText()
        assertTrue("AppUpdateManager must define openReleasePage", updateText.contains("openReleasePage"))
        assertTrue("AppUpdateManager must rethrow CancellationException", updateText.contains("catch (e: CancellationException)"))
    }

    @Test
    fun testAppUpdateVersionComparisonLogic() {
        assertTrue("v2.1 should be newer than 2.0", AppUpdateChecker.isNewerVersion("v2.1", "2.0"))
        assertFalse("v2.0 should not be newer than 2.0", AppUpdateChecker.isNewerVersion("v2.0", "2.0"))
        assertTrue("v2.0 should be newer than 1.7.0", AppUpdateChecker.isNewerVersion("v2.0", "1.7.0"))
        assertFalse("v1.7.0 should not be newer than 2.0", AppUpdateChecker.isNewerVersion("v1.7.0", "2.0"))
    }

    @Test
    fun testAppHealthCheckerQuotaEvaluation() {
        val optimalReport = AppHealthChecker.runFullCheck(
            diskCacheBytes = 50L * 1024 * 1024,
            diskCacheQuotaBytes = 100L * 1024 * 1024,
        )
        assertEquals("Optimal report score should be 100%", 100, optimalReport.scorePercent)

        val advisoryReport = AppHealthChecker.runFullCheck(
            diskCacheBytes = 150L * 1024 * 1024,
            diskCacheQuotaBytes = 100L * 1024 * 1024,
        )
        assertTrue("Over-quota report score should be < 100%", advisoryReport.scorePercent < 100)
        val cacheItem = advisoryReport.items.first { it.title.contains("Memory & Disk Cache Quota") }
        assertEquals("Over-quota item should be ADVISORY", HealthLevel.ADVISORY, cacheItem.level)
    }
}



