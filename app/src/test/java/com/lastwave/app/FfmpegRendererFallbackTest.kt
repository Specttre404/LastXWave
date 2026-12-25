package com.lastwave.app

import android.content.Context
import android.os.Handler
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import com.lastwave.app.playback.LastWaveRenderersFactory
import io.mockk.mockk
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FfmpegRendererFallbackTest {

    @Test
    fun testLastWaveRenderersFactoryHandlesUnsatisfiedLinkErrorGracefully() {
        val mockContext = mockk<Context>(relaxed = true)
        val mockSink = mockk<AudioSink>(relaxed = true)
        val mockHandler = mockk<Handler>(relaxed = true)
        val mockListener = mockk<AudioRendererEventListener>(relaxed = true)
        val outRenderers = ArrayList<Renderer>()

        val factory = LastWaveRenderersFactory(
            context = mockContext,
            ffmpegProvider = { _, _, _, _ ->
                throw UnsatisfiedLinkError("dlopen failed: libffmpegJNI.so not found")
            },
        )

        var exceptionThrown = false
        try {
            factory.buildAudioRenderersForTest(
                mockContext,
                DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER,
                MediaCodecSelector.DEFAULT,
                true,
                mockSink,
                mockHandler,
                mockListener,
                outRenderers,
            )
        } catch (t: Throwable) {
            exceptionThrown = true
        }

        assertFalse("LastWaveRenderersFactory must catch UnsatisfiedLinkError cleanly without crashing player initialization", exceptionThrown)
    }

    @Test
    fun testLastWaveRenderersFactoryHandlesNoClassDefFoundErrorGracefully() {
        val mockContext = mockk<Context>(relaxed = true)
        val mockSink = mockk<AudioSink>(relaxed = true)
        val mockHandler = mockk<Handler>(relaxed = true)
        val mockListener = mockk<AudioRendererEventListener>(relaxed = true)
        val outRenderers = ArrayList<Renderer>()

        val factory = LastWaveRenderersFactory(
            context = mockContext,
            ffmpegProvider = { _, _, _, _ ->
                throw NoClassDefFoundError("org/jellyfin/media3/decoder/ffmpeg/FfmpegAudioRenderer")
            },
        )

        var exceptionThrown = false
        try {
            factory.buildAudioRenderersForTest(
                mockContext,
                DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER,
                MediaCodecSelector.DEFAULT,
                true,
                mockSink,
                mockHandler,
                mockListener,
                outRenderers,
            )
        } catch (t: Throwable) {
            exceptionThrown = true
        }

        assertFalse("LastWaveRenderersFactory must catch NoClassDefFoundError cleanly without crashing player initialization", exceptionThrown)
    }

    @Test
    fun testLastWaveRenderersFactoryRegistersCustomFfmpegRenderer() {
        val mockContext = mockk<Context>(relaxed = true)
        val mockSink = mockk<AudioSink>(relaxed = true)
        val mockHandler = mockk<Handler>(relaxed = true)
        val mockListener = mockk<AudioRendererEventListener>(relaxed = true)
        val mockRenderer = mockk<Renderer>(relaxed = true)
        val outRenderers = ArrayList<Renderer>()

        val factory = LastWaveRenderersFactory(
            context = mockContext,
            ffmpegProvider = { _, _, _, _ -> mockRenderer },
        )

        factory.buildAudioRenderersForTest(
            mockContext,
            DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER,
            MediaCodecSelector.DEFAULT,
            true,
            mockSink,
            mockHandler,
            mockListener,
            outRenderers,
        )

        assertTrue("Custom FFmpeg renderer should be registered in output list", outRenderers.contains(mockRenderer))
    }
}
