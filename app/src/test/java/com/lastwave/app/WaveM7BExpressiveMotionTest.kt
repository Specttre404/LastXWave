package com.lastwave.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM7BExpressiveMotionTest {

    @Test
    fun testExpressiveMotion_ExposesCanonicalSpringPresets() {
        val motionFile = File("src/main/java/com/lastwave/app/ui/common/ExpressiveMotion.kt")
        assertTrue(motionFile.exists())
        val text = motionFile.readText()

        assertTrue("ExpressiveMotion must define snappy()", text.contains("fun <T> snappy()"))
        assertTrue("ExpressiveMotion must define spatial()", text.contains("fun <T> spatial()"))
        assertTrue("ExpressiveMotion must define liquidGlide()", text.contains("fun <T> liquidGlide()"))
        assertTrue("ExpressiveMotion must define playfulSettle()", text.contains("fun <T> playfulSettle()"))
    }

    @Test
    fun testExpressivePrimitives_DefinesRollingMetricBadgeAndMagneticSegments() {
        val primitivesFile = File("src/main/java/com/lastwave/app/ui/common/ExpressivePrimitives.kt")
        assertTrue(primitivesFile.exists())
        val text = primitivesFile.readText()

        assertTrue("ExpressivePrimitives must define RollingMetricBadge", text.contains("fun RollingMetricBadge"))
        assertTrue("ExpressivePrimitives must use tabular numerals fontFeatureSettings", text.contains("fontFeatureSettings = \"tnum\""))
        assertTrue("ExpressivePrimitives must define rememberMagneticSegmentShape", text.contains("fun rememberMagneticSegmentShape"))
    }

    @Test
    fun testLiveCallSites_WireRollingMetricBadgeAndMagneticSegments() {
        val playerHostFile = File("src/main/java/com/lastwave/app/ui/player/PlayerHost.kt")
        assertTrue(playerHostFile.exists())
        assertTrue("PlayerHost must render RollingMetricBadge", playerHostFile.readText().contains("RollingMetricBadge"))

        val connectedBtnGroupFile = File("src/main/java/com/lastwave/app/ui/common/ConnectedButtonGroup.kt")
        assertTrue(connectedBtnGroupFile.exists())
        assertTrue("ConnectedButtonGroup must call rememberMagneticSegmentShape", connectedBtnGroupFile.readText().contains("rememberMagneticSegmentShape("))
    }

    @Test
    fun testCanaryDevPaths_MemorySnapshotZeroArgsAndWindowCompatEdgeToEdge() {
        val appFile = File("src/main/java/com/lastwave/app/LastWaveApplication.kt")
        assertTrue(appFile.exists())
        val appText = appFile.readText()
        assertTrue("LastWaveApplication must call MemorySnapshot.capture()", appText.contains("MemorySnapshot.capture()"))
        assertFalse("LastWaveApplication must not pass level to capture", appText.contains("MemorySnapshot.capture(level)"))

        val mainActivityFile = File("src/main/java/com/lastwave/app/MainActivity.kt")
        assertTrue(mainActivityFile.exists())
        val mainText = mainActivityFile.readText()
        assertTrue("MainActivity must use WindowCompat", mainText.contains("WindowCompat"))
        assertFalse("MainActivity must not import activity.enableEdgeToEdge", mainText.contains("import androidx.activity.enableEdgeToEdge"))
    }
}
