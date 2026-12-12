package com.example

import com.example.ui.CustomReminder
import com.example.ui.CustomReminders
import java.util.Calendar
import org.junit.Assert.*
import org.junit.Test

class CustomReminderTest {
    @Test fun intervalSchedulesFromActualDeliveryWithoutBacklog() {
        val reminder = CustomReminder(2001, "صل على محمد", 10, "07:00", true, CustomReminders.TONE, 1000)
        assertEquals(601000L, reminder.next(1000L))
        assertEquals(1600000L, reminder.next(1000000L))
    }

    @Test fun dailyScheduleKeepsChosenLocalTime() {
        val now = Calendar.getInstance().apply { clear(); set(2026, Calendar.DECEMBER, 11, 18, 30) }
        val reminder = CustomReminder(2001, "ذكر", 0, "07:20", true, CustomReminders.SILENT, 0)
        val next = Calendar.getInstance().apply { timeInMillis = reminder.next(now.timeInMillis) }
        assertEquals(12, next.get(Calendar.DAY_OF_MONTH))
        assertEquals(7, next.get(Calendar.HOUR_OF_DAY))
        assertEquals(20, next.get(Calendar.MINUTE))
    }
}
