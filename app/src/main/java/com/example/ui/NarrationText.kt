package com.example.ui

import java.security.MessageDigest
import java.text.Normalizer

/** Keep vowels, shadda and letter forms; only remove display-only formatting. */
object NarrationText {
    fun prepare(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC)
        .replace("ﷺ", "صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ")
        .replace("۝", ". ")
        .replace(Regex("[\\u06D6-\\u06DC\\u06DE\\u06E9]"), "")
        .replace("ـ", "")
        .replace(Regex("[\\u200B-\\u200F\\u202A-\\u202E]"), "")
        .replace(Regex("[،؛]"), "$0 ")
        .replace(Regex("\\s+"), " ")
        .trim()

    /** Stable key shared with the GitHub audio generator. Any text edit invalidates the old clip. */
    fun bundledKey(text: String): String = MessageDigest.getInstance("SHA-256")
        .digest(Normalizer.normalize(text, Normalizer.Form.NFC).toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

    const val PREVIEW = "مَرْحَبًا بِكَ فِي تَطْبِيقِ الْبَاقِيَاتِ. هَذِهِ مُعَايَنَةٌ لِجَوْدَةِ الصَّوْتِ الْعَرَبِيِّ."

    /** Exact vocalized text; do not use search normalization, which strips vowels. */
    fun cacheKey(preparedText: String): String = MessageDigest.getInstance("SHA-256")
        .digest(("network-v1|" + preparedText).toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
}
