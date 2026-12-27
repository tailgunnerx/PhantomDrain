package com.phantomdrain.app.monitor

import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import android.os.Process

data class AppDrainSuspect(
    val packageName: String,
    val appName: String,
    val txBytes: Long,
    val rxBytes: Long,
    val foregroundTimeMs: Long,
    val standbyBucketLabel: String,
    val suspicionScore: Int,
    val reasons: List<String>,
    val isSystemApp: Boolean
) {
    val totalBytes: Long get() = txBytes + rxBytes
}

class AppWatchdogMonitor(private val context: Context) {

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun scanWindow(
        startTimeMs: Long,
        endTimeMs: Long,
        includeSystemApps: Boolean = false
    ): List<AppDrainSuspect> {
        if (!hasUsageStatsPermission()) return emptyList()

        val pm = context.packageManager
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val networkStatsManager = context.getSystemService(Context.NETWORK_STATS_SERVICE) as NetworkStatsManager

        val uidTx = mutableMapOf<Int, Long>()
        val uidRx = mutableMapOf<Int, Long>()

        collectNetworkType(networkStatsManager, ConnectivityManager.TYPE_WIFI, startTimeMs, endTimeMs, uidTx, uidRx)
        collectNetworkType(networkStatsManager, ConnectivityManager.TYPE_MOBILE, startTimeMs, endTimeMs, uidTx, uidRx)

        val usageMap = mutableMapOf<String, Long>()
        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_BEST,
            startTimeMs,
            endTimeMs
        ) ?: emptyList()

        for (stat in stats) {
            val prev = usageMap[stat.packageName] ?: 0L
            usageMap[stat.packageName] = prev + stat.totalTimeInForeground
        }

        val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        val suspects = mutableListOf<AppDrainSuspect>()

        for (appInfo in installedApps) {
            if (appInfo.packageName == context.packageName) continue
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (isSystem && !includeSystemApps) continue

            val tx = uidTx[appInfo.uid] ?: 0L
            val rx = uidRx[appInfo.uid] ?: 0L
            val fgMs = usageMap[appInfo.packageName] ?: 0L

            if (tx == 0L && rx == 0L && fgMs == 0L) continue

            val reasons = mutableListOf<String>()
            var score = 0

            val totalMb = (tx + rx) / (1024.0 * 1024.0)
            val txMb = tx / (1024.0 * 1024.0)
            val fgMinutes = fgMs / 60_000.0
            val isKeyboardApp = appInfo.packageName.contains("inputmethod", ignoreCase = true) ||
                appInfo.packageName.contains("keyboard", ignoreCase = true)

            if (isKeyboardApp) {
                if (totalMb >= 25.0) {
                    score += 35
                    reasons.add("Keyboard app used unusually high data (%.1f MB)".format(totalMb))
                } else {
                    reasons.add("Keyboard/IME app (normal background sync)")
                }
            } else {
                if (totalMb >= 1.0 && fgMinutes < 1.0) {
                    score += 45
                    reasons.add("Used %.1f MB with <1 min screen time".format(totalMb))
                } else if (totalMb >= 5.0 && fgMinutes < 5.0) {
                    score += 30
                    reasons.add("Heavy background transfer (%.1f MB)".format(totalMb))
                }

                if (txMb >= 0.5 && tx > rx && fgMinutes < 2.0) {
                    score += 35
                    reasons.add("High outbound upload (%.1f MB sent)".format(txMb))
                } else if (txMb >= 2.0) {
                    score += 15
                    reasons.add("Uploaded %.1f MB".format(txMb))
                }

                if (totalMb >= 10.0) {
                    score += 15
                } else if (totalMb >= 0.2 && fgMinutes == 0.0) {
                    score += 20
                    reasons.add("Background network activity while unused")
                }
            }

            val finalScore = score.coerceIn(0, 100)
            val appName = runCatching { pm.getApplicationLabel(appInfo).toString() }
                .getOrDefault(appInfo.packageName)

            suspects.add(
                AppDrainSuspect(
                    packageName = appInfo.packageName,
                    appName = appName,
                    txBytes = tx,
                    rxBytes = rx,
                    foregroundTimeMs = fgMs,
                    standbyBucketLabel = if (fgMinutes < 1.0 && totalMb > 0.2) "Background Active" else "Normal",
                    suspicionScore = finalScore,
                    reasons = reasons.ifEmpty { listOf("Normal foreground/background balance") },
                    isSystemApp = isSystem
                )
            )
        }

        return suspects.sortedWith(
            compareByDescending<AppDrainSuspect> { it.suspicionScore }
                .thenByDescending { it.totalBytes }
        )
    }

    private fun collectNetworkType(
        manager: NetworkStatsManager,
        networkType: Int,
        startTimeMs: Long,
        endTimeMs: Long,
        uidTx: MutableMap<Int, Long>,
        uidRx: MutableMap<Int, Long>
    ) {
        try {
            val stats = manager.querySummary(networkType, null, startTimeMs, endTimeMs)
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                val uid = bucket.uid
                if (uid > 0) {
                    uidTx[uid] = (uidTx[uid] ?: 0L) + bucket.txBytes
                    uidRx[uid] = (uidRx[uid] ?: 0L) + bucket.rxBytes
                }
            }
            stats.close()
        } catch (_: Exception) {
        }
    }
}
