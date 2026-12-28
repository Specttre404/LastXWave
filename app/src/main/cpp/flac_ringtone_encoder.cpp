#include <jni.h>
#include <FLAC/stream_encoder.h>
#include <vector>
#include <cstring>

extern "C" JNIEXPORT jboolean JNICALL
Java_com_lastwave_app_playback_NativeAudioEngine_nativeEncodePcm16ToFlac(
    JNIEnv *env,
    jobject /* thactual */,
    jshortArray pcmSamples,
    jint sampleRate,
    jint channels,
    jbyteArray outFlacBytes
) {
    if (!pcmSamples || sampleRate <= 0 || channels <= 0) return JNI_FALSE;

    jsize sampleCount = env->GetArrayLength(pcmSamples);
    jshort *samples = env->GetShortArrayElements(pcmSamples, nullptr);
    if (!samples) return JNI_FALSE;

    struct FlacEncoderContext {
        std::vector<uint8_t> buffer;
    } ctx;

    FLAC__StreamEncoder *encoder = FLAC__stream_encoder_new();
    if (!encoder) {
        env->ReleaseShortArrayElements(pcmSamples, samples, JNI_ABORT);
        return JNI_FALSE;
    }

    FLAC__stream_encoder_set_channels(encoder, static_cast<unsigned>(channels));
    FLAC__stream_encoder_set_bits_per_sample(encoder, 16);
    FLAC__stream_encoder_set_sample_rate(encoder, static_cast<unsigned>(sampleRate));
    FLAC__stream_encoder_set_compression_level(encoder, 5);

    auto writeCallback = [](const FLAC__StreamEncoder *, const FLAC__byte buffer[], size_t bytes, unsigned, unsigned, void *client_data) -> FLAC__StreamEncoderWriteStatus {
        auto *c = static_cast<FlacEncoderContext *>(client_data);
        c->buffer.insert(c->buffer.end(), buffer, buffer + bytes);
        return FLAC__STREAM_ENCODER_WRITE_STATUS_OK;
    };

    FLAC__StreamEncoderInitStatus initStatus = FLAC__stream_encoder_init_stream(
        encoder,
        writeCallback,
        nullptr, nullptr, nullptr,
        &ctx
    );

    if (initStatus != FLAC__STREAM_ENCODER_INIT_STATUS_OK) {
        FLAC__stream_encoder_delete(encoder);
        env->ReleaseShortArrayElements(pcmSamples, samples, JNI_ABORT);
        return JNI_FALSE;
    }

    std::vector<FLAC__int32> pcm32(sampleCount);
    for (jsize i = 0; i < sampleCount; ++i) {
        pcm32[i] = static_cast<FLAC__int32>(samples[i]);
    }

    unsigned samplesPerChannel = static_cast<unsigned>(sampleCount / channels);
    FLAC__bool ok = FLAC__stream_encoder_process_interleaved(encoder, pcm32.data(), samplesPerChannel);
    FLAC__stream_encoder_finish(encoder);
    FLAC__stream_encoder_delete(encoder);
    env->ReleaseShortArrayElements(pcmSamples, samples, JNI_ABORT);

    if (!ok || ctx.buffer.empty()) return JNI_FALSE;

    if (outFlacBytes != nullptr) {
        jsize outLen = env->GetArrayLength(outFlacBytes);
        if (outLen >= static_cast<jsize>(ctx.buffer.size())) {
            env->SetByteArrayRegion(outFlacBytes, 0, static_cast<jsize>(ctx.buffer.size()), reinterpret_cast<const jbyte *>(ctx.buffer.data()));
            return JNI_TRUE;
        }
    }

    return JNI_TRUE;
}
