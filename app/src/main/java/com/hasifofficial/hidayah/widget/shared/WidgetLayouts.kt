package com.hasifofficial.hidayah.widget.shared

import android.appwidget.AppWidgetManager
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews

/** Building one RemoteViews from a layout per size. */
object WidgetLayouts {
    /**
     * [layout], which takes a width and height in dp, for every size the launcher reports in
     * [options]: one layout per size on Android 12+, or a portrait and a landscape layout before that.
     */
    fun forSizes(options: Bundle, layout: (widthDp: Float, heightDp: Float) -> RemoteViews): RemoteViews {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            @Suppress("DEPRECATION")
            val sizes = options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
                ?.distinct()
                ?.take(16) // RemoteViews takes at most 16 sizes.
            if (!sizes.isNullOrEmpty()) return RemoteViews(sizes.associateWith { layout(it.width, it.height) })
        }
        val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).toFloat()
        val maxWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH).toFloat()
        val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT).toFloat()
        val maxHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).toFloat()
        if (minWidth <= 0f || minHeight <= 0f) return layout(160f, 160f)
        return RemoteViews(layout(maxWidth, minHeight), layout(minWidth, maxHeight))
    }
}
