package com.hasifofficial.hidayah.features.qibla.ar

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

/**
 * Draws the prayer mat laid in the AR Qibla view: a plain version of the iOS mat, with a gold
 * border, a mihrab arch at the head and a foot panel. The top of the image is the head of the mat
 * and faces the Qibla.
 */
internal object PrayerMatTexture {
    /** Mat proportions, width over length (as on iOS). */
    const val ASPECT_RATIO = 0.6f

    // Laid out on a 600 × 1000 grid, scaled to the bitmap.
    private const val DESIGN_WIDTH = 600f
    private const val DESIGN_HEIGHT = 1000f

    private val field = Color.rgb(20, 89, 69)
    private val fieldDark = Color.rgb(12, 60, 46)
    private val gold = Color.rgb(217, 176, 77)
    private val cream = Color.rgb(237, 224, 194)

    fun colorBitmap(width: Int = 600): Bitmap {
        val height = (width / ASPECT_RATIO).toInt()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(width / DESIGN_WIDTH, height / DESIGN_HEIGHT)
        draw(canvas)
        return bitmap
    }

    private fun draw(canvas: Canvas) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        // Wide dark border, then the field.
        canvas.drawColor(fieldDark)
        fill.color = field
        canvas.drawRect(70f, 70f, 530f, 930f, fill)

        // Gold rules round the border.
        stroke.color = gold
        stroke.strokeWidth = 8f
        canvas.drawRect(20f, 20f, 580f, 980f, stroke)
        stroke.strokeWidth = 5f
        canvas.drawRect(62f, 62f, 538f, 938f, stroke)
        stroke.strokeWidth = 2.5f
        canvas.drawRect(76f, 76f, 524f, 924f, stroke)

        // Diamonds running round the border.
        fill.color = gold
        var x = 70f
        while (x <= 530f) {
            diamond(canvas, x, 41f, 9f, fill)
            diamond(canvas, x, 959f, 9f, fill)
            x += 46f
        }
        var y = 116f
        while (y <= 884f) {
            diamond(canvas, 41f, y, 9f, fill)
            diamond(canvas, 559f, y, 9f, fill)
            y += 48f
        }

        // The mihrab arch at the head.
        val arch = mihrab(RectF(130f, 120f, 470f, 720f))
        fill.color = fieldDark
        canvas.drawPath(arch, fill)
        stroke.color = gold
        stroke.strokeWidth = 7f
        canvas.drawPath(arch, stroke)
        stroke.strokeWidth = 2.5f
        canvas.drawPath(mihrab(RectF(150f, 150f, 450f, 705f)), stroke)

        // Columns either side of the arch.
        fill.color = gold
        canvas.drawRect(118f, 420f, 132f, 720f, fill)
        canvas.drawRect(468f, 420f, 482f, 720f, fill)

        // A hanging lamp under the apex.
        stroke.strokeWidth = 2f
        canvas.drawLine(300f, 190f, 300f, 300f, stroke)
        fill.color = cream
        val lamp = Path().apply {
            moveTo(300f, 300f)
            lineTo(330f, 340f)
            lineTo(300f, 380f)
            lineTo(270f, 340f)
            close()
        }
        canvas.drawPath(lamp, fill)
        canvas.drawPath(lamp, stroke)

        // The foot panel, where the feet stand.
        stroke.strokeWidth = 4f
        canvas.drawRect(130f, 770f, 470f, 880f, stroke)
        fill.color = gold
        x = 170f
        while (x <= 430f) {
            diamond(canvas, x, 825f, 14f, fill)
            x += 52f
        }
    }

    /** A pointed arch filling [rect], its apex at the top. */
    private fun mihrab(rect: RectF): Path {
        val shoulder = rect.top + rect.height() * 0.42f
        return Path().apply {
            moveTo(rect.left, rect.bottom)
            lineTo(rect.left, shoulder)
            cubicTo(rect.left, rect.top + rect.height() * 0.16f, rect.centerX() - rect.width() * 0.12f, rect.top + rect.height() * 0.08f, rect.centerX(), rect.top)
            cubicTo(rect.centerX() + rect.width() * 0.12f, rect.top + rect.height() * 0.08f, rect.right, rect.top + rect.height() * 0.16f, rect.right, shoulder)
            lineTo(rect.right, rect.bottom)
            close()
        }
    }

    private fun diamond(canvas: Canvas, x: Float, y: Float, radius: Float, paint: Paint) {
        val path = Path().apply {
            moveTo(x, y - radius)
            lineTo(x + radius, y)
            lineTo(x, y + radius)
            lineTo(x - radius, y)
            close()
        }
        canvas.drawPath(path, paint)
    }

    /** A soft dark patch to lay under the mat so it sits on the floor rather than floating. */
    fun shadowBitmap(width: Int = 128, height: Int = 200): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val inset = width * 0.14f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, 0, 0, 0)
            maskFilter = BlurMaskFilter(inset * 0.8f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawRoundRect(RectF(inset, inset, width - inset, height - inset), inset, inset, paint)
        return bitmap
    }
}
