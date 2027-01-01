package com.specttre404.lastxwave.data.audio

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class PeqFilterType(val nativeId: Int, val shortLabel: String) {
    PEAK(0, "Peak"),
    LOW_SHELF(1, "Low-Shelf"),
    HIGH_SHELF(2, "High-Shelf"),
    BAND_PASS(3, "Band-Pass");

    companion object {
        fun fromToken(raw: String?): PeqFilterType {
            val token = raw?.trim()?.uppercase().orEmpty()
            return when (token) {
                "PK", "PEAK", "PEAKING" -> PEAK
                "LSC", "LS", "LOW_SHELF", "LOWSHELF", "LSHELF", "LSCQ" -> LOW_SHELF
                "HSC", "HS", "HIGH_SHELF", "HIGHSHELF", "HSHELF", "HSCQ" -> HIGH_SHELF
                "BP", "BAND_PASS", "BANDPASS" -> BAND_PASS
                else -> PEAK
            }
        }

        fun fromNativeId(id: Int): PeqFilterType =
            entries.firstOrNull { it.nativeId == id } ?: PEAK
    }
}

@Serializable
data class PeqBand(
    val type: PeqFilterType = PeqFilterType.PEAK,
    val freqHz: Float = 1000f,
    val gainDb: Float = 0f,
    val qFactor: Float = 1.41f,
    val enabled: Boolean = true,
) {
    fun sanitized(): PeqBand = copy(
        freqHz = if (freqHz.isFinite()) freqHz.coerceIn(20f, 20000f) else 1000f,
        gainDb = if (gainDb.isFinite()) gainDb.coerceIn(-18f, 18f) else 0f,
        qFactor = if (qFactor.isFinite()) qFactor.coerceIn(0.1f, 18.0f) else 1.41f,
    )
}

@Serializable
data class PeqProfile(
    val name: String = "Flat Studio",
    val preampDb: Float = 0f,
    val bands: List<PeqBand> = emptyList(),
)

object ParametricEqParser {
    const val MAX_BANDS = 16
    const val MIN_PREAMP_DB = -18f
    const val MAX_PREAMP_DB = 12f

    private val json = Json { ignoreUnknownKeys = true }
    private val preampRegex = Regex("""(?i)\bpreamp\s*:\s*([+-]?\d+(?:[.,]\d+)?)\s*db\b""")
    private val filterHeaderRegex = Regex("""(?i)^\s*filter\s+\d+\s*:\s*(on|off)\s+([a-z_]+)\b(.*)$""")
    private val fcRegex = Regex("""(?i)\bfc\s+([+-]?\d+(?:[.,]\d+)?)\s*(?:hz)?\b""")
    private val gainRegex = Regex("""(?i)\bgain\s+([+-]?\d+(?:[.,]\d+)?)\s*(?:db)?\b""")
    private val qRegex = Regex("""(?i)\bq\s+([+-]?\d+(?:[.,]\d+)?)\b""")

    private fun parseFloatToken(raw: String?): Float? =
        raw?.replace(',', '.')?.toFloatOrNull()?.takeIf { it.isFinite() }

    /**
     * Parses Squiglink / Oratory1990 / AutoEQ `.txt` EqualizerAPO parametric curves.
     * Gracefully skips comments, blank lines, and malformed rows while clamping unsafe extremes.
     */
    fun parseAutoEqTxt(rawText: String, fallbackName: String = "Imported PEQ"): PeqProfile {
        var preampDb = 0f
        val bands = mutableListOf<PeqBand>()

        rawText.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) return@forEach

            preampRegex.find(trimmed)?.let { m ->
                parseFloatToken(m.groupValues[1])?.let { parsed ->
                    preampDb = parsed.coerceIn(MIN_PREAMP_DB, MAX_PREAMP_DB)
                }
                return@forEach
            }

            if (bands.size >= MAX_BANDS) return@forEach

            val fm = filterHeaderRegex.find(trimmed) ?: return@forEach
            val isOn = fm.groupValues[1].equals("ON", ignoreCase = true)
            val typeToken = fm.groupValues[2]
            val tail = fm.groupValues[3]

            val fc = parseFloatToken(fcRegex.find(tail)?.groupValues?.get(1)) ?: return@forEach
            val gain = parseFloatToken(gainRegex.find(tail)?.groupValues?.get(1)) ?: 0f
            val q = parseFloatToken(qRegex.find(tail)?.groupValues?.get(1)) ?: 1.41f

            bands.add(
                PeqBand(
                    type = PeqFilterType.fromToken(typeToken),
                    freqHz = fc,
                    gainDb = gain,
                    qFactor = q,
                    enabled = isOn,
                ).sanitized(),
            )
        }

        return PeqProfile(
            name = fallbackName.trim().ifBlank { "Imported PEQ" },
            preampDb = preampDb.coerceIn(MIN_PREAMP_DB, MAX_PREAMP_DB),
            bands = bands,
        )
    }

    fun defaultStudioBands(): List<PeqBand> = listOf(
        PeqBand(PeqFilterType.LOW_SHELF, 80f, 0f, 0.71f, true),
        PeqBand(PeqFilterType.PEAK, 250f, 0f, 1.2f, true),
        PeqBand(PeqFilterType.PEAK, 1000f, 0f, 1.41f, true),
        PeqBand(PeqFilterType.PEAK, 3500f, 0f, 1.5f, true),
        PeqBand(PeqFilterType.HIGH_SHELF, 10000f, 0f, 0.71f, true),
    )

    fun encodeProfile(profile: PeqProfile): String =
        runCatching { json.encodeToString(profile) }.getOrDefault("")

    fun decodeProfile(raw: String?): PeqProfile {
        if (raw.isNullOrBlank()) return PeqProfile(bands = defaultStudioBands())
        return runCatching { json.decodeFromString<PeqProfile>(raw) }
            .getOrElse { PeqProfile(bands = defaultStudioBands()) }
            .let { p ->
                p.copy(
                    preampDb = p.preampDb.coerceIn(MIN_PREAMP_DB, MAX_PREAMP_DB),
                    bands = p.bands.take(MAX_BANDS).map { it.sanitized() },
                )
            }
    }
}
