package com.phantomdrain.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.phantomdrain.app.monitor.AppDrainSuspect
import com.phantomdrain.app.monitor.BatterySnapshot
import com.phantomdrain.app.ui.theme.AmberWarn
import com.phantomdrain.app.ui.theme.CrimsonAlert
import com.phantomdrain.app.ui.theme.CyanAccent
import com.phantomdrain.app.ui.theme.EmeraldOk
import com.phantomdrain.app.ui.theme.SlateBg
import com.phantomdrain.app.ui.theme.SlateSurface
import com.phantomdrain.app.ui.theme.SlateSurfaceVariant
import com.phantomdrain.app.ui.theme.TextPrimary
import com.phantomdrain.app.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhantomDrainApp(viewModel: PhantomDrainViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionsAndScan()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = SlateBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "PhantomDrain",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = when (selectedTab) {
                                0 -> "Live Battery & Cell Health"
                                1 -> "Background Data Watchdog"
                                else -> "Guided Drain Troubleshooting"
                            },
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SlateBg)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = SlateSurface) {
                val tabs = listOf("Monitor", "Watchdog", "Troubleshoot")
                tabs.forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (selectedTab == index) CyanAccent else TextSecondary.copy(alpha = 0.4f))
                            )
                        },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (selectedTab) {
                0 -> MonitorTab(state.battery, state.currentHistoryMa)
                1 -> WatchdogTab(
                    state = state,
                    onSelectWindow = viewModel::setWindowHours,
                    onToggleSystem = viewModel::setIncludeSystemApps,
                    onRefresh = viewModel::scanSuspects
                )
                2 -> TroubleshootTab(
                    state = state,
                    onStartBaseline = viewModel::startBaselineTest,
                    onFinishBaseline = viewModel::finishBaselineTest,
                    onCancelBaseline = viewModel::cancelBaselineTest,
                    onToggleStep = viewModel::toggleChecklistStep
                )
            }
        }
    }
}

@Composable
private fun MonitorTab(battery: BatterySnapshot, historyMa: List<Int>) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            BatteryHeroCard(battery)
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Current Draw",
                    value = "${battery.currentNowMa} mA",
                    subtitle = if (battery.isCharging) "Charging" else if (battery.currentNowMa > 600) "High Drain" else "Normal Draw",
                    accent = when {
                        battery.isCharging -> EmeraldOk
                        battery.currentNowMa > 600 -> CrimsonAlert
                        battery.currentNowMa > 350 -> AmberWarn
                        else -> CyanAccent
                    },
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Temperature",
                    value = "%.1f °C".format(battery.temperatureC),
                    subtitle = if (battery.temperatureC >= 40f) "Running Hot" else "Normal Temp",
                    accent = if (battery.temperatureC >= 40f) CrimsonAlert else EmeraldOk,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "Voltage",
                    value = "%.2f V".format(battery.voltageMv / 1000f),
                    subtitle = "Health: ${battery.healthLabel}",
                    accent = CyanAccent,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "Est. Capacity",
                    value = if (battery.estimatedFullCapacityMah > 0) "${battery.estimatedFullCapacityMah} mAh" else "N/A",
                    subtitle = "S23 rated: ~3900 mAh",
                    accent = if (battery.estimatedFullCapacityMah in 1..3100) AmberWarn else EmeraldOk,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            CurrentSparklineCard(historyMa)
        }
    }
}

@Composable
private fun BatteryHeroCard(battery: BatterySnapshot) {
    val ringColor = when {
        battery.isCharging -> EmeraldOk
        battery.levelPct <= 20 -> CrimsonAlert
        battery.levelPct <= 40 -> AmberWarn
        else -> CyanAccent
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(96.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = SlateSurfaceVariant,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = (battery.levelPct / 100f) * 360f,
                        useCenter = false,
                        style = stroke
                    )
                }
                Text(
                    text = "${battery.levelPct}%",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(20.dp))
            Column {
                Text(
                    text = battery.statusLabel,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ringColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Avg draw: ${battery.currentAverageMa} mA",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
                if (battery.chargeCounterMah > 0) {
                    Text(
                        text = "Remaining: ~${battery.chargeCounterMah} mAh",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, fontSize = 12.sp, color = TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = accent)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = subtitle, fontSize = 12.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CurrentSparklineCard(historyMa: List<Int>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Live Current Draw (mA)", fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Text("Positive = discharging, negative = charging", fontSize = 12.sp, color = TextSecondary)
            Spacer(modifier = Modifier.height(12.dp))
            if (historyMa.size < 2) {
                Text("Sampling battery current...", fontSize = 13.sp, color = TextSecondary)
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                ) {
                    val maxAbs = max(200, historyMa.maxOf { abs(it) }).toFloat()
                    val stepX = size.width / (historyMa.size - 1).coerceAtLeast(1)
                    val path = Path()
                    historyMa.forEachIndexed { idx, value ->
                        val x = idx * stepX
                        val normalized = (value / maxAbs).coerceIn(-1f, 1f)
                        val y = size.height * 0.5f - (normalized * size.height * 0.45f)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawLine(
                        color = SlateSurfaceVariant,
                        start = Offset(0f, size.height * 0.5f),
                        end = Offset(size.width, size.height * 0.5f),
                        strokeWidth = 2f
                    )
                    drawPath(
                        path = path,
                        color = CyanAccent,
                        style = Stroke(width = 4f, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

@Composable
private fun WatchdogTab(
    state: PhantomDrainUiState,
    onSelectWindow: (Int) -> Unit,
    onToggleSystem: (Boolean) -> Unit,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (!state.hasUsagePermission) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateSurfaceVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Usage Access Required",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = AmberWarn
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Grant Usage Access so PhantomDrain can inspect per-app background network traffic and screen-off activity.",
                            fontSize = 13.sp,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { openUsageAccessSettings(context) }) {
                            Text("Open Usage Access Settings")
                        }
                    }
                }
            }
        } else {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(1, 6, 24).forEach { hours ->
                        FilterChip(
                            selected = state.selectedWindowHours == hours,
                            onClick = { onSelectWindow(hours) },
                            label = { Text("${hours}h") }
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = onRefresh) {
                        Text("Rescan")
                    }
                }
            }
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Include system apps", fontSize = 14.sp, color = TextSecondary)
                    Switch(checked = state.includeSystemApps, onCheckedChange = onToggleSystem)
                }
            }
            if (state.isScanning) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CyanAccent)
                    }
                }
            } else if (state.suspects.isEmpty()) {
                item {
                    Text(
                        "No active background data suspects found in the last ${state.selectedWindowHours}h.",
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            } else {
                items(state.suspects, key = { it.packageName }) { suspect ->
                    SuspectCard(suspect = suspect, onClick = { openAppInfo(context, suspect.packageName) })
                }
            }
        }
    }
}

@Composable
private fun SuspectCard(suspect: AppDrainSuspect, onClick: () -> Unit) {
    val badgeColor = when {
        suspect.suspicionScore >= 60 -> CrimsonAlert
        suspect.suspicionScore >= 30 -> AmberWarn
        else -> EmeraldOk
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = suspect.appName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = suspect.packageName,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeColor.copy(alpha = 0.18f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Risk ${suspect.suspicionScore}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Up: ${formatBytes(suspect.txBytes)}  •  Down: ${formatBytes(suspect.rxBytes)}  •  Screen: ${suspect.foregroundTimeMs / 60_000}m",
                fontSize = 12.sp,
                color = CyanAccent
            )
            Spacer(modifier = Modifier.height(4.dp))
            suspect.reasons.forEach { reason ->
                Text(text = "• $reason", fontSize = 12.sp, color = TextSecondary)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "Tap to open Android App Info (Restrict / Force Stop)", fontSize = 11.sp, color = TextSecondary.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun TroubleshootTab(
    state: PhantomDrainUiState,
    onStartBaseline: () -> Unit,
    onFinishBaseline: () -> Unit,
    onCancelBaseline: () -> Unit,
    onToggleStep: (String) -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Screen-Off Baseline Test", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    if (state.activeBaseline == null) {
                        Text(
                            "Start a baseline, turn off your screen for 15-30 minutes, then return and tap Analyze to measure exact standby %/hr and catch background data spikes.",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onStartBaseline, modifier = Modifier.fillMaxWidth()) {
                            Text("Start Screen-Off Baseline")
                        }
                    } else {
                        val elapsedMin = ((System.currentTimeMillis() - state.activeBaseline.startTimeMs) / 60_000.0)
                        Text(
                            "Baseline running since ${state.activeBaseline.startLevelPct}% (%.1f min elapsed). Lock your phone, wait 15-30 min, then analyze.".format(elapsedMin),
                            fontSize = 13.sp,
                            color = CyanAccent
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onFinishBaseline, modifier = Modifier.weight(1f)) {
                                Text("Analyze Now")
                            }
                            OutlinedButton(
                                onClick = onCancelBaseline,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAlert)
                            ) {
                                Text("Cancel")
                            }
                        }
                    }

                    state.lastBaselineReport?.let { report ->
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (report.isAbnormal) CrimsonAlert.copy(alpha = 0.15f) else EmeraldOk.copy(alpha = 0.15f))
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(
                                    text = report.verdictTitle,
                                    fontWeight = FontWeight.Bold,
                                    color = if (report.isAbnormal) CrimsonAlert else EmeraldOk
                                )
                                Text(
                                    text = "Dropped ${report.batteryDropPct}% in %.1f min (%.1f%%/hr)".format(
                                        report.durationMinutes,
                                        report.drainPctPerHour
                                    ),
                                    fontSize = 13.sp,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = report.verdictDetail, fontSize = 12.sp, color = TextSecondary)
                                if (report.topSuspects.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Active during test:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                    report.topSuspects.forEach { suspect ->
                                        Text(
                                            text = "• ${suspect.appName} (${formatBytes(suspect.totalBytes)})",
                                            fontSize = 12.sp,
                                            color = CyanAccent,
                                            modifier = Modifier.clickable { openAppInfo(context, suspect.packageName) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "S23 Troubleshooting Methodology",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        items(state.checklist, key = { it.id }) { step ->
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleStep(step.id) }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Checkbox(checked = step.checked, onCheckedChange = { onToggleStep(step.id) })
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(text = step.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = step.description, fontSize = 12.sp, color = TextSecondary)
                    }
                }
            }
        }
    }
}

private fun openUsageAccessSettings(context: Context) {
    val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

private fun openAppInfo(context: Context, packageName: String) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
        bytes >= 1024 -> "%.0f KB".format(bytes / 1024.0)
        else -> "$bytes B"
    }
}
