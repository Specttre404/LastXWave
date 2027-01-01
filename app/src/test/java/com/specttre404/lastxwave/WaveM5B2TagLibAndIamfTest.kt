package com.specttre404.lastxwave

import android.content.Context
import android.media.AudioDeviceInfo
import android.net.Uri
import com.specttre404.lastxwave.data.metadata.ScopedStorageTagWriter
import com.specttre404.lastxwave.data.music.providers.JioSaavnProvider
import com.specttre404.lastxwave.playback.BitPerfectOutputRouter
import com.specttre404.lastxwave.playback.EclipsaIamfProbe
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(RobolectricTestRunner::class)
class WaveM5B2TagLibAndIamfTest {

    @Test
    fun testBitPerfectOutputRouter_SelectsUsbDeviceOverBuiltinSpeakers() {
        val router = BitPerfectOutputRouter(
            context = RuntimeEnvironment.getApplication(),
        )

        // Device list with Built-in Speaker (2), Built-in Earpiece (1) first, and USB Headset (22) later
        val devices = listOf(
            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE,
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
            AudioDeviceInfo.TYPE_USB_HEADSET,
        )

        val selectedType = router.selectPreferredOutputDeviceType(devices)
        assertEquals(AudioDeviceInfo.TYPE_USB_HEADSET, selectedType)
    }

    @Test
    fun testEclipsaIamfProbe_DetectsIamfMagicAndCodecFourCC() {
        val iamfHeader = "....iamf....fLaC....".toByteArray(Charsets.ISO_8859_1)
        val result = EclipsaIamfProbe.inspectHeaderBytes(iamfHeader)

        assertTrue(result.isIamfContainer)
        assertEquals("FLAC", result.codecFourCC)
        assertTrue(result.isHiResAudio)
        assertTrue(result.description.contains("FLAC"))

        val nonIamfHeader = "RIFF....WAVEfmt ....".toByteArray(Charsets.ISO_8859_1)
        val nonIamfResult = EclipsaIamfProbe.inspectHeaderBytes(nonIamfHeader)

        assertFalse(nonIamfResult.isIamfContainer)
        assertEquals("PCM", nonIamfResult.codecFourCC)
    }

    @Test
    fun testScopedStorageTagWriter_RejectsInvalidUriOrEmptyFile() = runTest {
        val mockContext = RuntimeEnvironment.getApplication()
        val mockUri = io.mockk.mockk<android.net.Uri>(relaxed = true)

        val result = ScopedStorageTagWriter.writeTagsAtomically(
            context = mockContext,
            mediaUri = mockUri,
            extension = "flac",
            title = "Test Song",
        )

        assertFalse(result)
    }

    @Test
    fun testScopedStorageTagWriter_RejectsMissingOrEmptyFileCleanly() {
        val missingFile = File("src/test/resources/non_existent_file.tmp")
        val resultMissing = ScopedStorageTagWriter.writeTagsToFile(
            file = missingFile,
            title = "Missing Song",
            artist = "Artist",
            extension = "flac",
        )
        assertFalse("Missing file must return false without throwing", resultMissing)

        val emptyFile = File.createTempFile("empty_tag_", ".tmp")
        try {
            val resultEmpty = ScopedStorageTagWriter.writeTagsToFile(
                file = emptyFile,
                title = "Empty Song",
                artist = "Artist",
                extension = "flac",
            )
            assertFalse("Empty 0-byte file must return false without throwing", resultEmpty)
        } finally {
            emptyFile.delete()
        }
    }

    @Test
    fun testJioSaavnCircuitBreaker_TripsOpenAfterThreeFailures() {
        val provider = JioSaavnProvider(
            context = RuntimeEnvironment.getApplication(),
            okHttpClient = dagger.Lazy { okhttp3.OkHttpClient() },
        )

        assertFalse(provider.isCircuitBreakerOpen())
        provider.recordFailure()
        provider.recordFailure()
        assertFalse(provider.isCircuitBreakerOpen())
        provider.recordFailure()
        assertTrue(provider.isCircuitBreakerOpen())
    }

    @Test
    fun testNativeBridge_ContainsZeroFakeStubsAndCMakeLinksTagLibBridge() {
        val nativeBridgeFile = File("src/main/cpp/NativeBridge.cpp")
        assertTrue(nativeBridgeFile.exists())
        val nativeContent = nativeBridgeFile.readText()
        assertFalse(
            "NativeBridge.cpp must not contain fake {44100, 320} stub array",
            nativeContent.contains("44100, 320"),
        )

        val cmakeFile = File("src/main/cpp/CMakeLists.txt")
        assertTrue(cmakeFile.exists())
        val cmakeContent = cmakeFile.readText()
        assertTrue(cmakeContent.contains("TagLibBridge.cpp"))
        assertTrue(cmakeContent.contains("tag"))
    }

    @Test
    fun testFormatSignalPathBadge_ReturnsExpectedBadges() {
        val router = BitPerfectOutputRouter(
            context = RuntimeEnvironment.getApplication(),
        )

        val stateExclusive = com.specttre404.lastxwave.playback.BitPerfectRoutingState(
            activeTier = com.specttre404.lastxwave.playback.BitPerfectTier.EXCLUSIVE_USB_UAC2_DIRECT,
            isUsbDacConnected = true,
            isDsdOrDoPActive = true,
            dsdSafetyAction = com.specttre404.lastxwave.playback.DsdSafetyAction.NATIVE_DSD_OR_DOP_PASSTHROUGH,
            statusLabel = "Exclusive USB UAC2",
        )
        val badgeExclusive = router.formatSignalPathBadge(stateExclusive, com.specttre404.lastxwave.playback.SpatialPlaybackDecision.STANDARD_PCM_PIPELINE)
        assertTrue(badgeExclusive.contains("USB UAC2"))

        val stateAtmos = com.specttre404.lastxwave.playback.BitPerfectRoutingState(
            activeTier = com.specttre404.lastxwave.playback.BitPerfectTier.STANDARD_SHARED_AUDIO_TRACK,
            isUsbDacConnected = false,
            isDsdOrDoPActive = false,
            dsdSafetyAction = com.specttre404.lastxwave.playback.DsdSafetyAction.FORCE_PCM_DECIMATION,
            statusLabel = "Shared AudioTrack",
        )
        val badgeAtmos = router.formatSignalPathBadge(stateAtmos, com.specttre404.lastxwave.playback.SpatialPlaybackDecision.HARDWARE_ATMOS_BYPASS_DSP)
        assertEquals("Hardware Atmos · DSP Bypassed", badgeAtmos)
    }
}
