package com.specttre404.lastxwave

import android.content.Context
import android.os.Handler
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import com.specttre404.lastxwave.playback.LastWaveRenderersFactory
import io.mockk.mockk
import org.junit.Assert.assertEquals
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

    @Test
    fun testLastWaveRenderersFactoryDoesNotDuplicateRenderersOnCatch() {
        val mockContext = mockk<Context>(relaxed = true)
        val mockSink = mockk<AudioSink>(relaxed = true)
        val mockHandler = mockk<Handler>(relaxed = true)
        val mockListener = mockk<AudioRendererEventListener>(relaxed = true)
        val mockRenderer = mockk<Renderer>(relaxed = true)
        val outRenderers = ArrayList<Renderer>()

        val factory = object : LastWaveRenderersFactory(
            context = mockContext,
            ffmpegProvider = { _, _, _, _ -> mockRenderer },
        ) {
            override fun buildAudioRenderers(
                context: Context,
                extensionRendererMode: Int,
                mediaCodecSelector: MediaCodecSelector,
                enableDecoderFallback: Boolean,
                audioSink: AudioSink,
                eventHandler: Handler,
                eventListener: AudioRendererEventListener,
                out: ArrayList<Renderer>,
            ) {
                out.add(mockRenderer)
                throw RuntimeException("Simulated super failure after renderer addition")
            }
        }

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
        } catch (_: Throwable) {}

        assertEquals("When renderer was already added, catch block should not duplicate renderers", 1, outRenderers.size)
        assertEquals(mockRenderer, outRenderers.first())
    }
}
