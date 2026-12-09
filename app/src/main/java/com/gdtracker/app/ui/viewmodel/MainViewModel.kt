package com.gdtracker.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gdtracker.app.GDTrackerApp
import com.gdtracker.app.data.local.datastore.UserPrefsState
import com.gdtracker.app.data.local.db.DailyUsageStatEntity
import com.gdtracker.app.data.local.db.RestrictedAppEntity
import com.gdtracker.app.data.local.db.ScheduleWindowEntity
import com.gdtracker.app.data.system.InstalledAppInfo
import com.gdtracker.app.data.system.PermissionHelper
import com.gdtracker.app.data.system.PermissionStatus
import com.gdtracker.app.overlay.FloatingPillPayload
import com.gdtracker.app.overlay.PillTone
import com.gdtracker.app.service.MonitoringService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class MainUiState(
    val permissionStatus: PermissionStatus = PermissionStatus(),
    val prefs: UserPrefsState = UserPrefsState(),
    val restrictedApps: List<RestrictedAppEntity> = emptyList(),
    val schedules: List<ScheduleWindowEntity> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val installedAppMap: Map<String, InstalledAppInfo> = emptyMap(),
    val weeklyStats: List<DailyUsageStatEntity> = emptyList(),
    val isWeekend: Boolean = false,
    val isLoadingApps: Boolean = true
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GDTrackerApp
    private val restrictedDao = app.database.restrictedAppDao()
    private val scheduleDao = app.database.scheduleWindowDao()
    private val statsDao = app.database.dailyUsageStatDao()
    private val prefsRepo = app.prefsRepository

    private val permissionFlow = MutableStateFlow(PermissionHelper.checkAll(application))
    private val installedAppsFlow = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val isLoadingAppsFlow = MutableStateFlow(true)

    private val sevenDaysAgoDate: String = run {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -6) }
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(cal.timeInMillis))
    }

    val uiState: StateFlow<MainUiState> = combine(
        permissionFlow,
        prefsRepo.prefsFlow,
        restrictedDao.observeAll(),
        scheduleDao.observeAll(),
        installedAppsFlow,
        statsDao.observeSince(sevenDaysAgoDate),
        isLoadingAppsFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val perms = values[0] as PermissionStatus
        val prefs = values[1] as UserPrefsState
        @Suppress("UNCHECKED_CAST")
        val restricted = values[2] as List<RestrictedAppEntity>
        @Suppress("UNCHECKED_CAST")
        val schedules = values[3] as List<ScheduleWindowEntity>
        @Suppress("UNCHECKED_CAST")
        val installed = values[4] as List<InstalledAppInfo>
        @Suppress("UNCHECKED_CAST")
        val stats = values[5] as List<DailyUsageStatEntity>
        val loading = values[6] as Boolean

        MainUiState(
            permissionStatus = perms,
            prefs = prefs,
            restrictedApps = restricted,
            schedules = schedules,
            installedApps = installed,
            installedAppMap = installed.associateBy { it.packageName },
            weeklyStats = stats,
            isWeekend = app.gamificationEngine.isWeekend(),
            isLoadingApps = loading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    init {
        refreshInstalledApps()
        ensureMonitoringRunningIfNeeded()
    }

    fun onResumeRefresh() {
        permissionFlow.value = PermissionHelper.checkAll(app)
        refreshLiveUsageSnapshot()
        ensureMonitoringRunningIfNeeded()
    }

    private fun ensureMonitoringRunningIfNeeded() {
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = prefsRepo.getSnapshot()
            if (prefs.isMonitoringEnabled || prefs.isStrictFocusActive()) {
                MonitoringService.start(app)
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            isLoadingAppsFlow.value = true
            installedAppsFlow.value = app.installedAppsRepository.getLaunchableApps()
            isLoadingAppsFlow.value = false
        }
    }

    fun refreshLiveUsageSnapshot() {
        viewModelScope.launch(Dispatchers.IO) {
            if (!PermissionHelper.hasUsageStatsPermission(app)) return@launch
            val snapshot = app.usageStatsHelper.captureTodaySnapshot()
            app.gamificationEngine.evaluateDayRolloverIfNeeded(snapshot.dateString)
            val apps = restrictedDao.getAll()
            val now = System.currentTimeMillis()
            for (rule in apps) {
                val used = snapshot.todayUsageByPackage[rule.packageName] ?: 0L
                val over = rule.dailyLimitMillis > 0L && used >= rule.dailyLimitMillis && !rule.isEmergencyGraceActive(now)
                restrictedDao.updateUsageSnapshot(
                    packageName = rule.packageName,
                    usageMillis = used,
                    isBlocked = over,
                    date = snapshot.dateString
                )
            }
        }
    }

    fun toggleMonitoring(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setMonitoringEnabled(enabled)
            if (enabled) {
                MonitoringService.start(app)
            } else if (!prefsRepo.getSnapshot().isStrictFocusActive()) {
                MonitoringService.stop(app)
            }
        }
    }

    fun startStrictFocus(minutes: Int) {
        viewModelScope.launch {
            val until = System.currentTimeMillis() + minutes * 60_000L
            prefsRepo.setStrictFocusUntil(until)
            MonitoringService.start(app)
        }
    }

    fun stopStrictFocus() {
        viewModelScope.launch {
            prefsRepo.setStrictFocusUntil(0L)
        }
    }

    fun saveRestrictedApp(
        packageName: String,
        appName: String,
        dailyLimitMillis: Long,
        reminderIntervalMinutes: Int,
        customReminderMessage: String,
        enableBreathingDelay: Boolean,
        enableFrictionUnlock: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = restrictedDao.getByPackage(packageName)
            val snapshot = if (PermissionHelper.hasUsageStatsPermission(app)) {
                app.usageStatsHelper.captureTodaySnapshot()
            } else null
            val currentUsage = snapshot?.todayUsageByPackage?.get(packageName)
                ?: existing?.todayUsageMillis ?: 0L
            val todayStr = snapshot?.dateString ?: app.usageStatsHelper.getTodayDateString()

            val entity = (existing ?: RestrictedAppEntity(
                packageName = packageName,
                appName = appName,
                dailyLimitMillis = dailyLimitMillis
            )).copy(
                appName = appName,
                dailyLimitMillis = dailyLimitMillis,
                reminderIntervalMinutes = reminderIntervalMinutes,
                customReminderMessage = customReminderMessage.ifBlank { "Stay focused — protect your time" },
                enableBreathingDelay = enableBreathingDelay,
                enableFrictionUnlock = enableFrictionUnlock,
                todayUsageMillis = currentUsage,
                lastUpdatedDate = todayStr,
                isBlocked = dailyLimitMillis > 0L && currentUsage >= dailyLimitMillis
            )
            restrictedDao.upsert(entity)
            if (prefsRepo.getSnapshot().isMonitoringEnabled) {
                MonitoringService.start(app)
            }
        }
    }

    fun deleteRestrictedApp(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            restrictedDao.deleteByPackage(packageName)
        }
    }

    fun saveSchedule(window: ScheduleWindowEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            scheduleDao.upsert(window)
            if (prefsRepo.getSnapshot().isMonitoringEnabled) {
                MonitoringService.start(app)
            }
        }
    }

    fun toggleSchedule(id: Long, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            scheduleDao.setEnabled(id, enabled)
        }
    }

    fun deleteSchedule(window: ScheduleWindowEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            scheduleDao.delete(window)
        }
    }

    fun redeemRolloverMinutes(packageName: String, minutes: Int = 15) {
        viewModelScope.launch(Dispatchers.IO) {
            val rule = restrictedDao.getByPackage(packageName) ?: return@launch
            if (prefsRepo.redeemRolloverMinutes(minutes)) {
                restrictedDao.upsert(
                    rule.copy(
                        dailyLimitMillis = rule.dailyLimitMillis + minutes * 60_000L,
                        isBlocked = false
                    )
                )
            }
        }
    }

    fun setFocusPin(pin: String?) {
        viewModelScope.launch {
            prefsRepo.setFocusPin(pin)
        }
    }

    fun verifyPin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(prefsRepo.verifyPin(pin))
        }
    }

    fun previewFloatingPill(tone: PillTone) {
        val payload = when (tone) {
            PillTone.GENTLE -> FloatingPillPayload(
                appName = "Sample App",
                title = "Sample App • 20m used",
                subtitle = "20m used — that's ~10 pages of a book. Keep your streak alive!",
                tone = PillTone.GENTLE,
                usagePercent = 35
            )
            PillTone.ACCOUNTABILITY -> FloatingPillPayload(
                appName = "Sample App",
                title = "Sample App • 12m left",
                subtitle = "12m remaining — Put the phone down and get back to work",
                tone = PillTone.ACCOUNTABILITY,
                usagePercent = 76
            )
            PillTone.URGENT -> FloatingPillPayload(
                appName = "Sample App",
                title = "Almost out of time • Sample App",
                subtitle = "Only 2m left before Sample App locks!",
                tone = PillTone.URGENT,
                usagePercent = 94
            )
        }
        app.overlayController.showFloatingPill(payload)
    }

    fun previewBreathingOverlay() {
        app.overlayController.showBreathingDelayOverlay(
            packageName = "preview",
            appName = "Social Media",
            onProceed = {},
            onGoBackHome = {}
        )
    }
}
