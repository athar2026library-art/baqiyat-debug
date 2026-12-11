package com.example

import com.example.ui.ReminderClock
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.*
import org.junit.Test

class ReminderClockTest {
    private fun time(day: Int, hour: Int, minute: Int): Calendar =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, Calendar.DECEMBER, day, hour, minute, 0)
        }

    @Test fun delayedReminderIsNotLost() {
        assertTrue(ReminderClock.isDue(10 * 60, "07:00"))
        assertFalse(ReminderClock.isDue(6 * 60 + 59, "07:00"))
        assertFalse(ReminderClock.isDue(500, "27:00"))
    }

    @Test fun nextReminderUsesTomorrowAfterTarget() {
        assertEquals(time(12, 7, 0).timeInMillis, ReminderClock.next(time(11, 9, 0), "07:00", false))
    }

    @Test fun fridayOnlyDoesNotScheduleSaturday() {
        assertEquals(time(18, 9, 0).timeInMillis, ReminderClock.next(time(11, 10, 0), "09:00", true))
    }
}
