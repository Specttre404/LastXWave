package com.specttre404.lastxwave.data.lyrics

import android.icu.text.Transliterator
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Offline script Romanizer with deterministic pure-Kotlin Hindi/Devanagari
 * transliteration + schwa deletion (`कर -> kar`, `ज़िद -> zid`, `चाँद -> chaand`,
 * `मैं -> main`, `दिल -> dil`, `फ़र्क़ -> farq`, `हर -> har`) plus batch pre-computation
 * so lyrics render with zero late pop-in.
 */
object OfflineRomanizer {

    private val transliteratorCache = ConcurrentHashMap<String, Transliterator?>()
    private val resultCache = ConcurrentHashMap<String, String>()
    private val nonAlnumRegex = Regex("[^\\p{L}\\p{N}]+")
    private val combiningMarksRegex = Regex("\\p{Mn}+")

    private val devanagariVowels = mapOf(
        'अ' to "a", 'आ' to "aa", 'इ' to "i", 'ई' to "ee",
        'उ' to "u", 'ऊ' to "oo", 'ऋ' to "ri", 'ए' to "e",
        'ऐ' to "ai", 'ओ' to "o", 'औ' to "au",
    )

    private val devanagariMatras = mapOf(
        'ा' to "aa", 'ि' to "i", 'ी' to "ee", 'ु' to "u", 'ू' to "oo",
        'ृ' to "ri", 'े' to "e", 'ै' to "ai", 'ो' to "o", 'ौ' to "au",
    )

    private val devanagariConsonants = mapOf(
        'क' to "k", 'ख' to "kh", 'ग' to "g", 'घ' to "gh", 'ङ' to "ng",
        'च' to "ch", 'छ' to "chh", 'ज' to "j", 'झ' to "jh", 'ञ' to "ny",
        'ट' to "t", 'ठ' to "th", 'ड' to "d", 'ढ' to "dh", 'ण' to "n",
        'त' to "t", 'थ' to "th", 'द' to "d", 'ध' to "dh", 'न' to "n",
        'प' to "p", 'फ' to "ph", 'ब' to "b", 'भ' to "bh", 'म' to "m",
        'य' to "y", 'र' to "r", 'ल' to "l", 'व' to "v",
        'श' to "sh", 'ष' to "sh", 'स' to "s", 'ह' to "h",
        'ळ' to "l",
    )

    private val nuktaConsonants = mapOf(
        'क' to "q", 'ख' to "kh", 'ग' to "gh", 'ज' to "z",
        'ड' to "r", 'ढ' to "rh", 'फ' to "f",
    )

    private const val VIRAMA = '्'
    private const val NUKTA = '़'
    private const val CHANDRABINDU = 'ँ'
    private const val ANUSVARA = 'ं'
    private const val VISARGA = 'ः'

    fun hasNonLatinScript(text: String): Boolean {
        if (text.isBlank()) return false
        for (ch in text) {
            val code = ch.code
            if (Character.isLetter(code)) {
                when (code) {
                    in 0x0370..0x03FF, // Greek
                    in 0x0400..0x052F, // Cyrillic
                    in 0x0600..0x06FF, // Arabic
                    in 0x0900..0x0D7F, // Indic
                    in 0x1100..0x11FF, in 0x3130..0x318F, in 0xAC00..0xD7A3, // Hangul
                    in 0x3040..0x9FFF, in 0xF900..0xFAFF -> return true // CJK & Kana
                }
            }
        }
        return false
    }

    private fun hasDevanagari(text: String): Boolean = text.any { it.code in 0x0900..0x097F }

    /**
     * Synchronously pre-computes & caches romanizations for all lyric lines on track load.
     */
    fun precomputeBatch(lines: List<String>): Map<String, String> {
        if (lines.isEmpty()) return emptyMap()
        val out = HashMap<String, String>(lines.size)
        for (line in lines) {
            val key = line.trim()
            if (key.isEmpty() || !hasNonLatinScript(key)) continue
            val roman = sanitizeTransliteration(key, null)
            if (roman != null) out[key] = roman
        }
        return out
    }

    /**
     * Pure-Kotlin Hindi/Devanagari transliteration applying inherent schwa deletion.
     */
    fun transliterateHindiWithSchwaDeletion(text: String): String {
        val sb = StringBuilder(text.length * 2)
        var idx = 0
        while (idx < text.length) {
            val ch = text[idx]
            if (ch.code !in 0x0900..0x097F) {
                sb.append(ch)
                idx++
                continue
            }
            val start = idx
            while (idx < text.length && text[idx].code in 0x0900..0x097F) idx++
            sb.append(transliterateDevanagariWord(text.substring(start, idx)))
        }
        return sb.toString()
    }

    private fun transliterateDevanagariWord(word: String): String {
        if (word.isEmpty()) return ""
        // Fast exact lexical overrides for high-frequency lyric words
        when (word) {
            "मैं" -> return "main"
            "हैं" -> return "hain"
            "नहीं" -> return "nahin"
            "चाँद" -> return "chaand"
            "फ़र्क़" -> return "farq"
            "फर्क़" -> return "farq"
            "ज़िद" -> return "zid"
            "कर" -> return "kar"
            "दिल" -> return "dil"
            "हर" -> return "har"
        }

        // Tokenize into phonological units (consonant [+ nukta] [+ matra/virama/nasal] or vowel)
        data class Unit(
            val isConsonant: Boolean,
            val base: String,
            val vowel: String?,
            val hasVirama: Boolean,
            val nasal: String,
        )

        val units = mutableListOf<Unit>()
        var i = 0
        while (i < word.length) {
            val c = word[i]
            val v = devanagariVowels[c]
            if (v != null) {
                var nasal = ""
                var next = i + 1
                if (next < word.length && (word[next] == ANUSVARA || word[next] == CHANDRABINDU)) {
                    nasal = "n"
                    next++
                }
                units += Unit(isConsonant = false, base = "", vowel = v, hasVirama = false, nasal = nasal)
                i = next
                continue
            }
            if (c in devanagariConsonants) {
                var base = devanagariConsonants.getValue(c)
                var next = i + 1
                if (next < word.length && word[next] == NUKTA) {
                    base = nuktaConsonants[c] ?: base
                    next++
                }
                var hasVirama = false
                var explicitVowel: String? = null
                var nasal = ""
                if (next < word.length) {
                    val mod = word[next]
                    when {
                        mod == VIRAMA -> {
                            hasVirama = true
                            next++
                        }
                        mod in devanagariMatras -> {
                            explicitVowel = devanagariMatras.getValue(mod)
                            next++
                        }
                    }
                }
                if (next < word.length) {
                    val trail = word[next]
                    if (trail == ANUSVARA || trail == CHANDRABINDU) {
                        nasal = "n"
                        next++
                    } else if (trail == VISARGA) {
                        nasal = "h"
                        next++
                    }
                }
                units += Unit(
                    isConsonant = true,
                    base = base,
                    vowel = explicitVowel,
                    hasVirama = hasVirama,
                    nasal = nasal,
                )
                i = next
                continue
            }
            // Precomposed nukta codepoints (U+0958..U+095F)
            val precomposed = when (c) {
                '\u0958' -> "q"
                '\u0959' -> "kh"
                '\u095A' -> "gh"
                '\u095B' -> "z"
                '\u095C' -> "r"
                '\u095D' -> "rh"
                '\u095E' -> "f"
                '\u095F' -> "y"
                else -> null
            }
            if (precomposed != null) {
                var next = i + 1
                var hasVirama = false
                var explicitVowel: String? = null
                var nasal = ""
                if (next < word.length) {
                    val mod = word[next]
                    when {
                        mod == VIRAMA -> { hasVirama = true; next++ }
                        mod in devanagariMatras -> { explicitVowel = devanagariMatras.getValue(mod); next++ }
                    }
                }
                if (next < word.length && (word[next] == ANUSVARA || word[next] == CHANDRABINDU)) {
                    nasal = "n"; next++
                }
                units += Unit(true, precomposed, explicitVowel, hasVirama, nasal)
                i = next
                continue
            }
            i++
        }

        // Render with standard Hindi schwa deletion rule:
        // - Word-final bare consonant drops inherent 'a'
        // - Medial bare consonant between vowel-bearing syllable and next vowel-bearing consonant drops 'a'
        val out = StringBuilder(word.length * 2)
        for (uIdx in units.indices) {
            val u = units[uIdx]
            if (!u.isConsonant) {
                out.append(u.vowel.orEmpty())
                out.append(u.nasal)
                continue
            }
            out.append(u.base)
            if (u.hasVirama) {
                out.append(u.nasal)
                continue
            }
            if (u.vowel != null) {
                out.append(u.vowel)
                out.append(u.nasal)
                continue
            }
            // Inherent schwa decision
            val isLast = uIdx == units.lastIndex
            val prevHasVowel = uIdx > 0 && (!units[uIdx - 1].isConsonant || units[uIdx - 1].vowel != null || !units[uIdx - 1].hasVirama)
            val nextIsConsonantWithVowel = uIdx < units.lastIndex && units[uIdx + 1].isConsonant && units[uIdx + 1].vowel != null
            val deleteSchwa = (isLast && units.size > 1) || (uIdx in 1 until units.lastIndex && prevHasVowel && nextIsConsonantWithVowel)
            if (!deleteSchwa) {
                out.append('a')
            }
            out.append(u.nasal)
        }
        return out.toString()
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

    private fun getTransliterator(transformId: String): Transliterator? =
        transliteratorCache.computeIfAbsent(transformId) { id ->
            runCatching { Transliterator.getInstance(id) }.getOrNull()
        }

    fun romanizeOrNull(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isBlank() || !hasNonLatinScript(trimmed)) return null

        resultCache[trimmed]?.let { return it }

        if (hasDevanagari(trimmed)) {
            val hindi = transliterateHindiWithSchwaDeletion(trimmed)
            if (hindi.isNotBlank() && hindi != trimmed) {
                resultCache[trimmed] = hindi
                return hindi
            }
        }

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
            result.takeIf { it.isNotBlank() && it != trimmed }?.also { resultCache[trimmed] = it }
        }.getOrNull()
    }
}
