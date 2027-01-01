package com.specttre404.lastxwave.playback

import java.io.InputStream

data class IamfHeaderInspectionResult(
    val isIamfContainer: Boolean,
    val profileName: String,
    val codecFourCC: String,
    val isHiResAudio: Boolean,
    val description: String,
)

object EclipsaIamfProbe {

    fun inspectHeaderBytes(bytes: ByteArray): IamfHeaderInspectionResult {
        if (bytes.size < 8) {
            return IamfHeaderInspectionResult(
                isIamfContainer = false,
                profileName = "UNKNOWN",
                codecFourCC = "NONE",
                isHiResAudio = false,
                description = "File snippet too small",
            )
        }

        val textHeader = String(bytes, 0, minOf(bytes.size, 64), Charsets.ISO_8859_1)
        val hasIamfMagic = textHeader.contains("iamf", ignoreCase = true) ||
            textHeader.contains("iacb", ignoreCase = true) ||
            (bytes[0] == 0xF8.toByte() && bytes[1] == 0x00.toByte())

        if (!hasIamfMagic) {
            return IamfHeaderInspectionResult(
                isIamfContainer = false,
                profileName = "STANDARD_PCM",
                codecFourCC = "PCM",
                isHiResAudio = false,
                description = "Not an IAMF OBU Container",
            )
        }

        val codec = when {
            textHeader.contains("fLaC", ignoreCase = true) -> "FLAC"
            textHeader.contains("Opus", ignoreCase = true) -> "OPUS"
            textHeader.contains("ipcm", ignoreCase = true) -> "LPCM"
            textHeader.contains("mp4a", ignoreCase = true) -> "AAC"
            else -> "OPUS"
        }

        val isHiRes = codec == "FLAC" || codec == "LPCM"
        val profile = if (isHiRes) "Eclipsa Base-Enhanced Profile" else "Eclipsa Simple Profile"
        val desc = "Eclipsa Audio (IAMF v1.1 · $codec)"

        return IamfHeaderInspectionResult(
            isIamfContainer = true,
            profileName = profile,
            codecFourCC = codec,
            isHiResAudio = isHiRes,
            description = desc,
        )
    }

    fun inspectStream(stream: InputStream): IamfHeaderInspectionResult {
        return try {
            val buffer = ByteArray(128)
            val bytesRead = stream.read(buffer)
            if (bytesRead <= 0) {
                IamfHeaderInspectionResult(false, "UNKNOWN", "NONE", false, "Empty stream")
            } else {
                inspectHeaderBytes(buffer.copyOf(bytesRead))
            }
        } catch (_: Exception) {
            IamfHeaderInspectionResult(false, "UNKNOWN", "NONE", false, "Stream read error")
        }
    }
}
