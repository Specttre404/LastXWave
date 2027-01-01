package com.specttre404.lastxwave.playback

data class SignalPathVerificationVerdict(
    val isBitPerfectVerified: Boolean,
    val revocationReason: String?,
)

object SignalPathVerifier {

    fun evaluate(
        isBitPerfectRequested: Boolean,
        isEqActive: Boolean,
        isCrossfeedActive: Boolean,
        isMbcActive: Boolean,
        isBalanceActive: Boolean,
        isMonoActive: Boolean,
        isVocalAttenuated: Boolean,
        softwareVolume: Float,
        speed: Float,
        pitchSemitones: Float,
        isResampled: Boolean,
    ): SignalPathVerificationVerdict {
        if (!isBitPerfectRequested) {
            return SignalPathVerificationVerdict(
                isBitPerfectVerified = false,
                revocationReason = "Bypassed: Bit-Perfect mode not requested",
            )
        }

        if (isEqActive) {
            return SignalPathVerificationVerdict(
                isBitPerfectVerified = false,
                revocationReason = "Bypassed: Equalizer (2-Layer) active",
            )
        }

        if (isCrossfeedActive) {
            return SignalPathVerificationVerdict(
                isBitPerfectVerified = false,
                revocationReason = "Bypassed: Binaural Crossfeed active",
            )
        }

        if (isMbcActive) {
            return SignalPathVerificationVerdict(
                isBitPerfectVerified = false,
                revocationReason = "Bypassed: Multi-Band Dynamics active",
            )
        }

        if (isBalanceActive) {
            return SignalPathVerificationVerdict(
                isBitPerfectVerified = false,
                revocationReason = "Bypassed: Stereo Balance non-centered",
            )
        }

        if (isMonoActive) {
            return SignalPathVerificationVerdict(
                isBitPerfectVerified = false,
                revocationReason = "Bypassed: Mono Downmix active",
            )
        }

        if (isVocalAttenuated) {
            return SignalPathVerificationVerdict(
                isBitPerfectVerified = false,
                revocationReason = "Bypassed: Sing / Vocal Attenuation active",
            )
        }

        if (softwareVolume < 1.0f) {
            return SignalPathVerificationVerdict(
                isBitPerfectVerified = false,
                revocationReason = "Bypassed: Software volume at ${(softwareVolume * 100).toInt()}%",
            )
        }

        if (speed != 1.0f || pitchSemitones != 0.0f) {
            return SignalPathVerificationVerdict(
                isBitPerfectVerified = false,
                revocationReason = "Bypassed: Speed/Pitch tuning active",
            )
        }

        if (isResampled) {
            return SignalPathVerificationVerdict(
                isBitPerfectVerified = false,
                revocationReason = "Bypassed: OS/Hardware sample rate conversion",
            )
        }

        return SignalPathVerificationVerdict(
            isBitPerfectVerified = true,
            revocationReason = null,
        )
    }
}
