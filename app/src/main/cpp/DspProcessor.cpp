#include "DspProcessor.h"

#include <soxr.h>

#include <algorithm>
#include <cmath>
#include <vector>

namespace lastwave::audio {
namespace {

constexpr double kPi = 3.1415926535897932384626433832795;
constexpr std::array<double, DspProcessor::kEqualizerBandCount> kEqFrequenciesHz{
    20.0, 25.0, 31.5, 40.0, 50.0, 63.0, 80.0, 100.0,
    125.0, 160.0, 200.0, 250.0, 315.0, 400.0, 500.0, 630.0,
    800.0, 1000.0, 1250.0, 1600.0, 2000.0, 2500.0, 3150.0, 4000.0,
    5000.0, 6300.0, 8000.0, 10000.0, 12500.0, 16000.0, 20000.0,
};
constexpr std::int32_t kEqCoefficientIntervalFrames = 128;
constexpr double kEqQ = 1.4142135623730951;
constexpr float kOutputCeiling = 0.944060876F; // -0.5 dBFS ceiling
constexpr float kSoftKneeThreshold = 0.841395141F; // -1.5 dBFS threshold
constexpr float kClarityMakeupGain = 1.04F;
constexpr float kClarityStereoWidth = 1.22F;

double safeFrequency(double sampleRate, double frequency) noexcept {
    return std::clamp(frequency, 1.0, sampleRate * 0.45);
}

inline float softSaturate(float sample) noexcept {
    if (std::abs(sample) <= kSoftKneeThreshold) return sample;
    const float sign = sample > 0.0F ? 1.0F : -1.0F;
    const float magnitude = std::abs(sample);
    const float excess = magnitude - kSoftKneeThreshold;
    const float headroom = 1.0F - kSoftKneeThreshold;
    return sign * (kSoftKneeThreshold + headroom * std::tanh(excess / headroom));
}

// In-place iterative Cooley-Tukey Radix-2 FFT (size N = 512, zero allocations).
void fftRadix2(float* real, float* imag, std::size_t n, bool inverse) noexcept {
    for (std::size_t i = 1, j = 0; i < n; ++i) {
        std::size_t bit = n >> 1U;
        for (; j & bit; bit >>= 1U) {
            j ^= bit;
        }
        j ^= bit;
        if (i < j) {
            std::swap(real[i], real[j]);
            std::swap(imag[i], imag[j]);
        }
    }
    const double dir = inverse ? 1.0 : -1.0;
    for (std::size_t len = 2; len <= n; len <<= 1U) {
        const double ang = dir * 2.0 * kPi / static_cast<double>(len);
        const float wLenRe = static_cast<float>(std::cos(ang));
        const float wLenIm = static_cast<float>(std::sin(ang));
        const std::size_t halfLen = len >> 1U;
        for (std::size_t i = 0; i < n; i += len) {
            float wRe = 1.0F;
            float wIm = 0.0F;
            for (std::size_t j = 0; j < halfLen; ++j) {
                const std::size_t uIdx = i + j;
                const std::size_t vIdx = uIdx + halfLen;
                const float uRe = real[uIdx];
                const float uIm = imag[uIdx];
                const float vRe = real[vIdx] * wRe - imag[vIdx] * wIm;
                const float vIm = real[vIdx] * wIm + imag[vIdx] * wRe;
                real[uIdx] = uRe + vRe;
                imag[uIdx] = uIm + vIm;
                real[vIdx] = uRe - vRe;
                imag[vIdx] = uIm - vIm;
                const float nextWRe = wRe * wLenRe - wIm * wLenIm;
                wIm = wRe * wLenIm + wIm * wLenRe;
                wRe = nextWRe;
            }
        }
    }
    if (inverse) {
        const float invN = 1.0F / static_cast<float>(n);
        for (std::size_t i = 0; i < n; ++i) {
            real[i] *= invN;
            imag[i] *= invN;
        }
    }
}

}  // namespace

DspProcessor::DspProcessor() noexcept {
    for (auto& gain : targetEqGainsDb_) gain.store(0.0F, std::memory_order_relaxed);
    for (auto& gain : correctionEqGainsDb_) gain.store(0.0F, std::memory_order_relaxed);
}

void DspProcessor::configure(double sampleRate) noexcept {
    sampleRate_ = std::max(sampleRate, 8000.0);

    // Studio Master Clarity Filters
    subBassHighPass_ = Biquad::highPass(sampleRate_, 24.0, 0.7071067811865476);
    bassFoundation_ = Biquad::peaking(sampleRate_, 72.0, 0.80, 3.2);
    lowMidSeparation_ = Biquad::peaking(sampleRate_, 280.0, 0.90, -3.0);
    boxinessControl_ = Biquad::peaking(sampleRate_, 750.0, 0.85, -1.4);
    presenceDetail_ = Biquad::peaking(sampleRate_, 3400.0, 0.85, 3.8);
    airDetail_ = Biquad::highShelf(sampleRate_, 10500.0, 0.85, 4.8);
    monoBassFilter_ = Biquad::highPass(sampleRate_, 130.0, 0.7071067811865476);
    airExciterFilter_ = Biquad::highPass(sampleRate_, 6000.0, 0.7071067811865476);

    // Band-limited vocal suppression filters (250 Hz - 4.5 kHz)
    vocalHpf_ = Biquad::highPass(sampleRate_, 250.0, 0.7071067811865476);
    vocalLpf_ = Biquad::lowPass(sampleRate_, 4500.0, 0.7071067811865476);

    crossfeed_.configure(sampleRate_, 700.0, 4.5);
    rampPerFrame_ = static_cast<float>(1.0 / (sampleRate_ * 0.050));
    equalizerGainSmoothing_ = static_cast<float>(1.0 - std::exp(
        -static_cast<double>(kEqCoefficientIntervalFrames) / (sampleRate_ * 0.010)));
    limiterRelease_ = static_cast<float>(
        1.0 - std::exp(-1.0 / (sampleRate_ * 0.150)));
    dcBlockerR_ = static_cast<float>(
        std::exp(-2.0 * kPi * 10.0 / sampleRate_));
    microFadeFrameCount_ = std::max(
        1,
        static_cast<std::int32_t>(std::llround(sampleRate_ * 0.002)));
    currentWet_ = targetEnabled_.load(std::memory_order_acquire) ? 1.0F : 0.0F;

    const bool equalizerEnabled = targetEqualizerEnabled_.load(std::memory_order_acquire);
    activeEqualizerBands_ = 0;
    for (std::size_t band = 0; band < kEqualizerBandCount; ++band) {
        const bool bandFitsOutputRate = kEqFrequenciesHz[band] < sampleRate_ * 0.45;
        currentEqGainsDb_[band] = equalizerEnabled && bandFitsOutputRate
            ? targetEqGainsDb_[band].load(std::memory_order_acquire)
            : 0.0F;
        if (std::abs(currentEqGainsDb_[band]) >= 0.0005F) {
            equalizerBands_[band] = Biquad::peaking(
                sampleRate_, kEqFrequenciesHz[band], kEqQ, currentEqGainsDb_[band]);
            activeEqualizerBands_ |= static_cast<std::uint32_t>(1U << band);
        } else {
            equalizerBands_[band] = Biquad{};
        }
    }
}

void DspProcessor::reset() noexcept {
    subBassHighPass_.clear();
    bassFoundation_.clear();
    lowMidSeparation_.clear();
    boxinessControl_.clear();
    presenceDetail_.clear();
    airDetail_.clear();
    monoBassFilter_.clear();
    airExciterFilter_.clear();
    vocalHpf_.clear();
    vocalLpf_.clear();
    crossfeed_.clear();
    for (auto& band : equalizerBands_) band.clear();
    for (auto& band : correctionEqBands_) band.clear();
    convolver_.resetState();
    limiterGain_ = 1.0F;
}

void DspProcessor::PartitionedConvolver::resetState() noexcept {
    blockPos_ = 0;
    fdlWrite_ = 0;
    inputL_.fill(0.0f);
    inputR_.fill(0.0f);
    outL_.fill(0.0f);
    outR_.fill(0.0f);
    overlapL_.fill(0.0f);
    overlapR_.fill(0.0f);
    preDelayWrite_ = 0;
    preDelayL_.fill(0.0f);
    preDelayR_.fill(0.0f);
    if (fdlReL_) for (auto& p : *fdlReL_) p.fill(0.0f);
    if (fdlImL_) for (auto& p : *fdlImL_) p.fill(0.0f);
    if (fdlReR_) for (auto& p : *fdlReR_) p.fill(0.0f);
    if (fdlImR_) for (auto& p : *fdlImR_) p.fill(0.0f);
}

void DspProcessor::PartitionedConvolver::loadImpulseResponse(
    const float* leftIr,
    const float* rightIr,
    std::size_t frameCount,
    int irSampleRate,
    double engineSampleRate,
    float wetMix) noexcept {
    if (leftIr == nullptr || rightIr == nullptr || frameCount == 0 || irSampleRate <= 0) {
        clear();
        return;
    }
    std::lock_guard<std::mutex> guard(writerMutex_);
    if (!fdlReL_) fdlReL_ = std::make_unique<std::array<std::array<float, kFftSize>, kMaxPartitions>>();
    if (!fdlImL_) fdlImL_ = std::make_unique<std::array<std::array<float, kFftSize>, kMaxPartitions>>();
    if (!fdlReR_) fdlReR_ = std::make_unique<std::array<std::array<float, kFftSize>, kMaxPartitions>>();
    if (!fdlImR_) fdlImR_ = std::make_unique<std::array<std::array<float, kFftSize>, kMaxPartitions>>();

    auto& bankPtr = banks_[inactiveBankIdx_];
    if (!bankPtr) {
        bankPtr = std::make_unique<IrBank>();
    }
    IrBank& bank = *bankPtr;

    const double safeEngineRate = engineSampleRate > 0.0 ? engineSampleRate : 48000.0;
    const double ratio = safeEngineRate / static_cast<double>(irSampleRate);
    const std::size_t targetFrames = std::min(
        kMaxIrFrames,
        std::max<std::size_t>(1, static_cast<std::size_t>(std::llround(static_cast<double>(frameCount) * ratio))));

    std::vector<float> resampledL;
    std::vector<float> resampledR;
    const float* srcL = leftIr;
    const float* srcR = rightIr;
    std::size_t usableFrames = std::min(frameCount, kMaxIrFrames);

    if (static_cast<int>(std::llround(safeEngineRate)) != irSampleRate && frameCount > 1U) {
        resampledL.assign(targetFrames, 0.0f);
        resampledR.assign(targetFrames, 0.0f);
        std::size_t odoneL = 0;
        std::size_t odoneR = 0;
        const soxr_io_spec_t ioSpec = soxr_io_spec(SOXR_FLOAT32_I, SOXR_FLOAT32_I);
        const soxr_quality_spec_t qSpec = soxr_quality_spec(SOXR_HQ, 0);
        const soxr_error_t errL = soxr_oneshot(
            static_cast<double>(irSampleRate),
            safeEngineRate,
            1,
            leftIr,
            frameCount,
            nullptr,
            resampledL.data(),
            targetFrames,
            &odoneL,
            &ioSpec,
            &qSpec,
            nullptr);
        const soxr_error_t errR = soxr_oneshot(
            static_cast<double>(irSampleRate),
            safeEngineRate,
            1,
            rightIr,
            frameCount,
            nullptr,
            resampledR.data(),
            targetFrames,
            &odoneR,
            &ioSpec,
            &qSpec,
            nullptr);
        if (errL == nullptr && errR == nullptr && odoneL > 0U && odoneR > 0U) {
            srcL = resampledL.data();
            srcR = resampledR.data();
            usableFrames = std::min(targetFrames, std::min(odoneL, odoneR));
        }
    }

    const std::size_t partitions = std::min(
        kMaxPartitions,
        (usableFrames + kBlockSize - 1U) / kBlockSize);

    bank.partitionCount = partitions;
    bank.generation = nextGeneration_++;

    for (std::size_t p = 0; p < partitions; ++p) {
        auto& reL = bank.reL[p];
        auto& imL = bank.imL[p];
        auto& reR = bank.reR[p];
        auto& imR = bank.imR[p];
        reL.fill(0.0f);
        imL.fill(0.0f);
        reR.fill(0.0f);
        imR.fill(0.0f);

        for (std::size_t n = 0; n < kBlockSize; ++n) {
            const std::size_t outIdx = p * kBlockSize + n;
            if (outIdx >= usableFrames) break;
            const float sL = srcL[outIdx];
            const float sR = srcR[outIdx];
            reL[n] = std::isfinite(sL) ? sL : 0.0f;
            reR[n] = std::isfinite(sR) ? sR : 0.0f;
        }
        fftRadix2(reL.data(), imL.data(), kFftSize, false);
        fftRadix2(reR.data(), imR.data(), kFftSize, false);
    }

    wetLevel_.store(std::clamp(wetMix, 0.0f, 1.0f), std::memory_order_release);
    activeBank_.store(bankPtr.get(), std::memory_order_release);
    inactiveBankIdx_ ^= 1U;
}

void DspProcessor::PartitionedConvolver::clear() noexcept {
    std::lock_guard<std::mutex> guard(writerMutex_);
    activeBank_.store(nullptr, std::memory_order_release);
}

void DspProcessor::PartitionedConvolver::processBlock(const IrBank& bank) noexcept {
    if (!fdlReL_ || !fdlImL_ || !fdlReR_ || !fdlImR_) return;

    workReL_.fill(0.0f);
    workImL_.fill(0.0f);
    workReR_.fill(0.0f);
    workImR_.fill(0.0f);
    for (std::size_t n = 0; n < kBlockSize; ++n) {
        workReL_[n] = inputL_[n];
        workReR_[n] = inputR_[n];
    }
    fftRadix2(workReL_.data(), workImL_.data(), kFftSize, false);
    fftRadix2(workReR_.data(), workImR_.data(), kFftSize, false);

    (*fdlReL_)[fdlWrite_] = workReL_;
    (*fdlImL_)[fdlWrite_] = workImL_;
    (*fdlReR_)[fdlWrite_] = workReR_;
    (*fdlImR_)[fdlWrite_] = workImR_;

    accReL_.fill(0.0f);
    accImL_.fill(0.0f);
    accReR_.fill(0.0f);
    accImR_.fill(0.0f);

    const std::size_t pCount = std::min(bank.partitionCount, kMaxPartitions);
    for (std::size_t p = 0; p < pCount; ++p) {
        const std::size_t slot = (fdlWrite_ + kMaxPartitions - p) % kMaxPartitions;
        const auto& xReL = (*fdlReL_)[slot];
        const auto& xImL = (*fdlImL_)[slot];
        const auto& xReR = (*fdlReR_)[slot];
        const auto& xImR = (*fdlImR_)[slot];
        const auto& hReL = bank.reL[p];
        const auto& hImL = bank.imL[p];
        const auto& hReR = bank.reR[p];
        const auto& hImR = bank.imR[p];
        for (std::size_t k = 0; k < kFftSize; ++k) {
            accReL_[k] += xReL[k] * hReL[k] - xImL[k] * hImL[k];
            accImL_[k] += xReL[k] * hImL[k] + xImL[k] * hReL[k];
            accReR_[k] += xReR[k] * hReR[k] - xImR[k] * hImR[k];
            accImR_[k] += xReR[k] * hImR[k] + xImR[k] * hReR[k];
        }
    }

    fftRadix2(accReL_.data(), accImL_.data(), kFftSize, true);
    fftRadix2(accReR_.data(), accImR_.data(), kFftSize, true);

    for (std::size_t n = 0; n < kBlockSize; ++n) {
        outL_[n] = accReL_[n] + overlapL_[n];
        outR_[n] = accReR_[n] + overlapR_[n];
        overlapL_[n] = accReL_[n + kBlockSize];
        overlapR_[n] = accReR_[n + kBlockSize];
    }
    fdlWrite_ = (fdlWrite_ + 1U) % kMaxPartitions;
}

void DspProcessor::PartitionedConvolver::process(float& left, float& right, double engineSampleRate) noexcept {
    const IrBank* bank = activeBank_.load(std::memory_order_acquire);
    if (bank == nullptr || bank->partitionCount == 0) return;

    const float wet = wetLevel_.load(std::memory_order_acquire);
    if (wet <= 0.0001f) return;

    const float delayMs = preDelayMs_.load(std::memory_order_relaxed);
    if (bank->generation != observedGeneration_) {
        observedGeneration_ = bank->generation;
        observedPreDelayMs_ = delayMs;
        resetState();
        fadeInTotal_ = std::max<std::size_t>(1U, static_cast<std::size_t>(std::max(engineSampleRate, 8000.0) * 0.015));
        fadeInRemaining_ = fadeInTotal_;
    } else if (observedPreDelayMs_ >= 0.0f && std::abs(delayMs - observedPreDelayMs_) > 0.25f) {
        observedPreDelayMs_ = delayMs;
        fadeInTotal_ = std::max<std::size_t>(1U, static_cast<std::size_t>(std::max(engineSampleRate, 8000.0) * 0.015));
        fadeInRemaining_ = fadeInTotal_;
    } else if (observedPreDelayMs_ < 0.0f) {
        observedPreDelayMs_ = delayMs;
    }

    const std::size_t delayFrames = std::min(
        kMaxPreDelaySamples - 1U,
        static_cast<std::size_t>(std::max(0.0, (static_cast<double>(delayMs) * engineSampleRate) / 1000.0)));
    float delayedL = left;
    float delayedR = right;
    if (delayFrames > 0U) {
        preDelayL_[preDelayWrite_] = left;
        preDelayR_[preDelayWrite_] = right;
        const std::size_t readIdx = (preDelayWrite_ + kMaxPreDelaySamples - delayFrames) % kMaxPreDelaySamples;
        delayedL = preDelayL_[readIdx];
        delayedR = preDelayR_[readIdx];
        preDelayWrite_ = (preDelayWrite_ + 1U) % kMaxPreDelaySamples;
    }

    inputL_[blockPos_] = delayedL;
    inputR_[blockPos_] = delayedR;
    const float convL = std::isfinite(outL_[blockPos_]) ? std::clamp(outL_[blockPos_], -1.5f, 1.5f) : 0.0f;
    const float convR = std::isfinite(outR_[blockPos_]) ? std::clamp(outR_[blockPos_], -1.5f, 1.5f) : 0.0f;

    float rampGain = 1.0f;
    if (fadeInRemaining_ > 0U) {
        const std::size_t elapsed = fadeInTotal_ - fadeInRemaining_;
        rampGain = std::clamp(static_cast<float>(elapsed) / static_cast<float>(fadeInTotal_), 0.0f, 1.0f);
        fadeInRemaining_--;
    }
    const float effectiveWet = wet * rampGain;
    left = left * (1.0f - effectiveWet) + convL * effectiveWet;
    right = right * (1.0f - effectiveWet) + convR * effectiveWet;

    blockPos_++;
    if (blockPos_ >= kBlockSize) {
        processBlock(*bank);
        blockPos_ = 0;
    }
}

void DspProcessor::setConvolutionImpulseResponse(
    const float* leftIr,
    const float* rightIr,
    std::size_t frameCount,
    int sampleRate,
    float wetMix) noexcept {
    convolver_.loadImpulseResponse(leftIr, rightIr, frameCount, sampleRate, sampleRate_, wetMix);
}

void DspProcessor::clearConvolutionImpulseResponse() noexcept {
    convolver_.clear();
}

void DspProcessor::setConvolutionWetMix(float wetMix) noexcept {
    convolver_.setWetMix(wetMix);
}

void DspProcessor::setConvolutionParams(float wetMix, float preDelayMs) noexcept {
    convolver_.setParams(wetMix, preDelayMs);
}

void DspProcessor::setVolumeBoostDb(float boostDb) noexcept {
    volumeBoostDb_.store(std::clamp(boostDb, 0.0f, 12.0f), std::memory_order_release);
}

void DspProcessor::setStudioMasterClarity(bool enabled) noexcept {
    targetEnabled_.store(enabled, std::memory_order_release);
}

void DspProcessor::setBitPerfect(bool enabled) noexcept {
    bitPerfectEnabled_.store(enabled, std::memory_order_release);
}

void DspProcessor::setPeakProtectionEnabled(bool enabled) noexcept {
    peakProtectionEnabled_.store(enabled, std::memory_order_release);
}

void DspProcessor::setEqualizer(bool enabled, float preampDb, const float* gainsDb, std::size_t gainCount) noexcept {
    targetEqualizerEnabled_.store(enabled, std::memory_order_release);
    targetPreampDb_.store(preampDb, std::memory_order_release);
    const std::size_t limit = std::min(gainCount, kEqualizerBandCount);
    for (std::size_t i = 0; i < limit; ++i) {
        targetEqGainsDb_[i].store(gainsDb[i], std::memory_order_release);
    }
    targetEqualizerRevision_.fetch_add(1, std::memory_order_release);
}

void DspProcessor::setCorrectionEqBands(const float* gainsDb, std::size_t count) noexcept {
    const std::size_t limit = std::min(count, kEqualizerBandCount);
    activeCorrectionBands_ = 0;
    for (std::size_t i = 0; i < limit; ++i) {
        correctionEqGainsDb_[i].store(gainsDb[i], std::memory_order_release);
        if (std::abs(gainsDb[i]) >= 0.0005F) {
            correctionEqBands_[i] = Biquad::peaking(sampleRate_, kEqFrequenciesHz[i], kEqQ, gainsDb[i]);
            activeCorrectionBands_ |= static_cast<std::uint32_t>(1U << i);
        } else {
            correctionEqBands_[i] = Biquad{};
        }
    }
}

void DspProcessor::setMbcPreset(int presetId) noexcept {
    mbcPreset_.store(presetId, std::memory_order_release);
}

void DspProcessor::setStereoBalance(float balance) noexcept {
    stereoBalance_.store(std::clamp(balance, -1.0f, 1.0f), std::memory_order_release);
}

void DspProcessor::setMonoDownmix(bool enabled) noexcept {
    monoDownmixEnabled_.store(enabled, std::memory_order_release);
}

void DspProcessor::setStereoChannelControls(
    float balance,
    bool monoDownmix,
    bool channelSwap,
    bool phaseInvert) noexcept {
    stereoBalance_.store(std::clamp(balance, -1.0f, 1.0f), std::memory_order_release);
    monoDownmixEnabled_.store(monoDownmix, std::memory_order_release);
    channelSwapEnabled_.store(channelSwap, std::memory_order_release);
    phaseInvertEnabled_.store(phaseInvert, std::memory_order_release);
}

void DspProcessor::setParametricEq(
    bool enabled,
    float preampDb,
    const int* types,
    const float* freqs,
    const float* gains,
    const float* qs,
    std::size_t count) noexcept {
    const int nextIdx = activePeqSpecIdx_.load(std::memory_order_relaxed) ^ 1;
    PeqSpec& spec = peqSpecs_[static_cast<std::size_t>(nextIdx)];
    const float clampedPreamp = std::clamp(preampDb, -18.0f, 12.0f);
    spec.enabled = enabled;
    spec.preampGain = std::pow(10.0f, clampedPreamp / 20.0f);
    const std::size_t safeCount = (types != nullptr && freqs != nullptr && gains != nullptr && qs != nullptr)
        ? std::min(count, kMaxPeqBands)
        : 0U;
    spec.count = safeCount;
    for (std::size_t i = 0; i < safeCount; ++i) {
        spec.types[i] = std::clamp(types[i], 0, 3);
        spec.freqs[i] = std::clamp(freqs[i], 20.0f, 20000.0f);
        spec.gains[i] = std::clamp(gains[i], -18.0f, 18.0f);
        spec.qs[i] = std::clamp(qs[i], 0.1f, 18.0f);
    }
    activePeqSpecIdx_.store(nextIdx, std::memory_order_release);
    peqEnabledAtomic_.store(enabled && safeCount > 0U, std::memory_order_release);
    peqRevision_.fetch_add(1U, std::memory_order_release);
}

void DspProcessor::setAnalogDynamics(
    bool nightEnabled,
    float nightStrength,
    float tubeWarmth,
    float subBassHarmonics) noexcept {
    nightCompressorEnabled_.store(nightEnabled, std::memory_order_release);
    nightCompressorStrength_.store(std::clamp(nightStrength, 0.0f, 1.0f), std::memory_order_release);
    tubeWarmthAmount_.store(std::clamp(tubeWarmth, 0.0f, 1.0f), std::memory_order_release);
    subBassHarmonicsAmount_.store(std::clamp(subBassHarmonics, 0.0f, 1.0f), std::memory_order_release);
}

void DspProcessor::setHearingGuardLimitDb(float limitDb) noexcept {
    hearingGuardLimitDb_.store(limitDb, std::memory_order_release);
}

void DspProcessor::setLiveprogGainDb(float gainDb) noexcept {
    liveprogGainDb_.store(gainDb, std::memory_order_release);
}

void DspProcessor::getAudioMeters(float& peakL, float& peakR, float& lufs, float& correlation) const noexcept {
    peakL = meterPeakLeft_.load(std::memory_order_relaxed);
    peakR = meterPeakRight_.load(std::memory_order_relaxed);
    lufs = meterLufs_.load(std::memory_order_relaxed);
    correlation = meterCorrelation_.load(std::memory_order_relaxed);
}

void DspProcessor::process(float* samples, std::int32_t frameCount, std::int32_t channelCount) noexcept {
    if (samples == nullptr || frameCount <= 0 || channelCount <= 0) return;

    float maxPeakL = 0.0f;
    float maxPeakR = 0.0f;
    double sumSqL = 0.0;
    double sumSqR = 0.0;
    double sumCross = 0.0;

    const bool bitPerfect = bitPerfectEnabled_.load(std::memory_order_acquire);
    if (bitPerfect) {
        for (std::int32_t frame = 0; frame < frameCount; ++frame) {
            const std::size_t offset = static_cast<std::size_t>(frame) * static_cast<std::size_t>(channelCount);
            float l = samples[offset];
            float r = channelCount == 2 ? samples[offset + 1] : l;
            maxPeakL = std::max(maxPeakL, std::abs(l));
            maxPeakR = std::max(maxPeakR, std::abs(r));
            sumSqL += static_cast<double>(l) * static_cast<double>(l);
            sumSqR += static_cast<double>(r) * static_cast<double>(r);
            sumCross += static_cast<double>(l) * static_cast<double>(r);
        }
        float pL = maxPeakL > 0.0f ? 20.0f * std::log10(maxPeakL) : -96.0f;
        float pR = maxPeakR > 0.0f ? 20.0f * std::log10(maxPeakR) : -96.0f;
        double rms = (sumSqL + sumSqR) / static_cast<double>(frameCount * 2);
        float lufsVal = rms > 0.0 ? static_cast<float>(10.0 * std::log10(rms)) : -70.0f;
        double denom = std::sqrt(sumSqL * sumSqR);
        float corrVal = denom > 0.0 ? static_cast<float>(sumCross / denom) : 1.0f;
        meterPeakLeft_.store(std::clamp(pL, -96.0f, 0.0f), std::memory_order_relaxed);
        meterPeakRight_.store(std::clamp(pR, -96.0f, 0.0f), std::memory_order_relaxed);
        meterLufs_.store(std::clamp(lufsVal, -70.0f, 0.0f), std::memory_order_relaxed);
        meterCorrelation_.store(std::clamp(corrVal, -1.0f, 1.0f), std::memory_order_relaxed);
        return;
    }

    const float target = targetEnabled_.load(std::memory_order_acquire) ? 1.0F : 0.0F;
    const bool protectionRequired = peakProtectionEnabled_.load(std::memory_order_acquire);
    const int mbcPreset = mbcPreset_.load(std::memory_order_acquire);

    const std::uint32_t targetRevision = targetEqualizerRevision_.load(std::memory_order_acquire);
    if (targetRevision != appliedEqualizerRevision_) {
        appliedEqualizerRevision_ = targetRevision;
        const bool equalizerEnabled = targetEqualizerEnabled_.load(std::memory_order_acquire);
        activeEqualizerBands_ = 0;
        for (std::size_t band = 0; band < kEqualizerBandCount; ++band) {
            const bool bandFitsOutputRate = kEqFrequenciesHz[band] < sampleRate_ * 0.45;
            currentEqGainsDb_[band] = equalizerEnabled && bandFitsOutputRate
                ? targetEqGainsDb_[band].load(std::memory_order_acquire)
                : 0.0F;
            if (std::abs(currentEqGainsDb_[band]) >= 0.0005F) {
                equalizerBands_[band] = Biquad::peaking(
                    sampleRate_, kEqFrequenciesHz[band], kEqQ, currentEqGainsDb_[band]);
                activeEqualizerBands_ |= static_cast<std::uint32_t>(1U << band);
            } else {
                equalizerBands_[band] = Biquad{};
            }
        }
        float preampDb = targetPreampDb_.load(std::memory_order_acquire);
        currentPreampGain_ = std::pow(10.0f, preampDb / 20.0f);
    }

    const std::uint32_t currentPeqRev = peqRevision_.load(std::memory_order_acquire);
    if (currentPeqRev != observedPeqRevision_) {
        observedPeqRevision_ = currentPeqRev;
        const int slotIdx = activePeqSpecIdx_.load(std::memory_order_acquire);
        const PeqSpec& spec = peqSpecs_[static_cast<std::size_t>(slotIdx)];
        rtPeqEnabled_ = spec.enabled;
        rtPeqPreamp_ = spec.preampGain;
        rtPeqCount_ = std::min(spec.count, kMaxPeqBands);
        for (std::size_t i = 0; i < rtPeqCount_; ++i) {
            const double freq = static_cast<double>(spec.freqs[i]);
            const double gain = static_cast<double>(spec.gains[i]);
            const double q = static_cast<double>(spec.qs[i]);
            switch (spec.types[i]) {
                case 1:
                    rtPeqBands_[i] = Biquad::lowShelf(sampleRate_, freq, q, gain);
                    break;
                case 2:
                    rtPeqBands_[i] = Biquad::highShelf(sampleRate_, freq, std::clamp(q, 0.1, 1.0), gain);
                    break;
                case 3:
                    rtPeqBands_[i] = Biquad::bandPass(sampleRate_, freq, q);
                    break;
                default:
                    rtPeqBands_[i] = Biquad::peaking(sampleRate_, freq, q, gain);
                    break;
            }
        }
    }

    const bool nightEnabled = nightCompressorEnabled_.load(std::memory_order_acquire);
    const float nightStrength = nightCompressorStrength_.load(std::memory_order_acquire);
    const float tubeWarmth = tubeWarmthAmount_.load(std::memory_order_acquire);
    const float subBassAmount = subBassHarmonicsAmount_.load(std::memory_order_acquire);
    const bool channelSwap = channelSwapEnabled_.load(std::memory_order_acquire);
    const bool phaseInvert = phaseInvertEnabled_.load(std::memory_order_acquire);
    const double nightAttackCoeff = 1.0 - std::exp(-1.0 / (sampleRate_ * 0.010));
    const double nightReleaseCoeff = 1.0 - std::exp(-1.0 / (sampleRate_ * 0.180));
    const float subLpCoeff = static_cast<float>(1.0 - std::exp(-2.0 * kPi * 95.0 / sampleRate_));
    const float subHpR = static_cast<float>(std::exp(-2.0 * kPi * 80.0 / sampleRate_));

    for (std::int32_t frame = 0; frame < frameCount; ++frame) {
        if (currentWet_ != target) {
            currentWet_ += currentWet_ < target ? rampPerFrame_ : -rampPerFrame_;
            currentWet_ = std::clamp(currentWet_, 0.0F, 1.0F);
        }
        clarityChainActive_ = targetEnabled_.load(std::memory_order_acquire) || currentWet_ > 0.0F;

        const std::size_t offset = static_cast<std::size_t>(frame) * static_cast<std::size_t>(channelCount);
        const double dcInputLeft = samples[offset];
        const double dcOutputLeft = dcInputLeft - dcXPrev_[0] + dcBlockerR_ * dcYPrev_[0];
        dcXPrev_[0] = dcInputLeft;
        dcYPrev_[0] = dcOutputLeft;
        float equalizedLeft = static_cast<float>(dcOutputLeft) * currentPreampGain_;
        float equalizedRight;
        if (channelCount == 2) {
            const double dcInputRight = samples[offset + 1U];
            const double dcOutputRight = dcInputRight - dcXPrev_[1] + dcBlockerR_ * dcYPrev_[1];
            dcXPrev_[1] = dcInputRight;
            dcYPrev_[1] = dcOutputRight;
            equalizedRight = static_cast<float>(dcOutputRight) * currentPreampGain_;
        } else {
            equalizedRight = equalizedLeft;
        }

        // Studio Master Clarity acoustic contouring
        if (clarityChainActive_) {
            float wetL = subBassHighPass_.tick(equalizedLeft, 0);
            wetL = bassFoundation_.tick(wetL, 0);
            wetL = lowMidSeparation_.tick(wetL, 0);
            wetL = boxinessControl_.tick(wetL, 0);
            wetL = presenceDetail_.tick(wetL, 0);
            wetL = airDetail_.tick(wetL, 0);

            float wetR = subBassHighPass_.tick(equalizedRight, 1);
            wetR = bassFoundation_.tick(wetR, 1);
            wetR = lowMidSeparation_.tick(wetR, 1);
            wetR = boxinessControl_.tick(wetR, 1);
            wetR = presenceDetail_.tick(wetR, 1);
            wetR = airDetail_.tick(wetR, 1);

            // Mid/Side spatial expansion
            float mid = (wetL + wetR) * 0.5F;
            float side = (wetL - wetR) * 0.5F * kClarityStereoWidth;
            float sideHigh = monoBassFilter_.tick(side, 0);

            float clarityL = (mid + sideHigh) * kClarityMakeupGain;
            float clarityR = (mid - sideHigh) * kClarityMakeupGain;

            equalizedLeft = equalizedLeft * (1.0F - currentWet_) + clarityL * currentWet_;
            equalizedRight = equalizedRight * (1.0F - currentWet_) + clarityR * currentWet_;
        }

        // 31-band EQ
        if (activeEqualizerBands_ != 0U) {
            for (std::size_t band = 0; band < kEqualizerBandCount; ++band) {
                if ((activeEqualizerBands_ & static_cast<std::uint32_t>(1U << band)) == 0U) continue;
                equalizedLeft = equalizerBands_[band].tick(equalizedLeft, 0);
                if (channelCount == 2) equalizedRight = equalizerBands_[band].tick(equalizedRight, 1);
            }
        }

        // Correction EQ (2nd layer target curve)
        if (activeCorrectionBands_ != 0U) {
            for (std::size_t band = 0; band < kEqualizerBandCount; ++band) {
                if ((activeCorrectionBands_ & static_cast<std::uint32_t>(1U << band)) == 0U) continue;
                equalizedLeft = correctionEqBands_[band].tick(equalizedLeft, 0);
                if (channelCount == 2) equalizedRight = correctionEqBands_[band].tick(equalizedRight, 1);
            }
        }

        // True 16-band Parametric EQ cascade (lock-free double-buffered RBJ biquads)
        if (rtPeqEnabled_ && rtPeqCount_ > 0U) {
            equalizedLeft *= rtPeqPreamp_;
            equalizedRight *= rtPeqPreamp_;
            for (std::size_t band = 0; band < rtPeqCount_; ++band) {
                equalizedLeft = rtPeqBands_[band].tick(equalizedLeft, 0);
                if (channelCount == 2) equalizedRight = rtPeqBands_[band].tick(equalizedRight, 1);
            }
        }

        float outputLeft = equalizedLeft;
        float outputRight = equalizedRight;

        // BS2B Binaural Crossfeed
        if (channelCount == 2 && targetCrossfeedEnabled_.load(std::memory_order_acquire)) {
            crossfeed_.process(outputLeft, outputRight);
        }

        // Haas Spatial Reverb
        spatialReverb_.process(
            outputLeft, outputRight,
            targetSpatialEnabled_.load(std::memory_order_acquire),
            targetSpatialRoomSize_.load(std::memory_order_acquire),
            targetSpatialDamping_.load(std::memory_order_acquire),
            targetSpatialHaasDelayMs_.load(std::memory_order_acquire),
            targetSpatialWidthRatio_.load(std::memory_order_acquire),
            sampleRate_);

        // Bitcrusher
        bitcrusher_.process(
            outputLeft, outputRight,
            targetBitcrusherEnabled_.load(std::memory_order_acquire),
            targetBitcrusherBits_.load(std::memory_order_acquire),
            targetBitcrusherDownsample_.load(std::memory_order_acquire));

        // Convolver
        convolver_.process(outputLeft, outputRight, sampleRate_);

        // Band-limited Mid-Side Vocal Attenuation (250 Hz - 4.5 kHz)
        if (vocalRemoverEnabled_.load(std::memory_order_acquire) && channelCount == 2) {
            float strength = vocalRemoverStrength_.load(std::memory_order_acquire);
            float midL = vocalHpf_.tick(vocalLpf_.tick(outputLeft, 0), 0);
            float midR = vocalHpf_.tick(vocalLpf_.tick(outputRight, 1), 1);
            float center = (midL + midR) * 0.5f * strength;
            outputLeft -= center;
            outputRight -= center;
        }

        // Sub-Bass Psychoacoustic Harmonics (< 95 Hz LP -> 2nd/3rd harmonics -> > 80 Hz HP)
        if (subBassAmount > 0.001f) {
            subLpL_ += subLpCoeff * (outputLeft - subLpL_);
            subLpR_ += subLpCoeff * (outputRight - subLpR_);
            const float harmL = (subLpL_ * subLpL_ * 1.4f) + (std::abs(subLpL_) * subLpL_ * 0.4f);
            const float harmR = (subLpR_ * subLpR_ * 1.4f) + (std::abs(subLpR_) * subLpR_ * 0.4f);
            const float hpL = harmL - subHpXPrevL_ + subHpR * subHpYPrevL_;
            const float hpR = harmR - subHpXPrevR_ + subHpR * subHpYPrevR_;
            subHpXPrevL_ = harmL;
            subHpYPrevL_ = std::isfinite(hpL) ? hpL : 0.0f;
            subHpXPrevR_ = harmR;
            subHpYPrevR_ = std::isfinite(hpR) ? hpR : 0.0f;
            outputLeft += subHpYPrevL_ * subBassAmount * 0.55f;
            outputRight += subHpYPrevR_ * subBassAmount * 0.55f;
        }

        // Tube Warmth (even-order asymmetric triode saturation, level-matched blend)
        if (tubeWarmth > 0.001f) {
            const float drive = 1.0f + tubeWarmth * 2.2f;
            const float bias = 0.16f * tubeWarmth;
            const float normBias = std::tanh(drive * bias);
            const float normScale = 1.0f / std::max(0.25f, std::tanh(drive));
            const float satL = (std::tanh(drive * (outputLeft + bias)) - normBias) * normScale;
            const float satR = (std::tanh(drive * (outputRight + bias)) - normBias) * normScale;
            outputLeft = outputLeft * (1.0f - tubeWarmth * 0.65f) + satL * (tubeWarmth * 0.65f);
            outputRight = outputRight * (1.0f - tubeWarmth * 0.65f) + satR * (tubeWarmth * 0.65f);
        }

        // 2 AM Night Rig (Soft-Knee RMS Dynamic Range Compressor)
        if (nightEnabled) {
            const double instSq = 0.5 * (static_cast<double>(outputLeft) * outputLeft +
                static_cast<double>(outputRight) * outputRight);
            const double coeff = instSq > nightEnvSq_ ? nightAttackCoeff : nightReleaseCoeff;
            nightEnvSq_ += coeff * (instSq - nightEnvSq_);
            const double rms = std::sqrt(std::max(nightEnvSq_, 1.0e-12));
            const double levelDb = 20.0 * std::log10(rms);
            const double thresholdDb = -18.0 - 14.0 * static_cast<double>(nightStrength); // -18..-32 dBFS
            const double ratio = 2.5 + 3.5 * static_cast<double>(nightStrength);         // 2.5:1..6:1
            const double kneeDb = 6.0;
            const double overDb = levelDb - thresholdDb;
            double gainReductionDb = 0.0;
            if (2.0 * overDb > -kneeDb && 2.0 * overDb < kneeDb) {
                const double x = overDb + kneeDb * 0.5;
                gainReductionDb = ((1.0 / ratio) - 1.0) * (x * x) / (2.0 * kneeDb);
            } else if (2.0 * overDb >= kneeDb) {
                gainReductionDb = (1.0 / ratio - 1.0) * overDb;
            }
            const double makeupDb = std::clamp(2.5 + 5.5 * static_cast<double>(nightStrength), 0.0, 8.0);
            const float dynGain = static_cast<float>(std::pow(10.0, (gainReductionDb + makeupDb) / 20.0));
            outputLeft *= dynGain;
            outputRight *= dynGain;
        }

        // 3-Band MBC Night Mode Dynamics
        if (mbcPreset != 0) {
            float ratio = 2.0f;
            if (mbcPreset == 2) ratio = 3.0f;
            else if (mbcPreset == 3) ratio = 4.0f;
            else if (mbcPreset == 4) ratio = 8.0f; // Night Mode

            float absL = std::abs(outputLeft);
            float absR = std::abs(outputRight);
            float maxAbs = std::max(absL, absR);
            if (maxAbs > 0.5f) {
                float compGain = 1.0f - (maxAbs - 0.5f) * (1.0f - 1.0f / ratio);
                outputLeft *= compGain;
                outputRight *= compGain;
            }
        }

        // Stereo Balance (attenuated-opposite-side pan so center = 0 dB & hard pan never clips)
        float balance = stereoBalance_.load(std::memory_order_acquire);
        if (balance != 0.0f) {
            if (balance < 0.0f) {
                outputRight *= (1.0f + balance);
            } else {
                outputLeft *= (1.0f - balance);
            }
        }

        // Mono Downmix
        if (monoDownmixEnabled_.load(std::memory_order_acquire) && channelCount == 2) {
            float mono = (outputLeft + outputRight) * 0.5f;
            outputLeft = mono;
            outputRight = mono;
        }

        // Channel Swap (L <-> R)
        if (channelSwap && channelCount == 2) {
            std::swap(outputLeft, outputRight);
        }

        // Phase Polarity Invert (Ø)
        if (phaseInvert) {
            outputLeft = -outputLeft;
            outputRight = -outputRight;
        }

        // Hearing Guard Ceiling
        float guardLimitDb = hearingGuardLimitDb_.load(std::memory_order_acquire);
        if (guardLimitDb < 0.0f) {
            float maxLinear = std::pow(10.0f, guardLimitDb / 20.0f);
            outputLeft = std::clamp(outputLeft, -maxLinear, maxLinear);
            outputRight = std::clamp(outputRight, -maxLinear, maxLinear);
        }

        // Liveprog EEL2 gain
        float eelGainDb = liveprogGainDb_.load(std::memory_order_acquire);
        if (eelGainDb != 0.0f) {
            float gainFactor = std::pow(10.0f, eelGainDb / 20.0f);
            outputLeft *= gainFactor;
            outputRight *= gainFactor;
        }

        // Volume boost (0..+12 dB) guarded with soft-knee saturation so it never hard-clips
        const float boostDb = volumeBoostDb_.load(std::memory_order_acquire);
        if (boostDb > 0.01f) {
            const float boostGain = std::pow(10.0f, boostDb / 20.0f);
            outputLeft = softSaturate(outputLeft * boostGain);
            outputRight = softSaturate(outputRight * boostGain);
        }

        if (protectionRequired) {
            outputLeft = softSaturate(outputLeft);
            outputRight = softSaturate(outputRight);
        }

        outputLeft = std::isfinite(outputLeft)
            ? std::clamp(outputLeft, -kOutputCeiling, kOutputCeiling)
            : 0.0F;
        outputRight = std::isfinite(outputRight)
            ? std::clamp(outputRight, -kOutputCeiling, kOutputCeiling)
            : 0.0F;

        maxPeakL = std::max(maxPeakL, std::abs(outputLeft));
        maxPeakR = std::max(maxPeakR, std::abs(outputRight));
        sumSqL += static_cast<double>(outputLeft) * static_cast<double>(outputLeft);
        sumSqR += static_cast<double>(outputRight) * static_cast<double>(outputRight);
        sumCross += static_cast<double>(outputLeft) * static_cast<double>(outputRight);

        samples[offset] = outputLeft;
        if (channelCount == 2) samples[offset + 1U] = outputRight;
    }

    float pL = maxPeakL > 0.0f ? 20.0f * std::log10(maxPeakL) : -96.0f;
    float pR = maxPeakR > 0.0f ? 20.0f * std::log10(maxPeakR) : -96.0f;
    double rms = (sumSqL + sumSqR) / static_cast<double>(frameCount * 2);
    float lufsVal = rms > 0.0 ? static_cast<float>(10.0 * std::log10(rms)) : -70.0f;
    double denom = std::sqrt(sumSqL * sumSqR);
    float corrVal = denom > 0.0 ? static_cast<float>(sumCross / denom) : 1.0f;

    meterPeakLeft_.store(std::clamp(pL, -96.0f, 0.0f), std::memory_order_relaxed);
    meterPeakRight_.store(std::clamp(pR, -96.0f, 0.0f), std::memory_order_relaxed);
    meterLufs_.store(std::clamp(lufsVal, -70.0f, 0.0f), std::memory_order_relaxed);
    meterCorrelation_.store(std::clamp(corrVal, -1.0f, 1.0f), std::memory_order_relaxed);
}

DspProcessor::Biquad DspProcessor::Biquad::highPass(
    double sampleRate,
    double frequency,
    double q) noexcept {
    Biquad filter;
    const double omega = 2.0 * kPi * safeFrequency(sampleRate, frequency) / sampleRate;
    const double cosine = std::cos(omega);
    const double alpha = std::sin(omega) / (2.0 * std::max(q, 0.01));
    const double a0 = 1.0 + alpha;
    filter.b0 = ((1.0 + cosine) * 0.5) / a0;
    filter.b1 = -(1.0 + cosine) / a0;
    filter.b2 = filter.b0;
    filter.a1 = (-2.0 * cosine) / a0;
    filter.a2 = (1.0 - alpha) / a0;
    return filter;
}

DspProcessor::Biquad DspProcessor::Biquad::lowPass(
    double sampleRate,
    double frequency,
    double q) noexcept {
    Biquad filter;
    const double omega = 2.0 * kPi * safeFrequency(sampleRate, frequency) / sampleRate;
    const double cosine = std::cos(omega);
    const double alpha = std::sin(omega) / (2.0 * std::max(q, 0.01));
    const double a0 = 1.0 + alpha;
    filter.b0 = ((1.0 - cosine) * 0.5) / a0;
    filter.b1 = (1.0 - cosine) / a0;
    filter.b2 = filter.b0;
    filter.a1 = (-2.0 * cosine) / a0;
    filter.a2 = (1.0 - alpha) / a0;
    return filter;
}

DspProcessor::Biquad DspProcessor::Biquad::peaking(
    double sampleRate,
    double frequency,
    double q,
    double gainDb) noexcept {
    Biquad filter;
    const double omega = 2.0 * kPi * safeFrequency(sampleRate, frequency) / sampleRate;
    const double cosine = std::cos(omega);
    const double alpha = std::sin(omega) / (2.0 * std::max(q, 0.01));
    const double amplitude = std::pow(10.0, gainDb / 40.0);
    const double a0 = 1.0 + alpha / amplitude;
    filter.b0 = (1.0 + alpha * amplitude) / a0;
    filter.b1 = (-2.0 * cosine) / a0;
    filter.b2 = (1.0 - alpha * amplitude) / a0;
    filter.a1 = filter.b1;
    filter.a2 = (1.0 - alpha / amplitude) / a0;
    return filter;
}

DspProcessor::Biquad DspProcessor::Biquad::highShelf(
    double sampleRate,
    double frequency,
    double slope,
    double gainDb) noexcept {
    Biquad filter;
    const double omega = 2.0 * kPi * safeFrequency(sampleRate, frequency) / sampleRate;
    const double cosine = std::cos(omega);
    const double sine = std::sin(omega);
    const double amplitude = std::pow(10.0, gainDb / 40.0);
    const double safeSlope = std::clamp(slope, 0.1, 1.0);
    const double alpha = (sine * 0.5) * std::sqrt(
        (amplitude + 1.0 / amplitude) * (1.0 / safeSlope - 1.0) + 2.0);
    const double beta = 2.0 * std::sqrt(amplitude) * alpha;
    const double a0 =
        (amplitude + 1.0) - (amplitude - 1.0) * cosine + beta;
    filter.b0 = amplitude *
        ((amplitude + 1.0) + (amplitude - 1.0) * cosine + beta) / a0;
    filter.b1 = -2.0 * amplitude *
        ((amplitude - 1.0) + (amplitude + 1.0) * cosine) / a0;
    filter.b2 = amplitude *
        ((amplitude + 1.0) + (amplitude - 1.0) * cosine - beta) / a0;
    filter.a1 = 2.0 *
        ((amplitude - 1.0) - (amplitude + 1.0) * cosine) / a0;
    filter.a2 =
        ((amplitude + 1.0) - (amplitude - 1.0) * cosine - beta) / a0;
    return filter;
}

DspProcessor::Biquad DspProcessor::Biquad::lowShelf(
    double sampleRate,
    double frequency,
    double q,
    double gainDb) noexcept {
    Biquad filter;
    const double omega = 2.0 * kPi * safeFrequency(sampleRate, frequency) / sampleRate;
    const double cosine = std::cos(omega);
    const double sine = std::sin(omega);
    const double amplitude = std::pow(10.0, gainDb / 40.0);
    const double safeSlope = std::clamp(q, 0.1, 1.0);
    const double alpha = (sine * 0.5) * std::sqrt(
        (amplitude + 1.0 / amplitude) * (1.0 / safeSlope - 1.0) + 2.0);
    const double beta = 2.0 * std::sqrt(amplitude) * alpha;
    const double a0 =
        (amplitude + 1.0) + (amplitude - 1.0) * cosine + beta;
    filter.b0 = amplitude *
        ((amplitude + 1.0) - (amplitude - 1.0) * cosine + beta) / a0;
    filter.b1 = 2.0 * amplitude *
        ((amplitude - 1.0) - (amplitude + 1.0) * cosine) / a0;
    filter.b2 = amplitude *
        ((amplitude + 1.0) - (amplitude - 1.0) * cosine - beta) / a0;
    filter.a1 = -2.0 *
        ((amplitude - 1.0) + (amplitude + 1.0) * cosine) / a0;
    filter.a2 =
        ((amplitude + 1.0) + (amplitude - 1.0) * cosine - beta) / a0;
    return filter;
}

DspProcessor::Biquad DspProcessor::Biquad::bandPass(
    double sampleRate,
    double frequency,
    double q) noexcept {
    Biquad filter;
    const double omega = 2.0 * kPi * safeFrequency(sampleRate, frequency) / sampleRate;
    const double cosine = std::cos(omega);
    const double alpha = std::sin(omega) / (2.0 * std::max(q, 0.05));
    const double a0 = 1.0 + alpha;
    filter.b0 = alpha / a0;
    filter.b1 = 0.0;
    filter.b2 = -alpha / a0;
    filter.a1 = (-2.0 * cosine) / a0;
    filter.a2 = (1.0 - alpha) / a0;
    return filter;
}

void DspProcessor::Biquad::setPeaking(
    double sampleRate,
    double frequency,
    double q,
    double gainDb) noexcept {
    const Biquad coefficients = peaking(sampleRate, frequency, q, gainDb);
    b0 = coefficients.b0;
    b1 = coefficients.b1;
    b2 = coefficients.b2;
    a1 = coefficients.a1;
    a2 = coefficients.a2;
}

double DspProcessor::Biquad::magnitude(double sampleRate, double frequency) const noexcept {
    const double omega = 2.0 * kPi * safeFrequency(sampleRate, frequency) / sampleRate;
    const double cosine = std::cos(omega);
    const double sine = std::sin(omega);
    const double cosine2 = std::cos(2.0 * omega);
    const double sine2 = std::sin(2.0 * omega);
    const double numeratorReal = b0 + b1 * cosine + b2 * cosine2;
    const double numeratorImaginary = -b1 * sine - b2 * sine2;
    const double denominatorReal = 1.0 + a1 * cosine + a2 * cosine2;
    const double denominatorImaginary = -a1 * sine - a2 * sine2;
    const double numeratorPower = numeratorReal * numeratorReal +
        numeratorImaginary * numeratorImaginary;
    const double denominatorPower = denominatorReal * denominatorReal +
        denominatorImaginary * denominatorImaginary;
    return std::sqrt(numeratorPower / std::max(denominatorPower, 1.0e-24));
}

void DspProcessor::Crossfeed::configure(
    double sampleRate,
    double cutoffHz,
    double levelDb) noexcept {
    const double frequencyLow = safeFrequency(sampleRate, cutoffHz);
    const double feedLevel = std::abs(levelDb);
    const double gainDbLow = feedLevel * (-5.0 / 6.0) - 3.0;
    const double gainDbHigh = feedLevel / 6.0 - 3.0;
    const double gainLow = std::pow(10.0, gainDbLow / 20.0);
    const double gainHigh = 1.0 - std::pow(10.0, gainDbHigh / 20.0);
    const double frequencyHigh = frequencyLow * std::pow(
        2.0,
        (gainDbLow - 20.0 * std::log10(gainHigh)) / 12.0);

    const double xLow = std::exp(-2.0 * kPi * frequencyLow / sampleRate);
    b1Low = xLow;
    a0Low = gainLow * (1.0 - xLow);

    const double xHigh = std::exp(
        -2.0 * kPi * safeFrequency(sampleRate, frequencyHigh) / sampleRate);
    b1High = xHigh;
    a0High = 1.0 - gainHigh * (1.0 - xHigh);
    a1High = -xHigh;
    gain = 1.0 / (1.0 - gainHigh + gainLow);
    clear();
}

void DspProcessor::setCrossfeed(bool enabled, float levelDb, float cutoffHz) noexcept {
    targetCrossfeedEnabled_.store(enabled, std::memory_order_release);
    if (enabled) {
        targetSpatialEnabled_.store(false, std::memory_order_release);
    }
    targetCrossfeedLevelDb_.store(levelDb, std::memory_order_release);
    targetCrossfeedCutoffHz_.store(cutoffHz, std::memory_order_release);
    crossfeed_.configure(sampleRate_, cutoffHz, levelDb);
}

void DspProcessor::setCrossfeedPreset(int presetId) noexcept {
    if (presetId >= 0 && presetId <= 2) {
        crossfeed_.setPreset(presetId, sampleRate_);
        targetCrossfeedEnabled_.store(true, std::memory_order_release);
        targetSpatialEnabled_.store(false, std::memory_order_release);
    }
}

void DspProcessor::setSpatialAudio(
    bool enabled,
    float roomSize,
    float damping,
    float haasDelayMs,
    float widthRatio) noexcept {
    targetSpatialEnabled_.store(enabled, std::memory_order_release);
    if (enabled) {
        targetCrossfeedEnabled_.store(false, std::memory_order_release);
    }
    targetSpatialRoomSize_.store(std::clamp(roomSize, 0.0F, 1.0F), std::memory_order_release);
    targetSpatialDamping_.store(std::clamp(damping, 0.0F, 1.0F), std::memory_order_release);
    targetSpatialHaasDelayMs_.store(std::clamp(haasDelayMs, 5.0F, 35.0F), std::memory_order_release);
    targetSpatialWidthRatio_.store(std::clamp(widthRatio, 0.5F, 2.5F), std::memory_order_release);
}

void DspProcessor::setBitcrusher(
    bool enabled,
    int bits,
    int downsampleFactor) noexcept {
    targetBitcrusherEnabled_.store(enabled, std::memory_order_release);
    targetBitcrusherBits_.store(std::clamp(bits, 4, 16), std::memory_order_release);
    targetBitcrusherDownsample_.store(std::clamp(downsampleFactor, 1, 8), std::memory_order_release);
}

void DspProcessor::setVocalRemover(bool enabled, float strength) noexcept {
    vocalRemoverEnabled_.store(enabled, std::memory_order_release);
    vocalRemoverStrength_.store(std::clamp(strength, 0.0f, 1.0f), std::memory_order_release);
}

void DspProcessor::setEqualizerQ(float q) noexcept {
    targetEqualizerQ_.store(q, std::memory_order_release);
}

}  // namespace lastwave::audio
