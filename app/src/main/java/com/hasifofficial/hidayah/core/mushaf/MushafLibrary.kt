package com.hasifofficial.hidayah.core.mushaf

import android.content.Context
import android.util.Log
import com.hasifofficial.hidayah.core.models.quran.MushafLayout
import com.hasifofficial.hidayah.core.models.quran.MushafLayoutDTO
import com.hasifofficial.hidayah.core.models.quran.MushafTajweedLines
import com.hasifofficial.hidayah.core.persistence.Storage

/** Why the Mushaf couldn't be loaded. */
enum class MushafLoadError { MISSING_RESOURCE, CORRUPT }

class MushafLoadException(val error: MushafLoadError, cause: Throwable? = null) : Exception(error.name, cause)

interface MushafLoading {
    /** @throws MushafLoadException */
    fun layout(): MushafLayout

    /**
     * The words on every line of every page. Blocking: call it off the main thread.
     *
     * @throws MushafLoadException
     */
    fun tajweedLines(): MushafTajweedLines
}

/** Reads the bundled Mushaf layout and page lines from `assets/mushaf/`. */
class AssetMushafLoader(context: Context, private val directory: String = "mushaf") : MushafLoading {
    private val assets = context.applicationContext.assets

    @Volatile private var cachedLayout: MushafLayout? = null

    /** Decoding the lines takes a moment, and the reader opens often. */
    @Volatile private var cachedLines: MushafTajweedLines? = null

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

    override fun tajweedLines(): MushafTajweedLines {
        cachedLines?.let { return it }
        val text = try {
            assets.open("$directory/${MushafTajweedLines.FILE_NAME}").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            Log.e(TAG, "Missing Mushaf lines", e)
            throw MushafLoadException(MushafLoadError.MISSING_RESOURCE, e)
        }
        return try {
            MushafTajweedLines.parse(text).also { cachedLines = it }
        } catch (e: Exception) {
            Log.e(TAG, "Corrupt Mushaf lines", e)
            throw MushafLoadException(MushafLoadError.CORRUPT, e)
        }
    }

    companion object {
        const val LAYOUT_FILE_NAME = "pages.json"
        private const val TAG = "Mushaf"

        @Volatile private var shared: AssetMushafLoader? = null

        /** One loader per process, so the layout and lines are parsed once. */
        fun shared(context: Context): AssetMushafLoader =
            shared ?: synchronized(this) {
                shared ?: AssetMushafLoader(context.applicationContext).also { shared = it }
            }
    }
}
