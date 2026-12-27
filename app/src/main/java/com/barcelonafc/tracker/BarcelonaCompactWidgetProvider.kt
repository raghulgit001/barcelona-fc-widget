package com.barcelonafc.tracker

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log

class BarcelonaCompactWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        BarcelonaWidgetProvider.updateAllWidgets(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        BarcelonaWidgetProvider.updateAllWidgets(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        try {
            super.onReceive(context, intent)
            when (intent.action) {
                BarcelonaWidgetProvider.ACTION_WIDGET_REFRESH,
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
                AppWidgetManager.ACTION_APPWIDGET_UPDATE -> BarcelonaWidgetProvider.updateAllWidgets(context)
            }
        } catch (e: Exception) {
            Log.e("BarcelonaFCCompact", "onReceive error for action=${intent.action}", e)
        }
    }
}
