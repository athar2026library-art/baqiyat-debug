package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AiReply(val text: String, val recordings: List<Zekr> = emptyList())

/** Fast offline retrieval; never generates religious text or waits for a model. */
class AiRepository(@Suppress("UNUSED_PARAMETER") context: Context? = null) {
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
        answerLocally(message.trim().take(MAX_INPUT_CHARS))
    }

    suspend fun explainZekr(zekr: String): String {
        val query = ArabicText.normalize(zekr.trim().take(MAX_INPUT_CHARS))
        if (query.length < 2) return "اكتب نص الذكر الذي تريد معرفة مصدره."

        val match = corpus
            .map { item -> item to relevance(query, item) }
            .filter { it.second > 0 }
            .maxByOrNull { it.second }
            ?.first
            ?: return "لم أجد هذا النص ضمن الأذكار المضمّنة في التطبيق؛ لا أريد أن أنسب له مصدرًا غير متحقق منه."

        return buildString {
            appendLine(match.text)
            appendLine()
            if (match.source.isNotBlank()) appendLine("المصدر المذكور في التطبيق: ${match.source}")
            if (match.fadl.isNotBlank()) appendLine("المعنى أو الفضل المسجّل: ${match.fadl}")
            append("هذه معلومات من قاعدة الأذكار المحلية، وليست فتوى.")
        }
    }

    suspend fun suggestZekrForFeeling(feeling: String): String = ask(feeling)

    private fun answerLocally(rawInput: String, knownTopic: Topic? = null, knownMatches: List<Zekr>? = null): AiReply {
        val input = ArabicText.normalize(rawInput.trim().take(MAX_INPUT_CHARS))
        if (input.length < 2) return AiReply("اكتب سؤالك أو صف ما تحتاج إليه من ذكر.")
        val topic = knownTopic ?: findTopic(input)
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
            }, listOfNotNull(recording))
        }
        val matches = knownMatches ?: selectMatches(input, topic)
        if (matches.isEmpty()) {
            return AiReply("لم أجد تطابقًا في قاعدة الأذكار المحلية. جرّب طلبًا آخر.")
        }
        val heading = topic?.title ?: "أقرب الأذكار الموجودة في التطبيق"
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
        }, matches)
    }

    private fun selectMatches(input: String, topic: Topic? = findTopic(ArabicText.normalize(input))): List<Zekr> {
        if (topic != null) {
            val inTopic = RecordedAzkar.forCategory(topic.id).take(MAX_RESULTS)
            return inTopic
        }
        return rankedMatches(input)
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

    private data class IndexedZekr(val item: Zekr, val text: String, val searchable: String)
    private val index by lazy {
        corpus.map { item ->
            val title = CategoryDefaults.builtIn.firstOrNull { it.id == item.category }?.title.orEmpty()
            IndexedZekr(item, ArabicText.normalize(item.text),
                ArabicText.normalize("${item.text} ${item.source} ${item.fadl} $title ${item.category}"))
        }
    }

    private fun rankedMatches(input: String): List<Zekr> {
        val tokens = ArabicText.normalize(input)
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 3 && it !in STOP_WORDS }
            .distinct()
        if (tokens.isEmpty()) return emptyList()

        return index
            .map { entry ->
                val score = tokens.sumOf { token ->
                    when {
                        entry.text.contains(token) -> 4
                        entry.searchable.contains(token) -> 2
                        else -> 0
                    }
                }
                entry.item to score
            }
            .filter { it.second >= if (tokens.size > 1) 6 else 4 }
            .sortedByDescending { it.second }
            .take(MAX_RESULTS)
            .map { it.first }
    }

    private fun relevance(query: String, item: Zekr): Int {
        val text = ArabicText.normalize(item.text)
        return when {
            text == query -> 100
            text.contains(query) -> 50
            query.contains(text) && text.length > 12 -> 25
            else -> 0
        }
    }

    private companion object {
        const val MAX_INPUT_CHARS = 500
        const val MAX_RESULTS = 2
        val STOP_WORDS = setOf(
            "هل", "كيف", "ماذا", "ما", "متى", "اين", "هذا", "هذه",
            "من", "الى", "على", "عن", "عند", "لي", "انا", "اريد",
            "ممكن", "فضلا", "اقترح", "اعطني", "اذكار", "ذكر", "دعاء"
        )
    }
}
