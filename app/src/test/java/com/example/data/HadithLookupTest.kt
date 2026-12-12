package com.example.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class HadithLookupTest {
    private val phrase = "إنما الأعمال بالنيات"
    private fun evidence(text: String = phrase, grade: String = "صحيح") =
        HadithEvidence(text, "عمر بن الخطاب", "البخاري", "صحيح البخاري", "1", grade, false)

    @Test fun parserRetainsSourceAndNegativeJudgment() {
        val html = """
            <div class="hadith">1 - إِنَّمَا الأعمالُ بالنيات ...</div>
            <div class="hadith-info"><span>الراوي:</span> عمر بن الخطاب
              <span>المحدث:</span> البخاري <span>المصدر:</span> صحيح البخاري
              <span>الصفحة أو الرقم:</span> 1 <span>خلاصة حكم المحدث:</span> ليس بصحيح</div>
            <div class="hadith">2 - نص دون مصدر</div>
        """.trimIndent()
        val result = parseDorarHtml(html).single()
        assertEquals("ليس بصحيح", result.grade)
        assertEquals("صحيح البخاري", result.book)
        assertEquals("البخاري", result.scholar)
        assertEquals("1", result.number)
        assertTrue(result.excerpt)
        assertTrue(result.shareText().contains("ليس بصحيح"))
    }

    @Test fun matchingRejectsSimilarUnrelatedAndOmittedText() {
        assertTrue(evidenceForPhrase(phrase, listOf(evidence("الأعمال تكون بالنيات"))).isEmpty())
        assertTrue(evidenceForPhrase(phrase, listOf(evidence("إنما الأعمال ... بالنيات"))).isEmpty())
        assertTrue(evidenceForPhrase("الأعمال بالنيّات", listOf(evidence())).isNotEmpty())
    }

    @Test fun verificationUsesOriginalPhraseAndExactJudgments() = runBlocking {
        var query = ""
        val repository = AiRepository(hadithLookup = HadithLookup {
            query = it
            listOf(evidence(grade = "ليس بصحيح"), evidence(grade = "صحيح"))
        })
        val reply = repository.askReply("ما صحة حديث «$phrase»؟")
        assertEquals(phrase, query)
        assertEquals(listOf("صحيح", "ليس بصحيح"), reply.evidence.map { it.grade })
        assertTrue(reply.recordings.isEmpty())
        assertTrue(reply.sourceUrl!!.startsWith("https://dorar.net/"))
    }

    @Test fun localAndUnrelatedRequestsAvoidNetwork() = runBlocking {
        var calls = 0
        val repository = AiRepository(hadithLookup = HadithLookup { calls++; emptyList() })
        assertTrue(repository.askReply("أذكار الصباح").recordings.isNotEmpty())
        repository.askReply("أريد معلومات عن كوكب زحل")
        repository.askReply("ما صحة حديث")
        assertEquals(0, calls)
    }

    @Test fun missingResultAndFailureDoNotStateAFalseRuling() = runBlocking {
        val noMatch = AiRepository(hadithLookup = HadithLookup { listOf(evidence("ذكر آخر مختلف")) })
            .askReply("هل ورد $phrase؟")
        assertTrue(noMatch.evidence.isEmpty())
        assertTrue(noMatch.text.contains("لا يعني"))
        val failure = AiRepository(hadithLookup = HadithLookup { throw IOException() })
            .askReply("ما صحة حديث $phrase؟")
        assertTrue(failure.evidence.isEmpty())
        assertTrue(failure.text.contains("لم يتم التحقق"))
    }

    @Test fun noPersonalIdentifiersAreSent() = runBlocking {
        var called = false
        val repository = AiRepository(hadithLookup = HadithLookup { called = true; emptyList() })
        repository.askReply("ما صحة حديث test@example.com")
        repository.askReply("هل ورد 123456789 في السنة")
        assertFalse(called)
    }
}
