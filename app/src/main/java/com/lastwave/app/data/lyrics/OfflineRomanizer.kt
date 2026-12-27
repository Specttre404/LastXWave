package com.lastwave.app.data.lyrics

import android.icu.text.Transliterator
import java.util.concurrent.ConcurrentHashMap

object OfflineRomanizer {

    private val transliteratorCache = ConcurrentHashMap<String, Transliterator?>()

    fun isPureAscii(text: String): Boolean {
        if (text.isBlank()) return true
        for (ch in text) {
            val code = ch.code
            if (code > 0x024F) return false
        }
        return true
    }

    fun hasNonLatinScript(text: String): Boolean {
        if (text.isBlank()) return false
        for (ch in text) {
            val code = ch.code
            when (code) {
                in 0x0370..0x03FF, // Greek
                in 0x0400..0x052F, // Cyrillic
                in 0x0600..0x06FF, // Arabic
                in 0x0900..0x0D7F, // Indic (Devanagari, Bengali, Gurmukhi, Gujarati, Tamil, Telugu, Kannada, Malayalam)
                in 0x1100..0x11FF, in 0x3130..0x318F, in 0xAC00..0xD7A3, // Hangul
                in 0x3000..0x9FFF, in 0xF900..0xFAFF -> return true // CJK & Kana
            }
        }
        return false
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
