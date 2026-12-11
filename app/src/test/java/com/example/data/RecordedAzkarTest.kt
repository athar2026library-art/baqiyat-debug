package com.example.data

import com.example.ui.NarrationText
import org.junit.Assert.*
import org.junit.Test

class RecordedAzkarTest {
    @Test fun onlyApprovedExactTextIsVisible() {
        val visible = RecordedAzkar.all()
        assertTrue(visible.isNotEmpty())
        assertTrue(visible.size < AzkarData.all().size)
        assertEquals(RecordedKeys.hashes, visible.map { NarrationText.bundledKey(it.text) }.toSet())
        for (category in CategoryDefaults.builtIn) {
            val entries = RecordedAzkar.forCategory(category.id)
            assertEquals(entries.isNotEmpty(), RecordedAzkar.categories.any { it.id == category.id })
            assertTrue(entries.all(RecordedAzkar::contains))
        }
        assertTrue(RecordedAzkar.search("اللهم").all(RecordedAzkar::contains))
        assertTrue(RecordedAzkar.byIds(AzkarData.all().map { it.id }.toSet()).all(RecordedAzkar::contains))
    }
}
