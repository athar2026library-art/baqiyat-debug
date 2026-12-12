package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.data.ProgressRepository
import com.example.data.RecordedAzkar
import com.example.ui.screens.hijriDateLabel
import kotlinx.coroutines.flow.first
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lightweight Glance widget – reads Room once and shows today's progress.
 * Designed for low battery / fast update (no continuous work).
 */
class BaqiyatGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val summary = withContext(Dispatchers.IO) {
            loadTodaySummary(context)
        }

        provideContent {
            GlanceTheme {
                WidgetContent(summary)
            }
        }
    }

    private suspend fun loadTodaySummary(context: Context): WidgetSummary {
        return try {
            val repo = ProgressRepository.getInstance(context)
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val progress = repo.getTodayProgressSync(date)
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -6)
            val firstDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
            val week = repo.getRecentProgress().first().filter { it.date in firstDate..date }
            val daily = listOf("sabah" to (progress?.completedSabah == true), "masaa" to (progress?.completedMasaa == true), "sleep" to (progress?.completedSleep == true))
                .filter { RecordedAzkar.available(it.first) }
            WidgetSummary(
                completed = daily.count { it.second },
                total = daily.size,
                weekDays = week.count { it.completedSabah || it.completedMasaa || it.completedSleep || it.totalTasbeeh > 0 },
                sabahDone = progress?.completedSabah == true,
                masaaDone = progress?.completedMasaa == true,
                tasbeeh = progress?.totalTasbeeh ?: 0
            )
        } catch (_: Exception) {
            WidgetSummary()
        }
    }
}

data class WidgetSummary(
    val completed: Int = 0,
    val total: Int = 0,
    val weekDays: Int = 0,
    val sabahDone: Boolean = false,
    val masaaDone: Boolean = false,
    val tasbeeh: Int = 0
)

@Composable
private fun WidgetContent(summary: WidgetSummary) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.background)
            .padding(16.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "الباقيات",
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = GlanceTheme.colors.primary
            )
        )
        Text(
            text = hijriDateLabel(),
            style = TextStyle(fontSize = 14.sp, color = GlanceTheme.colors.primary)
        )
        Text(
            text = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("ar")).format(Date()),
            style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant)
        )
        Spacer(GlanceModifier.height(6.dp))
        Text(
            text = "ورد اليوم: ${summary.completed} من ${summary.total} · ${summary.tasbeeh} ذكرًا",
            style = TextStyle(fontSize = 13.sp, color = GlanceTheme.colors.onSurface)
        )
        Text(
            text = "آخر أسبوع: ${summary.weekDays} من 7 أيام",
            style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant)
        )

    }
}

class BaqiyatGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BaqiyatGlanceWidget()
}
