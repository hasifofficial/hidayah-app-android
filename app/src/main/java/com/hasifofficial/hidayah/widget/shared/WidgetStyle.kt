package com.hasifofficial.hidayah.widget.shared

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.glance.action.Action
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider
import com.hasifofficial.hidayah.HidayahApplication
import com.hasifofficial.hidayah.MainActivity
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.AppContainer
import kotlin.math.roundToInt

/**
 * Colours and drawing helpers shared by the widgets. Widgets render through RemoteViews, which
 * can't use the app's Compose theme, custom fonts or arcs, so those are drawn into bitmaps here.
 * The Glance colours are for Quick Surahs; the Tracker widget uses the `widget_*` colour resources.
 */
object WidgetStyle {
    private val green = Color(0xFF47B881)

    val lightGreen = ColorProvider(green)
    val title = ColorProvider(day = Color.Black, night = Color.White)
    val textGray = ColorProvider(Color(0xFF8A8A8C))
    val greenBadge = ColorProvider(green.copy(alpha = 0.16f))

    /** The app's container. Widgets run in the app's own process, so they share its state. */
    fun container(context: Context): AppContainer =
        (context.applicationContext as HidayahApplication).container

    /** An intent that opens a `hidayahapp://inAppDeeplink/...` link in the app. */
    fun deepLinkIntent(context: Context, url: String): Intent =
        Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .setData(Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

    /** A Glance action that opens a `hidayahapp://inAppDeeplink/...` link in the app. */
    fun openDeepLink(context: Context, url: String): Action = actionStartActivity(deepLinkIntent(context, url))

    /** A progress ring like the app's: a faint full track and a green arc with round ends. */
    fun progressRing(context: Context, progress: Float, sizeDp: Int, strokeDp: Float = 8f): Bitmap {
        val density = context.resources.displayMetrics.density
        val size = (sizeDp * density).roundToInt()
        val stroke = strokeDp * density
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val inset = stroke / 2
        val bounds = RectF(inset, inset, size - inset, size - inset)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        paint.color = green.copy(alpha = 0.16f).toArgb()
        canvas.drawOval(bounds, paint)
        val sweep = 360f * progress.coerceIn(0f, 1f)
        if (sweep > 0f) {
            paint.color = green.toArgb()
            canvas.drawArc(bounds, -90f, sweep, false, paint)
        }
        return bitmap
    }

    /**
     * A surah's calligraphic name in the app's surah-name font, drawn in white so the widget
     * can tint it. Null outside 1–114.
     */
    fun surahName(context: Context, number: Int, heightDp: Int): Bitmap? {
        if (number !in 1..114) return null
        val typeface = ResourcesCompat.getFont(context, R.font.surah_name_v2) ?: return null
        val density = context.resources.displayMetrics.density
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = android.graphics.Color.WHITE
            textSize = heightDp * density
        }
        val text = "surah%03d".format(number)
        val metrics = paint.fontMetrics
        val width = paint.measureText(text).roundToInt().coerceAtLeast(1)
        val height = (metrics.descent - metrics.ascent).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawText(text, 0f, -metrics.ascent, paint)
        return bitmap
    }
}
