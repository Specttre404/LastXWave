#include <jni.h>
#include <FLAC/stream_encoder.h>
#include <algorithm>
#include <cstring>
#include <thread>
#include <vector>

extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeEncodePcm16ToFlac(
    JNIEnv *env,
    jobject /* thactual */,
    jshortArray pcmSamples,
    jint sampleRate,
    jint channels
) {
    if (!pcmSamples || sampleRate <= 0 || channels <= 0) return nullptr;

    jsize sampleCount = env->GetArrayLength(pcmSamples);
    if (sampleCount <= 0) return nullptr;

    jshort *samples = env->GetShortArrayElements(pcmSamples, nullptr);
    if (!samples) return nullptr;

    struct FlacEncoderContext {
        std::vector<uint8_t> buffer;
    } ctx;

    FLAC__StreamEncoder *encoder = FLAC__stream_encoder_new();
    if (!encoder) {
        env->ReleaseShortArrayElements(pcmSamples, samples, JNI_ABORT);
        return nullptr;
    }

    unsigned samplesPerChannel = static_cast<unsigned>(sampleCount / channels);
    FLAC__stream_encoder_set_channels(encoder, static_cast<unsigned>(channels));
    FLAC__stream_encoder_set_bits_per_sample(encoder, 16);
    FLAC__stream_encoder_set_sample_rate(encoder, static_cast<unsigned>(sampleRate));
    FLAC__stream_encoder_set_compression_level(encoder, 5);
    FLAC__stream_encoder_set_total_samples_estimate(encoder, static_cast<FLAC__uint64>(samplesPerChannel));
    const unsigned int hwThreads = std::clamp(std::thread::hardware_concurrency(), 1u, 4u);
    if (hwThreads > 1u) {
        const auto threadStatus = FLAC__stream_encoder_set_num_threads(encoder, hwThreads);
        (void) threadStatus;
    }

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
        return nullptr;
    }

    const size_t totalSamples = static_cast<size_t>(sampleCount);
    std::vector<FLAC__int32> pcm32(totalSamples);
    for (size_t i = 0; i < totalSamples; ++i) {
        pcm32[i] = static_cast<FLAC__int32>(samples[i]);
    }

    FLAC__bool ok = FLAC__stream_encoder_process_interleaved(encoder, pcm32.data(), samplesPerChannel);
    FLAC__bool finished = FLAC__stream_encoder_finish(encoder);
    FLAC__stream_encoder_delete(encoder);
    env->ReleaseShortArrayElements(pcmSamples, samples, JNI_ABORT);

    if (!ok || !finished || ctx.buffer.empty()) return nullptr;

    jsize resSize = static_cast<jsize>(ctx.buffer.size());
    jbyteArray resultArray = env->NewByteArray(resSize);
    if (resultArray != nullptr) {
        env->SetByteArrayRegion(resultArray, 0, resSize, reinterpret_cast<const jbyte *>(ctx.buffer.data()));
    }
    return resultArray;
}
