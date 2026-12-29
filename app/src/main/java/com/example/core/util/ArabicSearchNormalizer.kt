package com.example.core.util

/**
 * Normalizes Arabic and Latin text for forgiving search matching.
 * - Removes Arabic tashkeel (diacritics) and tatweel (kashida).
 * - Unifies hamza variants (أ إ آ ٱ -> ا, ؤ -> و, ئ -> ي).
 * - Unifies teh marbuta (ة -> ه) and alef maksura (ى -> ي).
 * - Lowercases Latin characters and collapses whitespace.
 */
fun normalizeArabicSearch(input: String): String {
    if (input.isBlank()) return ""
    val sb = StringBuilder(input.length)
    var lastWasSpace = true
    for (ch in input) {
        when (ch) {
            // Arabic tashkeel / harakat / superscript alef / tatweel
            in '\u064B'..'\u065F',
            '\u0670',
            '\u0640' -> continue
            // Alef variants
            '\u0622', // آ
            '\u0623', // أ
            '\u0625', // إ
            '\u0671'  // ٱ
            -> {
                sb.append('\u0627') // ا
                lastWasSpace = false
            }
            // Teh marbuta -> Heh
            '\u0629' -> {
                sb.append('\u0647') // ه
                lastWasSpace = false
            }
            // Alef maksura -> Yeh
            '\u0649' -> {
                sb.append('\u064A') // ي
                lastWasSpace = false
            }
            // Waw with hamza -> Waw
            '\u0624' -> {
                sb.append('\u0648') // و
                lastWasSpace = false
            }
            // Yeh with hamza -> Yeh
            '\u0626' -> {
                sb.append('\u064A') // ي
                lastWasSpace = false
            }
            // Whitespace collapsing
            ' ', '\t', '\n', '\r' -> {
                if (!lastWasSpace) {
                    sb.append(' ')
                    lastWasSpace = true
                }
            }
            else -> {
                sb.append(ch.lowercaseChar())
                lastWasSpace = false
            }
        }
    }
    return sb.toString().trim()
}
