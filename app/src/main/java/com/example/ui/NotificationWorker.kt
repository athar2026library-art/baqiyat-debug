package com.example.ui

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.baqiyat.azkar.R
import com.example.data.SettingsRepository
import com.example.data.RecordedAzkar
import com.example.data.dataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Local reminders driven by per-category settings and deduplicated for each date. */
class NotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = deliveryMutex.withLock {
        val settings = SettingsRepository(applicationContext.dataStore)
        val enabled = settings.notificationsEnabledFlow.first()

        val now = Calendar.getInstance()
        val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val isFriday = now.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY

        val progress = com.example.data.ProgressRepository.getInstance(applicationContext).getTodayProgressSync(today)
        val reminders = listOf(
            Reminder(
                category = "sabah",
                enabled = settings.remindSabahFlow.first(),
                time = settings.reminderSabahTimeFlow.first(),
                title = "صباحٌ مطمئن",
                body = "خذ لحظات هادئة مع أذكار الصباح. ابدأ وردك عندما يناسبك.",
                notificationId = 1001
            ),
            Reminder(
                category = "masaa",
                enabled = settings.remindMasaaFlow.first(),
                time = settings.reminderMasaaTimeFlow.first(),
                title = "مساؤك ذكر وسكينة",
                body = "تذكير لطيف بأذكار المساء. يمكنك المتابعة الآن أو التأجيل.",
                notificationId = 1002
            ),
            Reminder(
                category = "sleep",
                enabled = settings.remindSleepFlow.first(),
                time = settings.reminderSleepTimeFlow.first(),
                title = "لحظات قبل النوم",
                body = "اختم يومك بأذكار النوم على مهل.",
                notificationId = 1003
            ),
            Reminder(
                category = "friday",
                enabled = settings.remindFridayFlow.first(),
                time = settings.reminderFridayTimeFlow.first(),
                title = "تذكير الجمعة",
                body = "تذكّر الإكثار من الصلاة على النبي ﷺ يوم الجمعة.",
                notificationId = 1004
            )
        ).filter { it.category == "friday" || RecordedAzkar.forCategory(it.category).isNotEmpty() }

        val millis = now.timeInMillis
        if (!enabled) {
            ReminderScheduler.schedule(applicationContext, null)
            return@withLock Result.success()
        }
        val candidates = mutableListOf<Long>()
        for (reminder in reminders) {
            if (!reminder.enabled) {
                CustomReminders.clearSnooze(applicationContext, reminder.notificationId)
                continue
            }
            ReminderClock.next(now, reminder.time, reminder.category == "friday")?.let(candidates::add)
            val completed = when (reminder.category) {
                "sabah" -> progress?.completedSabah == true
                "masaa" -> progress?.completedMasaa == true
                "sleep" -> progress?.completedSleep == true
                else -> false
            }
            if (completed) {
                CustomReminders.clearSnooze(applicationContext, reminder.notificationId)
                NotificationManagerCompat.from(applicationContext).cancel(reminder.notificationId)
                continue
            }
            val snooze = CustomReminders.snoozeAt(applicationContext, reminder.notificationId)
            if (snooze > millis) { candidates.add(snooze); continue }
            if (!canNotify(applicationContext)) continue
            if (snooze > 0 && CustomReminders.claimSnooze(applicationContext, reminder.notificationId, millis)) {
                if (showNotification(applicationContext, reminder.title, reminder.body, reminder.notificationId, snoozable = true)) {
                    settings.claimReminderForDate(reminder.category, today)
                }
                continue
            }
            if ((reminder.category == "friday" && !isFriday) || !ReminderClock.isDue(currentMinutes, reminder.time)) continue
            if (settings.claimReminderForDate(reminder.category, today)) {
                if (!showNotification(applicationContext, reminder.title, reminder.body, reminder.notificationId, snoozable = true)) {
                    settings.releaseReminderForDate(reminder.category, today)
                }
            }
        }
        val spoken = mutableListOf<String>()
        for (reminder in CustomReminders.list(applicationContext).filter { it.enabled }) {
            if (reminder.nextAt > millis) continue
            val claimed = CustomReminders.claim(applicationContext, reminder.id, millis) ?: continue
            val channel = if (claimed.sound == CustomReminders.SILENT) SILENT_CHANNEL else SOUND_CHANNEL
            if (showNotification(applicationContext, "تذكير شخصي", claimed.text, claimed.id,
                    snoozable = true, channelId = channel) && claimed.sound == CustomReminders.SPOKEN) {
                spoken.add(claimed.text)
            }
        }
        candidates.addAll(CustomReminders.list(applicationContext).filter { it.enabled && it.nextAt > millis }.map { it.nextAt })
        ReminderScheduler.schedule(applicationContext, candidates.minOrNull())
        // Limit background audio to one announcement per wakeup; other reminders retain their notification tone.
        spoken.firstOrNull()?.let { ReminderVoice.speak(applicationContext, it) }
        return@withLock Result.success()
    }

    private data class Reminder(
        val category: String,
        val enabled: Boolean,
        val time: String,
        val title: String,
        val body: String,
        val notificationId: Int
    )

    companion object {
        private val deliveryMutex = Mutex()
        const val CHANNEL_ID = "azkar_reminders"
        const val SOUND_CHANNEL = "custom_reminder_sound"
        const val SILENT_CHANNEL = "custom_reminder_silent"

        fun canNotify(context: Context, channelId: String = CHANNEL_ID): Boolean {
            ensureChannel(context)
            return NotificationManagerCompat.from(context).areNotificationsEnabled() &&
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                    context.getSystemService(NotificationManager::class.java)
                        .getNotificationChannel(channelId)?.importance != NotificationManager.IMPORTANCE_NONE)
        }

        fun showNotification(context: Context, title: String, body: String, notificationId: Int,
            snoozable: Boolean = false, channelId: String = CHANNEL_ID): Boolean {
            if (!canNotify(context, channelId)) return false
            val intent = PendingIntent.getActivity(
                context, notificationId, Intent(context, MainActivity::class.java).apply {
                    if (snoozable) {
                        putExtra("open_reminder_id", notificationId)
                        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_azkar)
                .setContentTitle(title).setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(intent).setAutoCancel(true)
                .setPriority(if (channelId == SILENT_CHANNEL) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_DEFAULT)
                .setDefaults(if (channelId == SILENT_CHANNEL) 0 else NotificationCompat.DEFAULT_SOUND)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            if (snoozable) {
                builder.addAction(0, if (notificationId in 1001..1003) "ابدأ الذكر" else "فتح", intent)
                for (minutes in listOf(10, 30)) {
                    val action = Intent(context, ReminderReceiver::class.java).apply {
                        this.action = "com.example.SNOOZE"
                        putExtra("reminder_id", notificationId)
                        putExtra("minutes", minutes)
                        data = android.net.Uri.parse("baqiyat://snooze/$notificationId/$minutes")
                    }
                    val pending = PendingIntent.getBroadcast(context, notificationId, action, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                    builder.addAction(0, "أجّل $minutes د", pending)
                }
            }
            val notification = builder.build()
            return try {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
                true
            } catch (_: SecurityException) { false }
        }

        private fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(CHANNEL_ID, "تذكيرات الأذكار", NotificationManager.IMPORTANCE_DEFAULT)
                channel.description = "تذكيرات قابلة للتخصيص للصباح والمساء والنوم والجمعة"
                val manager = context.getSystemService(NotificationManager::class.java)
                manager.createNotificationChannel(channel)
                manager.createNotificationChannel(NotificationChannel(SOUND_CHANNEL, "المنبهات الشخصية", NotificationManager.IMPORTANCE_DEFAULT))
                manager.createNotificationChannel(NotificationChannel(SILENT_CHANNEL, "التذكيرات الصامتة", NotificationManager.IMPORTANCE_LOW).apply { setSound(null, null); enableVibration(false) })
            }
        }
    }
}

/** A local alarm wakes the reminder check; periodic work remains a fallback. */
object ReminderScheduler {
    fun canScheduleExact(context: Context): Boolean = Build.VERSION.SDK_INT < 31 ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun refresh(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            "AzkarReminderRefresh", ExistingWorkPolicy.APPEND_OR_REPLACE,
            OneTimeWorkRequestBuilder<NotificationWorker>().build()
        )
    }

    fun schedule(context: Context, nextMillis: Long?) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val pending = PendingIntent.getBroadcast(context, 1000,
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        manager.cancel(pending)
        if (nextMillis != null) {
            try {
                if (canScheduleExact(context)) manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMillis, pending)
                else manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMillis, pending)
            } catch (_: SecurityException) {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMillis, pending)
            }
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "com.example.SNOOZE") {
            CustomReminders.snooze(context, intent.getIntExtra("reminder_id", -1), intent.getIntExtra("minutes", 0))
            return
        }
        if (intent.action == Intent.ACTION_TIME_CHANGED || intent.action == Intent.ACTION_TIMEZONE_CHANGED) {
            CustomReminders.resetDailyTimes(context)
        }
        ReminderScheduler.refresh(context)
    }
}
