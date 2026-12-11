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

    /** Exact vocalized text; do not use search normalization, which strips vowels. */
    fun cacheKey(preparedText: String): String = MessageDigest.getInstance("SHA-256")
        .digest(("network-v1|" + preparedText).toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
}
