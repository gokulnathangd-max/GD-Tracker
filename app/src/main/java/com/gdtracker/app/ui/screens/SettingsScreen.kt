package com.gdtracker.app.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gdtracker.app.overlay.PillTone
import com.gdtracker.app.ui.components.PermissionActionRow
import com.gdtracker.app.ui.theme.AmberContainer
import com.gdtracker.app.ui.theme.AmberWarning
import com.gdtracker.app.ui.theme.DeepSlate
import com.gdtracker.app.ui.theme.EmeraldContainer
import com.gdtracker.app.ui.theme.EmeraldPrimary
import com.gdtracker.app.ui.theme.EmeraldSoft
import com.gdtracker.app.ui.theme.SlateElevated
import com.gdtracker.app.ui.theme.SlateSurface
import com.gdtracker.app.ui.theme.TextPrimary
import com.gdtracker.app.ui.theme.TextSecondary
import com.gdtracker.app.ui.viewmodel.MainUiState

@Composable
fun SettingsScreen(
    state: MainUiState,
    onRequestUsageAccess: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestNotifications: () -> Unit,
    onToggleDeviceAdmin: (Boolean) -> Unit,
    onOpenPinSetup: () -> Unit,
    onPreviewPill: (PillTone) -> Unit,
    onPreviewBreathing: () -> Unit
) {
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
                text = "Settings & Strict Mode",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
        }

        // Permission Health Checklist
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Permission Health",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    PermissionActionRow(
                        icon = Icons.Rounded.QueryStats,
                        title = "Usage Access",
                        subtitle = "PACKAGE_USAGE_STATS",
                        granted = state.permissionStatus.hasUsageStats,
                        onClick = onRequestUsageAccess
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    PermissionActionRow(
                        icon = Icons.Rounded.Layers,
                        title = "Display Over Other Apps",
                        subtitle = "SYSTEM_ALERT_WINDOW",
                        granted = state.permissionStatus.hasOverlay,
                        onClick = onRequestOverlay
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    PermissionActionRow(
                        icon = Icons.Rounded.Notifications,
                        title = "Notifications",
                        subtitle = "POST_NOTIFICATIONS",
                        granted = state.permissionStatus.hasNotifications,
                        onClick = onRequestNotifications
                    )
                }
            }
        }

        // Parent / Focus PIN Lock
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (state.prefs.isPinEnabled) EmeraldPrimary else AmberWarning
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Parent / Focus PIN",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (state.prefs.isPinEnabled) {
                                    "4-digit PIN active — rule & settings edits protected"
                                } else {
                                    "Require a 4-digit PIN before editing limits or pausing"
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onOpenPinSetup,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = EmeraldContainer,
                            contentColor = EmeraldSoft
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (state.prefs.isPinEnabled) "Manage" else "Set PIN", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Device Admin Anti-Uninstall Strict Mode
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = if (state.permissionStatus.isDeviceAdmin) EmeraldPrimary else AmberWarning
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Strict Anti-Uninstall Lockdown",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (state.permissionStatus.isDeviceAdmin) {
                                        "Device Admin active — app cannot be uninstalled"
                                    } else {
                                        "Enable Device Admin to block impulsive uninstalls"
                                    },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        Switch(
                            checked = state.permissionStatus.isDeviceAdmin,
                            onCheckedChange = onToggleDeviceAdmin,
                            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "How to deactivate later: Toggle this switch off here, or go to Android Settings → Security → Device Admin Apps → GD Tracker Strict Lockdown → Deactivate.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Overlay & Floating Pill Test Lab
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Overlay & Pill Preview",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Test WindowManager overlays immediately (requires Display Over Other Apps permission).",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { onPreviewPill(PillTone.GENTLE) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = EmeraldContainer,
                                contentColor = EmeraldSoft
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Gentle Pill")
                        }
                        FilledTonalButton(
                            onClick = { onPreviewPill(PillTone.ACCOUNTABILITY) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = AmberContainer,
                                contentColor = AmberWarning
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Amber Pill")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { onPreviewPill(PillTone.URGENT) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = SlateElevated,
                                contentColor = TextPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Urgent Pill")
                        }
                        FilledTonalButton(
                            onClick = onPreviewBreathing,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = SlateElevated,
                                contentColor = EmeraldSoft
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Breathe Overlay")
                        }
                    }
                }
            }
        }
    }
}
