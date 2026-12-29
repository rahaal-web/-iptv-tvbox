package com.example.core.util

import java.util.Locale

/**
 * Lightweight keyword filter for Kids Mode that keeps family/kids-friendly content visible
 * and hides clearly adult-labeled items without altering database records.
 */
object KidsContentFilter {
    private val adultTokens = listOf(
        "18+", "+18", "xxx", "porn", "adult", "erotic", "nsfw", "playboy", "brazzers",
        "hustler", "sex ", "for adults", "للكبار", "اباحي", "إباحي", "سكس",
    )

    private val kidsTokens = listOf(
        "kid", "kids", "cartoon", "anime", "disney", "nick", "mbc3", "spacetoon",
        "cn ", "toon", "junior", "baby", "family", "animation", "اطفال", "أطفال",
        "كرتون", "سبيستون", "انمي", "أنمي", "عائلي", "براعم", "طيور الجنة", "ماجد",
    )

    fun isAdultText(text: String): Boolean {
        val lower = text.lowercase(Locale.ROOT)
        return adultTokens.any { lower.contains(it) }
    }

    fun isKidsText(text: String): Boolean {
        val lower = text.lowercase(Locale.ROOT)
        return kidsTokens.any { lower.contains(it) }
    }
}
