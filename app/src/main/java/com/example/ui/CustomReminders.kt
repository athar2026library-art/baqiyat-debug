package com.example.ui

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/** A daily clock time or an interval, in local device time. nextAt is a persisted delivery deadline. */
data class CustomReminder(
    val id: Int,
    val text: String,
    val intervalMinutes: Int,
    val time: String,
    val enabled: Boolean,
    val sound: String,
    val nextAt: Long
) {
    fun next(now: Long): Long = if (intervalMinutes > 0) now + intervalMinutes * 60_000L
    else ReminderClock.next(Calendar.getInstance().apply { timeInMillis = now }, time, false)
        ?: now + 86_400_000L
}

object CustomReminders {
    const val TONE = "tone"
    const val SILENT = "silent"
    const val SPOKEN = "spoken"
    private const val PREFS = "custom_reminders"
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Synchronized fun list(context: Context): List<CustomReminder> = runCatching {
        val array = JSONArray(prefs(context).getString("items", "[]"))
        (0 until array.length()).mapNotNull { i ->
            runCatching {
                val o = array.getJSONObject(i)
                CustomReminder(o.getInt("id"), o.getString("text"), o.getInt("interval"),
                    o.getString("time"), o.getBoolean("enabled"), o.getString("sound"), o.getLong("next"))
            }.getOrNull()
        }
    }.getOrDefault(emptyList())

    private fun write(context: Context, items: List<CustomReminder>) {
        val array = JSONArray()
        items.forEach { r -> array.put(JSONObject().put("id", r.id).put("text", r.text)
            .put("interval", r.intervalMinutes).put("time", r.time).put("enabled", r.enabled)
            .put("sound", r.sound).put("next", r.nextAt)) }
        prefs(context).edit().putString("items", array.toString()).commit()
    }

    @Synchronized fun save(context: Context, id: Int?, text: String, interval: Int, time: String, sound: String) {
        require(text.isNotBlank() && text.length <= 180)
        require(interval == 0 || interval in 10..1440)
        require(ReminderClock.next(Calendar.getInstance(), time, false) != null)
        require(sound in setOf(TONE, SILENT, SPOKEN))
        val items = list(context)
        val old = items.firstOrNull { it.id == id }
        if (old == null && items.size >= 30) return
        val newId = old?.id ?: (prefs(context).getInt("last_id", 2000) + 1).also {
            prefs(context).edit().putInt("last_id", it).commit()
        }
        val reminder = CustomReminder(newId, text.trim(), interval, time, old?.enabled ?: true, sound, 0)
        write(context, items.filterNot { it.id == newId } + reminder.copy(nextAt = reminder.next(System.currentTimeMillis())))
        ReminderScheduler.refresh(context)
    }

    @Synchronized fun setEnabled(context: Context, id: Int, enabled: Boolean) {
        write(context, list(context).map { if (it.id == id) it.copy(enabled = enabled, nextAt = it.next(System.currentTimeMillis())) else it })
        if (!enabled) androidx.core.app.NotificationManagerCompat.from(context).cancel(id)
        ReminderScheduler.refresh(context)
    }
    @Synchronized fun delete(context: Context, id: Int) {
        write(context, list(context).filterNot { it.id == id })
        androidx.core.app.NotificationManagerCompat.from(context).cancel(id)
        ReminderScheduler.refresh(context)
    }

    /** At most one delivery after a missed interval; no flood after reboot or Doze. */
    @Synchronized fun claim(context: Context, id: Int, now: Long): CustomReminder? {
        val items = list(context)
        val due = items.firstOrNull { it.id == id && it.enabled && it.nextAt <= now } ?: return null
        write(context, items.map { if (it.id == id) it.copy(nextAt = it.next(now)) else it })
        return due
    }

    @Synchronized fun snooze(context: Context, id: Int, minutes: Int) {
        if (minutes !in setOf(10, 30, 60) || (id !in 1001..1004 && list(context).none { it.id == id && it.enabled })) return
        val until = System.currentTimeMillis() + minutes * 60_000L
        if (id in 1001..1004) prefs(context).edit().putLong("snooze_$id", until).commit()
        else write(context, list(context).map { if (it.id == id && it.enabled) it.copy(nextAt = until) else it })
        androidx.core.app.NotificationManagerCompat.from(context).cancel(id)
        ReminderScheduler.refresh(context)
    }

    @Synchronized fun snoozeAt(context: Context, id: Int): Long = prefs(context).getLong("snooze_$id", 0)
    @Synchronized fun claimSnooze(context: Context, id: Int, now: Long): Boolean {
        val due = snoozeAt(context, id)
        if (due <= 0 || due > now) return false
        clearSnooze(context, id)
        return true
    }
    @Synchronized fun clearSnooze(context: Context, id: Int) {
        prefs(context).edit().remove("snooze_$id").commit()
    }
    /** Preserve interval deadlines across time-zone changes; recompute wall-clock reminders. */
    @Synchronized fun resetDailyTimes(context: Context) {
        val now = System.currentTimeMillis()
        write(context, list(context).map { if (it.intervalMinutes == 0) it.copy(nextAt = it.next(now)) else it })
    }
}
