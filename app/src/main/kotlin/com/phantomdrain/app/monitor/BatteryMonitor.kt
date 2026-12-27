package com.phantomdrain.app.monitor

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.math.abs

data class BatterySnapshot(
    val levelPct: Int = 0,
    val isCharging: Boolean = false,
    val statusLabel: String = "Unknown",
    val healthLabel: String = "Unknown",
    val currentNowMa: Int = 0,
    val currentAverageMa: Int = 0,
    val voltageMv: Int = 0,
    val temperatureC: Float = 0f,
    val chargeCounterMah: Int = 0,
    val estimatedFullCapacityMah: Int = 0,
    val timestampMs: Long = System.currentTimeMillis()
)

class BatteryMonitor(private val context: Context) {

    fun observeBattery(intervalMs: Long = 2000L): Flow<BatterySnapshot> = flow {
        while (true) {
            emit(readSnapshot())
            delay(intervalMs)
        }
    }

    fun readSnapshot(): BatterySnapshot {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val levelPct = if (level >= 0 && scale > 0) (level * 100) / scale else 0

        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val statusLabel = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
            else -> "Unknown"
        }

        val health = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val healthLabel = when (health) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            else -> "Unknown"
        }

        val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val temperatureC = tempTenths / 10f

        val rawCurrentNow = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val rawCurrentAvg = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)
        val currentNowMa = normalizeCurrentToMa(rawCurrentNow, isCharging)
        val currentAvgMa = normalizeCurrentToMa(rawCurrentAvg, isCharging)

        val chargeCounterUah = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        val chargeCounterMah = if (chargeCounterUah > 0) chargeCounterUah / 1000 else 0
        val estimatedFullCapacityMah = if (chargeCounterMah > 0 && levelPct in 10..100) {
            (chargeCounterMah * 100) / levelPct
        } else {
            0
        }

        return BatterySnapshot(
            levelPct = levelPct,
            isCharging = isCharging,
            statusLabel = statusLabel,
            healthLabel = healthLabel,
            currentNowMa = currentNowMa,
            currentAverageMa = currentAvgMa,
            voltageMv = voltageMv,
            temperatureC = temperatureC,
            chargeCounterMah = chargeCounterMah,
            estimatedFullCapacityMah = estimatedFullCapacityMah,
            timestampMs = System.currentTimeMillis()
        )
    }

    private fun normalizeCurrentToMa(raw: Int, isCharging: Boolean): Int {
        if (raw == Int.MIN_VALUE || raw == 0) return 0
        val absMa = if (abs(raw) > 10000) abs(raw) / 1000 else abs(raw)
        return if (isCharging) -absMa else absMa
    }
}
