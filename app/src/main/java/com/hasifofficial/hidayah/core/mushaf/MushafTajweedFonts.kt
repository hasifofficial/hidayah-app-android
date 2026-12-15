package com.hasifofficial.hidayah.core.mushaf

import android.content.Context
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFamily
import android.os.Build
import android.util.Log
import android.util.LruCache
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.util.Locale
import java.util.zip.Inflater

/**
 * The colour palettes in every Mushaf page font. Android draws a colour font with its first
 * palette and has no way to pick another, so [MushafTajweedFontData.withPalette] moves the chosen
 * one to the front.
 */
enum class MushafTajweedPalette(val index: Int) {
    /** Tajweed colours on black text. */
    LIGHT(0),
    /** Tajweed colours on white text. */
    DARK(1),
    /** Black text; only the ayah markers keep their colours. */
    PLAIN_LIGHT(3),
    /** White text; only the ayah markers keep their colours. */
    PLAIN_DARK(4),
    ;

    companion object {
        fun of(tajweed: Boolean, dark: Boolean): MushafTajweedPalette = when {
            tajweed && !dark -> LIGHT
            tajweed -> DARK
            !dark -> PLAIN_LIGHT
            else -> PLAIN_DARK
        }
    }
}

/** Reading the Mushaf page fonts, which are stored deflated. */
object MushafTajweedFontData {
    /** Inflates a page font stored as raw deflate, or null when it isn't. */
    fun inflate(data: ByteArray): ByteArray? {
        val inflater = Inflater(true)
        return try {
            inflater.setInput(data)
            val out = ByteArrayOutputStream(data.size * 3)
            val buffer = ByteArray(64 * 1024)
            while (!inflater.finished()) {
                val count = inflater.inflate(buffer)
                if (count == 0 && (inflater.needsInput() || inflater.needsDictionary())) break
                out.write(buffer, 0, count)
            }
            if (inflater.finished()) out.toByteArray() else null
        } catch (e: Exception) {
            null
        } finally {
            inflater.end()
        }
    }

    /**
     * The font with [palette] moved to the front of its colour palette table, so Android draws
     * with it. Null when the font has no such palette.
     */
    fun withPalette(font: ByteArray, palette: MushafTajweedPalette): ByteArray? {
        val cpal = tableOffset("CPAL", font) ?: return null
        val paletteCount = uint16(font, cpal + 4) ?: return null
        if (palette.index >= paletteCount) return null
        if (palette.index == 0) return font

        // The CPAL header is version, entries per palette, palette count, colour count and the
        // colour array's offset (12 bytes), then each palette's first colour index. Swapping two
        // of those indices reorders the palettes.
        val first = cpal + 12
        val chosen = first + 2 * palette.index
        if (chosen + 2 > font.size) return null
        val bytes = font.copyOf()
        for (i in 0..1) {
            val swap = bytes[first + i]
            bytes[first + i] = bytes[chosen + i]
            bytes[chosen + i] = swap
        }
        return bytes
    }

    /** Where a table starts, from the font's table directory. */
    private fun tableOffset(tag: String, font: ByteArray): Int? {
        val tableCount = uint16(font, 4) ?: return null
        val tagBytes = tag.toByteArray(Charsets.US_ASCII)
        for (index in 0 until tableCount) {
            val record = 12 + 16 * index
            if (record + 16 > font.size) return null
            if ((0..3).all { font[record + it] == tagBytes[it] }) return uint32(font, record + 8)
        }
        return null
    }

    private fun uint16(data: ByteArray, offset: Int): Int? {
        if (offset < 0 || offset + 2 > data.size) return null
        return (data[offset].toInt() and 0xFF shl 8) or (data[offset + 1].toInt() and 0xFF)
    }

    private fun uint32(data: ByteArray, offset: Int): Int? {
        val high = uint16(data, offset) ?: return null
        val low = uint16(data, offset + 2) ?: return null
        return (high shl 16) or low
    }
}

/**
 * The Mushaf's page fonts, each page set in its own font, read from `assets/mushaf/tajweed/`.
 * Thread-safe; reading a font that isn't cached blocks, so do it off the main thread
 * ([typeface]) and draw from [cached].
 */
class MushafPageFonts(
    context: Context,
    /** The page's font as stored, deflated. */
    private val storedFont: (Int) -> ByteArray? = defaultStoredFont(context.applicationContext),
) {
    private val cacheDir = File(context.applicationContext.cacheDir, "mushaf-fonts")

    /**
     * Typefaces by page and palette. Each holds its font, a few hundred kilobytes: enough for a
     * spread, its neighbours and a row of navigator thumbnails.
     */
    private val typefaces = LruCache<String, Typeface>(48)

    /** The page's typeface if it is already read. */
    fun cached(page: Int, palette: MushafTajweedPalette): Typeface? = typefaces.get(key(page, palette))

    /** The page's typeface, read when it isn't cached, or null when it is missing or unreadable. */
    fun typeface(page: Int, palette: MushafTajweedPalette): Typeface? {
        val key = key(page, palette)
        typefaces.get(key)?.let { return it }
        val font = storedFont(page)
            ?.let(MushafTajweedFontData::inflate)
            ?.let { MushafTajweedFontData.withPalette(it, palette) }
            ?: return null.also { Log.e(TAG, "Unreadable Mushaf font for page $page") }
        val typeface = try {
            create(font, key)
        } catch (e: Exception) {
            Log.e(TAG, "Mushaf font for page $page failed", e)
            null
        } ?: return null
        typefaces.put(key, typeface)
        return typeface
    }

    private fun create(font: ByteArray, key: String): Typeface? {
        if (Build.VERSION.SDK_INT >= 29) {
            val buffer = ByteBuffer.allocateDirect(font.size).put(font)
            buffer.flip()
            val family = FontFamily.Builder(Font.Builder(buffer).build()).build()
            return Typeface.CustomFallbackBuilder(family).build()
        }
        // Older Android only reads fonts from files. The typeface keeps the file mapped, so it can
        // go as soon as the typeface exists.
        cacheDir.mkdirs()
        val file = File(cacheDir, "$key-${System.nanoTime()}.ttf")
        return try {
            file.writeBytes(font)
            Typeface.createFromFile(file)
        } finally {
            file.delete()
        }
    }

    private fun key(page: Int, palette: MushafTajweedPalette) = "$page-${palette.index}"

    companion object {
        private const val TAG = "Mushaf"
        const val DIRECTORY = "mushaf/tajweed"

        fun assetName(page: Int): String = String.format(Locale.US, "tajweed-page%03d.ttf.deflate", page)

        private fun defaultStoredFont(context: Context): (Int) -> ByteArray? = { page ->
            try {
                context.assets.open("$DIRECTORY/${assetName(page)}").use { it.readBytes() }
            } catch (e: Exception) {
                null
            }
        }

        @Volatile private var shared: MushafPageFonts? = null

        /** One set of fonts per process, so pages stay read across screens. */
        fun shared(context: Context): MushafPageFonts =
            shared ?: synchronized(this) {
                shared ?: MushafPageFonts(context.applicationContext).also { shared = it }
            }
    }
}
