package com.example.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AiReply(
    val text: String,
    val recordings: List<Zekr> = emptyList(),
    val evidence: List<HadithEvidence> = emptyList(),
    val sourceUrl: String? = null,
    val shareable: Boolean = false
)

/** Local retrieval first; explicit verification uses attributed primary-source results. */
class AiRepository(
    context: Context? = null,
    private val hadithLookup: HadithLookup? = if (context != null) DorarHadithLookup() else null
) {
    private data class Topic(
        val id: String,
        val title: String,
        val keywords: List<String>
    )

    private val topics = listOf(
        Topic("sabah", "أذكار الصباح", listOf("الصباح", "صباح", "صبح", "اصبح")),
        Topic("masaa", "أذكار المساء", listOf("المساء", "مساء", "امسى", "امس")),
        Topic("sleep", "أذكار النوم", listOf("النوم", "نام", "قبل النوم")),
        Topic("travel", "أذكار السفر", listOf("السفر", "مسافر", "سفر", "الطريق")),
        Topic("worry", "أذكار الهم والقلق", listOf("الهم", "القلق", "قلق", "حزين", "حزن", "خائف", "خايف", "الخوف", "ضيق", "متضايق", "مهموم", "توتر", "متوتر", "زعلان")),
        Topic("rizq", "أدعية الرزق", listOf("الرزق", "رزق", "المال", "عمل", "الوظيفة")),
        Topic("illness", "أدعية المرض والشفاء", listOf("المرض", "مريض", "مريضة", "شفاء", "اشف", "الصحة", "تعبان")),
        Topic("waking", "ذكر الاستيقاظ", listOf("استيقظ", "الاستيقاظ", "صحيت")),
        Topic("clothing", "أذكار اللباس", listOf("اللباس", "الثوب", "ملابس", "لبس")),
        Topic("toilet", "أذكار دخول الخلاء والخروج منه", listOf("الخلاء", "الحمام", "المرحاض")),
        Topic("wudu", "أذكار الوضوء", listOf("الوضوء", "توضأت", "وضوء")),
        Topic("home", "أذكار المنزل", listOf("المنزل", "البيت", "الخروج من المنزل")),
        Topic("mosque", "أذكار المسجد", listOf("المسجد", "المساجد")),
        Topic("prayer", "أذكار بعد الصلاة", listOf("الصلاة", "بعد الصلاة", "الصلاه")),
        Topic("food", "أذكار الطعام والشراب", listOf("الطعام", "الأكل", "الشراب", "اكل")),
        Topic("distress", "دعاء الكرب والشدة", listOf("الكرب", "الشدة", "مكروب", "كرب", "مضطر", "مشكلة")),
        Topic("weather", "دعاء المطر", listOf("المطر")),
        Topic("anger", "ذكر الغضب", listOf("الغضب", "غاضب", "معصب")),
        Topic("fasting", "أذكار الصيام والإفطار", listOf("الصيام", "صائم", "الإفطار", "افطار")),
        Topic("gathering", "أذكار المجالس", listOf("المجلس", "المجالس", "كفارة المجلس")),
        Topic("children", "دعاء تحصين الأولاد", listOf("الأولاد", "الاطفال", "أطفالي", "طفلي")),
        Topic("pain", "دعاء الألم والوجع", listOf("الألم", "الوجع", "يوجع", "وجع", "ألم"))
    )

    private val corpus: List<Zekr> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        RecordedAzkar.all()
            .filter { it.text.isNotBlank() }
            .distinctBy { ArabicText.normalize(it.text) }
    }

    suspend fun ask(message: String): String = askReply(message).text

    suspend fun askReply(message: String): AiReply = withContext(Dispatchers.Default) {
        val input = message.trim()
        if (input.length > MAX_INPUT_CHARS) return@withContext AiReply("أرسل نص الذكر أو مقتطفًا أقصر للتحقق منه.")
        val verification = verificationPhrase(input)
        if (verification != null) return@withContext verify(verification)
        if (isSupplication(input)) {
            val exact = corpus.firstOrNull { normalizedWords(it.text) == normalizedWords(input) }
            if (exact != null) return@withContext answerLocally(input, knownMatches = listOf(exact))
            return@withContext verify(input)
        }
        answerLocally(input)
    }

    suspend fun explainZekr(zekr: String): String = askReply("ما صحة حديث $zekr").let { reply ->
        (listOf(reply.text) + reply.evidence.map { it.shareText() }).joinToString("\n\n")
    }

    private suspend fun verify(raw: String): AiReply {
        val phrase = raw.trim().trim('«', '»', '"', '؟', '?', ':', '،', '.').trim()
        if (phrase.length !in 3..200 || normalizedWords(phrase).split(" ").size < 2 ||
            normalizedWords(phrase) in setOf("اذكار الصباح", "اذكار المساء", "هذا الذكر", "هذا الحديث", "هذا الدعاء") ||
            !phrase.any { it in 'ء'..'ي' } || phrase.contains('@') || phrase.contains("://") ||
            Regex("[0-9٠-٩]{7,}").containsMatchIn(phrase)) {
            return AiReply("اكتب نص الحديث أو الذكر نفسه (من كلمتين إلى 200 حرف) للتحقق من مصدره، دون بيانات شخصية.")
        }
        val url = dorarSearchUrl(phrase)
        val lookup = hadithLookup ?: return AiReply("التحقق الخارجي غير متاح الآن. لا أستطيع الجزم بصحة النص.", sourceUrl = url)
        return try {
            val evidence = evidenceForPhrase(phrase, lookup.search(phrase))
            if (evidence.isEmpty()) AiReply("لم أجد في نتائج البحث رواية مطابقة للعبارة. هذا لا يعني أنها ضعيفة أو غير واردة.", sourceUrl = url)
            else AiReply("نتائج مطابقة من الموسوعة الحديثية. الحكم المنقول يخص الرواية المعروضة، لا كل صيغة مشابهة.",
                evidence = evidence, sourceUrl = url)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            AiReply("تعذر الوصول إلى المصدر الآن. لم يتم التحقق من صحة النص؛ حاول مجددًا أو افتح المصدر.", sourceUrl = url)
        }
    }

    private fun isSupplication(raw: String): Boolean {
        val words = normalizedWords(raw)
        return listOf("اللهم ", "سبحان ", "لا اله ", "الحمد لله", "استغفر الله", "ربنا ").any { words.startsWith(it) }
    }

    private fun verificationPhrase(raw: String): String? {
        // Keep the original text for search; normalization is only for detecting intent.
        val folded = ArabicText.fold(raw)
        val words = folded.text
        val prefixes = listOf("ما صحه حديث", "ما صحه ذكر", "ما صحه دعاء", "ما صحه", "هل ورد ذكر", "هل ورد حديث", "هل ورد", "هل هذا الذكر صحيح", "هل هذا الحديث صحيح", "هل هذا الدعاء صحيح", "هل هذا الذكر وارد", "هل هذا الحديث وارد", "هل هذا الذكر", "هل هذا الحديث", "تحقق من حديث", "تحقق من ذكر", "تحقق من", "ابحث عن حديث", "هل حديث", "هل ذكر", "هل دعاء", "هل الذكر", "هل الدعاء", "هل الحديث", "هل ثبت", "هل يصح", "صحه حديث", "صحه ذكر")
        val prefix = prefixes.firstOrNull { words == it || words.startsWith("$it ") || words.startsWith("$it:") || words.startsWith("$it؟") }
        val genericEnding = listOf(" صحيح", " وارد", " ثابت", " في السنه").firstOrNull {
            words.trimEnd('؟', '?', ' ', '.').endsWith(it)
        }
        if (prefix == null && !(words.startsWith("هل ") && genericEnding != null && isSupplication(raw.drop(3).trim())) &&
            !(isSupplication(raw) && genericEnding != null)) return null
        val quoted = Regex("«([^»]+)»|\"([^\"]+)\"").find(raw)
        if (quoted != null) return quoted.groupValues.drop(1).firstOrNull { it.isNotBlank() }.orEmpty()
        val start = prefix?.length ?: if (words.startsWith("هل ")) 4 else 0
        val end = words.trimEnd('؟', '?', ' ', '.').length - (genericEnding?.length ?: 0)
        if (end <= start) return ""
        val startIndex = folded.map.getOrNull(start) ?: return ""
        val endIndex = folded.map.getOrNull(end) ?: raw.length
        return raw.substring(startIndex, endIndex).trim().trim(':', '؟', '?').trim()
    }

    suspend fun suggestZekrForFeeling(feeling: String): String = ask(feeling)

    private fun answerLocally(rawInput: String, knownTopic: Topic? = null, knownMatches: List<Zekr>? = null): AiReply {
        val input = ArabicText.normalize(rawInput.trim().take(MAX_INPUT_CHARS))
        if (input.length < 2) return AiReply("اكتب سؤالك أو صف ما تحتاج إليه من ذكر.")
        val topic = if (knownMatches != null) knownTopic else knownTopic ?: findTopic(input)
        // A travel request needs the actual complete sourced supplication, not just
        // the generic recorded basmala. Text-only when no exact audio is approved.
        if (topic?.id == "travel") {
            val item = HisnAlMuslimData.items.first { it.id == 300242 }
            val recording = RecordedAzkar.byId(item.id)
            return AiReply(buildString {
                appendLine("أذكار السفر")
                appendLine("1. ${item.text}")
                appendLine("المصدر: ${item.source}")
                append(if (recording == null) "متاح للقراءة فقط؛ لا يوجد تسجيل مطابق." else "من الأذكار المحلية، دون اتصال.")
            }, listOfNotNull(recording), shareable = item.source.isNotBlank())
        }
        val matches = knownMatches ?: selectMatches(input, topic)
        if (matches.isEmpty()) {
            return AiReply("لم أجد تطابقًا في قاعدة الأذكار المحلية. اكتب نص الذكر للتحقق من مصدره عبر الإنترنت.")
        }
        val heading = topic?.title ?: "الذكر المطابق في التطبيق"
        return AiReply(buildString {
            appendLine("$heading:")
            appendLine()
            matches.forEachIndexed { index, item ->
                appendLine("${index + 1}. ${item.text}")
                if (item.repeatCount > 1) appendLine("التكرار: ${item.repeatCount}")
                if (item.source.isNotBlank()) appendLine("المصدر: ${item.source}")
                if (index != matches.lastIndex) appendLine()
            }
            appendLine()
            append("من الأذكار المحلية، دون اتصال.")
        }, matches, shareable = matches.all { it.source.isNotBlank() })
    }

    private fun selectMatches(input: String, topic: Topic? = findTopic(ArabicText.normalize(input))): List<Zekr> {
        if (topic != null) {
            val inTopic = RecordedAzkar.forCategory(topic.id).take(MAX_RESULTS)
            return inTopic
        }
        return corpus.filter { normalizedWords(it.text) == normalizedWords(input) }.take(MAX_RESULTS)
    }

    private val topicMatchers by lazy {
        topics.map { topic -> topic to topic.keywords.map { ArabicText.normalize(it) }.map { keyword ->
            keyword.length to Regex("(?<![\\p{L}])" + Regex.escape(keyword) + "(?![\\p{L}])")
        } }
    }
    private fun findTopic(input: String): Topic? =
        topicMatchers.mapNotNull { (topic, rules) ->
            rules.filter { it.second.containsMatchIn(input) }.maxOfOrNull { it.first }?.let { topic to it }
        }.maxByOrNull { it.second }?.first

    private companion object {
        const val MAX_INPUT_CHARS = 500
        const val MAX_RESULTS = 2
    }
}
