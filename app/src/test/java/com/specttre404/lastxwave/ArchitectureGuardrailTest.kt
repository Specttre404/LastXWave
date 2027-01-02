package com.specttre404.lastxwave

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ArchitectureGuardrailTest {

    private val mainSourceDir = File("src/main/java")

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun `no source file imports forbidden trackers, firebase or cast`() {
        val files = mainSourceDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in files) {
            val content = file.readText()
            assertFalse(
                "Forbidden tracker/firebase/cast import found in ${file.path}",
                content.contains("import io.sentry") ||
                    content.contains("import com.google.firebase") ||
                    content.contains("import com.google.android.gms.cast"),
            )
        }
    }

    @Test
    fun `player and shell composables do not call isSystemInDarkTheme directly`() {
        val uiDirs = listOf(
            File("src/main/java/com/specttre404/lastxwave/ui/player"),
            File("src/main/java/com/specttre404/lastxwave/ui/shell"),
        )
        for (dir in uiDirs) {
            val files = dir.walk().filter { it.isFile && it.extension == "kt" }
            for (file in files) {
                val content = file.readText()
                assertFalse(
                    "Forbidden isSystemInDarkTheme call found in ${file.path}",
                    content.contains("import androidx.compose.foundation.isSystemInDarkTheme"),
                )
            }
        }
    }

    @Test
    fun `no file in project imports legacy Coil 2 packages`() {
        val files = mainSourceDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in files) {
            val content = file.readText()
            assertFalse(
                "Legacy Coil 2 import found in ${file.path}",
                content.contains("import coil.") || content.contains("import coil.compose."),
            )
        }
    }

    @Test
    fun `no pre-API-29 VERSION_CODES M N O P regressions in source code`() {
        val files = mainSourceDir.walk().filter { it.isFile && it.extension == "kt" }
        val pattern = Regex("""VERSION_CODES\.[MNOP]\b""")
        for (file in files) {
            val content = file.readText()
            assertFalse(
                "Deprecated pre-API-29 VERSION_CODES check found in ${file.path}",
                pattern.containsMatchIn(content),
            )
        }
    }

    @Test
    fun `minSdk is pinned to Android 15 or higher`() {
        val buildFile = File("build.gradle.kts")
        val appBuildFile = File("app/build.gradle.kts")
        val content = if (appBuildFile.exists()) appBuildFile.readText() else buildFile.readText()
        assertTrue("minSdk 35+ expected", content.contains("minSdk = 35"))
    }

    @Test
    fun `database module attaches BundledSQLiteDriver`() {
        val dbModuleFile = File("src/main/java/com/specttre404/lastxwave/di/DatabaseModule.kt")
        assertTrue("DatabaseModule must exist", dbModuleFile.exists())
        val content = dbModuleFile.readText()
        assertTrue(
            "BundledSQLiteDriver must be attached to Room database builder",
            content.contains("BundledSQLiteDriver"),
        )
    }

    @Test
    fun `database module migrations use SQLiteConnection and zero SupportSQLiteDatabase`() {
        val dbModuleFile = File("src/main/java/com/specttre404/lastxwave/di/DatabaseModule.kt")
        assertTrue("DatabaseModule must exist", dbModuleFile.exists())
        val content = dbModuleFile.readText()
        assertTrue(
            "Migrations must override migrate(connection: SQLiteConnection)",
            content.contains("override suspend fun migrate(connection: SQLiteConnection)") ||
                content.contains("override fun migrate(connection: SQLiteConnection)"),
        )
        assertFalse(
            "DatabaseModule must contain zero SupportSQLiteDatabase references",
            content.contains("SupportSQLiteDatabase"),
        )
    }

    @Test
    fun `no file in project imports legacy Navigation 2 compose packages`() {
        val files = mainSourceDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in files) {
            val content = file.readText()
            assertFalse(
                "Legacy Navigation 2 import found in ${file.path}",
                content.contains("import androidx.navigation.compose.") ||
                    content.contains("import androidx.navigation.NavHostController"),
            )
        }
    }

    @Test
    fun `LiquidGlassEngine uses Haze 2_2 hazeGlass consumer modifier`() {
        val engineFile = File("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/LiquidGlassEngine.kt")
        assertTrue("LiquidGlassEngine.kt must exist", engineFile.exists())
        val content = engineFile.readText()
        assertTrue(
            "LiquidGlassEngine must import dev.chrisbanes.haze.glass.hazeGlass",
            content.contains("import dev.chrisbanes.haze.glass.hazeGlass"),
        )
        assertTrue(
            "LiquidGlassEngine.hazeGlassSurface must use .hazeGlass consumer modifier",
            content.contains(".hazeGlass("),
        )
    }

    @Test
    fun `release build targets retail integer compileSdk without preview codename lock`() {
        val appBuildFile = File("app/build.gradle.kts")
        val localBuildFile = File("build.gradle.kts")
        val file = if (appBuildFile.exists()) appBuildFile else localBuildFile
        assertTrue("build.gradle.kts must exist", file.exists())
        val content = file.readText()
        assertTrue("compileSdk release 37 expected", content.contains("minorApiLevel = 2") || content.contains("compileSdk = 37"))
        assertFalse("compileSdkPreview CANARY must be removed", content.contains("compileSdkPreview = \"CANARY\""))
    }

    @Test
    fun `rotating vinyl record player is completely scrapped from UI source code`() {
        val uiDir = File("src/main/java/com/specttre404/lastxwave/ui")
        val files = uiDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in files) {
            val content = file.readText()
            assertFalse(
                "Vinyl UI reference found in ${file.path}",
                content.contains("TurntablePlatterView") ||
                    content.contains("RotatingVinylArtwork") ||
                    content.contains("tonearmAngle") ||
                    content.contains("ROTATING_VINYL"),
            )
        }
    }

    @Test
    fun `no file in project imports legacy Hilt Navigation Compose or Room 2 packages`() {
        val files = mainSourceDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in files) {
            val content = file.readText()
            assertFalse(
                "Legacy Hilt Navigation Compose import found in ${file.path}",
                content.contains("import androidx.hilt.navigation.compose."),
            )
            assertFalse(
                "Legacy Room 2 import found in ${file.path}",
                content.contains("import androidx.room."),
            )
        }
    }

    @Test
    fun `zero cloud AI, LLM, ML, or generative SDKs exist in dependencies or source`() {
        val files = mainSourceDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in files) {
            val content = file.readText()
            assertFalse(
                "Forbidden cloud AI/LLM SDK import or AIGC found in ${file.path}",
                content.contains("import com.google.ai.client.generativeai") ||
                    content.contains("import com.openai") ||
                    content.contains("import com.anthropic") ||
                    content.contains("import com.google.mlkit") ||
                    content.contains("import com.google.firebase.vertexai") ||
                    content.contains("import org.tensorflow") ||
                    content.contains("import ai.onnxruntime") ||
                    content.contains("AIGC") ||
                    content.contains("Generative AI"),
            )
        }

        val buildFiles = listOf(
            if (File("app/build.gradle.kts").exists()) File("app/build.gradle.kts") else File("build.gradle.kts"),
            if (File("gradle/libs.versions.toml").exists()) File("gradle/libs.versions.toml") else File("../gradle/libs.versions.toml"),
        )
        for (f in buildFiles) {
            assertTrue("${f.path} must exist", f.exists())
            val content = f.readText()
            assertFalse(
                "AI SDK dependency found in ${f.path}",
                content.contains("generativeai") ||
                    content.contains("vertexai") ||
                    content.contains("mlkit") ||
                    content.contains("com.openai") ||
                    content.contains("com.anthropic") ||
                    content.contains("tensorflow") ||
                    content.contains("onnxruntime") ||
                    content.contains("aigc"),
            )
        }
    }

    @Test
    fun `zero duplicate AiMusicDetector or dead Cast stubs exist`() {
        val files = mainSourceDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in files) {
            val content = file.readText()
            assertFalse(
                "Duplicate AiMusicDetector reference found in ${file.path}",
                content.contains("AiMusicDetector"),
            )
            assertFalse(
                "Dead Cast stub reference found in ${file.path}",
                content.contains("initializeCast") || content.contains("prepareForCast") || content.contains("resolveCastStream"),
            )
        }
        val playerFile = if (File("src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt").exists()) {
            File("src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt")
        } else {
            File("app/src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt")
        }
        assertTrue("MusicPlayer.kt must exist", playerFile.exists())
        val playerContent = playerFile.readText()
        assertFalse("MusicPlayer must contain zero if (false) dead blocks", playerContent.contains("if (false)"))
        assertTrue("MusicPlayer must contain while (targetIndex iterative loop", playerContent.contains("while (targetIndex"))
    }

    @Test
    fun `zero Engineered with Gemini or BEL character strings in UI`() {
        val uiDir = File("src/main/java/com/specttre404/lastxwave/ui")
        val files = uiDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in files) {
            val content = file.readText()
            assertFalse(
                "Forbidden Gemini footer string found in ${file.path}",
                content.contains("Engineered with Gemini"),
            )
            assertFalse(
                "ASCII BEL character found in ${file.path}",
                content.contains("\u0007"),
            )
        }
    }

    @Test
    fun `project stays strictly locked on Canary Alpha RC Developer stack`() {
        val rootFile = File("gradle/libs.versions.toml")
        val altFile = File("../gradle/libs.versions.toml")
        val file = if (rootFile.exists()) rootFile else altFile
        assertTrue("libs.versions.toml must exist", file.exists())
        val text = file.readText()

        assertTrue("agp canary expected", text.contains("agp = \"9.7.0-alpha03\"") || text.contains("agp = \"9.7.0-alpha02\"") || text.contains("agp = \"9.7.0-alpha01\"") || text.contains("agp = \"9.6.0-alpha09\""))
        assertTrue("ksp expected", text.contains("ksp = \"2.3.15\"") || text.contains("ksp = \"2.3.16\""))
        assertTrue("coreKtx 1.20.0 expected", text.contains("coreKtx = \"1.20.0\""))
        assertTrue("lifecycle 2.12.0-rc01 expected", text.contains("lifecycle = \"2.12.0-rc01\""))
        assertTrue("activityCompose 1.14.0-alpha03 expected", text.contains("activityCompose = \"1.14.0-alpha03\""))
        assertTrue("compose-m3-expressive 1.6.0-alpha03 expected", text.contains("compose-m3-expressive = \"1.6.0-alpha03\""))
        assertTrue("compose-animation 1.14.0-alpha03 expected", text.contains("compose-animation = \"1.14.0-alpha03\""))
        assertTrue("compose-ui 1.14.0-alpha03 expected", text.contains("compose-ui = \"1.14.0-alpha03\""))
        assertTrue("datastore 1.4.0-alpha01 expected", text.contains("datastore = \"1.4.0-alpha01\""))
        assertTrue("navigation3 1.3.0-alpha07 expected", text.contains("navigation3 = \"1.3.0-alpha07\""))
        assertTrue("room 3.1.0 expected", text.contains("room = \"3.1.0-alpha04\"") || text.contains("room = \"3.1.0-rc01\""))
        assertTrue("sqlite 2.8.0 expected", text.contains("sqlite = \"2.8.0-alpha04\"") || text.contains("sqlite = \"2.8.0-rc01\""))
        assertTrue("media3 expected", text.contains("media3 = \"1.12.0-rc01\"") || text.contains("media3 = \"1.12.0-rc02\""))
        assertTrue("coil3 3.7.0 expected", text.contains("coil3 = \"3.7.0\""))
        assertFalse("jakewharton converter must be purged", text.contains("com.jakewharton.retrofit"))

        val appBuildFile = File("app/build.gradle.kts")
        val altBuildFile = File("../app/build.gradle.kts")
        val bFile = if (appBuildFile.exists()) appBuildFile else altBuildFile
        assertTrue("app/build.gradle.kts must exist", bFile.exists())
        val bText = bFile.readText()
        assertTrue("enableV1Signing = false expected", bText.contains("enableV1Signing = false"))
        assertTrue("cmake 4.1.2 expected", bText.contains("version = \"4.1.2\""))
    }

    @Test
    fun `testWaveV201ShowcaseGuardrails`() {
        val files = mainSourceDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in files) {
            val content = file.readText()
            assertFalse(
                "iconOnlyPlayerActions reference found in ${file.path}",
                content.contains("iconOnlyPlayerActions"),
            )
            assertFalse(
                "com.kyant.backdrop reference found in ${file.path}",
                content.contains("com.kyant.backdrop"),
            )
        }

        val appText = findFile("src/main/java/com/specttre404/lastxwave/LastWaveApplication.kt").readText()
        assertTrue("LastWaveApplication must wire Coil PrivacyAndAdShield interceptor", appText.contains("PrivacyAndAdShield"))

        val netText = findFile("src/main/java/com/specttre404/lastxwave/di/NetworkModule.kt").readText()
        assertFalse("NetworkModule must not contain Chrome/124", netText.contains("Chrome/124"))
        assertFalse("NetworkModule must not contain unconditional Thread.sleep(1500L)", netText.contains("Thread.sleep(1500L)"))

        val workflowText = findFile(".github/workflows/release.yml").readText()
        assertTrue("release.yml must strip leading v from TAG", workflowText.contains("TAG=\"\${TAG#v}\""))

        val readmeText = findFile("README.md").readText()
        val hdrPattern = Regex("""\bHDR\b""", RegexOption.IGNORE_CASE)
        assertFalse("README.md must contain ZERO standalone HDR tokens", hdrPattern.containsMatchIn(readmeText))
        assertFalse("README.md must not contain broken &amp;logo= in badge URLs", readmeText.contains("&amp;logo="))
        assertFalse("README.md must not contain broken logo=opengl slug", readmeText.contains("logo=opengl"))
        assertFalse("README.md must not contain broken logo=arm slug", readmeText.contains("logo=arm"))
        assertTrue("README.md must mention Antigravity", readmeText.contains("Antigravity"))
        assertTrue("README.md must link omniforge-8bf.pages.dev", readmeText.contains("omniforge-8bf.pages.dev"))
        assertTrue("README.md must reference hero-dark.svg", readmeText.contains("hero-dark.svg"))
        assertTrue("README.md must reference hero-light.svg", readmeText.contains("hero-light.svg"))
        assertTrue("README.md must link Ishan's X handle Ishan____404", readmeText.contains("https://x.com/Ishan____404"))
        assertFalse("README.md must not contain New Year 2026", readmeText.contains("New Year 2026"))
        assertTrue("README.md must credit LastWave-Native", readmeText.contains("LastWave-Native"))
        assertTrue("README.md must credit ArchiveTune", readmeText.contains("ArchiveTune"))
        assertTrue("README.md must credit Metrolist", readmeText.contains("Metrolist"))
        assertTrue("README.md must credit BitChord", readmeText.contains("BitChord"))
        assertTrue("README.md must credit Vivi", readmeText.contains("Vivi"))
        assertTrue("README.md comparison must cover Anti-AI Protection", readmeText.contains("Anti-AI Protection"))
        assertTrue("README.md comparison must cover Power Tweaks", readmeText.contains("Power Tweaks"))
        assertTrue("README.md must contain How to Install section", readmeText.contains("## 📲 How to Install"))
        assertTrue("README.md must specify LastWave-v2.8-universal.apk", readmeText.contains("LastWave-v2.8-universal.apk"))
        assertTrue("README.md must mention Package installer", readmeText.contains("Package installer"))

        val heroDarkText = findFile(".github/assets/hero-dark.svg").readText()
        assertFalse("hero-dark.svg must not contain #F2FFFFFF", heroDarkText.contains("#F2FFFFFF"))
        assertFalse("hero-dark.svg must not contain #D9FFFFFF", heroDarkText.contains("#D9FFFFFF"))
        assertFalse("hero-dark.svg must not use .float-icon CSS class", heroDarkText.contains(".float-icon"))
        assertFalse("hero-dark.svg must not use .wave-bar CSS class", heroDarkText.contains(".wave-bar"))
        assertTrue("hero-dark.svg must use animateTransform for float motion", heroDarkText.contains("<animateTransform"))
        assertTrue("hero-dark.svg must use animate attributeName=r for sonar ripple", heroDarkText.contains("attributeName=\"r\""))

        val heroLightText = findFile(".github/assets/hero-light.svg").readText()
        assertFalse("hero-light.svg must not contain #F2FFFFFF", heroLightText.contains("#F2FFFFFF"))
        assertFalse("hero-light.svg must not contain #D9FFFFFF", heroLightText.contains("#D9FFFFFF"))
        assertFalse("hero-light.svg must not use .float-icon CSS class", heroLightText.contains(".float-icon"))
        assertFalse("hero-light.svg must not use .wave-bar CSS class", heroLightText.contains(".wave-bar"))
        assertTrue("hero-light.svg must use animateTransform for float motion", heroLightText.contains("<animateTransform"))
        assertTrue("hero-light.svg must use animate attributeName=r for sonar ripple", heroLightText.contains("attributeName=\"r\""))

        val festiveText = findFile(".github/assets/festive-banner.svg").readText()
        assertTrue("festive-banner.svg must contain New Year 2027", festiveText.contains("New Year 2027"))
        assertFalse("festive-banner.svg must not contain New Year 2026", festiveText.contains("New Year 2026"))
    }

    @Test
    fun `testWaveV21Guardrails`() {
        val playerText = findFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt").readText()
        assertFalse("MusicPlayer.kt must contain ZERO runBlocking calls", playerText.contains("runBlocking"))
        assertFalse("MusicPlayer.kt must contain ZERO Chrome/120 strings", playerText.contains("Chrome/120"))

        val drmText = findFile("src/main/java/com/specttre404/lastxwave/data/plugin/ModuleDrmFactory.kt").readText()
        assertFalse("ModuleDrmFactory.kt must contain ZERO runBlocking calls", drmText.contains("runBlocking"))

        val dbText = findFile("src/main/java/com/specttre404/lastxwave/data/local/db/AppDatabase.kt").readText()
        assertTrue("AppDatabase.kt must set exportSchema = true", dbText.contains("exportSchema = true"))

        val manifestText = findFile("src/main/AndroidManifest.xml").readText()
        assertFalse("AndroidManifest.xml must contain ZERO REQUEST_INSTALL_PACKAGES", manifestText.contains("REQUEST_INSTALL_PACKAGES"))

        val appBuildText = findFile("app/build.gradle.kts").readText()
        assertTrue("app/build.gradle.kts must set versionCode = 28", appBuildText.contains("versionCode = 28"))
        assertTrue("app/build.gradle.kts must set versionName = \"2.8\"", appBuildText.contains("versionName = \"2.8\""))

        val heroDarkText = findFile(".github/assets/hero-dark.svg").readText()
        assertTrue("hero-dark.svg must display v2.8", heroDarkText.contains("v2.8"))

        val heroLightText = findFile(".github/assets/hero-light.svg").readText()
        assertTrue("hero-light.svg must display v2.8", heroLightText.contains("v2.8"))

        val schemaFile = findFile("schemas/com.specttre404.lastxwave.data.local.db.AppDatabase/14.json")
        assertTrue("Exported Room schema 14.json must exist", schemaFile.exists())
        val schemaContent = schemaFile.readText()
        assertFalse("Exported Room schema must NOT contain bogus identityHash 0a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d", schemaContent.contains("0a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d"))
        assertTrue("Exported Room schema must contain version 14", schemaContent.contains("\"version\": 14"))
        assertTrue("Exported Room schema must contain track_audio_presets table", schemaContent.contains("track_audio_presets"))
    }

    @Test
    fun `testWaveV22Purge1AGuardrails`() {
        assertFalse("OreoNotificationDecorator.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/playback/notification/OreoNotificationDecorator.kt").exists())
        assertFalse("CastStreamServer.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/playback/cast/CastStreamServer.kt").exists())
        assertFalse("BatteryOptimizationHelper.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/util/BatteryOptimizationHelper.kt").exists())
        assertTrue("PowerTweaksHelper.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/util/PowerTweaksHelper.kt").exists())
    }

    @Test
    fun `testWaveV22Purge1BGuardrails`() {
        assertFalse("LocalMediaWebServer.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/playback/server/LocalMediaWebServer.kt").exists())
        val appBuildText = findFile("app/build.gradle.kts").readText()
        assertFalse("app/build.gradle.kts must contain ZERO nanohttpd references", appBuildText.contains("nanohttpd"))
        assertFalse("AutoEqParser.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/data/eq/AutoEqParser.kt").exists())
        assertTrue("SongRecognitionTileService.kt in service/tiles must exist", findFile("src/main/java/com/specttre404/lastxwave/service/tiles/SongRecognitionTileService.kt").exists())
        assertFalse("Old SongRecognitionTileService.kt in service/ must be moved", findFile("src/main/java/com/specttre404/lastxwave/service/SongRecognitionTileService.kt").exists())
    }

    @Test
    fun `testWaveV22Purge1CGuardrails`() {
        assertFalse("ListenBrainzManager.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/data/scrobble/ListenBrainzManager.kt").exists())
        assertFalse("AppUpdateAndHealth.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/util/AppUpdateAndHealth.kt").exists())
        assertFalse("LocalCrashLogger.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/util/LocalCrashLogger.kt").exists())
        assertTrue("AppUpdateManager.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/data/update/AppUpdateManager.kt").exists())
        assertTrue("LocalCrashDiagnostics.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/util/LocalCrashDiagnostics.kt").exists())
    }

    @Test
    fun `testWaveV22Purge1DGuardrails`() {
        assertFalse("LocalStatsRepository.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/data/repository/LocalStatsRepository.kt").exists())
        assertFalse("AudioTagWriter.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/data/download/AudioTagWriter.kt").exists())
        assertTrue("OkHttpArtworkCall.kt must exist for OkHttp async body extension", findFile("src/main/java/com/specttre404/lastxwave/data/artwork/OkHttpArtworkCall.kt").exists())
        assertTrue("SongPlayStatsRepository.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/data/repository/SongPlayStatsRepository.kt").exists())
        assertTrue("ScopedStorageTagWriter.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/data/metadata/ScopedStorageTagWriter.kt").exists())
    }

    @Test
    fun `testWaveV22Purge1EGuardrails`() {
        assertFalse("InnerTubeXStreamExtractor.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/data/music/InnerTubeXStreamExtractor.kt").exists())
        assertFalse("AutomixEngine.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/playback/automix/AutomixEngine.kt").exists())
        assertTrue("YouTubeStreamExtractor.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/data/music/YouTubeStreamExtractor.kt").exists())
        assertTrue("SmartAutomixEngine.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/playback/automix/SmartAutomixEngine.kt").exists())
    }

    @Test
    fun `testWaveV22Purge1F1Guardrails`() {
        assertFalse("MiniPlayer.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/ui/player/MiniPlayer.kt").exists())
        assertFalse("AnimatedCanvasBackdrop.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/ui/player/AnimatedCanvasBackdrop.kt").exists())
        assertFalse("ModernLyricsView.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/ui/player/ModernLyricsView.kt").exists())
        assertTrue("ExpressiveMiniPlayer.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/ui/player/ExpressiveMiniPlayer.kt").exists())
        assertTrue("PlayerBackgroundBackdrop.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerBackgroundBackdrop.kt").exists())
        assertTrue("LyricsView.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").exists())
        assertTrue("ic_favorite_outline.xml must exist", findFile("src/main/res/drawable/ic_favorite_outline.xml").exists())
    }

    @Test
    fun `testWaveV22Purge1F2HarmonicGlassGuardrails`() {
        assertFalse("LiquidGlass.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/ui/theme/LiquidGlass.kt").exists())
        assertFalse("ExpressiveMotion.kt must be purged", findFile("src/main/java/com/specttre404/lastxwave/ui/common/ExpressiveMotion.kt").exists())

        val tokens = com.specttre404.lastxwave.ui.theme.fusion.SyncreticThemeTokens
        assertEquals("Harmonic Glass", tokens.DESIGN_LANGUAGE_NAME)
        assertEquals(240, tokens.TARGET_FRAME_RATE_HZ)
        assertEquals(4.16f, tokens.FRAME_BUDGET_MS, 0.001f)
        assertEquals(100.0f, tokens.totalWeightSum(), 0.001f)

        val radius = tokens.concentricRadius(androidx.compose.ui.unit.Dp(28f), androidx.compose.ui.unit.Dp(8f))
        assertEquals(20.0f, radius.value, 0.001f)

        val engineText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/LiquidGlassEngine.kt").readText()
        assertTrue("LiquidGlassEngine must expose harmonicGlassSurface", engineText.contains("harmonicGlassSurface"))
        assertTrue("LiquidGlassEngine must use hazeGlass", engineText.contains(".hazeGlass("))
        assertTrue("LiquidGlassEngine must use style = Stroke(", engineText.contains("style = Stroke("))

        val agslText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/AgslShaderEngine.kt").readText()
        assertTrue("AgslShaderEngine must check isFinite()", agslText.contains("isFinite()"))

        val mainActivityText = findFile("src/main/java/com/specttre404/lastxwave/MainActivity.kt").readText()
        assertTrue("MainActivity must configure COLOR_MODE_HDR or COLOR_MODE_WIDE_COLOR_GAMUT", mainActivityText.contains("COLOR_MODE_HDR") || mainActivityText.contains("COLOR_MODE_WIDE_COLOR_GAMUT"))
    }

    @Test
    fun `testWaveV22MigratePolish2AGuardrails`() {
        val agslText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/AgslShaderEngine.kt").readText()
        assertTrue("AgslShaderEngine must check isFinite()", agslText.contains("isFinite()"))

        val serviceText = findFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlaybackService.kt").readText()
        assertTrue("MusicPlaybackService must distinctUntilChanged on current track", serviceText.contains("map { it.current }.distinctUntilChanged()"))
        assertFalse("MusicPlaybackService must contain zero WIFI_MODE_FULL_HIGH_PERF", serviceText.contains("WIFI_MODE_FULL_HIGH_PERF"))

        val tokens = com.specttre404.lastxwave.ui.theme.fusion.SyncreticThemeTokens
        val clampRadius = tokens.concentricRadius(androidx.compose.ui.unit.Dp(6f), androidx.compose.ui.unit.Dp(8f))
        assertEquals(4.0f, clampRadius.value, 0.001f)

        val statsRepoText = findFile("src/main/java/com/specttre404/lastxwave/data/repository/SongPlayStatsRepository.kt").readText()
        assertTrue("SongPlayStatsRepository must use runCatchingCancellable", statsRepoText.contains("runCatchingCancellable"))

        val miniPlayerText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/ExpressiveMiniPlayer.kt").readText()
        assertTrue("ExpressiveMiniPlayer must call concentricCornerDp", miniPlayerText.contains("concentricCornerDp("))
    }

    @Test
    fun `testWaveV22FeatureF1Guardrails`() {
        val agslText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/AgslShaderEngine.kt").readText()
        assertTrue("AgslShaderEngine must contain dither", agslText.contains("dither"))
        assertTrue("AgslShaderEngine must contain igNoise", agslText.contains("igNoise"))

        val scopeText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/AudioOscilloscopeView.kt").readText()
        assertTrue("AudioOscilloscopeView must use remember { Path() }", scopeText.contains("remember { Path() }"))
        assertTrue("AudioOscilloscopeView must call rewind()", scopeText.contains(".rewind()"))

        assertTrue("UniversalPlaylistImporter.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/data/playlist/UniversalPlaylistImporter.kt").exists())
        assertTrue("PlaylistAiScanner.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/data/playlist/PlaylistAiScanner.kt").exists())

        val importScreenText = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/ExternalPlaylistImportScreen.kt").readText()
        assertTrue("ExternalPlaylistImportScreen must reference scanReport or playlistAiScanner", importScreenText.contains("scanReport") || importScreenText.contains("playlistAiScanner"))
    }
}
