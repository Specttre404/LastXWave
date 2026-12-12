#include "DspProcessor.h"

#include <algorithm>
#include <cmath>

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
constexpr std::int32_t kEqHeadroomIntervalFrames = 1024;
constexpr double kEqQ = 1.4142135623730951;
constexpr float kOutputCeiling = 0.944060876F;
constexpr float kSoftKneeThreshold = 0.841395141F;
constexpr float kEqualizerPreLimiterBoostDb = 1.0F;
constexpr float kClarityMakeupGain = 1.04F;
constexpr float kClarityStereoWidth = 1.22F;
constexpr float kAirExciterAmount = 0.18F;

double safeFrequency(double sampleRate, double frequency) noexcept {
    return std::clamp(frequency, 1.0, sampleRate * 0.45);
}

}  // namespace

DspProcessor::DspProcessor() noexcept {
    for (auto& gain : targetEqGainsDb_) gain.store(0.0F, std::memory_order_relaxed);
    for (auto& gain : correctionEqGainsDb_) gain.store(0.0F, std::memory_order_relaxed);
}

void DspProcessor::configure(double sampleRate) noexcept {
    sampleRate_ = std::max(sampleRate, 8000.0);
    subBassHighPass_ = Biquad::highPass(sampleRate_, 24.0, 0.7071067811865476);
    bassFoundation_ = Biquad::peaking(sampleRate_, 72.0, 0.80, 3.2);
    lowMidSeparation_ = Biquad::peaking(sampleRate_, 280.0, -3.0, 0.90);
    boxinessControl_ = Biquad::peaking(sampleRate_, 750.0, -1.4, 0.85);
    presenceDetail_ = Biquad::peaking(sampleRate_, 3400.0, 3.8, 0.85);
    airDetail_ = Biquad::highShelf(sampleRate_, 10500.0, 0.85, 4.8);
    monoBassFilter_ = Biquad::highPass(sampleRate_, 130.0, 0.7071067811865476);
    airExciterFilter_ = Biquad::highPass(sampleRate_, 6000.0, 0.7071067811865476);

    // Band-limited vocal suppression filters: 250 Hz to 4.5 kHz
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
            const std::size_t offset = static_cast<std::size_t>(frame) * channelCount;
            float l = samples[offset];
            float r = channelCount == 2 ? samples[offset + 1] : l;
            maxPeakL = std::max(maxPeakL, std::abs(l));
            maxPeakR = std::max(maxPeakR, std::abs(r));
            sumSqL += l * l;
            sumSqR += r * r;
            sumCross += l * r;
        }
        float pL = maxPeakL > 0.0f ? 20.0f * std::log10(maxPeakL) : -96.0f;
        float pR = maxPeakR > 0.0f ? 20.0f * std::log10(maxPeakR) : -96.0f;
        float rms = static_cast<float>((sumSqL + sumSqR) / (frameCount * 2.0));
        float lufsVal = rms > 0.0f ? 10.0f * std::log10(rms) : -70.0f;
        float denom = std::sqrt(sumSqL * sumSqR);
        float corrVal = denom > 0.0 ? static_cast<float>(sumCross / denom) : 1.0f;
        meterPeakLeft_.store(std::clamp(pL, -96.0f, 0.0f), std::memory_order_relaxed);
        meterPeakRight_.store(std::clamp(pR, -96.0f, 0.0f), std::memory_order_relaxed);
        meterLufs_.store(std::clamp(lufsVal, -70.0f, 0.0f), std::memory_order_relaxed);
        meterCorrelation_.store(std::clamp(corrVal, -1.0f, 1.0f), std::memory_order_relaxed);
        return;
    }

    const float target = targetEnabled_.load(std::memory_order_acquire) ? 1.0F : 0.0F;
    const bool protectionRequired = peakProtectionEnabled_.load(std::memory_order_acquire);

    for (std::int32_t frame = 0; frame < frameCount; ++frame) {
        if (currentWet_ != target) {
            currentWet_ += currentWet_ < target ? rampPerFrame_ : -rampPerFrame_;
            currentWet_ = std::clamp(currentWet_, 0.0F, 1.0F);
        }
        clarityChainActive_ = targetEnabled_.load(std::memory_order_acquire) || currentWet_ > 0.0F;

        const std::size_t offset = static_cast<std::size_t>(frame) * channelCount;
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

        if (activeEqualizerBands_ != 0U) {
            for (std::size_t band = 0; band < kEqualizerBandCount; ++band) {
                if ((activeEqualizerBands_ & static_cast<std::uint32_t>(1U << band)) == 0U) continue;
                equalizedLeft = equalizerBands_[band].tick(equalizedLeft, 0);
                if (channelCount == 2) equalizedRight = equalizerBands_[band].tick(equalizedRight, 1);
            }
        }

        if (activeCorrectionBands_ != 0U) {
            for (std::size_t band = 0; band < kEqualizerBandCount; ++band) {
                if ((activeCorrectionBands_ & static_cast<std::uint32_t>(1U << band)) == 0U) continue;
                equalizedLeft = correctionEqBands_[band].tick(equalizedLeft, 0);
                if (channelCount == 2) equalizedRight = correctionEqBands_[band].tick(equalizedRight, 1);
            }
        }

        float outputLeft = equalizedLeft;
        float outputRight = equalizedRight;

        if (channelCount == 2 && targetCrossfeedEnabled_.load(std::memory_order_acquire)) {
            crossfeed_.process(outputLeft, outputRight);
        }

        spatialReverb_.process(
            outputLeft, outputRight,
            targetSpatialEnabled_.load(std::memory_order_acquire),
            targetSpatialRoomSize_.load(std::memory_order_acquire),
            targetSpatialDamping_.load(std::memory_order_acquire),
            targetSpatialHaasDelayMs_.load(std::memory_order_acquire),
            targetSpatialWidthRatio_.load(std::memory_order_acquire),
            sampleRate_);

        bitcrusher_.process(
            outputLeft, outputRight,
            targetBitcrusherEnabled_.load(std::memory_order_acquire),
            targetBitcrusherBits_.load(std::memory_order_acquire),
            targetBitcrusherDownsample_.load(std::memory_order_acquire));

        convolver_.process(outputLeft, outputRight);

        // Band-limited Mid-Side Vocal Attenuation (250 Hz - 4.5 kHz)
        if (vocalRemoverEnabled_.load(std::memory_order_acquire) && channelCount == 2) {
            float strength = vocalRemoverStrength_.load(std::memory_order_acquire);
            float midL = vocalHpf_.tick(vocalLpf_.tick(outputLeft, 0), 0);
            float midR = vocalHpf_.tick(vocalLpf_.tick(outputRight, 1), 1);
            float center = (midL + midR) * 0.5f * strength;
            outputLeft -= center;
            outputRight -= center;
        }

        // Stereo Balance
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

        // Hearing Guard Limit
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

        maxPeakL = std::max(maxPeakL, std::abs(outputLeft));
        maxPeakR = std::max(maxPeakR, std::abs(outputRight));
        sumSqL += outputLeft * outputLeft;
        sumSqR += outputRight * outputRight;
        sumCross += outputLeft * outputRight;

        samples[offset] = outputLeft;
        if (channelCount == 2) samples[offset + 1U] = outputRight;
    }

    float pL = maxPeakL > 0.0f ? 20.0f * std::log10(maxPeakL) : -96.0f;
    float pR = maxPeakR > 0.0f ? 20.0f * std::log10(maxPeakR) : -96.0f;
    float rms = static_cast<float>((sumSqL + sumSqR) / (frameCount * 2.0));
    float lufsVal = rms > 0.0f ? 10.0f * std::log10(rms) : -70.0f;
    float denom = std::sqrt(sumSqL * sumSqR);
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
    targetCrossfeedLevelDb_.store(levelDb, std::memory_order_release);
    targetCrossfeedCutoffHz_.store(cutoffHz, std::memory_order_release);
    crossfeed_.configure(sampleRate_, cutoffHz, levelDb);
}

void DspProcessor::setCrossfeedPreset(int presetId) noexcept {
    if (presetId >= 0 && presetId <= 2) {
        crossfeed_.setPreset(presetId, sampleRate_);
        targetCrossfeedEnabled_.store(true, std::memory_order_release);
    }
}

void DspProcessor::setSpatialAudio(
    bool enabled,
    float roomSize,
    float damping,
    float haasDelayMs,
    float widthRatio) noexcept {
    targetSpatialEnabled_.store(enabled, std::memory_order_release);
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
