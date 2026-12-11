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
    @Test fun differentlyVocalizedWordsDoNotShareCache() {
        assertNotEquals(NarrationText.cacheKey(NarrationText.prepare("عَلِمَ")),
            NarrationText.cacheKey(NarrationText.prepare("عُلِمَ")))
        assertEquals(NarrationText.cacheKey(NarrationText.prepare("  عِلْمٌ ")),
            NarrationText.cacheKey(NarrationText.prepare("عِلْمٌ")))
    }
}
