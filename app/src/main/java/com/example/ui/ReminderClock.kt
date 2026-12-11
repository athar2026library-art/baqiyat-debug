package com.example.ui

import java.util.Calendar

object ReminderClock {
    private fun minutes(time: String): Int? {
        val parts = time.split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return if (h in 0..23 && m in 0..59) h * 60 + m else null
    }

    // Late background execution must not silently discard today's reminder.
    fun isDue(currentMinutes: Int, time: String): Boolean =
        minutes(time)?.let { currentMinutes >= it } ?: false

    fun next(now: Calendar, time: String, fridayOnly: Boolean): Long? {
        val target = minutes(time) ?: return null
        val next = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, target / 60)
            set(Calendar.MINUTE, target % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        while (next.timeInMillis <= now.timeInMillis ||
            (fridayOnly && next.get(Calendar.DAY_OF_WEEK) != Calendar.FRIDAY)) {
            next.add(Calendar.DAY_OF_YEAR, 1)
        }
        return next.timeInMillis
    }
}
