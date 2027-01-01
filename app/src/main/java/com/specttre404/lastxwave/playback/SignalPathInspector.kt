package com.specttre404.lastxwave.playback

enum class SignalIntegrityVerdict(val badgeLabel: String, val detailCopy: String) {
    BIT_PERFECT_DIRECT(
        "Bit-Perfect Direct",
        "Zero DSP shaping • exact clock match straight to direct hardware",
    ),
    STUDIO_DSP_ACTIVE(
        "Studio DSP Active",
        "C++20 sonic shaping live in 32-bit float precision",
    ),
    ANDROID_SRC_RESAMPLED(
        "OS Mixer Resampled",
        "AudioTrack/mixer is resampling or running non-direct path",
    ),
}

data class SignalPathInspectionReport(
    val verdict: SignalIntegrityVerdict,
    val sourceHop: String,
    val dspHop: String,
    val outputHop: String,
    val activeDspModules: List<String>,
)

object SignalPathInspector {

    /**
     * Strictly honest signal-path verdict builder:
     * returns [SignalIntegrityVerdict.BIT_PERFECT_DIRECT] ONLY when zero software DSP
     * modules are active, a direct/offload hardware path is live, and sample rates match.
     */
    fun buildSignalPathReport(
        sourceCodec: String,
        sourceSampleRateHz: Int,
        sourceBitDepth: Int,
        sourceBitrateKbps: Int,
        dspSampleRateHz: Int,
        activeDspModules: List<String>,
        outputRouteName: String,
        outputSampleRateHz: Int,
        isHardwareOffloadActive: Boolean,
        isUsbDirectActive: Boolean,
    ): SignalPathInspectionReport {
        val safeSrcRate = sourceSampleRateHz.coerceAtLeast(0)
        val safeOutRate = outputSampleRateHz.coerceAtLeast(0)
        val directActive = isHardwareOffloadActive || isUsbDirectActive
        val cleanModules = activeDspModules.filter { it.isNotBlank() }

        val verdict = when {
            cleanModules.isNotEmpty() -> SignalIntegrityVerdict.STUDIO_DSP_ACTIVE
            directActive && safeSrcRate > 0 && safeSrcRate == safeOutRate ->
                SignalIntegrityVerdict.BIT_PERFECT_DIRECT
            else -> SignalIntegrityVerdict.ANDROID_SRC_RESAMPLED
        }

        val srcRateLabel = if (safeSrcRate > 0) "${"%.1f".format(safeSrcRate / 1000f)} kHz" else "Auto kHz"
        val srcDepthLabel = if (sourceBitDepth > 0) "${sourceBitDepth}-bit" else "Float"
        val srcRateKbps = if (sourceBitrateKbps > 0) " • ${sourceBitrateKbps} kbps" else ""
        val sourceHop = "${sourceCodec.ifBlank { "PCM" }} • $srcDepthLabel / $srcRateLabel$srcRateKbps"

        val dspRateLabel = if (dspSampleRateHz > 0) "${"%.1f".format(dspSampleRateHz / 1000f)} kHz" else srcRateLabel
        val dspHop = if (cleanModules.isEmpty()) {
            "Bypassed (0 modules) • $dspRateLabel"
        } else {
            "C++20 Float32 • ${cleanModules.joinToString(", ")} • $dspRateLabel"
        }

        val outRateLabel = if (safeOutRate > 0) "${"%.1f".format(safeOutRate / 1000f)} kHz" else "OS Mixer"
        val modeTag = when {
            isUsbDirectActive -> "USB Direct"
            isHardwareOffloadActive -> "HW Offload"
            else -> "OS AudioTrack"
        }
        val outputHop = "${outputRouteName.ifBlank { "Device Output" }} • $modeTag • $outRateLabel"

        return SignalPathInspectionReport(
            verdict = verdict,
            sourceHop = sourceHop,
            dspHop = dspHop,
            outputHop = outputHop,
            activeDspModules = cleanModules,
        )
    }
}
