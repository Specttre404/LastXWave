package com.specttre404.lastxwave

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaveM7BExpressiveMotionTest {

    @Test
    fun testExpressiveMotion_ExposesCanonicalSpringPresets() {
        val motionFile = File("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/ExpressiveMotionAndShapes.kt")
        assertTrue(motionFile.exists())
        val text = motionFile.readText()

        assertTrue("ExpressiveMotion must define snappy()", text.contains("fun <T> snappy()"))
        assertTrue("ExpressiveMotion must define spatial()", text.contains("fun <T> spatial()"))
        assertTrue("ExpressiveMotion must define liquidGlide()", text.contains("fun <T> liquidGlide()"))
        assertTrue("ExpressiveMotion must define playfulSettle()", text.contains("fun <T> playfulSettle()"))

        assertTrue("snappy damping 0.78f stiffness 680f", text.contains("0.78f") && text.contains("680f"))
        assertTrue("spatial damping 0.82f stiffness 480f", text.contains("0.82f") && text.contains("480f"))
        assertTrue("liquidGlide damping 0.88f stiffness 320f", text.contains("0.88f") && text.contains("320f"))
        assertTrue("playfulSettle damping 0.72f stiffness 540f", text.contains("0.72f") && text.contains("540f"))
    }

    @Test
    fun testExpressivePrimitives_DefinesRollingMetricBadgeAndMagneticSegments() {
        val primitivesFile = File("src/main/java/com/specttre404/lastxwave/ui/common/ExpressivePrimitives.kt")
        assertTrue(primitivesFile.exists())
        val text = primitivesFile.readText()

        assertTrue("ExpressivePrimitives must define RollingMetricBadge", text.contains("fun RollingMetricBadge"))
        assertTrue("ExpressivePrimitives must check LocalReducedMotion.current", text.contains("LocalReducedMotion.current"))
        assertTrue("ExpressivePrimitives must use tabular numerals fontFeatureSettings", text.contains("fontFeatureSettings = \"tnum\""))
        assertTrue("ExpressivePrimitives must define rememberMagneticSegmentShape", text.contains("fun rememberMagneticSegmentShape"))
        assertTrue("ExpressivePrimitives must animate corners 20.dp / 6.dp", text.contains("20.dp") && text.contains("6.dp"))
    }

    @Test
    fun testLiveCallSites_WireRollingMetricBadgeAndMagneticSegments() {
        val playerHostFile = File("src/main/java/com/specttre404/lastxwave/ui/player/PlayerHost.kt")
        assertTrue(playerHostFile.exists())
        assertTrue("PlayerHost must render RollingMetricBadge", playerHostFile.readText().contains("RollingMetricBadge"))

        val connectedBtnGroupFile = File("src/main/java/com/specttre404/lastxwave/ui/common/ConnectedButtonGroup.kt")
        assertTrue(connectedBtnGroupFile.exists())
        assertTrue("ConnectedButtonGroup must call rememberMagneticSegmentShape", connectedBtnGroupFile.readText().contains("rememberMagneticSegmentShape("))

        val expressiveShapesFile = File("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/ExpressiveMotionAndShapes.kt")
        assertTrue(expressiveShapesFile.exists())
        assertTrue("ExpressiveMotionAndShapes must call rememberMagneticSegmentShape", expressiveShapesFile.readText().contains("rememberMagneticSegmentShape("))
    }

    @Test
    fun testCanaryDevPaths_MemorySnapshotZeroArgsAndWindowCompatEdgeToEdge() {
        val appFile = File("src/main/java/com/specttre404/lastxwave/LastWaveApplication.kt")
        assertTrue(appFile.exists())
        val appText = appFile.readText()
        assertTrue("LastWaveApplication must call MemorySnapshot.capture()", appText.contains("MemorySnapshot.capture()"))
        assertFalse("LastWaveApplication must not pass level to capture", appText.contains("MemorySnapshot.capture(level)"))
        assertTrue("LastWaveApplication must call memoryCacheMaxSizePercentWhileInBackground(0.25)", appText.contains("memoryCacheMaxSizePercentWhileInBackground(0.25)"))

        val typeFile = File("src/main/java/com/specttre404/lastxwave/ui/theme/Type.kt")
        assertTrue(typeFile.exists())
        assertTrue("Type.kt must use LineHeightStyle.Mode.PerLine", typeFile.readText().contains("LineHeightStyle.Mode.PerLine"))

        val mainActivityFile = File("src/main/java/com/specttre404/lastxwave/MainActivity.kt")
        assertTrue(mainActivityFile.exists())
        val mainText = mainActivityFile.readText()
        assertTrue("MainActivity must use WindowCompat.enableEdgeToEdge", mainText.contains("WindowCompat.enableEdgeToEdge("))
        assertFalse("MainActivity must not import activity.enableEdgeToEdge", mainText.contains("import androidx.activity.enableEdgeToEdge"))
    }
}
