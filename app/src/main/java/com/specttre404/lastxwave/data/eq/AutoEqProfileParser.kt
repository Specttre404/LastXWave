package com.specttre404.lastxwave.data.eq

import java.util.Locale

enum class AutoEqFilterType {
    PEAKING,
    LOW_SHELF,
    HIGH_SHELF,
}

data class AutoEqFilterBand(
    val index: Int,
    val enabled: Boolean,
    val type: AutoEqFilterType,
    val frequencyHz: Float,
    val gainDb: Float,
    val qFactor: Float,
)

data class ParsedAutoEqProfile(
    val title: String,
    val declaredPreampDb: Float,
    val safeHeadroomPreampDb: Float,
    val bands: List<AutoEqFilterBand>,
)

data class AutoEqParsedResult(
    val gainsDb: FloatArray,
    val preampDb: Float,
    val targetName: String = "Imported Profile",
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as AutoEqParsedResult
        return gainsDb.contentEquals(other.gainsDb) && preampDb == other.preampDb
    }

    override fun hashCode(): Int {
        var result = gainsDb.contentHashCode()
        result = 31 * result + preampDb.hashCode()
        return result
    }
}

object AutoEqProfileParser {

    val StandardFrequenciesHz = floatArrayOf(
        20f, 25f, 31.5f, 40f, 50f, 63f, 80f, 100f, 125f, 160f,
        200f, 250f, 315f, 400f, 500f, 630f, 800f, 1000f, 1250f, 1600f,
        2000f, 2500f, 3150f, 4000f, 5000f, 6300f, 8000f, 10000f, 12500f, 16000f, 20000f,
    )

    fun parse(input: String, defaultName: String = "Imported Profile"): AutoEqParsedResult {
        val gains = FloatArray(31)
        var parsedPreamp = 0.0f
        val lines = input.lines()

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("Preamp:", ignoreCase = true)) {
                val valueStr = trimmed.substringAfter(":").replace("dB", "").trim()
                parsedPreamp = valueStr.toFloatOrNull() ?: 0.0f
                continue
            }

            if (trimmed.startsWith("GraphicEQ:", ignoreCase = true)) {
                val pairsStr = trimmed.substringAfter("GraphicEQ:").trim()
                val pairs = pairsStr.split(";").map { it.trim() }
                for (pair in pairs) {
                    val parts = pair.split(" ").filter { it.isNotBlank() }
                    if (parts.size >= 2) {
                        val freq = parts[0].toFloatOrNull() ?: continue
                        val gain = parts[1].toFloatOrNull() ?: continue
                        val closestIdx = findClosestBandIndex(freq)
                        gains[closestIdx] = gain
                    }
                }
                continue
            }

            // EqualizerAPO: Filter 1: ON PK Fc 100 Hz Gain 3.5 dB Q 1.41
            if (trimmed.contains("Fc", ignoreCase = true) && trimmed.contains("Gain", ignoreCase = true)) {
                val fcStr = trimmed.substringAfter("Fc").trim().split(" ")[0].replace("Hz", "").trim()
                val gainStr = trimmed.substringAfter("Gain").trim().split(" ")[0].replace("dB", "").trim()
                val freq = fcStr.toFloatOrNull()
                val gain = gainStr.toFloatOrNull()
                if (freq != null && gain != null) {
                    val closestIdx = findClosestBandIndex(freq)
                    gains[closestIdx] = gain
                }
            }
        }

        val maxBoost = gains.maxOrNull()?.coerceAtLeast(0f) ?: 0f
        val calculatedPreamp = if (parsedPreamp != 0.0f) parsedPreamp else -maxBoost

        return AutoEqParsedResult(
            gainsDb = gains,
            preampDb = calculatedPreamp,
            targetName = defaultName,
        )
    }

    private fun findClosestBandIndex(freq: Float): Int {
        var minDiff = Float.MAX_VALUE
        var bestIndex = 0
        for (i in StandardFrequenciesHz.indices) {
            val diff = kotlin.math.abs(StandardFrequenciesHz[i] - freq)
            if (diff < minDiff) {
                minDiff = diff
                bestIndex = i
            }
        }
        return bestIndex
    }

    fun parseParametricEqText(rawText: String, profileTitle: String = "Custom AutoEQ"): ParsedAutoEqProfile {
        var declaredPreamp = 0.0f
        val bands = mutableListOf<AutoEqFilterBand>()
        val lines = rawText.lines()

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("Preamp:", ignoreCase = true)) {
                val valStr = trimmed.substringAfter("Preamp:").trim().substringBefore("dB").trim()
                declaredPreamp = valStr.toFloatOrNull() ?: 0.0f
            } else if (trimmed.startsWith("Filter", ignoreCase = true)) {
                val parsedBand = parseFilterLine(trimmed)
                if (parsedBand != null) {
                    bands.add(parsedBand)
                }
            }
        }

        val maxPositiveGain = bands.filter { it.enabled && it.gainDb > 0f }.maxOfOrNull { it.gainDb } ?: 0f
        val safeHeadroomPreamp = kotlin.math.min(declaredPreamp, -maxPositiveGain - 0.5f)

        return ParsedAutoEqProfile(
            title = profileTitle,
            declaredPreampDb = declaredPreamp,
            safeHeadroomPreampDb = safeHeadroomPreamp,
            bands = bands,
        )
    }

    private fun parseFilterLine(line: String): AutoEqFilterBand? {
        return try {
            val parts = line.split(":", limit = 2)
            if (parts.size < 2) return null
            val indexStr = parts[0].trim().substringAfter("Filter").trim()
            val bandIndex = indexStr.toIntOrNull() ?: 1

            val body = parts[1].trim()
            val tokens = body.split(Regex("\\s+"))
            if (tokens.size < 8) return null

            val enabled = tokens[0].equals("ON", ignoreCase = true)
            val typeStr = tokens[1].uppercase(Locale.ROOT)
            val filterType = when (typeStr) {
                "PK" -> AutoEqFilterType.PEAKING
                "LSC" -> AutoEqFilterType.LOW_SHELF
                "HSC" -> AutoEqFilterType.HIGH_SHELF
                else -> AutoEqFilterType.PEAKING
            }

            var fcHz = 1000f
            var gainDb = 0f
            var q = 1.414f

            for (i in 2 until tokens.size - 1) {
                val key = tokens[i].uppercase(Locale.ROOT)
                val value = tokens[i + 1].toFloatOrNull() ?: continue
                when (key) {
                    "FC" -> fcHz = value
                    "GAIN" -> gainDb = value
                    "Q" -> q = value
                }
            }

            AutoEqFilterBand(
                index = bandIndex,
                enabled = enabled,
                type = filterType,
                frequencyHz = fcHz,
                gainDb = gainDb,
                qFactor = q,
            )
        } catch (_: Exception) {
            null
        }
    }
}
