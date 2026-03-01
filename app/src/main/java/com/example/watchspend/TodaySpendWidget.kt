package com.example.watchspend

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class TodaySpendWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: android.os.Bundle?) {
        updateAppWidget(context, appWidgetManager, appWidgetId)
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (AppWidgetManager.ACTION_APPWIDGET_UPDATE == intent.action) {
             val appWidgetManager = AppWidgetManager.getInstance(context)
             val ids = appWidgetManager.getAppWidgetIds(ComponentName(context, TodaySpendWidget::class.java))
             onUpdate(context, appWidgetManager, ids)
        }
    }

    companion object {
        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val amount = SmsHelper.getTodaySpent(context)
            val formattedAmount = if (amount % 1 == 0.0) amount.toInt().toString() else String.format("%.2f", amount)
            
            val views = RemoteViews(context.packageName, R.layout.widget_today_spend)
            views.setTextViewText(R.id.widgetAmount, "Rs. $formattedAmount")

            // Responsive Logic
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)

            // Thresholds are approximate dp values. 
            // Standard cell is ~40-70dp depending on grid.
            // If height < 90dp, hide label (likely 1 cell high).
            // If height < 50dp or width < 90dp, shrink text.
            
            if (minHeight < 60) {
                views.setViewVisibility(R.id.widgetLabel, android.view.View.GONE)
                views.setTextViewTextSize(R.id.widgetAmount, android.util.TypedValue.COMPLEX_UNIT_SP, 16f)
            } else if (minHeight < 110) {
                views.setViewVisibility(R.id.widgetLabel, android.view.View.VISIBLE)
                views.setTextViewTextSize(R.id.widgetAmount, android.util.TypedValue.COMPLEX_UNIT_SP, 20f)
            } else {
                views.setViewVisibility(R.id.widgetLabel, android.view.View.VISIBLE)
                views.setTextViewTextSize(R.id.widgetAmount, android.util.TypedValue.COMPLEX_UNIT_SP, 24f)
            }

            // Click to open App
            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widgetAmount, pendingIntent)
            views.setOnClickPendingIntent(R.id.widgetLabel, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
