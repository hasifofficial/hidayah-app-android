package com.hasifofficial.hidayah.widget.prayer

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import com.hasifofficial.hidayah.widget.shared.WidgetStyle

/** The Prayer Times widget's provider. Tapping it opens Prayer Times. */
class PrayerWidgetReceiver : AppWidgetProvider() {
    /** Placed, restored, the periodic update, and the alarm for when the next prayer begins. */
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        PrayerWidgetRenderer.updateAll(context)
        WidgetStyle.container(context).widgetRefresher.schedulePrayerChange()
    }

    /** Resized, or the launcher changed layout (folding, unfolding, rotating). */
    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        PrayerWidgetRenderer.updateAll(context)
    }
}
