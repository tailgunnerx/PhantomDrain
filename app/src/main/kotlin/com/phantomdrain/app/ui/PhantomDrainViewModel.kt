package com.phantomdrain.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.phantomdrain.app.monitor.ActiveBaseline
import com.phantomdrain.app.monitor.AppDrainSuspect
import com.phantomdrain.app.monitor.AppWatchdogMonitor
import com.phantomdrain.app.monitor.BaselineReport
import com.phantomdrain.app.monitor.BaselineSessionManager
import com.phantomdrain.app.monitor.BatteryMonitor
import com.phantomdrain.app.monitor.BatterySnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TroubleshootingStep(
    val id: String,
    val title: String,
    val description: String,
    val checked: Boolean = false
)

data class PhantomDrainUiState(
    val battery: BatterySnapshot = BatterySnapshot(),
    val currentHistoryMa: List<Int> = emptyList(),
    val hasUsagePermission: Boolean = false,
    val suspects: List<AppDrainSuspect> = emptyList(),
    val isScanning: Boolean = false,
    val selectedWindowHours: Int = 6,
    val includeSystemApps: Boolean = false,
    val activeBaseline: ActiveBaseline? = null,
    val lastBaselineReport: BaselineReport? = null,
    val checklist: List<TroubleshootingStep> = defaultChecklist()
)

private fun defaultChecklist() = listOf(
    TroubleshootingStep(
        id = "usage_access",
        title = "1. Grant Usage Access Permission",
        description = "Allows PhantomDrain to correlate per-app background network traffic with screen-off time."
    ),
    TroubleshootingStep(
        id = "baseline_test",
        title = "2. Run a 20-Minute Screen-Off Baseline",
        description = "Start a baseline test below, lock your S23 for 20+ minutes, then analyze whether drain exceeds 2%/hr."
    ),
    TroubleshootingStep(
        id = "check_suspects",
        title = "3. Inspect High-TX Background Apps",
        description = "In the Watchdog tab, look for apps uploading data with <1 min screen time and tap to restrict or uninstall."
    ),
    TroubleshootingStep(
        id = "samsung_sleep",
        title = "4. Add Culprits to Deep Sleeping Apps",
        description = "On Galaxy S23: Settings -> Battery -> Background usage limits -> Deep sleeping apps."
    ),
    TroubleshootingStep(
        id = "adb_dump",
        title = "5. Optional: Deep Wakelock Dump via ADB",
        description = "Connect to a PC and run: adb shell dumpsys batterystats --charged > battery.txt for kernel wakelock details."
    )
)

class PhantomDrainViewModel(application: Application) : AndroidViewModel(application) {

    private val batteryMonitor = BatteryMonitor(application)
    private val watchdogMonitor = AppWatchdogMonitor(application)
    private val baselineManager = BaselineSessionManager(application)

    private val _uiState = MutableStateFlow(
        PhantomDrainUiState(
            hasUsagePermission = watchdogMonitor.hasUsageStatsPermission(),
            activeBaseline = baselineManager.getActiveBaseline()
        )
    )
    val uiState: StateFlow<PhantomDrainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            batteryMonitor.observeBattery(2000L).collect { snapshot ->
                _uiState.update { state ->
                    val updatedHistory = (state.currentHistoryMa + snapshot.currentNowMa).takeLast(40)
                    state.copy(
                        battery = snapshot,
                        currentHistoryMa = updatedHistory
                    )
                }
            }
        }
        refreshPermissionsAndScan()
    }

    fun refreshPermissionsAndScan() {
        val hasPerm = watchdogMonitor.hasUsageStatsPermission()
        _uiState.update { state ->
            state.copy(
                hasUsagePermission = hasPerm,
                checklist = state.checklist.map { step ->
                    if (step.id == "usage_access" && hasPerm) step.copy(checked = true) else step
                }
            )
        }
        if (hasPerm) {
            scanSuspects()
        }
    }

    fun setWindowHours(hours: Int) {
        _uiState.update { it.copy(selectedWindowHours = hours) }
        scanSuspects()
    }

    fun setIncludeSystemApps(include: Boolean) {
        _uiState.update { it.copy(includeSystemApps = include) }
        scanSuspects()
    }

    fun scanSuspects() {
        if (!watchdogMonitor.hasUsageStatsPermission()) return
        val hours = _uiState.value.selectedWindowHours
        val includeSystem = _uiState.value.includeSystemApps

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isScanning = true) }
            val end = System.currentTimeMillis()
            val start = end - (hours * 3_600_000L)
            val results = watchdogMonitor.scanWindow(start, end, includeSystem)
            _uiState.update { it.copy(suspects = results, isScanning = false) }
        }
    }

    fun startBaselineTest() {
        val snapshot = batteryMonitor.readSnapshot()
        val active = baselineManager.startBaseline(snapshot)
        _uiState.update { it.copy(activeBaseline = active, lastBaselineReport = null) }
    }

    fun finishBaselineTest() {
        val includeSystem = _uiState.value.includeSystemApps
        viewModelScope.launch(Dispatchers.IO) {
            val endSnapshot = batteryMonitor.readSnapshot()
            val report = baselineManager.finishBaseline(endSnapshot, watchdogMonitor, includeSystem)
            _uiState.update { state ->
                state.copy(
                    activeBaseline = null,
                    lastBaselineReport = report,
                    checklist = state.checklist.map { step ->
                        if (step.id == "baseline_test" && report != null) step.copy(checked = true) else step
                    }
                )
            }
        }
    }

    fun cancelBaselineTest() {
        baselineManager.clearBaseline()
        _uiState.update { it.copy(activeBaseline = null) }
    }

    fun toggleChecklistStep(stepId: String) {
        _uiState.update { state ->
            state.copy(
                checklist = state.checklist.map { step ->
                    if (step.id == stepId) step.copy(checked = !step.checked) else step
                }
            )
        }
    }
}
