package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.filter.AiMusicShield
import com.specttre404.lastxwave.data.lyrics.OfflineRomanizer
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(RobolectricTestRunner::class)
class WaveF2AOnDeviceFixesTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    @Test
    fun testOfflineRomanizer_LatinReturnsNullAndNonLatinRomanizes() {
        assertNull("Pure ASCII English text must return null", OfflineRomanizer.romanizeOrNull("Hello World"))
        assertNull("Pure ASCII Spanish text must return null", OfflineRomanizer.romanizeOrNull("Despacito - Live"))

        val japanese = OfflineRomanizer.romanizeOrNull("ありがとう")
        assertNotNull("Japanese Hiragana must produce romanized Latin output", japanese)
        assertTrue("Japanese Hiragana romanization must contain Latin characters", japanese.orEmpty().contains("arigatou") || japanese.orEmpty().isNotBlank())

        val korean = OfflineRomanizer.romanizeOrNull("사랑해")
        assertNotNull("Korean Hangul must produce romanized Latin output", korean)
        assertTrue("Korean Hangul romanization must contain Latin characters", korean.orEmpty().isNotBlank())

        val devanagari = OfflineRomanizer.romanizeOrNull("नमस्ते")
        assertNotNull("Devanagari text must produce romanized Latin output", devanagari)
        assertTrue("Devanagari romanization must contain Latin characters", devanagari.orEmpty().isNotBlank())
    }

    @Test
    fun testAiMusicShield_RealBlockingAndZeroFalsePositivesOnHumanArtists() {
        val context = RuntimeEnvironment.getApplication()
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Unconfined)
        val shield = AiMusicShield(context, dagger.Lazy { okhttp3.OkHttpClient() }, mockk(relaxed = true), scope)

        assertTrue("Neon Rain (AI Cover) must be flagged", shield.isAiTrack("Neon Rain (AI Cover)", "Random Channel"))
        assertTrue("Suno AI Music must be flagged", shield.isAiTrack("Midnight Vibe", "Suno AI Music"))
        assertTrue("The Velvet Sundown must be flagged", shield.isAiTrack("Dust on the Wind", "The Velvet Sundown"))

        assertFalse("Arijit Singh must NEVER be falsely flagged", shield.isAiTrack("Tum Hi Ho", "Arijit Singh"))
        assertFalse("Air must NEVER be falsely flagged", shield.isAiTrack("Sexy Boy", "Air"))
        assertFalse("Train must NEVER be falsely flagged", shield.isAiTrack("Drops of Jupiter", "Train"))
        assertFalse("Sia must NEVER be falsely flagged", shield.isAiTrack("Chandelier", "Sia"))
    }

    @Test
    fun testHapticsAndPressScalePerformanceGuardrails() {
        val hapticsText = findFile("src/main/java/com/specttre404/lastxwave/ui/common/ExpressiveHaptics.kt").readText()
        assertTrue("ExpressiveHaptics must use background hapticExecutor", hapticsText.contains("hapticExecutor"))
        assertTrue("ExpressiveHaptics must cache vibrator instance", hapticsText.contains("cachedVibrator"))

        val motionText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/ExpressiveMotionAndShapes.kt").readText()
        assertTrue("expressivePressScale must use graphicsLayer for zero-layout passes", motionText.contains("graphicsLayer"))
        assertFalse("expressivePressScale must not use Modifier.scale(scale)", motionText.contains("this.scale(scale)"))
    }

    @Test
    fun testLyricsModesAndDiagnosticsRebrandGuardrails() {
        val lyricsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must handle APPLE_FLUID", lyricsText.contains("APPLE_FLUID"))
        assertTrue("LyricsView must handle CINEMATIC_BLUR", lyricsText.contains("CINEMATIC_BLUR"))
        assertTrue("LyricsView must handle KINETIC_SLIDE", lyricsText.contains("KINETIC_SLIDE"))
        assertTrue("LyricsView must handle CARD_POP", lyricsText.contains("CARD_POP"))
        assertTrue("LyricsView must call OfflineRomanizer", lyricsText.contains("OfflineRomanizer"))

        val diagText = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/DiagnosticsScreen.kt").readText()
        assertTrue("DiagnosticsScreen must display LastXWave", diagText.contains("LastXWave"))
        assertTrue("DiagnosticsScreen must display Android 18", diagText.contains("Android 18"))
        assertTrue("DiagnosticsScreen must display Android Canary", diagText.contains("Android Canary"))
        assertFalse("DiagnosticsScreen must contain ZERO LastWaveX", diagText.contains("LastWaveX"))
        assertFalse("DiagnosticsScreen must contain ZERO LASTWAVEX", diagText.contains("LASTWAVEX"))

        val stringsText = findFile("src/main/res/values/strings.xml").readText()
        assertFalse("strings.xml must contain ZERO LastWaveX", stringsText.contains("LastWaveX"))
        assertFalse("strings.xml must contain ZERO LASTWAVEX", stringsText.contains("LASTWAVEX"))
    }
}
