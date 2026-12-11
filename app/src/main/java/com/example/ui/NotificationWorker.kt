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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Local reminders driven by per-category settings and deduplicated for each date. */
class NotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = SettingsRepository(applicationContext.dataStore)
        val enabled = settings.notificationsEnabledFlow.first()

        val now = Calendar.getInstance()
        val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val isFriday = now.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY

        val reminders = listOf(
            Reminder(
                category = "sabah",
                enabled = settings.remindSabahFlow.first(),
                time = settings.reminderSabahTimeFlow.first(),
                title = "🌤️ أذكار الصباح",
                body = "حان وقت أذكار الصباح. ابدأ يومك بذكر الله.",
                notificationId = 1001
            ),
            Reminder(
                category = "masaa",
                enabled = settings.remindMasaaFlow.first(),
                time = settings.reminderMasaaTimeFlow.first(),
                title = "🌙 أذكار المساء",
                body = "حان وقت أذكار المساء. اختم يومك بذكر الله.",
                notificationId = 1002
            ),
            Reminder(
                category = "sleep",
                enabled = settings.remindSleepFlow.first(),
                time = settings.reminderSleepTimeFlow.first(),
                title = "🌙 أذكار ما قبل النوم",
                body = "اختم يومك بذكر الله قبل النوم.",
                notificationId = 1003
            ),
            Reminder(
                category = "friday",
                enabled = settings.remindFridayFlow.first(),
                time = settings.reminderFridayTimeFlow.first(),
                title = "🕌 تذكير الجمعة",
                body = "تذكّر الإكثار من الصلاة على النبي ﷺ يوم الجمعة.",
                notificationId = 1004
            )
        ).filter { it.category == "friday" || RecordedAzkar.forCategory(it.category).isNotEmpty() }

        // Schedule the next wall-clock reminder independently of the 15-minute fallback worker.
        ReminderScheduler.schedule(applicationContext, if (enabled) reminders.filter { it.enabled }
            .map { ReminderClock.next(now, it.time, it.category == "friday") }
            .filterNotNull().minOrNull() else null)
        if (!enabled || !canNotify(applicationContext)) return Result.success()

        for (reminder in reminders) {
            if (!reminder.enabled || (reminder.category == "friday" && !isFriday) || !ReminderClock.isDue(currentMinutes, reminder.time)) continue
            if (settings.claimReminderForDate(reminder.category, today)) {
                if (!showNotification(applicationContext, reminder.title, reminder.body, reminder.notificationId)) {
                    settings.releaseReminderForDate(reminder.category, today)
                }
            }
        }
        return Result.success()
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
        const val CHANNEL_ID = "azkar_reminders"

        fun canNotify(context: Context): Boolean {
            ensureChannel(context)
            return NotificationManagerCompat.from(context).areNotificationsEnabled() &&
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                    context.getSystemService(NotificationManager::class.java)
                        .getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE)
        }

        fun showNotification(context: Context, title: String, body: String, notificationId: Int): Boolean {
            if (!canNotify(context)) return false
            val intent = PendingIntent.getActivity(
                context, notificationId, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_azkar)
                .setContentTitle(title).setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(intent).setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT).build()
            return try {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
                true
            } catch (_: SecurityException) { false }
        }

        private fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(CHANNEL_ID, "تذكيرات الأذكار", NotificationManager.IMPORTANCE_DEFAULT)
                channel.description = "تذكيرات قابلة للتخصيص للصباح والمساء والنوم والجمعة"
                context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
            }
        }
    }
}

/** A local alarm wakes the reminder check; periodic work remains a fallback. */
object ReminderScheduler {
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
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMillis, pending)
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.refresh(context)
    }
}
