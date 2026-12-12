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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AzkarData
import com.example.data.RecordedAzkar
import com.example.ui.AppViewModel
import com.example.ui.categoryIcon
import com.example.ui.components.GlassCard
import com.example.ui.components.ProgressRing
import com.example.ui.theme.Baqiyat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: AppViewModel,
    onNavigateToAzkar: (String) -> Unit,
    onNavigateToSearch: () -> Unit = {},
    onNavigateToAssistant: () -> Unit = {}
) {
    val lastReadCategory by viewModel.lastReadCategory.collectAsStateWithLifecycle()
    val lastReadIndex by viewModel.lastReadIndex.collectAsStateWithLifecycle()
    val lastReadRemaining by viewModel.lastReadRemaining.collectAsStateWithLifecycle()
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
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("السلام عليكم ورحمة الله", style = MaterialTheme.typography.titleLarge, color = p.ink)
                    Text(hijri, style = MaterialTheme.typography.bodyMedium, color = p.accent)
                    Text(gregorian, style = MaterialTheme.typography.bodySmall, color = p.muted)
                }
                IconButton(onClick = onNavigateToSearch) {
                    Icon(Icons.Default.Search, contentDescription = "بحث في الأذكار", tint = p.primary)
                }
            }
            Spacer(Modifier.height(16.dp))
            GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("تحدي اليوم", style = MaterialTheme.typography.titleMedium, color = p.ink,
                        modifier = Modifier.weight(1f))
                    Text("$doneCount من ${daily.size}", style = MaterialTheme.typography.labelLarge, color = p.primary)
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { if (daily.isEmpty()) 0f else doneCount.toFloat() / daily.size },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    daily.forEach { (id, label, done) ->
                        androidx.compose.material3.TextButton(
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigateToAzkar(id) },
                            contentPadding = PaddingValues(4.dp)
                        ) { Text(if (done) "$label ✓" else label, textAlign = TextAlign.Center) }
                    }
                }
                nextReminder?.let { (category, timestamp) ->
                    val minutes = ((timestamp - now + 59_999L) / 60_000L).coerceAtLeast(0)
                    Text("التذكير القادم: ${AzkarData.titleFor(category)} · ${minutes / 60} س ${minutes % 60} د",
                        style = MaterialTheme.typography.bodySmall, color = p.muted)
                }
            }

            if (isWirdActive) {
                Spacer(modifier = Modifier.height(12.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigateToAzkar(lastReadCategory) },
                    clickLabel = "متابعة الورد",
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(
                            progress = (lastReadIndex + (activeItems[lastReadIndex].repeatCount - lastReadRemaining)
                                .coerceIn(0, activeItems[lastReadIndex].repeatCount).toFloat() /
                                activeItems[lastReadIndex].repeatCount.coerceAtLeast(1)) / categorySize,
                            size = 52.dp,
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
                    Text("أكمل الورد الآن", style = MaterialTheme.typography.labelLarge,
                        color = p.primary, modifier = Modifier.padding(top = 8.dp))
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onNavigateToAssistant, modifier = Modifier.fillMaxWidth()) {
                Text("المساعد الذكي")
            }

            Spacer(modifier = Modifier.height(28.dp))
            Text("أقسام الأذكار", style = MaterialTheme.typography.titleLarge, color = p.ink)
            Spacer(modifier = Modifier.height(12.dp))
            categories.filter { c -> daily.none { it.first == c.id } }.chunked(2).forEach { pair ->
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

            Spacer(modifier = Modifier.height(24.dp))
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
        contentPadding = PaddingValues(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(42.dp).clip(CircleShape).background(p.accent.copy(alpha = .14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, Modifier.size(23.dp), tint = p.primary)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = p.ink, textAlign = TextAlign.Center)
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
