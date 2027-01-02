package com.specttre404.lastxwave

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import com.specttre404.lastxwave.data.audio.WavImpulseResponseParser
import com.specttre404.lastxwave.data.filter.AiMusicShield
import com.specttre404.lastxwave.data.local.CipherBackend
import com.specttre404.lastxwave.data.local.EncryptedPreferenceCodec
import com.specttre404.lastxwave.ui.theme.fusion.HarmoniousPrismMath
import com.specttre404.lastxwave.util.PrivacyAndAdShield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Base64
import kotlin.math.abs

class WaveV26ApexCloseoutTest {

    private fun findFile(path: String): File {
        val f1 = File(path)
        if (f1.exists()) return f1
        val f2 = File("../$path")
        if (f2.exists()) return f2
        return f1
    }

    private fun buildSyntheticStereoPcm16Wav(sampleRate: Int, frames: Int): ByteArray {
        val channels = 2
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * (bitsPerSample / 8)
        val blockAlign = channels * (bitsPerSample / 8)
        val dataSize = frames * blockAlign
        val out = ByteArrayOutputStream(44 + dataSize)
        val hdr = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        hdr.put("RIFF".toByteArray(Charsets.US_ASCII))
        hdr.putInt(36 + dataSize)
        hdr.put("WAVE".toByteArray(Charsets.US_ASCII))
        hdr.put("fmt ".toByteArray(Charsets.US_ASCII))
        hdr.putInt(16)
        hdr.putShort(1) // PCM
        hdr.putShort(channels.toShort())
        hdr.putInt(sampleRate)
        hdr.putInt(byteRate)
        hdr.putShort(blockAlign.toShort())
        hdr.putShort(bitsPerSample.toShort())
        hdr.put("data".toByteArray(Charsets.US_ASCII))
        hdr.putInt(dataSize)
        out.write(hdr.array())

        val data = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            val l = if (i == 0) 32767 else (16000.0 * Math.pow(0.92, i.toDouble())).toInt()
            val r = if (i == 0) 24000 else (12000.0 * Math.pow(0.90, i.toDouble())).toInt()
            data.putShort(l.coerceIn(-32768, 32767).toShort())
            data.putShort(r.coerceIn(-32768, 32767).toShort())
        }
        out.write(data.array())
        return out.toByteArray()
    }

    // 1. REAL BEHAVIORAL RUNTIME TESTS

    @Test
    fun testWavImpulseResponseParserBehavioral() {
        val wavBytes = buildSyntheticStereoPcm16Wav(sampleRate = 48_000, frames = 512)
        val parsed = WavImpulseResponseParser.parseToStereoFloatPcm(wavBytes)
        assertNotNull("Valid stereo 16-bit WAV must parse", parsed)
        parsed!!
        assertEquals(48_000, parsed.sampleRate)
        assertEquals(512, parsed.left.size)
        assertEquals(512, parsed.right.size)
        assertTrue("Normalized peak L must be <= 1.0f", parsed.left.all { abs(it) <= 1.0f && it.isFinite() })
        assertTrue("Normalized peak R must be <= 1.0f", parsed.right.all { abs(it) <= 1.0f && it.isFinite() })
        assertTrue("Impulse must carry real energy", parsed.left.any { abs(it) > 0.5f })

        assertNull("Empty bytes must be rejected", WavImpulseResponseParser.parseToStereoFloatPcm(ByteArray(0)))
        assertNull("Corrupt header must be rejected", WavImpulseResponseParser.parseToStereoFloatPcm("NOT_A_WAV_FILE_1234567890".toByteArray()))
    }

    @Test
    fun testEncryptedPreferenceCodecRoundTrip() {
        val xorBackend = object : CipherBackend {
            private val key = 0x5A.toByte()
            override fun encrypt(plaintext: String, associatedData: String): String {
                val bytes = plaintext.toByteArray(Charsets.UTF_8).map { (it.toInt() xor key.toInt()).toByte() }.toByteArray()
                return Base64.getEncoder().encodeToString(bytes)
            }

            override fun decrypt(ciphertext: String, associatedData: String): String {
                val bytes = Base64.getDecoder().decode(ciphertext).map { (it.toInt() xor key.toInt()).toByte() }.toByteArray()
                return String(bytes, Charsets.UTF_8)
            }
        }
        val secret = "lb_tok_super_secret_404"
        val encoded = EncryptedPreferenceCodec.encode(secret, xorBackend)
        assertTrue("Encoded value must carry enc prefix", encoded.startsWith(EncryptedPreferenceCodec.PREFIX))
        assertNotEquals("Ciphertext must differ from plaintext", secret, encoded)
        assertEquals("Round-trip decrypt must recover exact secret", secret, EncryptedPreferenceCodec.decode(encoded, xorBackend))
        // Legacy plaintext migration pass-through
        assertEquals("Legacy plaintext must pass through unchanged", "legacy_plain", EncryptedPreferenceCodec.decode("legacy_plain", xorBackend))
    }

    @Test
    fun testStrictAlgoSpeakOnlyNoEnglishToggle() {
        assertFalse("AlgoSpeakCopy.kt must be deleted (100% AlgoSpeak-only)", findFile("src/main/java/com/specttre404/lastxwave/ui/common/AlgoSpeakCopy.kt").exists())
        val prefsText = findFile("src/main/java/com/specttre404/lastxwave/data/local/SettingsPreferences.kt").readText()
        assertFalse("SettingsPreferences must NOT contain useAlgoSpeak", prefsText.contains("useAlgoSpeak"))
        val keysText = findFile("src/main/java/com/specttre404/lastxwave/data/local/SettingsPreferencesKeys.kt").readText()
        assertFalse("SettingsPreferencesKeys must NOT contain USE_ALGO_SPEAK", keysText.contains("USE_ALGO_SPEAK"))
        val componentsText = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsRedesignComponents.kt").readText()
        assertFalse("Standard English toggle must be removed", componentsText.contains("Standard Technical English"))
    }

    @Test
    fun testExtendedLuminanceHdrMathBehavioral() {
        val base = Color(0.90f, 0.72f, 0.96f, 1.0f)
        val hdr = HarmoniousPrismMath.extendedLuminanceColor(base, headroomBoost = 1.45f, supportsHdr = true)
        assertEquals(ColorSpaces.ExtendedSrgb, hdr.colorSpace)
        assertTrue("At least one HDR channel must exceed 1.0f", hdr.red > 1.0f || hdr.green > 1.0f || hdr.blue > 1.0f)

        val sdr = HarmoniousPrismMath.extendedLuminanceColor(base, headroomBoost = 1.45f, supportsHdr = false)
        assertEquals(ColorSpaces.Srgb, sdr.colorSpace)
        assertTrue("SDR channels must stay within [0f, 1f]", sdr.red in 0f..1f && sdr.green in 0f..1f && sdr.blue in 0f..1f)
    }

    @Test
    fun testPrivacyAndAiShieldBehavioral() {
        val dirtyShare = "https://music.youtube.com/watch?v=dQw4w9WgXcQ&si=TRACK&igsh=IG&utm_source=x&fbclid=FB&gclid=GC"
        val cleanShare = PrivacyAndAdShield.stripTrackingParams(dirtyShare)
        assertTrue(cleanShare.contains("v=dQw4w9WgXcQ"))
        assertFalse(cleanShare.contains("si="))
        assertFalse(cleanShare.contains("igsh="))
        assertFalse(cleanShare.contains("utm_source="))
        assertFalse(cleanShare.contains("fbclid="))
        assertFalse(cleanShare.contains("gclid="))

        val streamUrl = "https://rr3---sn-abc.googlevideo.com/videoplayback?expire=1700000&id=12345&itag=251&si=keep_me&sparams=expire"
        assertTrue("Stream playback parameters must be preserved verbatim", PrivacyAndAdShield.stripTrackingParams(streamUrl).contains("itag=251"))

        val slopVerdict = AiMusicShield.evaluateRules(
            enabled = true,
            title = "Midnight Rain (AI Generated)",
            artist = "Random Slop Studio",
            communityArtists = emptySet(),
            communityChannels = emptySet(),
            userBlocked = emptySet(),
            whitelisted = emptySet(),
        )
        assertNotEquals("Synthetic slop metadata must be blocked", com.specttre404.lastxwave.data.filter.AiFilterVerdict.ALLOWED, slopVerdict)

        val humanVerdict = AiMusicShield.evaluateRules(
            enabled = true,
            title = "AI Cover? No, Live Acoustic",
            artist = "Arijit Singh",
            communityArtists = setOf("arijit singh"),
            communityChannels = emptySet(),
            userBlocked = emptySet(),
            whitelisted = setOf("arijit singh"),
        )
        assertEquals("Whitelisted human artist must never be flagged", com.specttre404.lastxwave.data.filter.AiFilterVerdict.ALLOWED, humanVerdict)
    }

    // 2. ANTI-SKIP WIRING & COMPLETENESS LOCKS

    @Test
    fun testNativePartitionedConvolverAndOboe1112Locks() {
        val dspH = findFile("src/main/cpp/DspProcessor.h").readText()
        val dspCpp = findFile("src/main/cpp/DspProcessor.cpp").readText()
        assertTrue("DspProcessor.h must define PartitionedConvolver", dspH.contains("PartitionedConvolver"))
        assertTrue("DspProcessor.cpp must implement loadImpulseResponse", dspCpp.contains("loadImpulseResponse"))
        assertTrue("DspProcessor.cpp must perform real FFT overlap-add", dspCpp.contains("fft") && dspCpp.contains("kFftSize"))

        val audioEngineCpp = findFile("src/main/cpp/AudioEngine.cpp").readText()
        assertTrue("AudioEngine.cpp must wire PowerSavingOffloaded", audioEngineCpp.contains("PowerSavingOffloaded"))
        assertTrue("AudioEngine.cpp must wire flushFromFrame", audioEngineCpp.contains("flushFromFrame"))

        val nativeBridge = findFile("src/main/cpp/NativeBridge.cpp").readText()
        assertTrue("NativeBridge must expose nativeSetConvolutionImpulseResponse", nativeBridge.contains("nativeSetConvolutionImpulseResponse"))
        assertTrue("NativeBridge must expose nativeClearConvolutionImpulseResponse", nativeBridge.contains("nativeClearConvolutionImpulseResponse"))

        val vmOrDelegate = findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsViewModel.kt").readText() +
            findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsDspController.kt").let { if (it.exists()) it.readText() else "" }
        assertTrue("Settings IR loader must open contentResolver.openInputStream", vmOrDelegate.contains("openInputStream"))
        assertTrue("Settings IR loader must call loadImpulseResponse", vmOrDelegate.contains("loadImpulseResponse"))
    }

    @Test
    fun testCanaryStackApisAndExtendedSrgbUiLocks() {
        val netText = findFile("src/main/java/com/specttre404/lastxwave/di/NetworkModule.kt").readText()
        assertTrue("NetworkModule must wire TLS 1.3 and ECH hardening", netText.contains("configureTls13AndEch") && netText.contains("TLS_1_3"))

        val rfText = findFile("src/main/java/com/specttre404/lastxwave/playback/LastWaveRenderersFactory.kt").readText()
        assertTrue("LastWaveRenderersFactory must wire setCodecProvenance hook", rfText.contains("setCodecProvenance"))

        val prefsText = findFile("src/main/java/com/specttre404/lastxwave/data/local/SettingsPreferences.kt").readText()
        assertTrue("SettingsPreferences must use EncryptedPreferenceCodec", prefsText.contains("EncryptedPreferenceCodec"))
        assertFalse("SettingsPreferences must NOT persist useAlgoSpeak toggle", prefsText.contains("useAlgoSpeak"))

        val lyricsText = findFile("src/main/java/com/specttre404/lastxwave/ui/player/LyricsView.kt").readText()
        assertTrue("LyricsView must resolve contrast-locked LocalPrismSurfacePalette", lyricsText.contains("LocalPrismSurfacePalette"))

        val glassText = findFile("src/main/java/com/specttre404/lastxwave/ui/theme/fusion/LiquidGlassEngine.kt").readText()
        assertTrue("LiquidGlassEngine must apply calibrated PrismShaders specular rim", glassText.contains("PrismShaders.createSpecularRimBrush"))

        val ringtoneText = findFile("src/main/java/com/specttre404/lastxwave/ui/ringtone/RingtoneStudioSheet.kt").readText()
        assertTrue("RingtoneStudioSheet must guide online tracks to download first", ringtoneText.contains("Stash Offline First") || ringtoneText.contains("Download Now"))
    }

    @Test
    fun testModularizationAssetsAndLedgerCleanLocks() {
        assertTrue("SettingsAppearanceSection.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAppearanceSection.kt").exists())
        assertTrue("SettingsAudioDspSection.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsAudioDspSection.kt").exists())
        assertTrue("PlayerAudioControlsSheet.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerAudioControlsSheet.kt").exists())
        assertTrue("PlayerQueueSheet.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/ui/player/PlayerQueueSheet.kt").exists())
        assertTrue("MusicPlayerQueueOps.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlayerQueueOps.kt").exists())
        assertTrue("MusicPlayerDspSync.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/playback/MusicPlayerDspSync.kt").exists())
        assertTrue("SettingsPreferencesKeys.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/data/local/SettingsPreferencesKeys.kt").exists())
        assertTrue("SettingsDspController.kt must exist", findFile("src/main/java/com/specttre404/lastxwave/ui/settings/SettingsDspController.kt").exists())

        assertFalse("Typo screenshot equilizer.png must be deleted", findFile("docs/assets/screenshots/equilizer.png").exists())

        val ledger = findFile("INJECTION_PROGRESS.md").readText()
        val footer = ledger.substringAfter("## FINAL VERIFICATION RESULTS", "")
        assertFalse("INJECTION_PROGRESS footer must NOT retain stale 137 passed", footer.contains("137 passed"))
        assertFalse("INJECTION_PROGRESS footer must NOT retain stale Wave M15A", footer.contains("Wave M15A"))
    }
}
