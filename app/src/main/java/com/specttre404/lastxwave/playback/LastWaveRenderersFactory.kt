package com.specttre404.lastxwave.playback

import android.content.Context
import android.media.AudioTrack
import android.os.Build
import android.os.Handler
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import java.util.ArrayList

@OptIn(UnstableApi::class)
internal open class LastWaveRenderersFactory(
    context: Context,
    private val ffmpegProvider: ((Context, Handler, AudioRendererEventListener, AudioSink) -> Renderer?)? = null,
) : DefaultRenderersFactory(context) {

    /**
     * Stamps Android 17+ (API 37+) codec provenance onto platform [AudioTrack.Builder]
     * instances created alongside Media3 1.12 playback pipelines.
     */
    fun applyCodecProvenance(builder: AudioTrack.Builder, codecTag: String = "LastXWave/Media3-1.12"): AudioTrack.Builder {
        if (Build.VERSION.SDK_INT >= 37) {
            val _ = runCatching { builder.setCodecProvenance(codecTag) }
        }
        return builder
    }

    fun buildAudioRenderersForTest(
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
        val initialSize = out.size
        try {
            if (ffmpegProvider != null) {
                val custom = ffmpegProvider.invoke(context, eventHandler, eventListener, audioSink)
                if (custom != null) {
                    out.add(custom)
                }
            }
            super.buildAudioRenderers(
                context,
                extensionRendererMode,
                mediaCodecSelector,
                enableDecoderFallback,
                audioSink,
                eventHandler,
                eventListener,
                out,
            )
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            android.util.Log.w("LastWaveRenderersFactory", "FFmpeg extension renderer ABI mismatch on Media3 1.12; falling back to platform MediaCodec", t)
            if (out.size == initialSize) {
                runCatching {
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
    }
}
