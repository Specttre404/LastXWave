package com.specttre404.lastxwave.data.lyrics

import android.icu.text.Transliterator
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object OfflineRomanizer {

    private val transliteratorCache = ConcurrentHashMap<String, Transliterator?>()
    private val nonAlnumRegex = Regex("[^\\p{L}\\p{N}]+")
    private val combiningMarksRegex = Regex("\\p{Mn}+")

    fun hasNonLatinScript(text: String): Boolean {
        if (text.isBlank()) return false
        for (ch in text) {
            val code = ch.code
            if (Character.isLetter(code)) {
                when (code) {
                    in 0x0370..0x03FF, // Greek
                    in 0x0400..0x052F, // Cyrillic
                    in 0x0600..0x06FF, // Arabic
                    in 0x0900..0x0D7F, // Indic (Devanagari, Bengali, Gurmukhi, Gujarati, Tamil, Telugu, Kannada, Malayalam)
                    in 0x1100..0x11FF, in 0x3130..0x318F, in 0xAC00..0xD7A3, // Hangul
                    in 0x3040..0x9FFF, in 0xF900..0xFAFF -> return true // CJK & Kana
                }
            }
        }
        return false
    }

    private fun normalizeForComparison(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        return combiningMarksRegex.replace(decomposed, "")
            .lowercase(Locale.ROOT)
            .let { nonAlnumRegex.replace(it, "") }
    }

    fun sanitizeTransliteration(originalLine: String, upstreamTranslit: String?): String? {
        val trimmed = originalLine.trim()
        if (trimmed.isBlank() || !hasNonLatinScript(trimmed)) return null

        val candidate = upstreamTranslit?.trim()?.takeIf { it.isNotBlank() }
            ?: romanizeOrNull(trimmed)
            ?: return null

        val normOrig = normalizeForComparison(trimmed)
        val normCand = normalizeForComparison(candidate)
        if (normCand.isEmpty() || normCand == normOrig) return null
        return candidate
    }

    private fun getTransliterator(transformId: String): Transliterator? {
        return transliteratorCache.computeIfAbsent(transformId) { id ->
            runCatching { Transliterator.getInstance(id) }.getOrNull()
        }
    }

    fun romanizeOrNull(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isBlank() || !hasNonLatinScript(trimmed)) return null

        val containsJapaneseKana = trimmed.any { ch ->
            val code = ch.code
            code in 0x3040..0x309F || code in 0x30A0..0x30FF
        }

        val containsHangul = trimmed.any { ch ->
            val code = ch.code
            code in 0xAC00..0xD7A3 || code in 0x1100..0x11FF || code in 0x3130..0x318F
        }

        val transformId = when {
            containsJapaneseKana -> "Hiragana-Latin; Katakana-Latin; NFD; [:Nonspacing Mark:] Remove; NFC"
            containsHangul -> "Hangul-Latin; NFD; [:Nonspacing Mark:] Remove; NFC"
            else -> "Any-Latin; NFD; [:Nonspacing Mark:] Remove; NFC"
        }

        val transliterator = getTransliterator(transformId) ?: return null
        return runCatching {
            val result = transliterator.transliterate(trimmed)
            result.takeIf { it.isNotBlank() && it != trimmed }
        }.getOrNull()
    }
}
