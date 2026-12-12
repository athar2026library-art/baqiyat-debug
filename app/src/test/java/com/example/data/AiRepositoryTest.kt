package com.example.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

class AiRepositoryTest {
    private val repository = AiRepository()

    @Test
    fun morningQuestionReturnsBundledTextAndSource() = runBlocking {
        val answer = repository.ask("ما أذكار الصباح؟")
        assertTrue(answer.contains("أذكار الصباح"))
        assertTrue(answer.contains("المصدر:"))
        assertTrue(answer.contains("دون اتصال"))
    }

    @Test
    fun travelQuestionUsesOfflineTravelData() = runBlocking {
        val reply = repository.askReply("أنا مسافر، ماذا أقول؟")
        val travel = HisnAlMuslimData.items.first { it.id == 300242 }
        assertTrue(reply.text.contains(travel.text))
        assertTrue(reply.text.contains(travel.source))
        assertTrue(reply.recordings.all { it.text == travel.text && RecordedAzkar.contains(it) })
        if (reply.recordings.isEmpty()) assertTrue(reply.text.contains("للقراءة فقط"))
    }

    @Test
    fun sleepQuestionPrioritizesSpecificPhrase() = runBlocking {
        val answer = repository.ask("ماذا أقول قبل النوم؟")
        if (RecordedAzkar.forCategory("sleep").isEmpty()) {
            assertTrue(answer.contains("لم أجد تطابقًا"))
        } else {
            assertTrue(answer.contains("أذكار النوم"))
            assertTrue(answer.contains("المصدر:"))
        }
    }

    @Test
    fun colloquialWorryUsesRecordedTopic() = runBlocking {
        val answer = repository.askReply("أنا متوتر")
        assertTrue(answer.recordings.all(RecordedAzkar::contains))
        if (RecordedAzkar.available("worry")) assertTrue(answer.recordings.isNotEmpty())
    }

    @Test
    fun unknownQuestionDoesNotPretendToContactGemini() = runBlocking {
        val answer = repository.ask("أريد معلومات عن كوكب زحل")
        assertTrue(answer.contains("قاعدة الأذكار المحلية"))
        assertTrue(!answer.contains("Gemini"))
    }

    @Test
    fun assistantReplyCarriesExactRecordedItemsRatherThanFormattedText() = runBlocking {
        val reply = repository.askReply("ما أذكار الصباح؟")
        assertTrue(reply.recordings.isNotEmpty())
        assertTrue(reply.recordings.all(RecordedAzkar::contains))
        assertTrue(reply.recordings.all { reply.text.contains(it.text) })
        assertTrue(RecordedAzkar.fromSavedReply(reply.text).map { it.text }.toSet() ==
            reply.recordings.map { it.text }.toSet())
    }

    @Test
    fun unavailableMosqueGivesNoPlaybackOrSaveItems() = runBlocking {
        val reply = repository.askReply("ما أذكار المسجد؟")
        if (!RecordedAzkar.available("mosque")) {
            assertTrue(reply.recordings.isEmpty())
            assertTrue(reply.text.contains("لم أجد تطابقًا"))
        }
    }
}
