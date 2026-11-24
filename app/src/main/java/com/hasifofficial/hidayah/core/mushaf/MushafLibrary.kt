package com.hasifofficial.hidayah.core.mushaf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.os.Build
import android.util.Log
import com.hasifofficial.hidayah.core.models.quran.MushafLayout
import com.hasifofficial.hidayah.core.models.quran.MushafLayoutDTO
import com.hasifofficial.hidayah.core.persistence.Storage
import java.io.InputStream
import java.util.Locale
import kotlin.math.roundToInt

/** Why the Mushaf couldn't be loaded. */
enum class MushafLoadError { MISSING_RESOURCE, CORRUPT }

class MushafLoadException(val error: MushafLoadError, cause: Throwable? = null) : Exception(error.name, cause)

interface MushafLoading {
    /** @throws MushafLoadException */
    fun layout(): MushafLayout

    /**
     * The page image decoded no wider than [maxPixelWidth], with the blank border trimmed, or null
     * when it is missing or unreadable. Blocking: call it off the main thread.
     */
    fun pageImage(page: Int, maxPixelWidth: Int): Bitmap?
}

/** Reads the bundled Mushaf pages and their layout from `assets/mushaf/`. */
class AssetMushafLoader(context: Context, private val directory: String = "mushaf") : MushafLoading {
    private val assets = context.applicationContext.assets

    @Volatile private var cachedLayout: MushafLayout? = null

    override fun layout(): MushafLayout {
        cachedLayout?.let { return it }
        val text = try {
            assets.open("$directory/$LAYOUT_FILE_NAME").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            Log.e(TAG, "Missing Mushaf layout file", e)
            throw MushafLoadException(MushafLoadError.MISSING_RESOURCE, e)
        }
        return try {
            Storage.json.decodeFromString(MushafLayoutDTO.serializer(), text).layout().also { cachedLayout = it }
        } catch (e: Exception) {
            Log.e(TAG, "Corrupt Mushaf layout file", e)
            throw MushafLoadException(MushafLoadError.CORRUPT, e)
        }
    }

    /**
     * Decodes only the trimmed region, subsampled close to the requested width, so a 1920-pixel
     * page never sits in memory at full size; then scales down to the exact width.
     */
    override fun pageImage(page: Int, maxPixelWidth: Int): Bitmap? {
        val path = "$directory/${imageName(page)}"
        return try {
            assets.open(path).use { stream ->
                val decoder = newRegionDecoder(stream) ?: return null
                try {
                    val width = decoder.width
                    val height = decoder.height
                    if (width <= 0 || height <= 0) return null
                    val crop = Rect(
                        (width * TRIM_LEFT).roundToInt(),
                        (height * TRIM_TOP).roundToInt(),
                        (width * (1 - TRIM_RIGHT)).roundToInt(),
                        (height * (1 - TRIM_BOTTOM)).roundToInt(),
                    )
                    val target = maxPixelWidth.coerceAtLeast(1)
                    var sample = 1
                    while (crop.width() / (sample * 2) >= target) sample *= 2
                    val options = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    val decoded = decoder.decodeRegion(crop, options) ?: return null
                    if (decoded.width > target) {
                        val scaledHeight = (decoded.height.toFloat() * target / decoded.width).roundToInt().coerceAtLeast(1)
                        Bitmap.createScaledBitmap(decoded, target, scaledHeight, true).also {
                            if (it !== decoded) decoded.recycle()
                        }
                    } else {
                        decoded
                    }
                } finally {
                    decoder.recycle()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Missing Mushaf page $page", e)
            null
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "Out of memory decoding Mushaf page $page", e)
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun newRegionDecoder(stream: InputStream): BitmapRegionDecoder? =
        if (Build.VERSION.SDK_INT >= 31) BitmapRegionDecoder.newInstance(stream) else BitmapRegionDecoder.newInstance(stream, false)

    companion object {
        const val LAYOUT_FILE_NAME = "pages.json"
        private const val TAG = "Mushaf"

        /**
         * The blank border trimmed from every page, as fractions of the 1920×3106 image. The same
         * crop for all pages keeps the text the same size from page to page.
         */
        const val TRIM_LEFT = 20.0 / 1920
        const val TRIM_RIGHT = 20.0 / 1920
        const val TRIM_TOP = 8.0 / 3106
        const val TRIM_BOTTOM = 34.0 / 3106

        fun imageName(page: Int): String = String.format(Locale.US, "page%03d.png", page)

        @Volatile private var shared: AssetMushafLoader? = null

        /** One loader per process, so the layout is parsed once. */
        fun shared(context: Context): AssetMushafLoader =
            shared ?: synchronized(this) {
                shared ?: AssetMushafLoader(context.applicationContext).also { shared = it }
            }
    }
}
