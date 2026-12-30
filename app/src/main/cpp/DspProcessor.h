#pragma once

#include <algorithm>
#include <array>
#include <atomic>
#include <cmath>
#include <cstddef>
#include <cstdint>
#include <memory>
#include <mutex>

namespace lastwave::audio {

class DspProcessor final {
public:
    static constexpr std::size_t kEqualizerBandCount = 31;

    DspProcessor() noexcept;

    void configure(double sampleRate) noexcept;
    void reset() noexcept;
    void setStudioMasterClarity(bool enabled) noexcept;
    void setBitPerfect(bool enabled) noexcept;
    void setPeakProtectionEnabled(bool enabled) noexcept;
    void setEqualizer(
        bool enabled,
        float preampDb,
        const float* gainsDb,
        std::size_t gainCount) noexcept;
    void setCorrectionEqBands(const float* gainsDb, std::size_t count) noexcept;
    void setCrossfeed(bool enabled, float levelDb, float cutoffHz) noexcept;
    void setCrossfeedPreset(int presetId) noexcept;
    void setEqualizerQ(float q) noexcept;
    void setSpatialAudio(bool enabled, float roomSize, float damping, float haasDelayMs, float widthRatio) noexcept;
    void setBitcrusher(bool enabled, int bits, int downsampleFactor) noexcept;
    void setVocalRemover(bool enabled, float strength = 0.85f) noexcept;
    void setMbcPreset(int presetId) noexcept;
    void setStereoBalance(float balance) noexcept;
    void setMonoDownmix(bool enabled) noexcept;
    void setHearingGuardLimitDb(float limitDb) noexcept;
    void setLiveprogGainDb(float gainDb) noexcept;
    void setConvolutionImpulseResponse(
        const float* leftIr,
        const float* rightIr,
        std::size_t frameCount,
        int sampleRate,
        float wetMix) noexcept;
    void clearConvolutionImpulseResponse() noexcept;
    void setConvolutionWetMix(float wetMix) noexcept;
    void setConvolutionParams(float wetMix, float preDelayMs) noexcept;
    void setVolumeBoostDb(float boostDb) noexcept;
    void setParametricEq(
        bool enabled,
        float preampDb,
        const int* types,
        const float* freqs,
        const float* gains,
        const float* qs,
        std::size_t count) noexcept;
    void setStereoChannelControls(
        float balance,
        bool monoDownmix,
        bool channelSwap,
        bool phaseInvert) noexcept;
    void setAnalogDynamics(
        bool nightEnabled,
        float nightStrength,
        float tubeWarmth,
        float subBassHarmonics) noexcept;
    void getAudioMeters(float& peakL, float& peakR, float& lufs, float& correlation) const noexcept;

    void process(
        float* interleaved,
        std::int32_t frameCount,
        std::int32_t channelCount = 2) noexcept;

    [[nodiscard]] bool isStudioMasterClarityEnabled() const noexcept {
        return targetEnabled_.load(std::memory_order_acquire);
    }

    [[nodiscard]] bool isBitPerfectEnabled() const noexcept {
        return bitPerfectEnabled_.load(std::memory_order_acquire);
    }

    [[nodiscard]] bool isAnySoftwareDspActive() const noexcept {
        return targetEnabled_.load(std::memory_order_acquire) ||
            targetEqualizerEnabled_.load(std::memory_order_acquire) ||
            activeEqualizerBands_ != 0U ||
            activeCorrectionBands_ != 0U ||
            peqEnabledAtomic_.load(std::memory_order_acquire) ||
            targetCrossfeedEnabled_.load(std::memory_order_acquire) ||
            targetSpatialEnabled_.load(std::memory_order_acquire) ||
            targetBitcrusherEnabled_.load(std::memory_order_acquire) ||
            vocalRemoverEnabled_.load(std::memory_order_acquire) ||
            mbcPreset_.load(std::memory_order_acquire) != 0 ||
            monoDownmixEnabled_.load(std::memory_order_acquire) ||
            channelSwapEnabled_.load(std::memory_order_acquire) ||
            phaseInvertEnabled_.load(std::memory_order_acquire) ||
            nightCompressorEnabled_.load(std::memory_order_acquire) ||
            tubeWarmthAmount_.load(std::memory_order_acquire) > 0.001f ||
            subBassHarmonicsAmount_.load(std::memory_order_acquire) > 0.001f ||
            std::abs(stereoBalance_.load(std::memory_order_acquire)) > 0.001f ||
            std::abs(liveprogGainDb_.load(std::memory_order_acquire)) > 0.01f ||
            volumeBoostDb_.load(std::memory_order_acquire) > 0.01f ||
            convolver_.isActive();
    }

private:
    struct Biquad final {
        double b0{1.0};
        double b1{0.0};
        double b2{0.0};
        double a1{0.0};
        double a2{0.0};
        std::array<double, 2> z1{};
        std::array<double, 2> z2{};

        static Biquad highPass(double sampleRate, double frequency, double q) noexcept;
        static Biquad lowPass(double sampleRate, double frequency, double q) noexcept;
        static Biquad peaking(
            double sampleRate,
            double frequency,
            double q,
            double gainDb) noexcept;
        static Biquad highShelf(
            double sampleRate,
            double frequency,
            double slope,
            double gainDb) noexcept;
        static Biquad lowShelf(
            double sampleRate,
            double frequency,
            double q,
            double gainDb) noexcept;
        static Biquad bandPass(
            double sampleRate,
            double frequency,
            double q) noexcept;
        void setPeaking(
            double sampleRate,
            double frequency,
            double q,
            double gainDb) noexcept;

        [[nodiscard]] inline float tick(float input, std::size_t channel) noexcept {
            const double value = static_cast<double>(input);
            const double output = b0 * value + z1[channel];
            z1[channel] = b1 * value - a1 * output + z2[channel];
            z2[channel] = b2 * value - a2 * output;
            if (std::abs(z1[channel]) < 1.0e-20) z1[channel] = 0.0;
            if (std::abs(z2[channel]) < 1.0e-20) z2[channel] = 0.0;
            if (!std::isfinite(output) || !std::isfinite(z1[channel]) || !std::isfinite(z2[channel])) {
                z1[channel] = 0.0;
                z2[channel] = 0.0;
                return 0.0F;
            }
            return static_cast<float>(output);
        }

        [[nodiscard]] double magnitude(double sampleRate, double frequency) const noexcept;

        inline void clear() noexcept {
            z1.fill(0.0);
            z2.fill(0.0);
        }
    };

    struct Crossfeed final {
        double a0Low{0.0};
        double b1Low{0.0};
        double a0High{1.0};
        double a1High{0.0};
        double b1High{0.0};
        double gain{1.0};
        std::array<double, 2> low{};
        std::array<double, 2> high{};
        std::array<double, 2> previousInput{};

        void configure(double sampleRate, double cutoffHz, double levelDb) noexcept;

        inline void setPreset(int presetId, double sampleRate) noexcept {
            switch (presetId) {
                case 0: configure(sampleRate, 700.0, 4.5); break; // BAUER_DEFAULT
                case 1: configure(sampleRate, 700.0, 6.0); break; // CHU_MOY
                case 2: configure(sampleRate, 650.0, 9.5); break; // JAN_MEIER
                default: break;
            }
        }

        inline void process(float& left, float& right) noexcept {
            const double inputLeft = left;
            const double inputRight = right;
            low[0] = a0Low * inputLeft + b1Low * low[0];
            low[1] = a0Low * inputRight + b1Low * low[1];
            high[0] = a0High * inputLeft + a1High * previousInput[0] + b1High * high[0];
            high[1] = a0High * inputRight + a1High * previousInput[1] + b1High * high[1];
            previousInput[0] = inputLeft;
            previousInput[1] = inputRight;
            left = static_cast<float>((high[0] + low[1]) * gain);
            right = static_cast<float>((high[1] + low[0]) * gain);
            if (!std::isfinite(left)) left = 0.0F;
            if (!std::isfinite(right)) right = 0.0F;
        }

        inline void clear() noexcept {
            low.fill(0.0);
            high.fill(0.0);
            previousInput.fill(0.0);
        }
    };

    double sampleRate_{48000.0};
    float currentWet_{0.0F};
    float rampPerFrame_{1.0F / 2400.0F};
    std::atomic<bool> targetEnabled_{false};
    std::atomic<bool> bitPerfectEnabled_{false};
    std::atomic<bool> peakProtectionEnabled_{false};
    std::atomic<bool> targetEqualizerEnabled_{false};
    std::atomic<bool> targetCrossfeedEnabled_{false};
    std::atomic<float> targetCrossfeedLevelDb_{4.5F};
    std::atomic<float> targetCrossfeedCutoffHz_{700.0F};
    std::atomic<float> targetEqualizerQ_{1.414F};
    std::atomic<float> targetPreampDb_{0.0F};
    std::atomic<bool> targetSpatialEnabled_{false};
    std::atomic<float> targetSpatialRoomSize_{0.5F};
    std::atomic<float> targetSpatialDamping_{0.5F};
    std::atomic<float> targetSpatialHaasDelayMs_{15.0F};
    std::atomic<float> targetSpatialWidthRatio_{1.2F};
    std::atomic<bool> targetBitcrusherEnabled_{false};
    std::atomic<int> targetBitcrusherBits_{10};
    std::atomic<int> targetBitcrusherDownsample_{2};
    std::atomic<bool> vocalRemoverEnabled_{false};
    std::atomic<float> vocalRemoverStrength_{0.85f};

    // Telemetry atomic meters
    std::atomic<float> meterPeakLeft_{-96.0f};
    std::atomic<float> meterPeakRight_{-96.0f};
    std::atomic<float> meterLufs_{-70.0f};
    std::atomic<float> meterCorrelation_{1.0f};

    // Dynamic processing parameters
    std::atomic<int> mbcPreset_{0};
    std::atomic<float> stereoBalance_{0.0f};
    std::atomic<bool> monoDownmixEnabled_{false};
    std::atomic<float> hearingGuardLimitDb_{0.0f};
    std::atomic<float> liveprogGainDb_{0.0f};
    std::atomic<float> volumeBoostDb_{0.0f};

    struct SpatialReverb final {
        std::array<float, 4096> delayBufferLeft{};
        std::array<float, 4096> delayBufferRight{};
        std::size_t writeIdx{0};
        float dampState{0.0f};

        inline void process(float& left, float& right, bool enabled, float roomSize, float damping, float haasDelayMs, float widthRatio, double sampleRate) noexcept {
            if (!enabled) return;
            std::size_t haasSamples = static_cast<std::size_t>((haasDelayMs * sampleRate) / 1000.0);
            if (haasSamples >= 4090) haasSamples = 4090;

            delayBufferLeft[writeIdx] = left;
            delayBufferRight[writeIdx] = right;

            std::size_t readIdx = (writeIdx + 4096 - haasSamples) % 4096;
            float delayedRight = delayBufferRight[readIdx];
            const float dampCoeff = std::clamp(damping, 0.0f, 0.95f);
            dampState = delayedRight * (1.0f - dampCoeff) + dampState * dampCoeff;
            if (!std::isfinite(dampState) || std::abs(dampState) < 1.0e-20f) dampState = 0.0f;

            float mid = (left + right) * 0.5f;
            float side = (left - right) * 0.5f * widthRatio;
            left = mid + side;
            right = mid - side + (dampState * roomSize * 0.35f);

            writeIdx = (writeIdx + 1) % 4096;
        }
    } spatialReverb_{};

    struct Bitcrusher final {
        int counter{0};
        float lastLeft{0.0f};
        float lastRight{0.0f};

        inline void process(float& left, float& right, bool enabled, int bits, int downsampleFactor) noexcept {
            if (!enabled) return;
            counter++;
            if (counter >= downsampleFactor) {
                counter = 0;
                float step = std::pow(2.0f, static_cast<float>(bits - 1));
                lastLeft = std::round(left * step) / step;
                lastRight = std::round(right * step) / step;
            }
            left = lastLeft;
            right = lastRight;
        }
    } bitcrusher_{};

    class PartitionedConvolver final {
    public:
        static constexpr std::size_t kBlockSize = 256;
        static constexpr std::size_t kFftSize = 512;
        static constexpr std::size_t kMaxPartitions = 64;
        static constexpr std::size_t kMaxIrFrames = kBlockSize * kMaxPartitions;

        void loadImpulseResponse(
            const float* leftIr,
            const float* rightIr,
            std::size_t frameCount,
            int irSampleRate,
            double engineSampleRate,
            float wetMix) noexcept;
        void clear() noexcept;
        void setWetMix(float wetMix) noexcept {
            wetLevel_.store(std::clamp(wetMix, 0.0f, 1.0f), std::memory_order_release);
        }
        void setParams(float wetMix, float preDelayMs) noexcept {
            wetLevel_.store(std::clamp(wetMix, 0.0f, 1.0f), std::memory_order_release);
            preDelayMs_.store(std::clamp(preDelayMs, 0.0f, 100.0f), std::memory_order_release);
        }
        void resetState() noexcept;
        void process(float& left, float& right, double engineSampleRate) noexcept;
        [[nodiscard]] bool isActive() const noexcept {
            return activeBank_.load(std::memory_order_acquire) != nullptr &&
                wetLevel_.load(std::memory_order_acquire) > 0.0001f;
        }

    private:
        struct IrBank {
            std::uint64_t generation{0};
            std::size_t partitionCount{0};
            std::array<std::array<float, kFftSize>, kMaxPartitions> reL{};
            std::array<std::array<float, kFftSize>, kMaxPartitions> imL{};
            std::array<std::array<float, kFftSize>, kMaxPartitions> reR{};
            std::array<std::array<float, kFftSize>, kMaxPartitions> imR{};
        };

        void processBlock(const IrBank& bank) noexcept;

        // Non-RT writer state
        std::mutex writerMutex_;
        std::array<std::unique_ptr<IrBank>, 2> banks_{};
        std::size_t inactiveBankIdx_{0};
        std::uint64_t nextGeneration_{1};

        // Shared atomic publish pointer (lock-free read on RT audio thread)
        std::atomic<const IrBank*> activeBank_{nullptr};
        std::atomic<float> wetLevel_{0.35f};
        std::atomic<float> preDelayMs_{15.0f};

        // Pre-allocated stereo circular pre-delay buffer (supports 100 ms up to 96 kHz, zero RT allocs)
        static constexpr std::size_t kMaxPreDelaySamples = 9600;
        std::size_t preDelayWrite_{0};
        std::array<float, kMaxPreDelaySamples> preDelayL_{};
        std::array<float, kMaxPreDelaySamples> preDelayR_{};

        // RT audio-thread state (zero allocations in process)
        std::uint64_t observedGeneration_{0};
        float observedPreDelayMs_{-1.0f};
        std::size_t fadeInRemaining_{0};
        std::size_t fadeInTotal_{1};
        std::size_t blockPos_{0};
        std::size_t fdlWrite_{0};
        std::array<float, kBlockSize> inputL_{};
        std::array<float, kBlockSize> inputR_{};
        std::array<float, kBlockSize> outL_{};
        std::array<float, kBlockSize> outR_{};
        std::array<float, kBlockSize> overlapL_{};
        std::array<float, kBlockSize> overlapR_{};
        std::array<float, kFftSize> workReL_{};
        std::array<float, kFftSize> workImL_{};
        std::array<float, kFftSize> workReR_{};
        std::array<float, kFftSize> workImR_{};
        std::array<float, kFftSize> accReL_{};
        std::array<float, kFftSize> accImL_{};
        std::array<float, kFftSize> accReR_{};
        std::array<float, kFftSize> accImR_{};
        std::unique_ptr<std::array<std::array<float, kFftSize>, kMaxPartitions>> fdlReL_{};
        std::unique_ptr<std::array<std::array<float, kFftSize>, kMaxPartitions>> fdlImL_{};
        std::unique_ptr<std::array<std::array<float, kFftSize>, kMaxPartitions>> fdlReR_{};
        std::unique_ptr<std::array<std::array<float, kFftSize>, kMaxPartitions>> fdlImR_{};
    } convolver_{};

    static constexpr std::size_t kMaxPeqBands = 16;
    struct PeqSpec {
        bool enabled{false};
        float preampGain{1.0f};
        std::size_t count{0};
        std::array<int, kMaxPeqBands> types{};
        std::array<float, kMaxPeqBands> freqs{};
        std::array<float, kMaxPeqBands> gains{};
        std::array<float, kMaxPeqBands> qs{};
    };
    std::array<PeqSpec, 2> peqSpecs_{};
    std::atomic<int> activePeqSpecIdx_{0};
    std::atomic<bool> peqEnabledAtomic_{false};
    std::atomic<std::uint32_t> peqRevision_{0};
    std::uint32_t observedPeqRevision_{0};
    bool rtPeqEnabled_{false};
    float rtPeqPreamp_{1.0f};
    std::size_t rtPeqCount_{0};
    std::array<Biquad, kMaxPeqBands> rtPeqBands_{};

    std::atomic<bool> channelSwapEnabled_{false};
    std::atomic<bool> phaseInvertEnabled_{false};
    std::atomic<bool> nightCompressorEnabled_{false};
    std::atomic<float> nightCompressorStrength_{0.5f};
    std::atomic<float> tubeWarmthAmount_{0.0f};
    std::atomic<float> subBassHarmonicsAmount_{0.0f};

    // Audio-thread-only analog dynamics state (zero RT locks/allocs)
    double nightEnvSq_{0.0};
    float subLpL_{0.0f};
    float subLpR_{0.0f};
    float subHpXPrevL_{0.0f};
    float subHpYPrevL_{0.0f};
    float subHpXPrevR_{0.0f};
    float subHpYPrevR_{0.0f};

    std::atomic<std::uint32_t> targetEqualizerRevision_{0};
    std::array<std::atomic<float>, kEqualizerBandCount> targetEqGainsDb_{};
    std::array<std::atomic<float>, kEqualizerBandCount> correctionEqGainsDb_{};
    std::array<float, kEqualizerBandCount> currentEqGainsDb_{};
    std::array<Biquad, kEqualizerBandCount> equalizerBands_{};
    std::array<Biquad, kEqualizerBandCount> correctionEqBands_{};
    std::uint32_t appliedEqualizerRevision_{0};
    std::uint32_t activeEqualizerBands_{0};
    std::uint32_t activeCorrectionBands_{0};
    float currentPreampGain_{1.0F};
    float limiterGain_{1.0F};
    float equalizerGainSmoothing_{0.1F};
    float limiterRelease_{0.001F};

    // One-pole DC blocker (10 Hz).
    float dcBlockerR_{0.999F};
    std::array<double, 2> dcXPrev_{};
    std::array<double, 2> dcYPrev_{};
    std::int32_t microFadeFrameCount_{96};
    bool clarityChainActive_{false};
    Biquad subBassHighPass_{};
    Biquad bassFoundation_{};
    Biquad lowMidSeparation_{};
    Biquad boxinessControl_{};
    Biquad presenceDetail_{};
    Biquad airDetail_{};
    Biquad monoBassFilter_{};
    Biquad airExciterFilter_{};
    Biquad vocalHpf_{};
    Biquad vocalLpf_{};
    Crossfeed crossfeed_{};
};

}  // namespace lastwave::audio
