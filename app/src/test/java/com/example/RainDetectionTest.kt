package com.example

import com.example.ui.RainArea
import com.example.ui.RainDetection
import org.junit.Assert.*
import org.junit.Test

class RainDetectionTest {
    @Test fun checksLiquidPrecipitation() {
        assertFalse(RainDetection.wet(0.0, 0.0))
        assertFalse(RainDetection.wet(0.01, 0.0))
        assertTrue(RainDetection.wet(0.1, 0.0))
        assertTrue(RainDetection.wet(0.0, 0.2))
        assertFalse(RainDetection.wet(-1.0, 2.0))
        assertFalse(RainDetection.wet(Double.NaN, 0.5))
    }
    @Test fun sendsOnlyOnWetTransition() {
        assertTrue(RainDetection.shouldNotify(false, true))
        assertFalse(RainDetection.shouldNotify(true, true))
        assertFalse(RainDetection.shouldNotify(true, false))
        assertFalse(RainDetection.shouldNotify(false, false))
    }
    @Test fun rejectsInvalidCoordinates() {
        assertTrue(RainArea("مدينة", 33.5, 36.3).valid())
        assertFalse(RainArea("مدينة", 99.0, 36.0).valid())
        assertFalse(RainArea("مدينة", 33.0, Double.NaN).valid())
        assertFalse(RainArea("", 33.0, 36.0).valid())
    }
}
