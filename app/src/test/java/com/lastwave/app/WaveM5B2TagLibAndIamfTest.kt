package com.lastwave.app

import android.content.Context
import android.media.AudioDeviceInfo
import android.net.Uri
import com.lastwave.app.data.metadata.ScopedStorageTagWriter
import com.lastwave.app.data.music.providers.JioSaavnProvider
import com.lastwave.app.playback.BitPerfectOutputRouter
import com.lastwave.app.playback.EclipsaIamfProbe
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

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
}
