package com.gdtracker.app.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gdtracker.app.data.local.db.RestrictedAppEntity
import com.gdtracker.app.ui.theme.CrimsonUrgent
import com.gdtracker.app.ui.theme.DeepSlate
import com.gdtracker.app.ui.theme.EmeraldContainer
import com.gdtracker.app.ui.theme.EmeraldPrimary
import com.gdtracker.app.ui.theme.EmeraldSoft
import com.gdtracker.app.ui.theme.SlateBorder
import com.gdtracker.app.ui.theme.SlateSurface
import com.gdtracker.app.ui.theme.TextPrimary
import com.gdtracker.app.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppRuleDialog(
    packageName: String,
    appName: String,
    appIcon: Drawable?,
    existingRule: RestrictedAppEntity?,
    onDismiss: () -> Unit,
    onSave: (
        dailyLimitMillis: Long,
        reminderIntervalMinutes: Int,
        customReminderMessage: String,
        enableBreathingDelay: Boolean,
        enableFrictionUnlock: Boolean
    ) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val initialTotalMinutes = ((existingRule?.dailyLimitMillis ?: (30 * 60_000L)) / 60_000L).toInt()
    var hours by remember { mutableIntStateOf((initialTotalMinutes / 60).coerceIn(0, 8)) }
    var minutes by remember { mutableIntStateOf((initialTotalMinutes % 60).coerceIn(0, 59)) }
    var reminderInterval by remember { mutableIntStateOf(existingRule?.reminderIntervalMinutes ?: 15) }
    var customMessage by remember {
        mutableStateOf(existingRule?.customReminderMessage ?: "Put the phone down and stay focused")
    }
    var breathingDelay by remember { mutableStateOf(existingRule?.enableBreathingDelay ?: false) }
    var frictionUnlock by remember { mutableStateOf(existingRule?.enableFrictionUnlock ?: true) }

    val totalLimitMinutes = (hours * 60 + minutes).coerceAtLeast(1)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconImage(drawable = appIcon, contentDescription = appName, size = 40.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = appName,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = packageName,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Daily Limit: ${if (hours > 0) "${hours}h " else ""}${minutes}m",
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldSoft
                )
                Spacer(modifier = Modifier.height(6.dp))

                // Quick presets including 1m for instant verification
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(1 to "1m Test", 15 to "15m", 30 to "30m", 60 to "1h", 90 to "1h 30m").forEach { (presetMin, label) ->
                        FilterChip(
                            selected = totalLimitMinutes == presetMin,
                            onClick = {
                                hours = presetMin / 60
                                minutes = presetMin % 60
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldSoft
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("Hours: $hours", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = hours.toFloat(),
                    onValueChange = { hours = it.toInt() },
                    valueRange = 0f..6f,
                    steps = 5,
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldPrimary,
                        activeTrackColor = EmeraldPrimary
                    )
                )

                Text("Minutes: $minutes", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = minutes.toFloat(),
                    onValueChange = { minutes = it.toInt().coerceAtLeast(if (hours == 0) 1 else 0) },
                    valueRange = 0f..59f,
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldPrimary,
                        activeTrackColor = EmeraldPrimary
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Floating Pill Reminder Interval",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 30).forEach { interval ->
                        FilterChip(
                            selected = reminderInterval == interval,
                            onClick = { reminderInterval = interval },
                            label = { Text("${interval}m") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldSoft
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = customMessage,
                    onValueChange = { customMessage = it },
                    label = { Text("Custom Motivation Message") },
                    maxLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = SlateBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pause & Breathe Delay",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "10s breathing screen before app opens",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Switch(
                        checked = breathingDelay,
                        onCheckedChange = { breathingDelay = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Emergency 5m Friction Unlock",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Allow 1/day unlock via math or typing test",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Switch(
                        checked = frictionUnlock,
                        onCheckedChange = { frictionUnlock = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val limitMs = totalLimitMinutes * 60_000L
                    onSave(limitMs, reminderInterval, customMessage, breathingDelay, frictionUnlock)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = DeepSlate
                )
            ) {
                Text("Save Rule", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                if (existingRule != null && onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Remove", color = CrimsonUrgent)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        }
    )
}
