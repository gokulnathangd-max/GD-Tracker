package com.gdtracker.app.ui.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.gdtracker.app.data.local.db.ScheduleWindowEntity
import com.gdtracker.app.data.system.InstalledAppInfo
import com.gdtracker.app.data.system.PermissionHelper
import com.gdtracker.app.ui.components.AppRuleDialog
import com.gdtracker.app.ui.components.PinSetupDialog
import com.gdtracker.app.ui.components.PinVerifyDialog
import com.gdtracker.app.ui.components.ScheduleEditorDialog
import com.gdtracker.app.ui.screens.AppsAndSchedulesScreen
import com.gdtracker.app.ui.screens.DashboardScreen
import com.gdtracker.app.ui.screens.InsightsScreen
import com.gdtracker.app.ui.screens.SettingsScreen
import com.gdtracker.app.ui.theme.DeepSlate
import com.gdtracker.app.ui.theme.EmeraldContainer
import com.gdtracker.app.ui.theme.EmeraldPrimary
import com.gdtracker.app.ui.theme.EmeraldSoft
import com.gdtracker.app.ui.theme.SlateMuted
import com.gdtracker.app.ui.theme.SlateSurface
import com.gdtracker.app.ui.viewmodel.MainViewModel

sealed class GDRoute(val route: String, val label: String, val icon: ImageVector) {
    data object Dashboard : GDRoute("dashboard", "Dashboard", Icons.Rounded.Home)
    data object Apps : GDRoute("apps", "Apps", Icons.Rounded.Apps)
    data object Insights : GDRoute("insights", "Insights", Icons.Rounded.BarChart)
    data object Settings : GDRoute("settings", "Settings", Icons.Rounded.Settings)
}

@Composable
fun GDTrackerRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.onResumeRefresh()
    }

    val deviceAdminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onResumeRefresh()
    }

    var editingApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var editingSchedule by remember { mutableStateOf<ScheduleWindowEntity?>(null) }
    var showNewScheduleDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var pendingPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun runWithPinGuard(action: () -> Unit) {
        if (state.prefs.isPinEnabled) {
            pendingPinAction = action
        } else {
            action()
        }
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            PermissionHelper.openAppNotificationSettings(context)
        }
    }

    val destinations = listOf(
        GDRoute.Dashboard,
        GDRoute.Apps,
        GDRoute.Insights,
        GDRoute.Settings
    )

    Scaffold(
        containerColor = DeepSlate,
        bottomBar = {
            NavigationBar(containerColor = SlateSurface) {
                destinations.forEach { dest ->
                    val selected = currentRoute == dest.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldSoft,
                            selectedTextColor = EmeraldPrimary,
                            indicatorColor = EmeraldContainer,
                            unselectedIconColor = SlateMuted,
                            unselectedTextColor = SlateMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = GDRoute.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(GDRoute.Dashboard.route) {
                DashboardScreen(
                    state = state,
                    onRequestUsageAccess = { PermissionHelper.openUsageAccessSettings(context) },
                    onRequestOverlay = { PermissionHelper.openOverlaySettings(context) },
                    onRequestNotifications = requestNotifications,
                    onToggleMonitoring = { enabled ->
                        if (!enabled) {
                            runWithPinGuard { viewModel.toggleMonitoring(false) }
                        } else {
                            viewModel.toggleMonitoring(true)
                        }
                    },
                    onStartStrictFocus = { mins -> viewModel.startStrictFocus(mins) },
                    onStopStrictFocus = { runWithPinGuard { viewModel.stopStrictFocus() } },
                    onSelectAppToConfigure = { appInfo ->
                        runWithPinGuard { editingApp = appInfo }
                    },
                    onEditRestrictedApp = { rule ->
                        val info = state.installedAppMap[rule.packageName]
                            ?: InstalledAppInfo(rule.packageName, rule.appName, null)
                        runWithPinGuard { editingApp = info }
                    },
                    onRedeemRollover = { pkg -> viewModel.redeemRolloverMinutes(pkg, 15) }
                )
            }

            composable(GDRoute.Apps.route) {
                AppsAndSchedulesScreen(
                    state = state,
                    onSelectApp = { appInfo -> runWithPinGuard { editingApp = appInfo } },
                    onOpenNewSchedule = { runWithPinGuard { showNewScheduleDialog = true } },
                    onEditSchedule = { window -> runWithPinGuard { editingSchedule = window } },
                    onToggleSchedule = { id, enabled ->
                        if (!enabled) {
                            runWithPinGuard { viewModel.toggleSchedule(id, false) }
                        } else {
                            viewModel.toggleSchedule(id, true)
                        }
                    },
                    onDeleteSchedule = { window -> runWithPinGuard { viewModel.deleteSchedule(window) } }
                )
            }

            composable(GDRoute.Insights.route) {
                InsightsScreen(state = state)
            }

            composable(GDRoute.Settings.route) {
                SettingsScreen(
                    state = state,
                    onRequestUsageAccess = { PermissionHelper.openUsageAccessSettings(context) },
                    onRequestOverlay = { PermissionHelper.openOverlaySettings(context) },
                    onRequestNotifications = requestNotifications,
                    onToggleDeviceAdmin = { enable ->
                        if (enable) {
                            deviceAdminLauncher.launch(PermissionHelper.createDeviceAdminIntent(context))
                        } else {
                            runWithPinGuard {
                                PermissionHelper.disableDeviceAdmin(context)
                                viewModel.onResumeRefresh()
                            }
                        }
                    },
                    onOpenPinSetup = {
                        runWithPinGuard { showPinSetupDialog = true }
                    },
                    onPreviewPill = { tone -> viewModel.previewFloatingPill(tone) },
                    onPreviewBreathing = { viewModel.previewBreathingOverlay() }
                )
            }
        }
    }

    // Dialogs
    editingApp?.let { appInfo ->
        val existingRule = state.restrictedApps.firstOrNull { it.packageName == appInfo.packageName }
        AppRuleDialog(
            packageName = appInfo.packageName,
            appName = appInfo.appName,
            appIcon = appInfo.icon,
            existingRule = existingRule,
            onDismiss = { editingApp = null },
            onSave = { limitMs, intervalMin, customMsg, breathing, friction ->
                viewModel.saveRestrictedApp(
                    packageName = appInfo.packageName,
                    appName = appInfo.appName,
                    dailyLimitMillis = limitMs,
                    reminderIntervalMinutes = intervalMin,
                    customReminderMessage = customMsg,
                    enableBreathingDelay = breathing,
                    enableFrictionUnlock = friction
                )
                editingApp = null
            },
            onDelete = if (existingRule != null) {
                {
                    viewModel.deleteRestrictedApp(appInfo.packageName)
                    editingApp = null
                }
            } else null
        )
    }

    if (showNewScheduleDialog || editingSchedule != null) {
        ScheduleEditorDialog(
            existing = editingSchedule,
            restrictedApps = state.restrictedApps,
            onDismiss = {
                showNewScheduleDialog = false
                editingSchedule = null
            },
            onSave = { window ->
                viewModel.saveSchedule(window)
                showNewScheduleDialog = false
                editingSchedule = null
            }
        )
    }

    if (showPinSetupDialog) {
        PinSetupDialog(
            isPinCurrentlySet = state.prefs.isPinEnabled,
            onDismiss = { showPinSetupDialog = false },
            onSavePin = { pin -> viewModel.setFocusPin(pin) }
        )
    }

    pendingPinAction?.let { action ->
        PinVerifyDialog(
            onDismiss = { pendingPinAction = null },
            onVerify = { entered, cb -> viewModel.verifyPin(entered, cb) },
            onVerified = {
                pendingPinAction = null
                action()
            }
        )
    }
}
