package com.hasifofficial.hidayah.core.mathurat

import android.content.Context
import android.util.Log
import kotlinx.serialization.json.Json
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

enum class MathuratLoadError { MISSING_RESOURCE, CORRUPT }

class MathuratLoadException(val error: MathuratLoadError, cause: Throwable? = null) : Exception(error.name, cause)

/** Source of the Al-Mathurat text, so ViewModels can take a fake. */
fun interface MathuratLoading {
    /**
     * The entries of [edition] read at [time], in reading order, with translations in [language]
     * where the edition has it. Throws [MathuratLoadException].
     */
    @Throws(MathuratLoadException::class)
    fun entries(time: MathuratTime, edition: MathuratEdition, language: MathuratLanguage): List<MathuratEntry>
}

/** Reads the bundled Al-Mathurat editions from `assets/mathurat`: `sughra.json` and `kubra.json`. */
class AssetMathuratLoader(context: Context) : MathuratLoading {
    private val appContext = context.applicationContext

    private val files = ConcurrentHashMap<MathuratEdition, MathuratFileDTO>()

    override fun entries(time: MathuratTime, edition: MathuratEdition, language: MathuratLanguage): List<MathuratEntry> =
        loadFile(edition).entries(time, language)

    private fun loadFile(edition: MathuratEdition): MathuratFileDTO {
        files[edition]?.let { return it }
        val path = edition.path
        val text = try {
            appContext.assets.open(path).bufferedReader().use { it.readText() }
        } catch (e: IOException) {
            Log.e(TAG, "Missing Al-Mathurat file $path", e)
            throw MathuratLoadException(MathuratLoadError.MISSING_RESOURCE, e)
        }
        return try {
            json.decodeFromString(MathuratFileDTO.serializer(), text).also { files[edition] = it }
        } catch (e: Exception) {
            Log.e(TAG, "Corrupt Al-Mathurat file", e)
            throw MathuratLoadException(MathuratLoadError.CORRUPT, e)
        }
    }

    companion object {
        private const val TAG = "Mathurat"
        private val json = Json { ignoreUnknownKeys = true }
    }
}
