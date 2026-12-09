package com.gdtracker.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gdtracker.app.data.local.db.RestrictedAppEntity
import com.gdtracker.app.data.local.db.ScheduleWindowEntity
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
fun ScheduleEditorDialog(
    existing: ScheduleWindowEntity? = null,
    restrictedApps: List<RestrictedAppEntity>,
    onDismiss: () -> Unit,
    onSave: (ScheduleWindowEntity) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "Deep Work Hours") }
    var startHour by remember { mutableIntStateOf((existing?.startTimeMinutes ?: (9 * 60)) / 60) }
    var startMin by remember { mutableIntStateOf((existing?.startTimeMinutes ?: (9 * 60)) % 60) }
    var endHour by remember { mutableIntStateOf((existing?.endTimeMinutes ?: (17 * 60)) / 60) }
    var endMin by remember { mutableIntStateOf((existing?.endTimeMinutes ?: (17 * 60)) % 60) }
    var daysMask by remember { mutableIntStateOf(existing?.daysOfWeekMask ?: ScheduleWindowEntity.ALL_DAYS_MASK) }
    var selectedPackages by remember { mutableStateOf(existing?.targetPackages?.toSet() ?: emptySet()) }

    val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (existing == null) "New Blocked Window" else "Edit Schedule",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Window Name (e.g., Study Hours, Sleep)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = SlateBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Quick presets
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = startHour == 9 && endHour == 17,
                        onClick = {
                            title = "Study / Work Hours"
                            startHour = 9; startMin = 0
                            endHour = 17; endMin = 0
                        },
                        label = { Text("9 AM – 5 PM") }
                    )
                    FilterChip(
                        selected = startHour == 23 && endHour == 7,
                        onClick = {
                            title = "Sleep Hours"
                            startHour = 23; startMin = 0
                            endHour = 7; endMin = 0
                        },
                        label = { Text("11 PM – 7 AM") }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Start Time: ${formatClock(startHour, startMin)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldSoft
                )
                Slider(
                    value = startHour.toFloat(),
                    onValueChange = { startHour = it.toInt() },
                    valueRange = 0f..23f,
                    colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary)
                )

                Text(
                    text = "End Time: ${formatClock(endHour, endMin)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldSoft
                )
                Slider(
                    value = endHour.toFloat(),
                    onValueChange = { endHour = it.toInt() },
                    valueRange = 0f..23f,
                    colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary)
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text("Active Days", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    dayLabels.forEachIndexed { idx, label ->
                        val bit = 1 shl idx
                        val selected = (daysMask and bit) != 0
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val next = daysMask xor bit
                                if (next != 0) daysMask = next
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldSoft
                            )
                        )
                    }
                }

                if (restrictedApps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (selectedPackages.isEmpty()) {
                            "Applies to: All Restricted Apps"
                        } else {
                            "Applies to: ${selectedPackages.size} selected app(s)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        restrictedApps.forEach { app ->
                            val isSelected = app.packageName in selectedPackages
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedPackages = if (isSelected) {
                                        selectedPackages - app.packageName
                                    } else {
                                        selectedPackages + app.packageName
                                    }
                                },
                                label = { Text(app.appName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldContainer,
                                    selectedLabelColor = EmeraldSoft
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ScheduleWindowEntity(
                            id = existing?.id ?: 0L,
                            title = title.ifBlank { "Focus Window" },
                            startTimeMinutes = startHour * 60 + startMin,
                            endTimeMinutes = endHour * 60 + endMin,
                            daysOfWeekMask = daysMask,
                            targetPackages = selectedPackages.toList(),
                            isEnabled = existing?.isEnabled ?: true
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = DeepSlate
                )
            ) {
                Text("Save Schedule", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

fun formatClock(hour: Int, minute: Int): String {
    val amPm = if (hour < 12) "AM" else "PM"
    val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    return "%d:%02d %s".format(h12, minute, amPm)
}
