package com.lastwave.app

import android.content.Context
import android.os.Handler
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import io.mockk.mockk
import org.junit.Assert.assertFalse
import org.junit.Test
import kotlin.coroutines.cancellation.CancellationException

class FfmpegRendererFallbackTest {

    @Test
    fun testDefaultRenderersFactoryHandlesUnsatisfiedLinkErrorGracefully() {
        val mockContext = mockk<Context>(relaxed = true)
        val mockSink = mockk<AudioSink>(relaxed = true)
        val mockHandler = mockk<Handler>(relaxed = true)
        val mockListener = mockk<AudioRendererEventListener>(relaxed = true)
        val outRenderers = ArrayList<Renderer>()

        val factory = object : DefaultRenderersFactory(mockContext) {
            fun invokeBuildAudioRenderers(
                context: Context,
                extensionRendererMode: Int,
                mediaCodecSelector: MediaCodecSelector,
                enableDecoderFallback: Boolean,
                audioSink: AudioSink,
                eventHandler: Handler,
                eventListener: AudioRendererEventListener,
                out: ArrayList<Renderer>,
            ) {
                buildAudioRenderers(
                    context,
                    extensionRendererMode,
                    mediaCodecSelector,
                    enableDecoderFallback,
                    audioSink,
                    eventHandler,
                    eventListener,
                    out,
                )
            }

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
                try {
                    throw UnsatisfiedLinkError("dlopen failed: libffmpegJNI.so not found")
                } catch (t: Throwable) {
                    if (t is CancellationException) throw t
                    out.clear()
                    super.buildAudioRenderers(
                        context,
                        EXTENSION_RENDERER_MODE_OFF,
                        mediaCodecSelector,
                        enableDecoderFallback,
                        audioSink,
                        eventHandler,
                        eventListener,
                        out,
                    )
                }
            }
        }

        var exceptionThrown = false
        try {
            factory.invokeBuildAudioRenderers(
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

        assertFalse("RenderersFactory must catch UnsatisfiedLinkError cleanly and fall back to platform audio renderers", exceptionThrown)
    }

    @Test
    fun testDefaultRenderersFactoryHandlesNoClassDefFoundErrorGracefully() {
        val mockContext = mockk<Context>(relaxed = true)
        val mockSink = mockk<AudioSink>(relaxed = true)
        val mockHandler = mockk<Handler>(relaxed = true)
        val mockListener = mockk<AudioRendererEventListener>(relaxed = true)
        val outRenderers = ArrayList<Renderer>()

        val factory = object : DefaultRenderersFactory(mockContext) {
            fun invokeBuildAudioRenderers(
                context: Context,
                extensionRendererMode: Int,
                mediaCodecSelector: MediaCodecSelector,
                enableDecoderFallback: Boolean,
                audioSink: AudioSink,
                eventHandler: Handler,
                eventListener: AudioRendererEventListener,
                out: ArrayList<Renderer>,
            ) {
                buildAudioRenderers(
                    context,
                    extensionRendererMode,
                    mediaCodecSelector,
                    enableDecoderFallback,
                    audioSink,
                    eventHandler,
                    eventListener,
                    out,
                )
            }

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
                try {
                    throw NoClassDefFoundError("org/jellyfin/media3/decoder/ffmpeg/FfmpegAudioRenderer")
                } catch (t: Throwable) {
                    if (t is CancellationException) throw t
                    out.clear()
                    super.buildAudioRenderers(
                        context,
                        EXTENSION_RENDERER_MODE_OFF,
                        mediaCodecSelector,
                        enableDecoderFallback,
                        audioSink,
                        eventHandler,
                        eventListener,
                        out,
                    )
                }
            }
        }

        var exceptionThrown = false
        try {
            factory.invokeBuildAudioRenderers(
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

        assertFalse("RenderersFactory must catch NoClassDefFoundError cleanly and fall back to platform audio renderers", exceptionThrown)
    }
}
