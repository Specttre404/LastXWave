package com.lastwave.app

import com.lastwave.app.ui.common.ChangelogRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM18AuditFixTest {

    @Test
    fun testCleanDisplayVersionLogic() {
        assertEquals("1.8.0", ChangelogRegistry.cleanDisplayVersion("1.8.0-HDR"))
        assertEquals("1.8.0", ChangelogRegistry.cleanDisplayVersion("v1.8.0+build.42"))
        assertEquals("2.0.0", ChangelogRegistry.cleanDisplayVersion("2.0.0"))
    }

    @Test
    fun testCirclePurgeInThemeAndSettings() {
        val themeText = File("src/main/java/com/lastwave/app/ui/theme/Theme.kt").readText()
        assertFalse("Theme.kt must contain ZERO drawCircle calls", themeText.contains("drawCircle("))

        val settingsCompText = File("src/main/java/com/lastwave/app/ui/settings/SettingsRedesignComponents.kt").readText()
        assertFalse("SettingsRedesignComponents.kt must contain ZERO drawCircle calls", settingsCompText.contains("drawCircle("))
    }

    @Test
    fun testHapticsAndManifestPermissions() {
        val manifestText = File("src/main/AndroidManifest.xml").readText()
        assertTrue("AndroidManifest must declare VIBRATE permission", manifestText.contains("android.permission.VIBRATE"))

        val hapticsText = File("src/main/java/com/lastwave/app/ui/common/ExpressiveHaptics.kt").readText()
        assertTrue("ExpressiveHaptics must use VibrationEffect", hapticsText.contains("VibrationEffect"))
        assertTrue("ExpressiveHaptics must use Vibrator", hapticsText.contains("Vibrator"))
    }

    @Test
    fun testMainShellAndSettingsWiring() {
        val shellText = File("src/main/java/com/lastwave/app/ui/shell/MainShell.kt").readText()
        assertTrue("MainShell must use changelogCheckedThisSession guard", shellText.contains("changelogCheckedThisSession"))
        assertTrue("MainShell must pass cleanVersion to ChangelogSheet", shellText.contains("versionName = cleanVersion"))

        val settingsText = File("src/main/java/com/lastwave/app/ui/settings/SettingsScreen.kt").readText()
        assertTrue("SettingsScreen AboutCard must display Version \$cleanVersion", settingsText.contains("Version \$cleanVersion"))
        assertFalse("SettingsScreen must not contain Canary Engineering Build in AboutCard", settingsText.contains("Canary Engineering Build"))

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
