package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UserProgress
import com.example.ui.AppViewModel
import com.example.ui.ShareHelper
import com.example.ui.StreakInfo
import com.example.ui.components.BaqiyatButton
import com.example.ui.components.BaqiyatButtonStyle
import com.example.ui.components.BaqiyatChip
import com.example.ui.components.GlassCard
import com.example.ui.components.ProgressRing
import com.example.ui.computeStreak
import com.example.ui.dayDetails
import com.example.ui.heatLevel
import com.example.ui.heatmapDates
import com.example.ui.summaryText
import com.example.ui.theme.Baqiyat
import com.example.ui.todayKey
import com.example.ui.weeklySummary

@Composable
private fun WeekBars(data: List<Pair<String, Int>>) {
    val maxValue = data.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    Row(
        modifier = Modifier.fillMaxWidth().height(150.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        data.forEach { (label, value) ->
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (value == 0) 0.dp else (96f * value / maxValue).coerceAtLeast(4f).dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Baqiyat.colors.accent)
                )
                Spacer(Modifier.height(6.dp))
                Text(label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** «رحلتي»: الالتزام وهدف الأسبوع والخريطة الحرارية والملخص القابل للمشاركة. */
@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun JourneyScreen(viewModel: AppViewModel) {
    val all by viewModel.allProgress.collectAsStateWithLifecycle()
    val recent by viewModel.recentProgress.collectAsStateWithLifecycle()
    val weeklyGoal by viewModel.weeklyDaysGoal.collectAsStateWithLifecycle()
    var today by remember { mutableStateOf(todayKey()) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            today = todayKey()
            kotlinx.coroutines.delay(30_000)
        }
    }
    val info = remember(all, today) { computeStreak(all, today) }
    val summary = remember(all, today) { weeklySummary(all, today) }
    val week = remember(recent, today) { buildWeekChart(recent) }
    val context = LocalContext.current

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("رحلتي", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            JourneyOverview(info, summary.fullDays, weeklyGoal) { viewModel.setWeeklyDaysGoal(it) }
            HeatmapCard(all, today)
            GlassCard(Modifier.fillMaxWidth()) {
                Text("التسبيح آخر 7 أيام", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                WeekBars(week)
            }
            BaqiyatButton(
                text = "شارك ملخص أسبوعك",
                icon = Icons.Default.Share,
                style = BaqiyatButtonStyle.Glass,
                onClick = {
                    runCatching {
                        ShareHelper.shareZekrAsImage(context, summaryText(summary, info.current), "ملخصي الأسبوعي · الباقيات")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun JourneyOverview(info: StreakInfo, fullDays: Int, goal: Int, onGoal: (Int) -> Unit) {
    val p = Baqiyat.colors
    GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Text("التزامي", style = MaterialTheme.typography.titleLarge, color = p.ink)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("السلسلة الحالية" to info.current, "أطول سلسلة" to info.longest).forEach { (label, count) ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                    .background(p.primary.copy(alpha = .10f)).padding(12.dp)) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = p.muted)
                    Text("$count يوم", style = MaterialTheme.typography.headlineSmall, color = p.ink)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("هدف الأسبوع", style = MaterialTheme.typography.titleMedium, color = p.ink)
                Text("إكمال الصباح والمساء معًا خلال آخر 7 أيام.", style = MaterialTheme.typography.bodySmall, color = p.muted)
            }
            Spacer(Modifier.width(12.dp))
            ProgressRing(progress = (fullDays / goal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
                size = 64.dp, stroke = 5.dp) {
                Text("$fullDays/$goal", style = MaterialTheme.typography.labelLarge, color = p.primary)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(3, 5, 7).forEach { g ->
                BaqiyatChip("$g أيام", selected = goal == g, onClick = { onGoal(g) })
            }
        }
    }
}

@Composable
private fun HeatmapCard(all: List<UserProgress>, today: String) {
    val p = Baqiyat.colors
    val byDate = remember(all) { all.associateBy { it.date } }
    val cells = remember(today) { heatmapDates(today, 12) }
    var selected by remember { mutableStateOf<String?>(null) }
    GlassCard(Modifier.fillMaxWidth()) {
        Text("خريطة الالتزام", style = MaterialTheme.typography.titleMedium)
        Text(
            "آخر 12 أسبوعاً. اضغط على يوم لعرض تفاصيله.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val cellSize = ((maxWidth - 44.dp) / 12).coerceIn(8.dp, 26.dp)
        Row(
            Modifier
                .semantics { contentDescription = "خريطة الالتزام لآخر 12 أسبوعاً" },
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (c in 0 until 12) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0 until 7) {
                        val key = cells[c * 7 + r]
                        val level = if (key == null) -1 else heatLevel(byDate[key])
                        val color = when (level) {
                            -1 -> Color.Transparent
                            0 -> p.line
                            1 -> p.accent.copy(alpha = .35f)
                            2 -> p.accent.copy(alpha = .65f)
                            else -> p.accent
                        }
                        Box(
                            Modifier
                                .size(cellSize)
                                .clip(RoundedCornerShape(5.dp))
                                .background(color)
                                .then(
                                    if (key != null) Modifier
                                        .border(
                                            if (key == selected) 1.5.dp else 0.dp,
                                            p.ink,
                                            RoundedCornerShape(5.dp)
                                        )
                                        .clickable(role = Role.Button, onClickLabel = "تفاصيل $key") { selected = key }
                                    else Modifier
                                )
                        )
                    }
                }
            }
        }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.align(Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            Text("أقل", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(6.dp))
            listOf(p.line, p.accent.copy(alpha = .35f), p.accent.copy(alpha = .65f), p.accent).forEach {
                Box(Modifier.padding(horizontal = 2.dp).size(12.dp).clip(RoundedCornerShape(3.dp)).background(it))
            }
            Spacer(Modifier.width(6.dp))
            Text("أكثر", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        selected?.let {
            Spacer(Modifier.height(10.dp))
            Text(dayDetails(it, byDate[it]), style = MaterialTheme.typography.bodySmall, color = p.accent)
        }
    }
}
