package com.specttre404.lastxwave

import com.specttre404.lastxwave.util.PrivacyAndAdShield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM15SecurityPrivacyTest {

    @Test
    fun testPrivacyAndAdShield_UrlBlocking() {
        assertTrue(PrivacyAndAdShield.isBlockedAdOrTrackerUrl("https://ad.doubleclick.net/ddm/trackclk"))
        assertTrue(PrivacyAndAdShield.isBlockedAdOrTrackerUrl("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js"))
        assertTrue(PrivacyAndAdShield.isBlockedAdOrTrackerUrl("https://app-measurement.com/a"))
        assertTrue(PrivacyAndAdShield.isBlockedAdOrTrackerUrl("https://music.youtube.com/youtubei/v1/log_event?alt=json"))
        assertTrue(PrivacyAndAdShield.isBlockedAdOrTrackerUrl("https://music.youtube.com/api/stats/ads?v=123"))
        assertTrue(PrivacyAndAdShield.isBlockedAdOrTrackerUrl("https://music.youtube.com/ptracking?c=1"))

        assertFalse(PrivacyAndAdShield.isBlockedAdOrTrackerUrl("https://rr1---sn-ab5szn7e.googlevideo.com/videoplayback?expire=123"))
        assertFalse(PrivacyAndAdShield.isBlockedAdOrTrackerUrl("https://music.youtube.com/youtubei/v1/player?key=123"))
        assertFalse(PrivacyAndAdShield.isBlockedAdOrTrackerUrl("https://lrclib.net/api/get?artist_name=Test&track_name=Song"))
        assertFalse(PrivacyAndAdShield.isBlockedAdOrTrackerUrl("https://archive.org/download/test_album/song.flac"))
    }

    @Test
    fun testPrivacyAndAdShield_TrackingParamStripping() {
        val original = "https://music.youtube.com/watch?v=dQw4w9WgXcQ&list=PL123&si=tracking_tag&utm_source=twitter&gclid=xyz123"
        val cleaned = PrivacyAndAdShield.stripTrackingParams(original)
        assertTrue(cleaned.contains("v=dQw4w9WgXcQ"))
        assertTrue(cleaned.contains("list=PL123"))
        assertFalse(cleaned.contains("si="))
        assertFalse(cleaned.contains("utm_source="))
        assertFalse(cleaned.contains("gclid="))
    }

    @Test
    fun testPrivacyAndAdShield_SecretRedaction() {
        val raw = "Exception with Bearer abc.def.ghi and key AIzaSy123456789012345678 and sk-proj-1234567890123456 and x-goog-api-key: secret123"
        val redacted = PrivacyAndAdShield.redactSensitiveData(raw)
        assertFalse(redacted.contains("AIzaSy123456789012345678"))
        assertFalse(redacted.contains("sk-proj-1234567890123456"))
        assertFalse(redacted.contains("secret123"))
        assertTrue(redacted.contains("[REDACTED]"))
    }

    @Test
    fun testCrashLoggerAndDiWiring() {
        val loggerFile = File("src/main/java/com/specttre404/lastxwave/util/LocalCrashDiagnostics.kt")
        assertTrue("LocalCrashDiagnostics.kt must exist", loggerFile.exists())
        val loggerText = loggerFile.readText()
        assertTrue("LocalCrashDiagnostics must redact sensitive data", loggerText.contains("PrivacyAndAdShield.redactSensitiveData("))
        assertFalse("LocalCrashDiagnostics must not contain deprecated thread.id", loggerText.contains("thread.id"))

        val diFile = File("src/main/java/com/specttre404/lastxwave/di/NetworkModule.kt")
        assertTrue("NetworkModule.kt must exist", diFile.exists())
        assertTrue("NetworkModule must wire AdAndTrackerShieldInterceptor", diFile.readText().contains("AdAndTrackerShieldInterceptor()"))

        val settingsFile = File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt")
        assertTrue("SettingsScreen.kt must exist", settingsFile.exists())
        val settingsText = (File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsScreen.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAboutSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsIntegrationsSection.kt").readText() + File("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsSystemDiagnosticsSection.kt").readText())
        assertTrue("SettingsScreen must render Ad & Tracker Blocker", settingsText.contains("Ad & Tracker Blocker"))
        assertTrue("SettingsScreen must preserve Anti-AI Music Shield", settingsText.contains("Anti-AI Music Shield"))

        val mainSourceDir = File("src/main/java")
        val files = mainSourceDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in files) {
            val content = file.readText()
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
}

