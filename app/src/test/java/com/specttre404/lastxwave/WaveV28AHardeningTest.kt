package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.local.CipherBackend
import com.specttre404.lastxwave.data.local.EncryptedPreferenceCodec
import com.specttre404.lastxwave.di.NetworkModule
import com.specttre404.lastxwave.playback.NativePcmAudioProcessor
import com.specttre404.lastxwave.playback.UsbDacVolumeController
import java.io.File
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveV28AHardeningTest {

    private fun projectFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("../$relativePath"),
            File("app/$relativePath"),
        )
        return candidates.firstOrNull { it.exists() } ?: File(relativePath)
    }

    @Test
    fun manifestAliasesSingleTopAndDefaultLauncherLock() {
        val manifest = projectFile("app/src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android:launchMode=\"singleTop\""))
        assertTrue(manifest.contains("android:targetActivity=\"com.specttre404.lastxwave.MainActivity\""))
        val aliasMatches = Regex("<activity-alias[\\s\\S]*?</activity-alias>").findAll(manifest).toList()
        assertEquals("Expected exactly 4 launcher activity-aliases", 4, aliasMatches.size)
        val enabledAliases = aliasMatches.count { it.value.contains("android:enabled=\"true\"") }
        assertEquals("Expected exactly 1 enabled launcher alias by default", 1, enabledAliases)
        aliasMatches.forEach { m ->
            assertTrue(m.value.contains("android:exported=\"true\""))
            assertTrue(m.value.contains("android.intent.action.MAIN"))
            assertTrue(m.value.contains("android.intent.category.LAUNCHER"))
            assertTrue(m.value.contains("android:targetActivity=\"com.specttre404.lastxwave.MainActivity\""))
        }
    }

    @Test
    fun encryptedPreferenceCodecHandlesPlaintextAndCorruptCiphertext() {
        val failingBackend = object : CipherBackend {
            override fun encrypt(plaintext: String, associatedData: String): String = error("keystore unavailable")
            override fun decrypt(ciphertext: String, associatedData: String): String = error("corrupt keyset")
        }
        assertEquals("legacy_plain_token", EncryptedPreferenceCodec.decode("legacy_plain_token", failingBackend))
        assertEquals("", EncryptedPreferenceCodec.decode("enc:v1:corrupted_payload", failingBackend))
        assertEquals("secret", EncryptedPreferenceCodec.encode("secret", failingBackend))

        val secureVault = projectFile("app/src/main/java/com/specttre404/lastxwave/util/SecureVault.kt").readText()
        assertTrue(secureVault.contains("catch (_: Throwable)"))
        val dataStoreModule = projectFile("app/src/main/java/com/specttre404/lastxwave/di/DataStoreModule.kt").readText()
        assertTrue(dataStoreModule.contains("ReplaceFileCorruptionHandler"))
        val dbModule = projectFile("app/src/main/java/com/specttre404/lastxwave/di/DatabaseModule.kt").readText()
        assertTrue(dbModule.contains("quarantineIfCorruptDb"))
        assertTrue(dbModule.contains("SQLite format 3"))
    }

    @Test
    fun appIconManagerUsesExplicitClassNamesAndEnablesBeforeDisabling() {
        val iconMgr = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/theme/AppIconManager.kt").readText()
        assertTrue(iconMgr.contains("com.specttre404.lastxwave.MainActivityDefaultAlias"))
        assertTrue(iconMgr.contains("Result<Unit>"))
        val enableIdx = iconMgr.indexOf("COMPONENT_ENABLED_STATE_ENABLED")
        val disableIdx = iconMgr.indexOf("COMPONENT_ENABLED_STATE_DISABLED")
        assertTrue("Target alias must be enabled BEFORE disabling other aliases", enableIdx in 0 until disableIdx)
    }

    @Test
    fun proguardKeepsR8FullModeJniAndSerializables() {
        val rules = projectFile("app/proguard-rules.pro").readText()
        listOf(
            "com.specttre404.lastxwave.data.ringtone.**",
            "com.specttre404.lastxwave.data.metadata.**",
            "com.specttre404.lastxwave.playback.NativeAudioEngine",
            "MainActivity*Alias",
            "KSerializer",
            "PrivacyNetworkConfig",
            "OutputAudioProfile",
        ).forEach { token ->
            assertTrue("proguard-rules.pro missing keep token: $token", rules.contains(token))
        }
    }

    @Test
    fun unifiedNetworkDoHProxyAndCacheUrlOverride() {
        val stripped = NetworkModule.stripEphemeralCacheParams(
            "https://i.ytimg.com/vi/abc123/hqdefault.jpg?sqp=xyz&rs=def&expire=999&sig=secret&keep=1".toHttpUrl(),
        )
        assertEquals("1", stripped.queryParameter("keep"))
        assertEquals(null, stripped.queryParameter("sqp"))
        assertEquals(null, stripped.queryParameter("rs"))
        assertEquals(null, stripped.queryParameter("expire"))
        assertEquals(null, stripped.queryParameter("sig"))

        val nonArtwork = "https://api.example.com/v1?sqp=keep&sig=keep".toHttpUrl()
        assertEquals(nonArtwork, NetworkModule.stripEphemeralCacheParams(nonArtwork))

        val networkModule = projectFile("app/src/main/java/com/specttre404/lastxwave/di/NetworkModule.kt").readText()
        assertTrue(networkModule.contains("redactQueryParams"))
        val appText = projectFile("app/src/main/java/com/specttre404/lastxwave/LastWaveApplication.kt").readText()
        assertTrue(appText.contains("cacheUrlOverride"))
        assertTrue(appText.contains("customRoutingActive"))
        assertTrue(appText.contains("HttpEngineNetworkFetcherFactory"))

        listOf(
            "app/src/main/java/com/specttre404/lastxwave/data/eq/AutoEqRepository.kt",
            "app/src/main/java/com/specttre404/lastxwave/data/music/potoken/BotGuardTokenGenerator.kt",
            "app/src/main/java/com/specttre404/lastxwave/data/update/AppUpdateManager.kt",
        ).forEach { path ->
            val src = projectFile(path).readText()
            assertTrue("$path must wire PrivacyDnsAndProxy", src.contains("PrivacyDnsAndProxy.dynamicDns"))
            assertTrue("$path must wire AdAndTrackerShieldInterceptor", src.contains("AdAndTrackerShieldInterceptor"))
        }
    }

    @Test
    fun cppDspUsesSoxrClicklessRampOffloadGuardAndDualPathMeters() {
        val dspCpp = projectFile("app/src/main/cpp/DspProcessor.cpp").readText()
        val dspH = projectFile("app/src/main/cpp/DspProcessor.h").readText()
        val audioEngineCpp = projectFile("app/src/main/cpp/AudioEngine.cpp").readText()
        assertTrue(dspCpp.contains("#include <soxr.h>"))
        assertTrue(dspCpp.contains("soxr_oneshot"))
        assertTrue(dspCpp.contains("fadeInRemaining_"))
        val convolverProcessBody = dspCpp.substringAfter("PartitionedConvolver::process(").substringBefore("setConvolutionImpulseResponse(")
        assertFalse("RT convolver process must stay lock-free", convolverProcessBody.contains("lock_guard"))
        assertTrue(dspH.contains("isAnySoftwareDspActive()"))
        assertTrue(audioEngineCpp.contains("!oboeDsp_.isAnySoftwareDspActive()"))

        val metersOut = FloatArray(4)
        NativePcmAudioProcessor.publishMeters(-6.5f, -5.2f, -14.1f, 0.92f)
        assertTrue(NativePcmAudioProcessor.copyFreshMeters(metersOut))
        assertEquals(-6.5f, metersOut[0], 0.01f)
        assertEquals(-5.2f, metersOut[1], 0.01f)
        assertEquals(-14.1f, metersOut[2], 0.01f)
        assertEquals(0.92f, metersOut[3], 0.01f)

        val engineKt = projectFile("app/src/main/java/com/specttre404/lastxwave/playback/NativeAudioEngine.kt").readText()
        assertTrue(engineKt.contains("NativePcmAudioProcessor.copyFreshMeters"))
    }

    @Test
    fun securityInsetsReducedMotionVolumeAndPrefetchHardening() {
        val mainActivity = projectFile("app/src/main/java/com/specttre404/lastxwave/MainActivity.kt").readText()
        assertTrue(mainActivity.contains("flagSecureAlwaysOn"))
        assertTrue(mainActivity.contains("incognitoGhostMode"))
        assertTrue(mainActivity.contains("FLAG_SECURE"))
        assertTrue(mainActivity.contains("!vaultLockAppEnabled || !canUseLock"))

        val service = projectFile("app/src/main/java/com/specttre404/lastxwave/playback/MusicPlaybackService.kt").readText()
        assertTrue(service.contains("isVaultBlocked()"))
        assertTrue(service.contains("createVolumeProvider"))
        assertTrue(service.contains("SupervisorJob() + Dispatchers.IO"))

        val automix = projectFile("app/src/main/java/com/specttre404/lastxwave/playback/MusicPlayerAutomixDelegate.kt").readText()
        assertTrue(automix.contains("isWifiTransportActive()"))
        assertTrue(automix.substringAfter("fun MusicPlayer.cacheCurrentTrackStream").contains("wifiOnlyPrefetch"))

        listOf(
            "app/src/main/java/com/specttre404/lastxwave/ui/local/TagEditorSheet.kt",
            "app/src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAppearanceSection.kt",
            "app/src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt",
            "app/src/main/java/com/specttre404/lastxwave/ui/settings/SettingsPrivacyBlockerSection.kt",
        ).forEach { path ->
            assertTrue("$path must use imePadding()", projectFile(path).readText().contains(".imePadding()"))
        }

        val metersUi = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/player/RealtimeAudioMetersOverlay.kt").readText()
        assertTrue(metersUi.contains("LocalReducedMotion"))
        assertTrue(metersUi.contains("BATTERY_SAVER"))
        assertTrue(metersUi.contains("67L"))

        val lyricsUi = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue(lyricsUi.contains("skipLyricBlur"))

        UsbDacVolumeController.setVolumeSteps(50)
        assertEquals(50, UsbDacVolumeController.sanitizeSteps(50))
        UsbDacVolumeController.applyNormalizedStep(25)
        assertEquals(25, UsbDacVolumeController.currentNormalizedStep)
        UsbDacVolumeController.setVolumeSteps(30)
    }

    @Test
    fun algoSpeakOnlyLintAndMusicPlayerSlimming() {
        val forbiddenLiterals = listOf(
            "Text(\"Cancel\"",
            "Text(\"Save\"",
            "Text(\"Delete\"",
            "Text(\"Loading...\"",
            "Text(\"Invalid URL\"",
            "Text(\"Permission required\"",
        )
        val uiRoot = projectFile("app/src/main/java/com/specttre404/lastxwave/ui")
        val hits = mutableListOf<String>()
        uiRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val text = file.readText()
                forbiddenLiterals.forEach { lit ->
                    if (text.contains(lit)) {
                        hits.add("${file.name}: $lit")
                    }
                }
            }
        assertTrue("Found plain-English button literals violating AlgoSpeak-only policy: $hits", hits.isEmpty())

        val stringsXml = projectFile("app/src/main/res/values/strings.xml").readText()
        assertFalse("strings.xml must contain ZERO standalone HDR", Regex("\\bHDR\\b").containsMatchIn(stringsXml))
        val diagnostics = projectFile("app/src/main/java/com/specttre404/lastxwave/ui/settings/DiagnosticsScreen.kt").readText()
        assertFalse("DiagnosticsScreen.kt must contain ZERO standalone HDR", Regex("\"[^\"]*\\bHDR\\b[^\"]*\"").containsMatchIn(diagnostics))

        val musicPlayerLines = projectFile("app/src/main/java/com/specttre404/lastxwave/playback/MusicPlayer.kt").readLines().size
        assertTrue("MusicPlayer.kt must be slimmed < 2850 lines (was $musicPlayerLines)", musicPlayerLines < 2850)
    }
}
