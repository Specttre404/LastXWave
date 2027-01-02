package com.specttre404.lastxwave

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveV28GCloudPressKitTest {

    private fun projectFile(relativePath: String): File {
        val stripped = relativePath.removePrefix("app/")
        val candidates = listOf(
            File(relativePath),
            File("../$relativePath"),
            File(stripped),
            File("app/$relativePath"),
        )
        return candidates.firstOrNull { it.exists() } ?: File(relativePath)
    }

    @Test
    fun testZeroReleaseBloatPressKitIsolation() {
        val debugSeeder = projectFile("app/src/debug/java/com/specttre404/lastxwave/debug/PressKitDemoSeeder.kt")
        assertTrue("Debug PressKitDemoSeeder.kt must exist under app/src/debug/", debugSeeder.exists())

        val mainSeeder = projectFile("app/src/main/java/com/specttre404/lastxwave/debug/PressKitDemoSeeder.kt")
        assertFalse("PressKitDemoSeeder.kt must NOT exist under app/src/main/", mainSeeder.exists())

        val releaseSeeder = projectFile("app/src/release/java/com/specttre404/lastxwave/debug/PressKitDemoSeeder.kt")
        assertFalse("PressKitDemoSeeder.kt must NOT exist under app/src/release/", releaseSeeder.exists())

        val releaseRegistry = projectFile("app/src/release/java/com/specttre404/lastxwave/debug/PressKitSeedRegistry.kt")
        assertTrue("Release no-op PressKitSeedRegistry.kt must exist", releaseRegistry.exists())
        val releaseText = releaseRegistry.readText()
        assertTrue("Release PressKitSeedRegistry must be a no-op", releaseText.contains("= Unit"))
        assertFalse("Release PressKitSeedRegistry must NOT reference PressKitDemoSeeder", releaseText.contains("PressKitDemoSeeder"))

        val mainRoot = projectFile("app/src/main/java")
        val hits = mainRoot.walkTopDown().filter { it.isFile && it.extension == "kt" && it.readText().contains("PressKitDemoSeeder") }.toList()
        assertTrue("Zero references to PressKitDemoSeeder allowed under src/main/: $hits", hits.isEmpty())
    }

    @Test
    fun testCloudArm64HarvesterWorkflowAndInjectorIntegrity() {
        val workflowFile = projectFile(".github/workflows/harvest-presskit.yml")
        assertTrue("harvest-presskit.yml must exist", workflowFile.exists())
        val wf = workflowFile.readText()
        assertTrue("Workflow must support workflow_dispatch", wf.contains("workflow_dispatch:"))
        assertTrue("Workflow must run on macos-latest Apple Silicon", wf.contains("runs-on: macos-latest"))
        assertTrue("Workflow must target arch: arm64-v8a", wf.contains("arch: arm64-v8a"))
        assertTrue("Workflow must use target: google_apis", wf.contains("target: google_apis"))
        assertTrue("Workflow must keep animations enabled for Venom flip", wf.contains("disable-animations: false"))
        assertTrue("Workflow must invoke PressKitCaptureTest", wf.contains("PressKitCaptureTest"))
        assertTrue("Workflow must invoke scripts/wire_presskit_gallery.py", wf.contains("scripts/wire_presskit_gallery.py"))
        assertTrue("Workflow must target com.specttre404.lastxwave.test", wf.contains("com.specttre404.lastxwave.test"))

        val injector = projectFile("scripts/wire_presskit_gallery.py")
        assertTrue("scripts/wire_presskit_gallery.py must exist", injector.exists())
        val py = injector.readText()
        assertTrue("Injector must verify PNG magic bytes", py.contains("PNG_MAGIC") && py.contains("IHDR"))
        assertTrue("Injector must verify website/index.html byte parity", py.contains("website_path") && py.contains("sha256"))

        val docsBytes = projectFile("docs/index.html").readBytes()
        val websiteBytes = projectFile("website/index.html").readBytes()
        assertTrue("docs/index.html and website/index.html must be byte-identical", docsBytes.contentEquals(websiteBytes))
        assertFalse(
            "docs/index.html must have zero UTF-8 BOM",
            docsBytes.size >= 3 && docsBytes[0] == 0xEF.toByte() && docsBytes[1] == 0xBB.toByte() && docsBytes[2] == 0xBF.toByte(),
        )
        val html = docsBytes.toString(Charsets.UTF_8)
        val readme = projectFile("README.md").readText()
        val neonRegex = Regex("""\bneon\b""", RegexOption.IGNORE_CASE)
        assertEquals(false, neonRegex.containsMatchIn(html))
        assertEquals(false, neonRegex.containsMatchIn(readme))

        listOf("<!-- PRESSKIT_GALLERY_START -->", "<!-- PRESSKIT_GALLERY_END -->").forEach { marker ->
            assertTrue("README.md missing $marker", readme.contains(marker))
            assertTrue("docs/index.html missing $marker", html.contains(marker))
        }
        val firstShot = projectFile("fastlane/metadata/android/en-US/images/phoneScreenshots/1.png")
        if (!firstShot.exists()) {
            assertFalse("README must NOT link unharvested docs/assets/screenshots/1.webp before CI run", readme.contains("docs/assets/screenshots/1.webp"))
            assertFalse("docs/index.html must NOT link unharvested assets/screenshots/1.webp before CI run", html.contains("assets/screenshots/1.webp"))
        } else {
            (1..5).forEach { n ->
                assertTrue("Missing harvested docs/assets/screenshots/$n.webp", projectFile("docs/assets/screenshots/$n.webp").exists())
            }
        }
    }
}
