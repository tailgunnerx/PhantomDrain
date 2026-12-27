package com.phantomdrain.app.monitor

import android.content.Context
import kotlin.math.max

data class ActiveBaseline(
    val startTimeMs: Long,
    val startLevelPct: Int,
    val startChargeCounterMah: Int,
    val startTempC: Float
)

data class BaselineReport(
    val durationMinutes: Double,
    val batteryDropPct: Int,
    val drainPctPerHour: Double,
    val mahUsed: Int,
    val verdictTitle: String,
    val verdictDetail: String,
    val isAbnormal: Boolean,
    val topSuspects: List<AppDrainSuspect>
)

class BaselineSessionManager(context: Context) {

    private val prefs = context.getSharedPreferences("phantom_drain_baseline", Context.MODE_PRIVATE)

    fun getActiveBaseline(): ActiveBaseline? {
        val start = prefs.getLong(KEY_START_TIME, -1L)
        if (start <= 0L) return null
        return ActiveBaseline(
            startTimeMs = start,
            startLevelPct = prefs.getInt(KEY_START_LEVEL, 0),
            startChargeCounterMah = prefs.getInt(KEY_START_MAH, 0),
            startTempC = prefs.getFloat(KEY_START_TEMP, 0f)
        )
    }

    fun startBaseline(snapshot: BatterySnapshot): ActiveBaseline {
        val baseline = ActiveBaseline(
            startTimeMs = System.currentTimeMillis(),
            startLevelPct = snapshot.levelPct,
            startChargeCounterMah = snapshot.chargeCounterMah,
            startTempC = snapshot.temperatureC
        )
        prefs.edit()
            .putLong(KEY_START_TIME, baseline.startTimeMs)
            .putInt(KEY_START_LEVEL, baseline.startLevelPct)
            .putInt(KEY_START_MAH, baseline.startChargeCounterMah)
            .putFloat(KEY_START_TEMP, baseline.startTempC)
            .apply()
        return baseline
    }

    fun finishBaseline(
        endSnapshot: BatterySnapshot,
        watchdog: AppWatchdogMonitor,
        includeSystemApps: Boolean
    ): BaselineReport? {
        val active = getActiveBaseline() ?: return null
        val endTimeMs = System.currentTimeMillis()
        clearBaseline()

        val durationMs = max(1_000L, endTimeMs - active.startTimeMs)
        val durationMinutes = durationMs / 60_000.0
        val durationHours = durationMs / 3_600_000.0

        val dropPct = max(0, active.startLevelPct - endSnapshot.levelPct)
        val drainPerHour = if (durationHours > 0.001) dropPct / durationHours else 0.0
        val mahUsed = if (active.startChargeCounterMah > 0 && endSnapshot.chargeCounterMah > 0) {
            max(0, active.startChargeCounterMah - endSnapshot.chargeCounterMah)
        } else {
            0
        }

        val suspects = watchdog.scanWindow(active.startTimeMs, endTimeMs, includeSystemApps).take(5)

        val (title, detail, abnormal) = when {
            durationMinutes < 5.0 -> Triple(
                "Short Sample (%.1f min)".format(durationMinutes),
                "Run a 15-30 minute screen-off test for an accurate phantom drain verdict.",
                false
            )
            drainPerHour >= 5.0 -> Triple(
                "Abnormal Phantom Drain",
                "Losing %.1f%%/hr with the screen off is unusually high. Check the top suspects below or restrict background data.".format(drainPerHour),
                true
            )
            drainPerHour >= 2.0 -> Triple(
                "Elevated Standby Drain",
                "Losing %.1f%%/hr is slightly above ideal (<2%%/hr). Review background network activity and Deep Sleeping Apps.".format(drainPerHour),
                false
            )
            else -> Triple(
                "Healthy Standby Drain",
                "Losing %.1f%%/hr is normal for standby. If the phone still dies suddenly, suspect battery cell wear.".format(drainPerHour),
                false
            )
        }

        return BaselineReport(
            durationMinutes = durationMinutes,
            batteryDropPct = dropPct,
            drainPctPerHour = drainPerHour,
            mahUsed = mahUsed,
            verdictTitle = title,
            verdictDetail = detail,
            isAbnormal = abnormal,
            topSuspects = suspects
        )
    }

    fun clearBaseline() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_START_TIME = "start_time_ms"
        private const val KEY_START_LEVEL = "start_level_pct"
        private const val KEY_START_MAH = "start_mah"
        private const val KEY_START_TEMP = "start_temp_c"
    }
}
