package com.lastwave.app

import com.lastwave.app.ui.common.ChangelogRegistry
import com.lastwave.app.data.update.AppHealthChecker
import com.lastwave.app.data.update.AppUpdateChecker
import com.lastwave.app.data.update.HealthLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM17UpdateHealthTest {

    @Test
    fun testVersionComparisonLogic() {
        assertTrue(AppUpdateChecker.isNewerVersion("v2.0.0", "1.7.0"))
        assertTrue(AppUpdateChecker.isNewerVersion("v1.8.0-canary", "1.7.0"))
        assertFalse(AppUpdateChecker.isNewerVersion("v1.7.0", "1.7.0"))
        assertFalse(AppUpdateChecker.isNewerVersion("v1.6.9", "1.7.0"))
    }

    @Test
    fun testAppHealthReportCalculation() {
        val reportOptimal = AppHealthChecker.runFullCheck(
            context = null,
            nativeDspReady = true,
            adShieldBlockedCount = 5,
            aiShieldEnabled = true,
            aiBlockedCount = 2,
            diskCacheBytes = 10 * 1024 * 1024L,
            diskCacheQuotaBytes = 100 * 1024 * 1024L,
        )
        assertEquals(6, reportOptimal.items.size)
        assertEquals(100, reportOptimal.scorePercent)

        val reportDegraded = AppHealthChecker.runFullCheck(
            context = null,
            nativeDspReady = false,
            adShieldBlockedCount = 0,
            aiShieldEnabled = false,
            aiBlockedCount = 0,
            diskCacheBytes = 10 * 1024 * 1024L,
            diskCacheQuotaBytes = 100 * 1024 * 1024L,
        )
        assertEquals(6, reportDegraded.items.size)
        assertTrue(reportDegraded.scorePercent < 100)
    }

    @Test
    fun testChangelogRegistryIntegrity() {
        assertTrue(ChangelogRegistry.UPGRADES_SINCE_V1_7_0.isNotEmpty())
        val titles = ChangelogRegistry.UPGRADES_SINCE_V1_7_0.map { it.title }
        assertTrue(titles.contains("Audio Engine & Playback"))
        assertTrue(titles.contains("True Audio Telemetry"))
        assertTrue(titles.contains("Security, Privacy & Shields"))
        assertTrue(titles.contains("System, External APIs & Diagnostics"))
    }

    @Test
    fun testManifestAndSettingsWiring() {
        val manifestText = File("src/main/AndroidManifest.xml").readText()
        assertFalse("AndroidManifest must NOT declare REQUEST_INSTALL_PACKAGES", manifestText.contains("REQUEST_INSTALL_PACKAGES"))

        val settingsText = (File("src/main/java/com/lastwave/app/ui/settings/SettingsScreen.kt").readText() + File("src/main/java/com/lastwave/app/ui/settings/SettingsAboutSection.kt").readText() + File("src/main/java/com/lastwave/app/ui/settings/SettingsIntegrationsSection.kt").readText() + File("src/main/java/com/lastwave/app/ui/settings/SettingsSystemDiagnosticsSection.kt").readText())
        assertTrue("SettingsScreen must render Overall App Health Check", settingsText.contains("Overall App Health Check"))
        assertTrue("SettingsScreen must render Patch Notes & Changelogs", settingsText.contains("Patch Notes & Changelogs"))

        val shellText = File("src/main/java/com/lastwave/app/ui/shell/MainShell.kt").readText()
        assertTrue("MainShell must wire ChangelogSheet", shellText.contains("ChangelogSheet"))
        assertTrue("MainShell must wire AppUpdateChecker", shellText.contains("AppUpdateChecker"))
        assertTrue("MainShell must render in-app update banner", shellText.contains("Open on GitHub"))

        val updaterText = File("src/main/java/com/lastwave/app/data/update/AppUpdateManager.kt").readText()
        assertTrue("AppUpdateManager must define sharedHttpClient", updaterText.contains("sharedHttpClient"))
        assertTrue("AppUpdateManager must close HTTP responses with use", updaterText.contains(".use {"))

        val miniPlayerText = File("src/main/java/com/lastwave/app/ui/player/ExpressiveMiniPlayer.kt").readText()
        assertTrue("ExpressiveMiniPlayer must wire ExpressiveHaptics confirm", miniPlayerText.contains("ExpressiveHaptics.confirm("))
        assertTrue("ExpressiveMiniPlayer must wire ExpressiveHaptics thud", miniPlayerText.contains("ExpressiveHaptics.thud("))

        val serviceText = File("src/main/java/com/lastwave/app/playback/MusicPlaybackService.kt").readText()
        assertTrue("MusicPlaybackService must set Notification.VISIBILITY_PUBLIC", serviceText.contains("Notification.VISIBILITY_PUBLIC"))

        assertTrue("SettingsScreen must render LinearProgressIndicator", settingsText.contains("LinearProgressIndicator("))
        assertTrue("SettingsScreen must render True Bit-Exact Audio Telemetry in AboutCard", settingsText.contains("True Bit-Exact Audio Telemetry"))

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

