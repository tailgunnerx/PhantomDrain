package com.phantomdrain.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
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
import com.phantomdrain.app.monitor.ChargerQuality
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
    var showSettingsMenu by remember { mutableStateOf(false) }
    var showChangelogDialog by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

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
                actions = {
                    IconButton(onClick = { showSettingsMenu = true }) {
                        Icon(
                            imageVector = SettingsIcon,
                            contentDescription = "Settings",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SlateBg)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = SlateSurface) {
                val tabs = listOf(
                    "Monitor" to BatteryNavIcon,
                    "Watchdog" to ShieldNavIcon,
                    "Troubleshoot" to ChecklistNavIcon
                )
                tabs.forEachIndexed { index, (label, icon) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (selectedTab == index) CyanAccent else TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                color = if (selectedTab == index) CyanAccent else TextSecondary
                            )
                        }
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

        if (showSettingsMenu) {
            AlertDialog(
                onDismissRequest = { showSettingsMenu = false },
                containerColor = SlateSurface,
                title = {
                    Text("Settings", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = "Include system apps",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Show Android & Samsung system packages in Watchdog scans",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = state.includeSystemApps,
                                onCheckedChange = viewModel::setIncludeSystemApps
                            )
                        }
                        HorizontalDivider(color = SlateSurfaceVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showSettingsMenu = false
                                    showChangelogDialog = true
                                }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Changelog",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "v1.2 • What's new in PhantomDrain",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val intent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://github.com/tailgunnerx/PhantomDrain")
                                    ).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "GitHub Repository",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "github.com/tailgunnerx/PhantomDrain",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CyanAccent
                                )
                            }
                            Icon(
                                imageVector = OpenInNewIcon,
                                contentDescription = "Open GitHub Repository",
                                tint = CyanAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSettingsMenu = false }) {
                        Text("Close", color = CyanAccent)
                    }
                }
            )
        }

        if (showChangelogDialog) {
            AlertDialog(
                onDismissRequest = { showChangelogDialog = false },
                containerColor = SlateSurface,
                title = {
                    Text("Changelog", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("v1.2", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("2026-12-27", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
                            }
                            Text(
                                text = "• Added Charger Quality Rating (Best / Good / OK / Slow / Very Bad) with live wattage and cable diagnostics.\n• Added Ampere-style Light & Dark Home Screen Widgets.\n• Fixed status bar & navigation bar icon contrast on dark theme.\n• Added vector navigation icons, polished card borders, and reduced keyboard false positives.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        HorizontalDivider(color = SlateSurfaceVariant)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("v1.1", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("2026-12-27", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
                            }
                            Text(
                                text = "• Added Settings menu in the top bar with Changelog viewer and GitHub repository link.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        HorizontalDivider(color = SlateSurfaceVariant)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("v1.0", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("2026-12-07", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
                            }
                            Text(
                                text = "• Live Battery & Cell Health monitor with real-time mA draw, temperature, voltage, estimated capacity, and current sparkline.\n• Background Data Watchdog correlating Wi-Fi/mobile traffic against foreground time.\n• Screen-Off Baseline Test and 5-step S23 troubleshooting checklist.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showChangelogDialog = false }) {
                        Text("Close", color = CyanAccent)
                    }
                }
            )
        }
    }
}

private val SettingsIcon: ImageVector by lazy {
    ImageVector.Builder("Settings", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.White), pathFillType = PathFillType.EvenOdd) {
            moveTo(19.14f, 12.94f)
            curveTo(19.18f, 12.64f, 19.2f, 12.33f, 19.2f, 12f)
            curveTo(19.2f, 11.68f, 19.18f, 11.36f, 19.13f, 11.06f)
            lineTo(21.16f, 9.48f)
            curveTo(21.34f, 9.34f, 21.39f, 9.07f, 21.28f, 8.87f)
            lineTo(19.36f, 5.55f)
            curveTo(19.24f, 5.33f, 18.99f, 5.26f, 18.77f, 5.33f)
            lineTo(16.38f, 6.29f)
            curveTo(15.88f, 5.91f, 15.35f, 5.59f, 14.76f, 5.35f)
            lineTo(14.4f, 2.81f)
            curveTo(14.36f, 2.57f, 14.16f, 2.4f, 13.92f, 2.4f)
            horizontalLineTo(10.08f)
            curveTo(9.84f, 2.4f, 9.65f, 2.57f, 9.61f, 2.81f)
            lineTo(9.25f, 5.35f)
            curveTo(8.66f, 5.59f, 8.12f, 5.92f, 7.63f, 6.29f)
            lineTo(5.24f, 5.33f)
            curveTo(5.02f, 5.25f, 4.77f, 5.33f, 4.65f, 5.55f)
            lineTo(2.74f, 8.87f)
            curveTo(2.62f, 9.08f, 2.66f, 9.34f, 2.86f, 9.48f)
            lineTo(4.89f, 11.06f)
            curveTo(4.84f, 11.36f, 4.8f, 11.69f, 4.8f, 12f)
            curveTo(4.8f, 12.31f, 4.82f, 12.64f, 4.87f, 12.94f)
            lineTo(2.84f, 14.52f)
            curveTo(2.66f, 14.66f, 2.61f, 14.93f, 2.72f, 15.13f)
            lineTo(4.64f, 18.45f)
            curveTo(4.76f, 18.67f, 5.01f, 18.74f, 5.23f, 18.67f)
            lineTo(7.62f, 17.71f)
            curveTo(8.12f, 18.09f, 8.65f, 18.41f, 9.24f, 18.65f)
            lineTo(9.6f, 21.19f)
            curveTo(9.65f, 21.43f, 9.84f, 21.6f, 10.08f, 21.6f)
            horizontalLineTo(13.92f)
            curveTo(14.16f, 21.6f, 14.36f, 21.43f, 14.39f, 21.19f)
            lineTo(14.75f, 18.65f)
            curveTo(15.34f, 18.41f, 15.88f, 18.09f, 16.37f, 17.71f)
            lineTo(18.76f, 18.67f)
            curveTo(18.98f, 18.75f, 19.23f, 18.67f, 19.35f, 18.45f)
            lineTo(21.27f, 15.13f)
            curveTo(21.39f, 14.91f, 21.34f, 14.66f, 21.15f, 14.52f)
            lineTo(19.14f, 12.94f)
            close()
            moveTo(12f, 15.6f)
            curveTo(10.02f, 15.6f, 8.4f, 13.98f, 8.4f, 12f)
            curveTo(8.4f, 10.02f, 10.02f, 8.4f, 12f, 8.4f)
            curveTo(13.98f, 8.4f, 15.6f, 10.02f, 15.6f, 12f)
            curveTo(15.6f, 13.98f, 13.98f, 15.6f, 12f, 15.6f)
            close()
        }
    }.build()
}

private val BatteryNavIcon: ImageVector by lazy {
    ImageVector.Builder("BatteryNav", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(15.67f, 4f)
            horizontalLineTo(14f)
            verticalLineTo(2f)
            horizontalLineTo(10f)
            verticalLineTo(4f)
            horizontalLineTo(8.33f)
            curveTo(7.6f, 4f, 7f, 4.6f, 7f, 5.33f)
            verticalLineTo(20.67f)
            curveTo(7f, 21.4f, 7.6f, 22f, 8.33f, 22f)
            horizontalLineTo(15.67f)
            curveTo(16.4f, 22f, 17f, 21.4f, 17f, 20.67f)
            verticalLineTo(5.33f)
            curveTo(17f, 4.6f, 16.4f, 4f, 15.67f, 4f)
            close()
            moveTo(11f, 20f)
            verticalLineTo(14.5f)
            horizontalLineTo(9f)
            lineTo(13f, 7f)
            verticalLineTo(12.5f)
            horizontalLineTo(15f)
            lineTo(11f, 20f)
            close()
        }
    }.build()
}

private val ShieldNavIcon: ImageVector by lazy {
    ImageVector.Builder("ShieldNav", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f)
            lineTo(4f, 5f)
            verticalLineTo(11.09f)
            curveTo(4f, 16.14f, 7.41f, 20.85f, 12f, 22f)
            curveTo(16.59f, 20.85f, 20f, 16.14f, 20f, 11.09f)
            verticalLineTo(5f)
            lineTo(12f, 2f)
            close()
            moveTo(12f, 11.99f)
            horizontalLineTo(18f)
            curveTo(17.53f, 15.56f, 15.27f, 18.74f, 12f, 19.93f)
            verticalLineTo(12f)
            horizontalLineTo(6f)
            verticalLineTo(6.3f)
            lineTo(12f, 4.19f)
            verticalLineTo(11.99f)
            close()
        }
    }.build()
}

private val ChecklistNavIcon: ImageVector by lazy {
    ImageVector.Builder("ChecklistNav", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(19f, 3f)
            horizontalLineTo(5f)
            curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
            verticalLineTo(19f)
            curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
            horizontalLineTo(19f)
            curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
            verticalLineTo(5f)
            curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
            close()
            moveTo(10.5f, 16.5f)
            lineTo(6.5f, 12.5f)
            lineTo(7.91f, 11.09f)
            lineTo(10.5f, 13.67f)
            lineTo(16.09f, 8.09f)
            lineTo(17.5f, 9.5f)
            lineTo(10.5f, 16.5f)
            close()
        }
    }.build()
}

private val OpenInNewIcon: ImageVector by lazy {
    ImageVector.Builder("OpenInNew", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(19f, 19f)
            horizontalLineTo(5f)
            verticalLineTo(5f)
            horizontalLineTo(12f)
            verticalLineTo(3f)
            horizontalLineTo(5f)
            curveTo(3.89f, 3f, 3f, 3.9f, 3f, 5f)
            verticalLineTo(19f)
            curveTo(3f, 20.1f, 3.89f, 21f, 5f, 21f)
            horizontalLineTo(19f)
            curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
            verticalLineTo(12f)
            horizontalLineTo(19f)
            verticalLineTo(19f)
            close()
            moveTo(14f, 3f)
            verticalLineTo(5f)
            horizontalLineTo(17.59f)
            lineTo(7.76f, 14.83f)
            lineTo(9.17f, 16.24f)
            lineTo(19f, 6.41f)
            verticalLineTo(10f)
            horizontalLineTo(21f)
            verticalLineTo(3f)
            horizontalLineTo(14f)
            close()
        }
    }.build()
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
            ChargerQualityCard(battery, historyMa)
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
        border = BorderStroke(1.dp, SlateSurfaceVariant),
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
private fun ChargerQualityCard(battery: BatterySnapshot, historyMa: List<Int>) {
    val accent = when (battery.chargerQuality) {
        ChargerQuality.EXCELLENT -> EmeraldOk
        ChargerQuality.GOOD -> CyanAccent
        ChargerQuality.OK -> Color(0xFF38BDF8)
        ChargerQuality.SLOW -> AmberWarn
        ChargerQuality.BAD -> CrimsonAlert
        ChargerQuality.NONE -> if (battery.isFull) Color(0xFF29B6F6) else TextSecondary
    }
    val minMa = historyMa.minOrNull() ?: battery.currentNowMa
    val maxMa = historyMa.maxOrNull() ?: battery.currentNowMa

    Card(
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Charger & Power Rating", fontSize = 12.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (battery.isFull) "Fully Charged" else battery.chargerQuality.label,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "%.1f W".format(battery.powerWatts),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = battery.chargerQuality.advice,
                fontSize = 12.sp,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Source: ${battery.pluggedLabel}  •  Min: ${minMa} mA  •  Max: ${maxMa} mA",
                fontSize = 12.sp,
                color = TextSecondary
            )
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
        border = BorderStroke(1.dp, SlateSurfaceVariant),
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
        border = BorderStroke(1.dp, SlateSurfaceVariant),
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
        border = BorderStroke(1.dp, SlateSurfaceVariant),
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
