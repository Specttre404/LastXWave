#include "AudioEngine.h"

#include <jni.h>

#include <algorithm>
#include <array>
#include <cstddef>
#include <cstdint>
#include <exception>
#include <limits>
#include <new>

namespace {

using lastwave::audio::AudioEngine;
using lastwave::audio::PcmFormat;

AudioEngine* fromHandle(jlong handle) noexcept {
    return reinterpret_cast<AudioEngine*>(static_cast<std::uintptr_t>(handle));
}

bool parseFormat(jint value, PcmFormat& format) noexcept {
    switch (value) {
        case 0: format = PcmFormat::Int16; return true;
        case 1: format = PcmFormat::PackedInt24; return true;
        case 2: format = PcmFormat::Int32; return true;
        case 3: format = PcmFormat::Float32; return true;
        default: return false;
    }
}

}  // namespace

extern "C" JNIEXPORT jlong JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeCreate(
    JNIEnv*,
    jobject) {
    const auto pointer = reinterpret_cast<std::uintptr_t>(new (std::nothrow) AudioEngine());
    return static_cast<jlong>(pointer);
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeDestroy(
    JNIEnv*,
    jobject,
    jlong handle) {
    delete fromHandle(handle);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeStart(
    JNIEnv*,
    jobject,
    jlong handle,
    jint preferredOutputSampleRate) {
    auto* engine = fromHandle(handle);
    if (engine == nullptr) return JNI_FALSE;
    try {
        return engine->start(preferredOutputSampleRate) ? JNI_TRUE : JNI_FALSE;
    } catch (const std::exception&) {
        return JNI_FALSE;
    } catch (...) {
        return JNI_FALSE;
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeStop(
    JNIEnv*,
    jobject,
    jlong handle) {
    if (auto* engine = fromHandle(handle); engine != nullptr) engine->stop();
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeIsRunning(
    JNIEnv*,
    jobject,
    jlong handle) {
    const auto* engine = fromHandle(handle);
    return (engine != nullptr && engine->isRunning()) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeFlushOutput(
    JNIEnv*,
    jobject,
    jlong handle) {
    if (auto* engine = fromHandle(handle); engine != nullptr) engine->flushOutput();
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetPlaying(
    JNIEnv*,
    jobject,
    jlong handle,
    jboolean playing) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setPlaying(playing == JNI_TRUE);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetOutputVolume(
    JNIEnv*,
    jobject,
    jlong handle,
    jfloat volume) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setOutputVolume(volume);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetStudioMasterClarity(
    JNIEnv*,
    jobject,
    jlong handle,
    jboolean enabled) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setStudioMasterClarity(enabled == JNI_TRUE);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetBitPerfect(
    JNIEnv*,
    jobject,
    jlong handle,
    jboolean enabled) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setBitPerfect(enabled == JNI_TRUE);
    }
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeIsBitPerfect(
    JNIEnv*,
    jobject,
    jlong handle) {
    const auto* engine = fromHandle(handle);
    return (engine != nullptr && engine->isBitPerfect()) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetSpatialAudio(
    JNIEnv*,
    jobject,
    jlong handle,
    jboolean enabled,
    jfloat roomSize,
    jfloat damping,
    jfloat haasDelayMs,
    jfloat widthRatio) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setSpatialAudio(enabled == JNI_TRUE, roomSize, damping, haasDelayMs, widthRatio);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetBitcrusher(
    JNIEnv*,
    jobject,
    jlong handle,
    jboolean enabled,
    jint bits,
    jint downsampleFactor) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setBitcrusher(enabled == JNI_TRUE, bits, downsampleFactor);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetVocalRemover(
    JNIEnv*,
    jobject,
    jlong handle,
    jboolean enabled,
    jfloat strength) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setVocalRemover(enabled == JNI_TRUE, strength);
    }
}



extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetEqualizer(
    JNIEnv* env,
    jobject,
    jlong handle,
    jboolean enabled,
    jfloat preampDb,
    jfloatArray gainsDb) {
    auto* engine = fromHandle(handle);
    if (engine == nullptr || gainsDb == nullptr ||
        env->GetArrayLength(gainsDb) !=
            static_cast<jsize>(lastwave::audio::DspProcessor::kEqualizerBandCount)) {
        return;
    }
    std::array<float, lastwave::audio::DspProcessor::kEqualizerBandCount> gains{};
    env->GetFloatArrayRegion(gainsDb, 0, static_cast<jsize>(gains.size()), gains.data());
    if (env->ExceptionCheck()) return;
    engine->setEqualizer(enabled == JNI_TRUE, preampDb, gains.data(), gains.size());
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetCrossfeed(
    JNIEnv*,
    jobject,
    jlong handle,
    jboolean enabled,
    jfloat levelDb,
    jfloat cutoffHz) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setCrossfeed(enabled == JNI_TRUE, levelDb, cutoffHz);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetCrossfeedPreset(
    JNIEnv*,
    jobject,
    jlong handle,
    jint presetId) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setCrossfeedPreset(presetId);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetEqualizerQ(
    JNIEnv*,
    jobject,
    jlong handle,
    jfloat filterQ) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setEqualizerQ(filterQ);
    }
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeConfigureMediaProcessor(
    JNIEnv*,
    jobject,
    jlong handle,
    jint inputSampleRate,
    jint outputSampleRate,
    jint channelCount) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        try {
            return engine->configureMediaProcessor(
                inputSampleRate, outputSampleRate, channelCount) ? JNI_TRUE : JNI_FALSE;
        } catch (const std::exception&) {
            return JNI_FALSE;
        } catch (...) {
            return JNI_FALSE;
        }
    }
    return JNI_FALSE;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeProcessMediaPcm(
    JNIEnv* env,
    jobject,
    jlong handle,
    jobject inputBuffer,
    jint inputByteOffset,
    jobject outputBuffer,
    jint outputByteOffset,
    jint frameCount,
    jint encoding,
    jint channelCount) {
    auto* engine = fromHandle(handle);
    auto* input = static_cast<std::uint8_t*>(env->GetDirectBufferAddress(inputBuffer));
    auto* output = static_cast<std::uint8_t*>(env->GetDirectBufferAddress(outputBuffer));
    const jlong inputCapacity = env->GetDirectBufferCapacity(inputBuffer);
    const jlong outputCapacity = env->GetDirectBufferCapacity(outputBuffer);
    PcmFormat format{};
    if (engine == nullptr || input == nullptr || output == nullptr ||
        inputCapacity < 0 || outputCapacity < 0 || inputByteOffset < 0 ||
        outputByteOffset < 0 || frameCount <= 0 ||
        (channelCount != 1 && channelCount != 2) || !parseFormat(encoding, format)) {
        return -1;
    }
    if (static_cast<std::size_t>(outputByteOffset) % alignof(float) != 0U) {
        return -1;
    }

    const std::size_t frames = static_cast<std::size_t>(frameCount);
    const std::size_t channels = static_cast<std::size_t>(channelCount);
    const std::size_t inputBytesPerFrame =
        lastwave::audio::PcmConverter::bytesPerSample(format) * channels;
    const std::size_t outputBytesPerFrame = sizeof(float) * channels;
    if (frames > std::numeric_limits<std::size_t>::max() / inputBytesPerFrame ||
        frames > std::numeric_limits<std::size_t>::max() / outputBytesPerFrame) {
        return -1;
    }
    const std::size_t inputOffset = static_cast<std::size_t>(inputByteOffset);
    const std::size_t outputOffset = static_cast<std::size_t>(outputByteOffset);
    const std::size_t requiredInput = frames * inputBytesPerFrame;
    if (inputOffset > static_cast<std::size_t>(inputCapacity) ||
        requiredInput > static_cast<std::size_t>(inputCapacity) - inputOffset ||
        outputOffset > static_cast<std::size_t>(outputCapacity) ||
        static_cast<std::size_t>(outputCapacity) - outputOffset < outputBytesPerFrame) {
        return -1;
    }
    const std::size_t outputFrameCapacity =
        (static_cast<std::size_t>(outputCapacity) - outputOffset) / outputBytesPerFrame;
    std::size_t outputFrames = 0;
    if (!engine->processMediaPcm(
        input + inputOffset,
        frames,
        format,
        reinterpret_cast<float*>(output + outputOffset),
        outputFrameCapacity,
        outputFrames)) {
        return -1;
    }
    return outputFrames <= static_cast<std::size_t>(std::numeric_limits<jint>::max())
        ? static_cast<jint>(outputFrames)
        : -1;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeFlushMediaProcessor(
    JNIEnv* env,
    jobject,
    jlong handle,
    jobject outputBuffer,
    jint outputByteOffset,
    jint channelCount) {
    auto* engine = fromHandle(handle);
    auto* output = static_cast<std::uint8_t*>(env->GetDirectBufferAddress(outputBuffer));
    const jlong outputCapacity = env->GetDirectBufferCapacity(outputBuffer);
    if (engine == nullptr || output == nullptr || outputCapacity < 0 ||
        outputByteOffset < 0 || (channelCount != 1 && channelCount != 2)) {
        return -1;
    }
    if (static_cast<std::size_t>(outputByteOffset) % alignof(float) != 0U) {
        return -1;
    }
    const std::size_t offset = static_cast<std::size_t>(outputByteOffset);
    const std::size_t bytesPerFrame = sizeof(float) * static_cast<std::size_t>(channelCount);
    if (offset > static_cast<std::size_t>(outputCapacity) ||
        static_cast<std::size_t>(outputCapacity) - offset < bytesPerFrame) {
        return -1;
    }
    const std::size_t frameCapacity =
        (static_cast<std::size_t>(outputCapacity) - offset) / bytesPerFrame;
    std::size_t outputFrames = 0;
    if (!engine->flushMediaProcessor(
            reinterpret_cast<float*>(output + offset),
            frameCapacity,
            outputFrames)) {
        return -1;
    }
    return outputFrames <= static_cast<std::size_t>(std::numeric_limits<jint>::max())
        ? static_cast<jint>(outputFrames)
        : -1;
}



extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeResetMediaProcessor(
    JNIEnv*,
    jobject,
    jlong handle) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->resetMediaProcessor();
    }
}

extern "C" JNIEXPORT jint JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeWritePcm(
    JNIEnv* env,
    jobject,
    jlong handle,
    jobject directBuffer,
    jint byteOffset,
    jint frameCount,
    jint encoding,
    jint inputSampleRate,
    jint inputChannelCount) {
    auto* engine = fromHandle(handle);
    auto* base = static_cast<std::uint8_t*>(env->GetDirectBufferAddress(directBuffer));
    const jlong capacity = env->GetDirectBufferCapacity(directBuffer);
    PcmFormat format{};
    if (engine == nullptr || base == nullptr || capacity < 0 || byteOffset < 0 ||
        frameCount <= 0 || inputSampleRate <= 0 ||
        (inputChannelCount != 1 && inputChannelCount != 2) ||
        !parseFormat(encoding, format)) {
        return 0;
    }

    const std::size_t bytesPerFrame = lastwave::audio::PcmConverter::bytesPerSample(format) *
        static_cast<std::size_t>(inputChannelCount);
    const std::size_t frames = static_cast<std::size_t>(frameCount);
    if (bytesPerFrame == 0 || frames > std::numeric_limits<std::size_t>::max() / bytesPerFrame) {
        return 0;
    }
    const std::size_t requiredBytes = frames * bytesPerFrame;
    const std::size_t offset = static_cast<std::size_t>(byteOffset);
    if (offset > static_cast<std::size_t>(capacity) ||
        requiredBytes > static_cast<std::size_t>(capacity) - offset) {
        return 0;
    }

    const std::size_t consumed = engine->writePcm(
        base + offset,
        frames,
        format,
        inputSampleRate,
        inputChannelCount);
    return static_cast<jint>(std::min<std::size_t>(
        consumed,
        static_cast<std::size_t>(std::numeric_limits<jint>::max())));
}

extern "C" JNIEXPORT jint JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeWriteProcessedPcm(
    JNIEnv* env,
    jobject,
    jlong handle,
    jobject directBuffer,
    jint byteOffset,
    jint frameCount,
    jint inputSampleRate,
    jint inputChannelCount) {
    auto* engine = fromHandle(handle);
    auto* base = static_cast<std::uint8_t*>(env->GetDirectBufferAddress(directBuffer));
    const jlong capacity = env->GetDirectBufferCapacity(directBuffer);
    if (engine == nullptr || base == nullptr || capacity < 0 || byteOffset < 0 ||
        frameCount <= 0 || inputSampleRate <= 0 ||
        (inputChannelCount != 1 && inputChannelCount != 2)) {
        return 0;
    }

    const std::size_t offset = static_cast<std::size_t>(byteOffset);
    if (offset % alignof(float) != 0U) return 0;
    const std::size_t frames = static_cast<std::size_t>(frameCount);
    const std::size_t channels = static_cast<std::size_t>(inputChannelCount);
    if (frames > std::numeric_limits<std::size_t>::max() / channels / sizeof(float)) {
        return 0;
    }
    const std::size_t requiredBytes = frames * channels * sizeof(float);
    if (offset > static_cast<std::size_t>(capacity) ||
        requiredBytes > static_cast<std::size_t>(capacity) - offset) {
        return 0;
    }

    const std::size_t accepted = engine->writeProcessedPcm(
        reinterpret_cast<const float*>(base + offset),
        frames,
        inputSampleRate,
        inputChannelCount);
    return static_cast<jint>(std::min<std::size_t>(
        accepted,
        static_cast<std::size_t>(std::numeric_limits<jint>::max())));
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeFlushResampler(
    JNIEnv*,
    jobject,
    jlong handle) {
    if (auto* engine = fromHandle(handle); engine != nullptr) engine->flushResampler();
}

extern "C" JNIEXPORT jint JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeOutputSampleRate(
    JNIEnv*,
    jobject,
    jlong handle) {
    const auto* engine = fromHandle(handle);
    return engine == nullptr ? 0 : engine->outputSampleRate();
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeBufferedFrames(
    JNIEnv*,
    jobject,
    jlong handle) {
    const auto* engine = fromHandle(handle);
    return engine == nullptr ? 0 : static_cast<jlong>(engine->bufferedFrames());
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeUnderrunCount(
    JNIEnv*,
    jobject,
    jlong handle) {
    const auto* engine = fromHandle(handle);
    return engine == nullptr ? 0 : static_cast<jlong>(engine->underrunCount());
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeRenderedFrames(
    JNIEnv*,
    jobject,
    jlong handle) {
    const auto* engine = fromHandle(handle);
    return engine == nullptr ? 0 : static_cast<jlong>(engine->renderedFrames());
}

extern "C" JNIEXPORT jint JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeRequestedSampleRate(
    JNIEnv*,
    jobject,
    jlong handle) {
    const auto* engine = fromHandle(handle);
    return engine == nullptr ? 0 : engine->requestedSampleRate();
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeStreamOpenCount(
    JNIEnv*,
    jobject,
    jlong handle) {
    const auto* engine = fromHandle(handle);
    return engine == nullptr ? 0 : static_cast<jlong>(engine->streamOpenCount());
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeStreamRestartCount(
    JNIEnv*,
    jobject,
    jlong handle) {
    const auto* engine = fromHandle(handle);
    return engine == nullptr ? 0 : static_cast<jlong>(engine->streamRestartCount());
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeRateAdaptationCount(
    JNIEnv*,
    jobject,
    jlong handle) {
    const auto* engine = fromHandle(handle);
    return engine == nullptr ? 0 : static_cast<jlong>(engine->rateAdaptationCount());
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeGetAudioMeters(
    JNIEnv* env,
    jobject,
    jlong handle,
    jfloatArray metersArray) {
    if (metersArray == nullptr) return;
    auto* engine = fromHandle(handle);
    float peakL = -96.0f, peakR = -96.0f, lufs = -70.0f, correlation = 1.0f;
    if (engine != nullptr) {
        engine->getAudioMeters(peakL, peakR, lufs, correlation);
    }
    jfloat elems[4] = { peakL, peakR, lufs, correlation };
    env->SetFloatArrayRegion(metersArray, 0, 4, elems);
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetMbcPreset(
    JNIEnv*,
    jobject,
    jlong handle,
    jint presetId) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setMbcPreset(presetId);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetStereoBalance(
    JNIEnv*,
    jobject,
    jlong handle,
    jfloat balance) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setStereoBalance(balance);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetMonoDownmix(
    JNIEnv*,
    jobject,
    jlong handle,
    jboolean enabled) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setMonoDownmix(enabled == JNI_TRUE);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetHearingGuardLimitDb(
    JNIEnv*,
    jobject,
    jlong handle,
    jfloat limitDb) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setHearingGuardLimitDb(limitDb);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetCorrectionEqBands(
    JNIEnv* env,
    jobject,
    jlong handle,
    jfloatArray gainsDbArray) {
    if (gainsDbArray == nullptr) return;
    auto* engine = fromHandle(handle);
    if (engine == nullptr) return;
    const jsize count = env->GetArrayLength(gainsDbArray);
    if (count <= 0) return;
    jfloat* gains = env->GetFloatArrayElements(gainsDbArray, nullptr);
    if (gains != nullptr) {
        engine->setCorrectionEqBands(gains, static_cast<std::size_t>(count));
        env->ReleaseFloatArrayElements(gainsDbArray, gains, JNI_ABORT);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetLiveprogGainDb(
    JNIEnv*,
    jobject,
    jlong handle,
    jfloat gainDb) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setLiveprogGainDb(gainDb);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetOffloadEnabled(
    JNIEnv*,
    jobject,
    jlong handle,
    jboolean enabled) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setOffloadEnabled(enabled == JNI_TRUE);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetConvolutionImpulseResponse(
    JNIEnv* env,
    jobject,
    jlong handle,
    jfloatArray leftIrArray,
    jfloatArray rightIrArray,
    jint sampleRate,
    jfloat wetMix) {
    auto* engine = fromHandle(handle);
    if (engine == nullptr || leftIrArray == nullptr || rightIrArray == nullptr || sampleRate <= 0) {
        return;
    }
    const jsize lenL = env->GetArrayLength(leftIrArray);
    const jsize lenR = env->GetArrayLength(rightIrArray);
    const jsize frameCount = std::min(lenL, lenR);
    if (frameCount <= 0) return;

    jfloat* leftPtr = env->GetFloatArrayElements(leftIrArray, nullptr);
    jfloat* rightPtr = env->GetFloatArrayElements(rightIrArray, nullptr);
    if (leftPtr != nullptr && rightPtr != nullptr) {
        try {
            engine->setConvolutionImpulseResponse(
                leftPtr,
                rightPtr,
                static_cast<std::size_t>(frameCount),
                sampleRate,
                wetMix);
        } catch (...) {
            // Never let allocation failure cross JNI boundary.
        }
    }
    if (leftPtr != nullptr) env->ReleaseFloatArrayElements(leftIrArray, leftPtr, JNI_ABORT);
    if (rightPtr != nullptr) env->ReleaseFloatArrayElements(rightIrArray, rightPtr, JNI_ABORT);
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeClearConvolutionImpulseResponse(
    JNIEnv*,
    jobject,
    jlong handle) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->clearConvolutionImpulseResponse();
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetConvolutionWetMix(
    JNIEnv*,
    jobject,
    jlong handle,
    jfloat wetMix) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setConvolutionWetMix(wetMix);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetConvolutionParams(
    JNIEnv*,
    jobject,
    jlong handle,
    jfloat wetMix,
    jfloat preDelayMs) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setConvolutionParams(wetMix, preDelayMs);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetVolumeBoostDb(
    JNIEnv*,
    jobject,
    jlong handle,
    jfloat boostDb) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setVolumeBoostDb(boostDb);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetParametricEq(
    JNIEnv* env,
    jobject,
    jlong handle,
    jboolean enabled,
    jfloat preampDb,
    jintArray typesArray,
    jfloatArray freqsArray,
    jfloatArray gainsArray,
    jfloatArray qsArray) {
    auto* engine = fromHandle(handle);
    if (engine == nullptr) return;
    if (typesArray == nullptr || freqsArray == nullptr || gainsArray == nullptr || qsArray == nullptr) {
        engine->setParametricEq(false, preampDb, nullptr, nullptr, nullptr, nullptr, 0U);
        return;
    }
    const jsize n = std::min({
        env->GetArrayLength(typesArray),
        env->GetArrayLength(freqsArray),
        env->GetArrayLength(gainsArray),
        env->GetArrayLength(qsArray),
    });
    if (n <= 0) {
        engine->setParametricEq(false, preampDb, nullptr, nullptr, nullptr, nullptr, 0U);
        return;
    }
    jint* types = env->GetIntArrayElements(typesArray, nullptr);
    jfloat* freqs = env->GetFloatArrayElements(freqsArray, nullptr);
    jfloat* gains = env->GetFloatArrayElements(gainsArray, nullptr);
    jfloat* qs = env->GetFloatArrayElements(qsArray, nullptr);
    if (types != nullptr && freqs != nullptr && gains != nullptr && qs != nullptr) {
        engine->setParametricEq(
            enabled == JNI_TRUE,
            preampDb,
            types,
            freqs,
            gains,
            qs,
            static_cast<std::size_t>(n));
    }
    if (types != nullptr) env->ReleaseIntArrayElements(typesArray, types, JNI_ABORT);
    if (freqs != nullptr) env->ReleaseFloatArrayElements(freqsArray, freqs, JNI_ABORT);
    if (gains != nullptr) env->ReleaseFloatArrayElements(gainsArray, gains, JNI_ABORT);
    if (qs != nullptr) env->ReleaseFloatArrayElements(qsArray, qs, JNI_ABORT);
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetStereoChannelControls(
    JNIEnv*,
    jobject,
    jlong handle,
    jfloat balance,
    jboolean monoDownmix,
    jboolean channelSwap,
    jboolean phaseInvert) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setStereoChannelControls(
            balance,
            monoDownmix == JNI_TRUE,
            channelSwap == JNI_TRUE,
            phaseInvert == JNI_TRUE);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_specttre404_lastxwave_playback_NativeAudioEngine_nativeSetAnalogDynamics(
    JNIEnv*,
    jobject,
    jlong handle,
    jboolean nightEnabled,
    jfloat nightStrength,
    jfloat tubeWarmth,
    jfloat subBassHarmonics) {
    if (auto* engine = fromHandle(handle); engine != nullptr) {
        engine->setAnalogDynamics(
            nightEnabled == JNI_TRUE,
            nightStrength,
            tubeWarmth,
            subBassHarmonics);
    }
}
