package com.lastwave.app.data.eq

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

object AutoEqProfileParser {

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
