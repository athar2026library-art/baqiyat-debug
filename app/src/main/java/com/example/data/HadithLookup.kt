package com.example.data

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import org.jsoup.Jsoup
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Verbatim evidence, not a model-generated ruling. The legacy API may return excerpts. */
data class HadithEvidence(
    val text: String,
    val narrator: String,
    val scholar: String,
    val book: String,
    val number: String,
    val grade: String,
    val excerpt: Boolean
) {
    fun shareText(): String = buildString {
        if (excerpt) appendLine("مقتطف من نتيجة البحث:")
        appendLine(text)
        if (narrator.isNotBlank()) appendLine("الراوي: $narrator")
        appendLine("المحدث: $scholar")
        appendLine("خلاصة حكمه: $grade")
        append("المصدر: $book")
        if (number.isNotBlank()) append(" ($number)")
        append("\nالموسوعة الحديثية — الدرر السنية")
    }
}

fun interface HadithLookup {
    suspend fun search(query: String): List<HadithEvidence>
}

/** Official, public legacy JSON service: https://dorar.net/article/389
 * No token, account, model, analytics, or third-party proxy. Only the search phrase is sent.
 */
class DorarHadithLookup : HadithLookup {
    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .callTimeout(7, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()
    private val cache = object : LinkedHashMap<String, Pair<Long, List<HadithEvidence>>>(32, .75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<Long, List<HadithEvidence>>>?) = size > 32
    }

    override suspend fun search(query: String): List<HadithEvidence> {
        val phrase = query.trim()
        require(phrase.length in 2..200)
        val key = ArabicText.normalize(phrase)
        synchronized(cache) {
            cache[key]?.takeIf { System.currentTimeMillis() - it.first in 0..600_000L }?.let { return it.second }
        }
        val url = "https://dorar.net/dorar_api.json".toHttpUrl().newBuilder()
            .addQueryParameter("skey", phrase).build()
        val request = Request.Builder().url(url).header("Accept", "application/json").build()
        val result = suspendCancellableCoroutine<List<HadithEvidence>> { continuation ->
            val call = client.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) continuation.resumeWithException(e)
                }
                override fun onResponse(call: Call, response: Response) {
                    try {
                        val parsed = response.use {
                            if (!it.isSuccessful) throw IOException("Hadith source unavailable")
                            val body = it.body ?: throw IOException("Empty response")
                            // Bounded read: reject oversized or unexpectedly malformed responses.
                            val source = body.source()
                            if (source.request(512_001L)) throw IOException("Response too large")
                            val html = JSONObject(source.readUtf8()).getJSONObject("ahadith").getString("result")
                            parseDorarHtml(html)
                        }
                        if (continuation.isActive) continuation.resume(parsed)
                    } catch (e: Exception) {
                        if (continuation.isActive) continuation.resumeWithException(e)
                    }
                }
            })
        }
        synchronized(cache) { cache[key] = System.currentTimeMillis() to result }
        return result
    }
}

/** Plain-text parsing only. Never render remote markup or execute scripts. */
internal fun parseDorarHtml(html: String): List<HadithEvidence> {
    val document = Jsoup.parse(html)
    val fields = Regex("(الراوي|المحدث|المصدر|الصفحة أو الرقم|خلاصة حكم المحدث)\\s*:")
    return document.select("div.hadith").take(40).mapNotNull { item ->
        val info = item.nextElementSibling()?.takeIf { it.hasClass("hadith-info") } ?: return@mapNotNull null
        val text = item.text().replaceFirst(Regex("^\\d+\\s*-\\s*"), "").trim()
        val metadata = info.text()
        val labels = fields.findAll(metadata).toList()
        val values = labels.mapIndexed { index, match ->
            match.groupValues[1] to metadata.substring(match.range.last + 1,
                labels.getOrNull(index + 1)?.range?.first ?: metadata.length).trim()
        }.toMap()
        val grade = values["خلاصة حكم المحدث"].orEmpty()
        val book = values["المصدر"].orEmpty()
        val scholar = values["المحدث"].orEmpty()
        if (text.isBlank() || text.length > 8000 || grade.isBlank() || book.isBlank() || scholar.isBlank()) return@mapNotNull null
        HadithEvidence(text, values["الراوي"].orEmpty(), scholar, book, values["الصفحة أو الرقم"].orEmpty(),
            grade, Regex("\\.(?:\\s*\\.){2,}|…|الحديث\\s*[. ]*$").containsMatchIn(text))
    }.distinctBy { listOf(it.text, it.scholar, it.book, it.number, it.grade) }
}

/** Search links point to the official source; legacy API does not provide per-result IDs. */
fun dorarSearchUrl(query: String): String = "https://dorar.net/hadith/search".toHttpUrl().newBuilder()
    .addQueryParameter("q", query).build().toString()

internal fun normalizedWords(text: String): String =
    ArabicText.normalize(text).replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

/** Never treat a fuzzy keyword hit as proof of the quoted phrase or a specified number. */
internal fun evidenceForPhrase(query: String, candidates: List<HadithEvidence>): List<HadithEvidence> {
    val phrase = normalizedWords(query)
    if (phrase.split(" ").size < 2) return emptyList()
    val gap = Regex("\\.(?:\\s*\\.){2,}|…")
    val exact = candidates.filter { item ->
        // An omitted stretch cannot prove two words were originally adjacent.
        gap.split(item.text).any { segment -> (" " + normalizedWords(segment) + " ").contains(" $phrase ") }
    }
    // Preserve the source's judgments including disagreements. Only use an exact simple
    // grade for ordering; never infer authenticity from the word 'صحيح' within a longer ruling.
    val strong = setOf("صحيح", "حسن", "حسن صحيح", "صحيح لغيره", "حسن لغيره", "متفق عليه")
    val best = exact.firstOrNull { normalizedWords(it.grade) in strong }
    val other = exact.firstOrNull { it != best && normalizedWords(it.grade) !in strong }
    return (listOfNotNull(best, other) + exact).distinct().take(2)
}
