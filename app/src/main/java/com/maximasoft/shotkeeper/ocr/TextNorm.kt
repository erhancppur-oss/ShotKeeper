package com.maximasoft.shotkeeper.ocr

import java.text.Normalizer
import java.util.Locale

/**
 * Folds text so the same query finds it in any language:
 * "İBAN Ödemesi" → "iban odemesi", "Straße" → "strasse", "KARGONUZ" → "kargonuz".
 * SQLite's unicode61 tokenizer does not know the Turkish dotted/dotless i, so we fold in Kotlin
 * and run the same function on both the stored text and the query.
 */
object TextNorm {
    private val marks = Regex("\\p{Mn}+")
    private val nonWord = Regex("[^\\p{L}\\p{N}]+")

    fun normalize(s: String): String {
        val sb = StringBuilder(s.length)
        for (c in s) {
            when (c) {
                'İ', 'I', 'ı' -> sb.append('i')
                'ß' -> sb.append("ss")
                else -> sb.append(c)
            }
        }
        val lower = sb.toString().lowercase(Locale.ROOT)
        return marks.replace(Normalizer.normalize(lower, Normalizer.Form.NFD), "")
    }

    fun words(normalized: String): List<String> = normalized.split(nonWord).filter { it.isNotEmpty() }

    /** "Kargo takip" → "kargo* takip*" (prefix match, every word must appear). null = no search. */
    fun ftsQuery(raw: String): String? {
        val tokens = words(normalize(raw))
        return if (tokens.isEmpty()) null else tokens.joinToString(" ") { "$it*" }
    }
}
