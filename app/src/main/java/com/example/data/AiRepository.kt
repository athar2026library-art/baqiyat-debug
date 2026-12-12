package com.example.data

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

data class AiReply(val text: String, val recordings: List<Zekr> = emptyList())

/**
 * Runs a bundled Qwen instruction model on this device using LiteRT-LM.
 * No prompt or user message is sent to Gemini or any remote inference service.
 *
 * The bundled adhkar corpus is supplied to the model as grounding context; if
 * model loading fails, the app falls back to deterministic local retrieval.
 */
class AiRepository(context: Context? = null) {
    private val appContext = context?.applicationContext
    private val modelMutex = Mutex()

    @Volatile private var engine: Engine? = null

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
        Topic("worry", "أذكار الهم والقلق", listOf("الهم", "القلق", "حزين", "حزن", "خائف", "الخوف", "ضيق")),
        Topic("rizq", "أدعية الرزق", listOf("الرزق", "رزق", "المال", "عمل", "الوظيفة")),
        Topic("illness", "أدعية المرض والشفاء", listOf("المرض", "مريض", "شفاء", "اشف", "الصحة")),
        Topic("waking", "ذكر الاستيقاظ", listOf("استيقظ", "الاستيقاظ", "صحيت")),
        Topic("clothing", "أذكار اللباس", listOf("اللباس", "الثوب", "ملابس", "لبس")),
        Topic("toilet", "أذكار دخول الخلاء والخروج منه", listOf("الخلاء", "الحمام", "المرحاض")),
        Topic("wudu", "أذكار الوضوء", listOf("الوضوء", "توضأت", "وضوء")),
        Topic("home", "أذكار المنزل", listOf("المنزل", "البيت", "الخروج من المنزل")),
        Topic("mosque", "أذكار المسجد", listOf("المسجد", "المساجد")),
        Topic("prayer", "أذكار بعد الصلاة", listOf("الصلاة", "بعد الصلاة", "الصلاه")),
        Topic("food", "أذكار الطعام والشراب", listOf("الطعام", "الأكل", "الشراب", "اكل")),
        Topic("distress", "دعاء الكرب والشدة", listOf("الكرب", "الشدة", "مكروب", "كرب")),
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

    suspend fun askReply(message: String): AiReply {
        val clean = message.trim().take(MAX_INPUT_CHARS)
        if (clean.length < 2) return AiReply("اكتب سؤالك أو صف ما تحتاج إليه من ذكر.")
        // The text and attribution always come from the local corpus, not model generation.
        val immediate = withContext(Dispatchers.Default) {
            val topic = findTopic(ArabicText.normalize(clean))
            val matches = selectMatches(clean, topic)
            if (matches.isNotEmpty() || topic != null || appContext == null) answerLocally(clean, topic, matches) else null
        }
        if (immediate != null) return immediate

        return try {
            withTimeoutOrNull(45_000L) { classifyWithBundledModel(clean) } ?: answerLocally(clean)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            val fallback = answerLocally(clean)
            fallback.copy(text = "تعذر تشغيل النموذج المحلي على هذا الجهاز.\n\n${fallback.text}")
        }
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

    private suspend fun classifyWithBundledModel(input: String): AiReply = modelMutex.withLock {
        val activeConversation = createConversationLocked()
        val codes = topics.joinToString("\n") { "${it.id}: ${it.title}" }
        val prompt = """
            صنّف السؤال التالي إلى موضوع واحد من القائمة فقط، أو unknown إذا لم يكن مطابقاً.
            $codes
            السؤال: $input
            أخرج رمز الموضوع بالإنجليزية فقط ولا تكتب أي نص ديني.
        """.trimIndent()
        val chunks = try {
            withContext(Dispatchers.IO) { activeConversation.sendMessageAsync(prompt).toList() }
        } finally {
            // Each classification is independent; don't carry old questions into the next prompt.
            withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) {
                runCatching { activeConversation.close() }
            }
        }
        val output = chunks.joinToString(separator = "").trim().lowercase(java.util.Locale.ROOT)
        val topic = topics.firstOrNull { it.id == output }
        // Never expose generated religious wording or fabricated citations.
        if (topic != null) answerLocally(topic.title, topic) else answerLocally(input)
    }

    private suspend fun createConversationLocked(): Conversation {
        val context = appContext ?: error("Application context is required for local model inference")
        return withContext(Dispatchers.IO) {
            val activeEngine = engine ?: Engine(
                EngineConfig(
                    modelPath = ensureModelFile(context).absolutePath,
                    backend = Backend.CPU()
                )
            ).also {
                try { it.initialize() } catch (error: Exception) {
                    runCatching { it.close() }
                    throw error
                }
                engine = it
            }
            activeEngine.createConversation(
                ConversationConfig(
                    systemInstruction = Contents.of(SYSTEM_INSTRUCTION),
                    samplerConfig = SamplerConfig(topK = 20, topP = 0.9, temperature = 0.25),
                    maxOutputToken = 16
                )
            )
        }
    }

    private fun ensureModelFile(context: Context): File {
        val model = File(context.filesDir, "local-ai/Qwen2_0.5B_Instruct.litertlm")
        if (model.isFile && model.length() > MIN_MODEL_BYTES) return model
        model.parentFile?.mkdirs()
        val temporary = File(model.parentFile, model.name + ".copying")
        temporary.delete()
        context.assets.open(MODEL_ASSET).buffered().use { input ->
            temporary.outputStream().buffered().use { output -> input.copyTo(output) }
        }
        if (temporary.length() < MIN_MODEL_BYTES) {
            temporary.delete()
            error("Bundled local AI model is missing or incomplete")
        }
        if (model.exists()) model.delete()
        if (!temporary.renameTo(model)) error("Could not prepare local AI model file")
        return model
    }

    private fun answerLocally(rawInput: String, knownTopic: Topic? = null, knownMatches: List<Zekr>? = null): AiReply {
        val input = ArabicText.normalize(rawInput.trim().take(MAX_INPUT_CHARS))
        if (input.length < 2) return AiReply("اكتب سؤالك أو صف ما تحتاج إليه من ذكر.")
        val topic = knownTopic ?: findTopic(input)
        val matches = knownMatches ?: selectMatches(input, topic)
        if (matches.isEmpty()) {
            val available = RecordedAzkar.categories.joinToString("، ") { it.title }
            return AiReply("لم أجد تطابقًا في قاعدة الأذكار المحلية بتسجيل بشري معتمد. الأقسام المتاحة: $available.")
        }
        val heading = topic?.title ?: "أقرب الأذكار الموجودة في التطبيق"
        return AiReply(buildString {
            appendLine("$heading:")
            appendLine()
            matches.forEachIndexed { index, item ->
                appendLine("${index + 1}. ${item.text}")
                appendLine("التكرار: ${item.repeatCount}")
                if (item.source.isNotBlank()) appendLine("المصدر: ${item.source}")
                if (item.fadl.isNotBlank()) appendLine("ملاحظة: ${item.fadl}")
                if (index != matches.lastIndex) appendLine()
            }
            appendLine()
            append("الإجابة مستخرجة محليًا من بيانات التطبيق، دون اتصال بالإنترنت. تحقّق من المصدر عند الحاجة، وهذه ليست فتوى.")
        }, matches)
    }

    private fun selectMatches(input: String, topic: Topic? = findTopic(ArabicText.normalize(input))): List<Zekr> {
        if (topic != null) {
            val inTopic = RecordedAzkar.forCategory(topic.id).take(MAX_RESULTS)
            return inTopic
        }
        return rankedMatches(input)
    }

    private fun findTopic(input: String): Topic? =
        topics.mapNotNull { topic ->
            val length = topic.keywords.map { ArabicText.normalize(it) }
                .filter { keyword -> Regex("(?<![\\p{L}])" + Regex.escape(keyword) + "(?![\\p{L}])").containsMatchIn(input) }
                .maxOfOrNull { it.length }
            length?.let { topic to it }
        }.maxByOrNull { it.second }?.first

    private fun rankedMatches(input: String): List<Zekr> {
        val tokens = ArabicText.normalize(input)
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 3 && it !in STOP_WORDS }
            .distinct()
        if (tokens.isEmpty()) return emptyList()

        return corpus
            .map { item ->
                val categoryTitle = CategoryDefaults.builtIn
                    .firstOrNull { it.id == item.category }?.title.orEmpty()
                val searchable = ArabicText.normalize(
                    "${item.text} ${item.source} ${item.fadl} $categoryTitle ${item.category}"
                )
                val score = tokens.sumOf { token ->
                    when {
                        searchable.contains(token) && ArabicText.normalize(item.text).contains(token) -> 4
                        searchable.contains(token) -> 2
                        else -> 0
                    }
                }
                item to score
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
        const val MAX_RESULTS = 3
        const val MODEL_ASSET = "Qwen2_0.5B_Instruct.litertlm"
        const val MIN_MODEL_BYTES = 500_000_000L
        const val SYSTEM_INSTRUCTION = "Classify the request using exactly one topic code from the supplied list, or unknown. Do not generate any religious text."
        val STOP_WORDS = setOf(
            "هل", "كيف", "ماذا", "ما", "متى", "اين", "هذا", "هذه",
            "من", "الى", "على", "عن", "عند", "لي", "انا", "اريد",
            "ممكن", "فضلا", "اقترح", "اعطني", "اذكار", "ذكر", "دعاء"
        )
    }
}
