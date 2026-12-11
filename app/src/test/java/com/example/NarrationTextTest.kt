package com.example

import com.example.ui.NarrationText
import org.junit.Assert.*
import org.junit.Test

class NarrationTextTest {
    @Test fun diacriticsAndLetterFormsAreRetained() {
        val text = NarrationText.prepare("  حَمْدٌ، عِلْمٌ؛ قُرْآنٌ ")
        assertTrue(text.contains("حَمْدٌ"))
        assertTrue(text.contains("عِلْمٌ"))
        assertTrue(text.contains("قُرْآنٌ"))
        assertFalse(text.contains("  "))
    }
    @Test fun bundledKeyMatchesGeneratorAndPreservesVowels() {
        assertEquals("e48054134b0472edb3dc922d936a7dd929c912c9792eaa0528640aeaa6220fc8",
            NarrationText.bundledKey(NarrationText.PREVIEW))
        assertNotEquals(NarrationText.bundledKey("عَلِمَ"), NarrationText.bundledKey("عُلِمَ"))
    }
    @Test fun differentlyVocalizedWordsDoNotShareCache() {
        assertNotEquals(NarrationText.cacheKey(NarrationText.prepare("عَلِمَ")),
            NarrationText.cacheKey(NarrationText.prepare("عُلِمَ")))
        assertEquals(NarrationText.cacheKey(NarrationText.prepare("  عِلْمٌ ")),
            NarrationText.cacheKey(NarrationText.prepare("عِلْمٌ")))
    }
}
