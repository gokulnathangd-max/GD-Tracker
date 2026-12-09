package com.gdtracker.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gdtracker.app.overlay.formatDurationShort
import com.gdtracker.app.ui.components.AppIconImage
import com.gdtracker.app.ui.theme.AmberWarning
import com.gdtracker.app.ui.theme.CrimsonUrgent
import com.gdtracker.app.ui.theme.DeepSlate
import com.gdtracker.app.ui.theme.EmeraldPrimary
import com.gdtracker.app.ui.theme.EmeraldSoft
import com.gdtracker.app.ui.theme.SlateElevated
import com.gdtracker.app.ui.theme.SlateMuted
import com.gdtracker.app.ui.theme.SlateSurface
import com.gdtracker.app.ui.theme.TealAccent
import com.gdtracker.app.ui.theme.TextPrimary
import com.gdtracker.app.ui.theme.TextSecondary
import com.gdtracker.app.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class DayChartBar(
    val dayLabel: String,
    val usedMinutes: Float,
    val limitMinutes: Float
)

@Composable
fun InsightsScreen(state: MainUiState) {
    val todayUsedMillis = state.restrictedApps.sumOf { it.todayUsageMillis }
    val todayReclaimedMillis = state.restrictedApps.sumOf {
        (it.dailyLimitMillis - it.todayUsageMillis).coerceAtLeast(0L)
    }
    val totalReclaimedMillis = state.prefs.totalTimeSavedMillis + todayReclaimedMillis
    val totalBlocks = state.weeklyStats.sumOf { it.blockedCount }

    val chartBars = remember(state.weeklyStats, state.restrictedApps) {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFormat = SimpleDateFormat("EEE", Locale.US)
        val statsByDate = state.weeklyStats.groupBy { it.date }
        val todayStr = dateFormat.format(Date())

        (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val dateStr = dateFormat.format(Date(cal.timeInMillis))
            val dayLabel = dayFormat.format(Date(cal.timeInMillis))

            val dayEntries = statsByDate[dateStr].orEmpty()
            val usedMin = if (dateStr == todayStr && dayEntries.isEmpty()) {
                state.restrictedApps.sumOf { it.todayUsageMillis } / 60_000f
            } else {
                dayEntries.sumOf { it.usedMillis } / 60_000f
            }
            val limitMin = if (dayEntries.isNotEmpty()) {
                dayEntries.sumOf { it.limitMillis } / 60_000f
            } else {
                state.restrictedApps.sumOf { it.dailyLimitMillis } / 60_000f
            }

            DayChartBar(dayLabel = dayLabel, usedMinutes = usedMin, limitMinutes = limitMin)
        }
    }

    val topApps = remember(state.weeklyStats, state.restrictedApps) {
        val byPkg = state.weeklyStats.groupBy { it.packageName }
        if (byPkg.isNotEmpty()) {
            byPkg.map { (pkg, entries) ->
                Triple(
                    pkg,
                    entries.last().appName,
                    entries.sumOf { it.usedMillis } to entries.sumOf { it.blockedCount }
                )
            }.sortedByDescending { it.third.first }
        } else {
            state.restrictedApps.map {
                Triple(it.packageName, it.appName, it.todayUsageMillis to 0)
            }.sortedByDescending { it.third.first }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSlate)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Insights & Analytics",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
        }

        // KPI Summary Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    title = "Time Reclaimed",
                    value = formatDurationShort(totalReclaimedMillis),
                    accent = EmeraldSoft,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "Tracked Today",
                    value = formatDurationShort(todayUsedMillis),
                    accent = AmberWarning,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    title = "7d Blocks",
                    value = "$totalBlocks",
                    accent = CrimsonUrgent,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 7-Day Screen Time Chart
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "7-Day Tracked App Usage",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Daily minutes spent inside restricted apps",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    val maxVal = (chartBars.maxOfOrNull { maxOf(it.usedMinutes, it.limitMinutes) } ?: 60f)
                        .coerceAtLeast(30f)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                    ) {
                        val barCount = chartBars.size
                        val slotWidth = size.width / barCount
                        val barWidth = slotWidth * 0.48f

                        // Horizontal baseline & mid guide
                        drawLine(
                            color = SlateElevated,
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = 2f
                        )
                        drawLine(
                            color = SlateElevated,
                            start = Offset(0f, size.height * 0.5f),
                            end = Offset(size.width, size.height * 0.5f),
                            strokeWidth = 1.5f
                        )

                        chartBars.forEachIndexed { idx, bar ->
                            val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                            val fraction = (bar.usedMinutes / maxVal).coerceIn(0f, 1f)
                            val barHeight = (size.height * fraction).coerceAtLeast(6f)
                            val overLimit = bar.limitMinutes > 0f && bar.usedMinutes > bar.limitMinutes
                            val barColor = when {
                                overLimit -> CrimsonUrgent
                                bar.limitMinutes > 0f && bar.usedMinutes >= bar.limitMinutes * 0.8f -> AmberWarning
                                else -> EmeraldPrimary
                            }

                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(x, size.height - barHeight),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        chartBars.forEach { bar ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = bar.dayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "${bar.usedMinutes.toInt()}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // Most Used / Blocked Apps
        item {
            Text(
                text = "App Breakdown (Last 7 Days)",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        if (topApps.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Add restricted apps to start recording usage insights and reclaimed hours.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            val maxAppUsage = topApps.maxOf { it.third.first }.coerceAtLeast(1L)
            items(topApps, key = { it.first }) { (pkg, appName, stats) ->
                val (usedMs, blocks) = stats
                val appInfo = state.installedAppMap[pkg]
                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconImage(drawable = appInfo?.icon, contentDescription = appName, size = 40.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = appName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${formatDurationShort(usedMs)} • $blocks blocks",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TealAccent
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { (usedMs.toFloat() / maxAppUsage.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = EmeraldPrimary,
                                trackColor = SlateElevated
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
