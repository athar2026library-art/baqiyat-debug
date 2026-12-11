package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.TimeMode
import com.example.ui.theme.paletteFor
import org.junit.Assert.assertTrue
import org.junit.Test

class SakinaPaletteTest {
    private fun contrast(a: Color, b: Color): Float {
        val x = a.luminance()
        val y = b.luminance()
        return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
    }

    @Test fun baseReadability() {
        for (mode in TimeMode.entries) {
            val p = paletteFor(mode)
            assertTrue("$mode body", contrast(p.ink, p.background) >= 4.5f)
            assertTrue("$mode muted", contrast(p.muted, p.background) >= 4.5f)
            assertTrue("$mode primary", contrast(p.onPrimary, p.primary) >= 4.5f)
            assertTrue("$mode button start", contrast(p.onButton, p.buttonFrom) >= 4.5f)
            assertTrue("$mode button end", contrast(p.onButton, p.buttonTo) >= 4.5f)
        }
    }
}
