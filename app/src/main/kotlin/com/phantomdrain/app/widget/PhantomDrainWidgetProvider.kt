package com.phantomdrain.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.phantomdrain.app.MainActivity
import com.phantomdrain.app.R
import com.phantomdrain.app.monitor.BatteryMonitor
import com.phantomdrain.app.monitor.ChargerQuality
import kotlin.math.abs

abstract class BasePhantomDrainWidgetProvider(private val isDarkTheme: Boolean) : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED,
            Intent.ACTION_BATTERY_LOW,
            Intent.ACTION_BATTERY_OKAY,
            ACTION_REFRESH_WIDGET -> {
                refreshAllWidgets(context)
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snapshot = BatteryMonitor(context).readSnapshot()
        for (widgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, widgetId, snapshot, isDarkTheme)
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.phantomdrain.app.ACTION_REFRESH_WIDGET"

        fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val snapshot = BatteryMonitor(context).readSnapshot()

            val darkIds = manager.getAppWidgetIds(ComponentName(context, PhantomDrainDarkWidgetProvider::class.java))
            for (id in darkIds) {
                updateSingleWidget(context, manager, id, snapshot, isDarkTheme = true)
            }

            val lightIds = manager.getAppWidgetIds(ComponentName(context, PhantomDrainLightWidgetProvider::class.java))
            for (id in lightIds) {
                updateSingleWidget(context, manager, id, snapshot, isDarkTheme = false)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            widgetId: Int,
            snapshot: com.phantomdrain.app.monitor.BatterySnapshot,
            isDarkTheme: Boolean
        ) {
            val layoutId = if (isDarkTheme) R.layout.widget_phantom_dark else R.layout.widget_phantom_light
            val views = RemoteViews(context.packageName, layoutId)

            val accentColor = when {
                snapshot.isAlertHealth -> Color.parseColor("#EF5350")
                snapshot.isFull -> Color.parseColor("#29B6F6")
                snapshot.isCharging -> when (snapshot.chargerQuality) {
                    ChargerQuality.EXCELLENT -> Color.parseColor("#00E676") // Bright green: Best
                    ChargerQuality.GOOD -> Color.parseColor("#00BFA5")      // Teal: Good
                    ChargerQuality.OK -> Color.parseColor("#29B6F6")        // Blue: OK
                    ChargerQuality.SLOW -> Color.parseColor("#FFB300")      // Amber: Slow
                    ChargerQuality.BAD -> Color.parseColor("#EF5350")       // Red: Very Bad
                    ChargerQuality.NONE -> Color.parseColor("#00BFA5")
                }
                else -> Color.parseColor("#FF9800") // Orange discharging
            }

            val headerText = when {
                snapshot.isAlertHealth -> snapshot.healthLabel
                snapshot.isFull -> "Full"
                snapshot.isCharging -> "+${abs(snapshot.currentNowMa)} mA"
                else -> "-${abs(snapshot.currentNowMa)} mA"
            }

            val statusLine = when {
                snapshot.isAlertHealth -> snapshot.healthLabel
                snapshot.isFull -> "Full"
                snapshot.isCharging -> {
                    val shortTier = when (snapshot.chargerQuality) {
                        ChargerQuality.EXCELLENT -> "Best"
                        ChargerQuality.GOOD -> "Good"
                        ChargerQuality.OK -> "OK"
                        ChargerQuality.SLOW -> "Slow"
                        ChargerQuality.BAD -> "Bad"
                        ChargerQuality.NONE -> "Charging"
                    }
                    "$shortTier • %.1fW".format(snapshot.powerWatts)
                }
                else -> "Discharging"
            }

            views.setTextViewText(R.id.widget_header_text, headerText)
            views.setTextViewText(R.id.widget_status_text, statusLine)
            views.setTextViewText(R.id.widget_percent_text, "${snapshot.levelPct}%")
            views.setTextViewText(R.id.widget_temp_text, "%.1f °C".format(snapshot.temperatureC))

            if (isDarkTheme) {
                views.setTextColor(R.id.widget_header_text, accentColor)
                views.setTextColor(R.id.widget_status_text, accentColor)
                views.setTextColor(R.id.widget_percent_text, accentColor)
                views.setTextColor(R.id.widget_temp_text, accentColor)
            } else {
                views.setInt(R.id.widget_header_bar, "setBackgroundColor", accentColor)
                views.setTextColor(R.id.widget_header_text, Color.WHITE)
                views.setTextColor(R.id.widget_status_text, accentColor)
                views.setTextColor(R.id.widget_percent_text, accentColor)
                views.setTextColor(R.id.widget_temp_text, accentColor)
            }

            // Tap header to refresh immediately
            val refreshIntent = Intent(context, if (isDarkTheme) PhantomDrainDarkWidgetProvider::class.java else PhantomDrainLightWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                widgetId + 10000,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_header_bar, refreshPending)

            // Tap body to open PhantomDrain
            val launchIntent = Intent(context, MainActivity::class.java)
            val launchPending = PendingIntent.getActivity(
                context,
                widgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, launchPending)

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}

class PhantomDrainDarkWidgetProvider : BasePhantomDrainWidgetProvider(isDarkTheme = true)
class PhantomDrainLightWidgetProvider : BasePhantomDrainWidgetProvider(isDarkTheme = false)
