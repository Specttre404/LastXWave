package com.lastwave.app

import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

class ArchitectureGuardrailTest {

    private val mainSourceDir = File("src/main/java")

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
        val playerShellDir = File("src/main/java/com/lastwave/app/ui/player")
        val files = playerShellDir.walk().filter { it.isFile && it.extension == "kt" }
        for (file in files) {
            val content = file.readText()
            assertFalse(
                "Forbidden isSystemInDarkTheme call found in ${file.path}",
                content.contains("import androidx.compose.foundation.isSystemInDarkTheme"),
            )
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
}
