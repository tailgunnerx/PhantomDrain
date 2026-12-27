package com.phantomdrain.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.phantomdrain.app.MainActivity
import com.phantomdrain.app.R
import com.phantomdrain.app.monitor.BatteryMonitor
import kotlin.math.abs

abstract class BasePhantomDrainWidgetProvider(private val isDarkTheme: Boolean) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snapshot = BatteryMonitor(context).readSnapshot()
        for (widgetId in appWidgetIds) {
            val layoutId = if (isDarkTheme) R.layout.widget_phantom_dark else R.layout.widget_phantom_light
            val views = RemoteViews(context.packageName, layoutId)

            val accentColor = when {
                snapshot.isAlertHealth -> Color.parseColor("#EF5350") // Red alert
                snapshot.isFull -> Color.parseColor("#29B6F6")        // Blue full
                snapshot.isCharging -> Color.parseColor("#00BFA5")    // Teal charging
                else -> Color.parseColor("#FF9800")                   // Orange discharging
            }

            val headerText = when {
                snapshot.isAlertHealth -> snapshot.healthLabel
                snapshot.isFull -> "Full"
                snapshot.isCharging -> "+${abs(snapshot.currentNowMa)} mA"
                else -> "-${abs(snapshot.currentNowMa)} mA"
            }

            views.setTextViewText(R.id.widget_header_text, headerText)
            views.setTextViewText(R.id.widget_status_text, snapshot.statusLabel)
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

            val launchIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                widgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}

class PhantomDrainDarkWidgetProvider : BasePhantomDrainWidgetProvider(isDarkTheme = true)
class PhantomDrainLightWidgetProvider : BasePhantomDrainWidgetProvider(isDarkTheme = false)
