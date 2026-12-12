package com.example.data

import com.example.ui.NarrationText
import org.junit.Assert.*
import org.junit.Test

class RecordedAzkarTest {
    @Test fun onlyApprovedExactTextIsVisible() {
        val visible = RecordedAzkar.all()
        assertTrue(visible.isNotEmpty())
        assertTrue(visible.size < AzkarData.all().size)
        assertTrue(RecordedKeys.hashes.containsAll(visible.map { NarrationText.bundledKey(it.text) }))
        for (category in CategoryDefaults.builtIn) {
            val entries = RecordedAzkar.forCategory(category.id)
            assertEquals(entries.isNotEmpty(), RecordedAzkar.categories.any { it.id == category.id })
            assertTrue(entries.all(RecordedAzkar::contains))
        }
        assertTrue(RecordedAzkar.search("اللهم").all(RecordedAzkar::contains))
        assertTrue(RecordedAzkar.byIds(AzkarData.all().map { it.id }.toSet()).all(RecordedAzkar::contains))
    }

    @Test fun savedAndLegacyWirdDataCannotExposeUnrecordedItems() {
        val recorded = RecordedAzkar.all().first()
        val missing = AzkarData.all().first { !RecordedAzkar.contains(it) }
        val mixed = "1. ${recorded.text}\nالمصدر: ${recorded.source}\n2. ${missing.text}"
        assertEquals(listOf(recorded.text), RecordedAzkar.fromSavedReply(mixed).map { it.text })
        assertTrue(RecordedAzkar.fromSavedReply("جزء من ${recorded.text}").isEmpty())
        assertTrue(RecordedAzkar.fromSavedReply("1. ${missing.text}").isEmpty())
        assertEquals(listOf(recorded.id), RecordedAzkar.resolveWird(CustomWird("id", "قديم", listOf(missing.id, recorded.id))).map { it.id })
        assertNull(RecordedAzkar.byId(missing.id))
    }

    @Test fun removedCategoriesStayHiddenAcrossEntryPoints() {
        for (category in listOf("food", "clothing", "hisn_002", "hisn_070")) {
            assertTrue(RecordedAzkar.forCategory(category).isEmpty())
            assertFalse(RecordedAzkar.categories.any { it.id == category })
        }
        assertTrue(RecordedAzkar.all().none { it.category in setOf("food", "clothing", "hisn_002", "hisn_070") })
    }

    @Test fun topicSearchIncludesRecordedBookChapters() {
        val available = RecordedAzkar.forCategory("sabah")
        assertTrue(available.isNotEmpty())
        assertTrue(available.all { item -> RecordedAzkar.search("الصباح").any { it.id == item.id } })
    }
}
