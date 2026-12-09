package com.gdtracker.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gdtracker.app.R
import com.gdtracker.app.data.local.db.RestrictedAppEntity
import com.gdtracker.app.data.system.InstalledAppInfo
import com.gdtracker.app.overlay.formatDurationShort
import com.gdtracker.app.ui.components.AppIconImage
import com.gdtracker.app.ui.components.FocusCompanionCard
import com.gdtracker.app.ui.components.PermissionsOnboardingBanner
import com.gdtracker.app.ui.theme.AmberContainer
import com.gdtracker.app.ui.theme.AmberWarning
import com.gdtracker.app.ui.theme.CrimsonContainer
import com.gdtracker.app.ui.theme.CrimsonUrgent
import com.gdtracker.app.ui.theme.DeepSlate
import com.gdtracker.app.ui.theme.EmeraldContainer
import com.gdtracker.app.ui.theme.EmeraldPrimary
import com.gdtracker.app.ui.theme.EmeraldSoft
import com.gdtracker.app.ui.theme.SlateBorder
import com.gdtracker.app.ui.theme.SlateElevated
import com.gdtracker.app.ui.theme.SlateMuted
import com.gdtracker.app.ui.theme.SlateSurface
import com.gdtracker.app.ui.theme.TealAccent
import com.gdtracker.app.ui.theme.TextPrimary
import com.gdtracker.app.ui.theme.TextSecondary
import com.gdtracker.app.ui.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: MainUiState,
    onRequestUsageAccess: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestNotifications: () -> Unit,
    onToggleMonitoring: (Boolean) -> Unit,
    onStartStrictFocus: (Int) -> Unit,
    onStopStrictFocus: () -> Unit,
    onSelectAppToConfigure: (InstalledAppInfo) -> Unit,
    onEditRestrictedApp: (RestrictedAppEntity) -> Unit,
    onRedeemRollover: (String) -> Unit
) {
    var showStrictFocusPicker by remember { mutableStateOf(false) }
    var showAppPickerSheet by remember { mutableStateOf(false) }
    var showRedeemDialog by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val strictFocusActive = state.prefs.isStrictFocusActive(now)
    val strictRemainingMins = ((state.prefs.strictFocusUntilMillis - now) / 60_000L).coerceAtLeast(1L)

    Scaffold(
        containerColor = DeepSlate,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAppPickerSheet = true },
                containerColor = EmeraldPrimary,
                contentColor = DeepSlate,
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add App Limit")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Branding & Strict Focus Quick Button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF11182B))
                                .border(1.dp, EmeraldPrimary.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.gd_logo_mark),
                                contentDescription = "GD Tracker Logo",
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "GD Tracker",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (state.prefs.isMonitoringEnabled) "Shield Active" else "Monitoring Paused",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.prefs.isMonitoringEnabled) EmeraldSoft else AmberWarning
                            )
                        }
                    }

                    if (strictFocusActive) {
                        FilledTonalButton(
                            onClick = onStopStrictFocus,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = CrimsonContainer,
                                contentColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Strict ${strictRemainingMins}m", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        FilledTonalButton(
                            onClick = { showStrictFocusPicker = true },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = EmeraldContainer,
                                contentColor = EmeraldSoft
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Strict Focus", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Permissions Onboarding Banner
            if (!state.permissionStatus.allCoreGranted) {
                item {
                    PermissionsOnboardingBanner(
                        status = state.permissionStatus,
                        onRequestUsageAccess = onRequestUsageAccess,
                        onRequestOverlay = onRequestOverlay,
                        onRequestNotifications = onRequestNotifications
                    )
                }
            }

            // Virtual Focus Companion + Streak + Rollover Bank
            item {
                FocusCompanionCard(
                    streakDays = state.prefs.currentStreakDays,
                    rolloverMinutes = state.prefs.rolloverBankMinutes,
                    isWilted = state.prefs.lastDayBreached,
                    isWeekend = state.isWeekend,
                    onRedeemClick = {
                        if (state.restrictedApps.isNotEmpty()) {
                            showRedeemDialog = true
                        }
                    }
                )
            }

            // Monitoring Toggle Bar
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Background Usage Shield",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (state.prefs.isMonitoringEnabled) {
                                    "Checking foreground usage every 10s while screen is on"
                                } else {
                                    "Monitoring is paused — restricted apps won't be blocked"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Switch(
                            checked = state.prefs.isMonitoringEnabled,
                            onCheckedChange = onToggleMonitoring,
                            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary)
                        )
                    }
                }
            }

            // Tracked Apps Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's Tracked Apps (${state.restrictedApps.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    if (state.restrictedApps.isNotEmpty()) {
                        Text(
                            text = "Tap to edit",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            if (state.restrictedApps.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SlateSurface),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, SlateBorder, RoundedCornerShape(20.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No apps restricted yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap the + button below to pick apps, set daily limits, and activate smart reminders.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { showAppPickerSheet = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldPrimary,
                                    contentColor = DeepSlate
                                )
                            ) {
                                Text("Add First App", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(state.restrictedApps, key = { it.packageName }) { rule ->
                    TrackedAppCard(
                        rule = rule,
                        appInfo = state.installedAppMap[rule.packageName],
                        strictFocusActive = strictFocusActive,
                        onClick = { onEditRestrictedApp(rule) }
                    )
                }
            }
        }
    }

    if (showStrictFocusPicker) {
        AlertDialog(
            onDismissRequest = { showStrictFocusPicker = false },
            containerColor = SlateSurface,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Start Strict Focus Now", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Immediately locks all restricted apps for the chosen duration (no emergency unlocks).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    listOf(30, 60, 90).forEach { mins ->
                        Button(
                            onClick = {
                                onStartStrictFocus(mins)
                                showStrictFocusPicker = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldContainer,
                                contentColor = EmeraldSoft
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Lock for $mins Minutes", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showStrictFocusPicker = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showRedeemDialog) {
        AlertDialog(
            onDismissRequest = { showRedeemDialog = false },
            containerColor = SlateSurface,
            title = { Text("Redeem 15m Weekend Bonus", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Add +15 minutes from your ${state.prefs.rolloverBankMinutes}m Rollover Bank to an app today:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    state.restrictedApps.forEach { app ->
                        FilledTonalButton(
                            onClick = {
                                onRedeemRollover(app.packageName)
                                showRedeemDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(app.appName)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showRedeemDialog = false }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }

    if (showAppPickerSheet) {
        var query by remember { mutableStateOf("") }
        val filtered = remember(state.installedApps, query) {
            if (query.isBlank()) state.installedApps
            else state.installedApps.filter {
                it.appName.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
        }
        ModalBottomSheet(
            onDismissRequest = { showAppPickerSheet = false },
            containerColor = SlateSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Select App to Restrict",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search installed apps...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear")
                            }
                        }
                    },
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
                LazyColumn(
                    modifier = Modifier.height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.packageName }) { appInfo ->
                        val isTracked = state.restrictedApps.any { it.packageName == appInfo.packageName }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SlateElevated)
                                .clickable {
                                    showAppPickerSheet = false
                                    onSelectAppToConfigure(appInfo)
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconImage(drawable = appInfo.icon, contentDescription = appInfo.appName)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = appInfo.appName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = appInfo.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isTracked) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = EmeraldContainer
                                ) {
                                    Text(
                                        text = "Tracked",
                                        color = EmeraldSoft,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TrackedAppCard(
    rule: RestrictedAppEntity,
    appInfo: InstalledAppInfo?,
    strictFocusActive: Boolean,
    onClick: () -> Unit
) {
    val limit = rule.dailyLimitMillis.coerceAtLeast(1L)
    val progress = (rule.todayUsageMillis.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    val now = System.currentTimeMillis()
    val graceActive = rule.isEmergencyGraceActive(now)

    val (statusLabel, accentColor, badgeBg) = when {
        strictFocusActive || rule.isBlocked -> Triple("Blocked", CrimsonUrgent, CrimsonContainer)
        graceActive -> Triple("+5m Grace", TealAccent, EmeraldContainer)
        progress >= 0.85f -> Triple("Urgent", CrimsonUrgent, CrimsonContainer)
        progress >= 0.50f -> Triple("Warning", AmberWarning, AmberContainer)
        else -> Triple("On Track", EmeraldPrimary, EmeraldContainer)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(54.dp),
                        color = accentColor,
                        trackColor = SlateElevated,
                        strokeWidth = 3.5.dp,
                        strokeCap = StrokeCap.Round
                    )
                    AppIconImage(
                        drawable = appInfo?.icon,
                        contentDescription = rule.appName,
                        size = 40.dp
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = rule.appName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = badgeBg
                        ) {
                            Text(
                                text = statusLabel,
                                color = accentColor,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${formatDurationShort(rule.todayUsageMillis)} / ${formatDurationShort(rule.dailyLimitMillis)}  •  Pill every ${rule.reminderIntervalMinutes}m",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accentColor,
                trackColor = SlateElevated
            )
        }
    }
}
