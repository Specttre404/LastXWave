package com.specttre404.lastxwave.data.lyrics

import java.util.Locale

data class LyricGraphemeToken(
    val text: String,
    val codePointCount: Int,
    val isWordBoundary: Boolean,
)

object UnicodeLyricsTokenizer {

    fun countCodePoints(input: String): Int {
        if (input.isEmpty()) return 0
        var count = 0
        var i = 0
        while (i < input.length) {
            val codePoint = input.codePointAt(i)
            count++
            i += Character.charCount(codePoint)
        }
        return count
    }

    fun tokenizeGraphemes(lineText: String): List<LyricGraphemeToken> {
        if (lineText.isBlank()) return emptyList()
        val tokens = mutableListOf<LyricGraphemeToken>()
        var i = 0
        val length = lineText.length

        while (i < length) {
            val codePoint = lineText.codePointAt(i)
            val charCount = Character.charCount(codePoint)
            val graphemeStr = lineText.substring(i, i + charCount)
            val isSpace = Character.isWhitespace(codePoint)

            tokens.add(
                LyricGraphemeToken(
                    text = graphemeStr,
                    codePointCount = 1,
                    isWordBoundary = isSpace,
                ),
            )
            i += charCount
        }
        return tokens
    }

    fun isSurrogatePairSafe(input: String): Boolean {
        var i = 0
        val length = input.length
        while (i < length) {
            val ch = input[i]
            if (ch.isHighSurrogate()) {
                if (i + 1 >= length || !input[i + 1].isLowSurrogate()) {
                    return false
                }
                i += 2
            } else if (ch.isLowSurrogate()) {
                return false
            } else {
                i++
            }
        }
        return true
    }
}
