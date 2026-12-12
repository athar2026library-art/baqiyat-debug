package com.example.ui.screens

import android.icu.util.IslamicCalendar
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import java.util.Calendar
import com.example.ui.ReminderClock
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AzkarData
import com.example.data.RecordedAzkar
import com.example.ui.AppViewModel
import com.example.ui.categoryIcon
import com.example.ui.components.BaqiyatButton
import com.example.ui.components.BaqiyatChip
import com.example.ui.components.GlassCard
import com.example.ui.components.ProgressRing
import com.example.ui.theme.Baqiyat
import com.example.ui.theme.ZekrTextStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: AppViewModel,
    onNavigateToAzkar: (String) -> Unit,
    onNavigateToSearch: () -> Unit = {},
    onNavigateToTasbih: () -> Unit = {},
    onNavigateToAssistant: () -> Unit = {},
    onNavigateToJourney: () -> Unit = {},
    onNavigateToFavorites: () -> Unit = {},
    onNavigateToReminders: () -> Unit = {}
) {
    val lastReadCategory by viewModel.lastReadCategory.collectAsStateWithLifecycle()
    val lastReadIndex by viewModel.lastReadIndex.collectAsStateWithLifecycle()
    val lastReadRemaining by viewModel.lastReadRemaining.collectAsStateWithLifecycle()
    val recentProgress by viewModel.recentProgress.collectAsStateWithLifecycle()
    val todayProgress by viewModel.todayProgress.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val activeItems = remember(lastReadCategory) { RecordedAzkar.forCategory(lastReadCategory) }
    val categorySize = activeItems.size
    val isWirdActive = lastReadCategory.isNotEmpty() && lastReadIndex in activeItems.indices
    val now by produceState(System.currentTimeMillis()) {
        while (true) { value = System.currentTimeMillis(); delay(30_000L) }
    }
    val gregorian = remember(now) {
        SimpleDateFormat("EEEE، d MMMM yyyy", Locale.forLanguageTag("ar")).format(Date(now))
    }
    val hijri = remember(now) { hijriDateLabel(now) }
    val sabahDone = todayProgress?.completedSabah == true
    val masaaDone = todayProgress?.completedMasaa == true
    val sleepDone = todayProgress?.completedSleep == true
    val remindSabah by viewModel.remindSabah.collectAsStateWithLifecycle()
    val remindMasaa by viewModel.remindMasaa.collectAsStateWithLifecycle()
    val remindSleep by viewModel.remindSleep.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val sabahTime by viewModel.reminderSabahTime.collectAsStateWithLifecycle()
    val masaaTime by viewModel.reminderMasaaTime.collectAsStateWithLifecycle()
    val sleepTime by viewModel.reminderSleepTime.collectAsStateWithLifecycle()
    val daily = listOf(
        Triple("sabah", "الصباح", sabahDone),
        Triple("masaa", "المساء", masaaDone),
        Triple("sleep", "النوم", sleepDone)
    ).filter { RecordedAzkar.available(it.first) }
    val doneCount = daily.count { it.third }
    val calendar = Calendar.getInstance().apply { timeInMillis = now }
    val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val weekDates = (0..6).map { offset ->
        todayDate.format((calendar.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }.time)
    }.toSet()
    val weekProgress = recentProgress.filter { it.date in weekDates }
    val weekCount = weekProgress.count { it.completedSabah || it.completedMasaa || it.completedSleep || it.totalTasbeeh > 0 }
    val weekTasbeeh = weekProgress.sumOf { it.totalTasbeeh }
    val nextReminder = if (notificationsEnabled) listOf(
        Triple("sabah", remindSabah && !sabahDone, sabahTime),
        Triple("masaa", remindMasaa && !masaaDone, masaaTime),
        Triple("sleep", remindSleep && !sleepDone, sleepTime)
    ).filter { it.second && RecordedAzkar.available(it.first) }
        .mapNotNull { (category, _, time) -> ReminderClock.next(calendar, time, false)?.let { category to it } }
        .minByOrNull { it.second } else null
    val p = Baqiyat.colors

    Scaffold(
        containerColor = Color.Transparent
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("السلام عليكم ورحمة الله", style = MaterialTheme.typography.headlineSmall)
                    Spacer(modifier = Modifier.height(4.dp))

                }
                IconButton(onClick = onNavigateToSearch) {
                    Icon(Icons.Default.Search, contentDescription = "بحث في الأذكار", tint = p.primary)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Text(hijri, style = MaterialTheme.typography.titleLarge, color = p.accent)
                Text(gregorian, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Text("ورد اليوم · $doneCount من ${daily.size}", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { if (daily.isEmpty()) 0f else doneCount.toFloat() / daily.size },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    daily.forEach { (id, label, done) ->
                        androidx.compose.material3.TextButton(
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToAzkar(id) },
                            contentPadding = PaddingValues(4.dp)
                        ) {
                            Text(if (done) "$label ✓" else label, textAlign = TextAlign.Center)
                        }
                    }
                }
                nextReminder?.let { (category, timestamp) ->
                    val minutes = ((timestamp - now + 59_999L) / 60_000L).coerceAtLeast(0)
                    Text(
                        "التذكير المجدول القادم: ${AzkarData.titleFor(category)} · بعد ${minutes / 60} س ${minutes % 60} د",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth(), onClick = onNavigateToJourney, clickLabel = "تقرير الأسبوع") {
                Text("آخر 7 أيام", style = MaterialTheme.typography.titleMedium)
                Text("$weekCount من 7 أيام نشطة · $weekTasbeeh ذكرًا مسجّلًا",
                    style = MaterialTheme.typography.bodyMedium, color = p.primary)
                Text("عرض التقرير", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(12.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onNavigateToReminders, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Notifications, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("التذكيرات")
                }
                OutlinedButton(onClick = onNavigateToAssistant, modifier = Modifier.weight(1f)) {
                    Text("المساعد")
                }
            }

            if (isWirdActive) {
                Spacer(modifier = Modifier.height(16.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigateToAzkar(lastReadCategory) },
                    clickLabel = "متابعة الورد"
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(
                            progress = lastReadIndex.toFloat() / categorySize,
                            size = 64.dp,
                            stroke = 5.dp
                        ) {
                            Text("${lastReadIndex + 1}", style = MaterialTheme.typography.titleMedium, color = p.primary)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text("متابعة من حيث توقفت", style = MaterialTheme.typography.titleMedium, color = p.primary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "${AzkarData.titleFor(lastReadCategory)} · متبقٍ ${categorySize - lastReadIndex} أذكار · ${lastReadRemaining.coerceAtLeast(1) + activeItems.drop(lastReadIndex + 1).sumOf { it.repeatCount }} تكرارًا",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    BaqiyatButton(
                        text = "أكمل الورد الآن",
                        onClick = { onNavigateToAzkar(lastReadCategory) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
            Text("أقسام الأذكار", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))
            categories.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { c ->
                        WirdCard(
                            Modifier.weight(1f),
                            c.title,
                            c.subtitle,
                            categoryIcon(c.iconKey)
                        ) { onNavigateToAzkar(c.id) }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Spacer(modifier = Modifier.height(96.dp))
        }
    }
}

@Composable
private fun WirdCard(modifier: Modifier, title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    val p = Baqiyat.colors
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        onClick = onClick,
        clickLabel = title,
        contentPadding = PaddingValues(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(52.dp).clip(CircleShape).background(p.accent.copy(alpha = .14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, Modifier.size(28.dp), tint = p.primary)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

internal fun hijriDateLabel(now: Long = System.currentTimeMillis()): String {
    val cal = IslamicCalendar().apply { timeInMillis = now }
    val day = cal.get(IslamicCalendar.DAY_OF_MONTH)
    val month = cal.get(IslamicCalendar.MONTH)
    val year = cal.get(IslamicCalendar.YEAR)
    val months = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )
    val monthName = months.getOrElse(month) { "" }
    return "$day $monthName $year هـ"
}
