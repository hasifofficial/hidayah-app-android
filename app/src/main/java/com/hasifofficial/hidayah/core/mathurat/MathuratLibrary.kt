package com.hasifofficial.hidayah.core.mathurat

import android.content.Context
import android.util.Log
import kotlinx.serialization.json.Json
import java.io.IOException

enum class MathuratLoadError { MISSING_RESOURCE, CORRUPT }

class MathuratLoadException(val error: MathuratLoadError, cause: Throwable? = null) : Exception(error.name, cause)

/** Source of the Al-Mathurat text (iOS `MathuratLoading`), so ViewModels can take a fake. */
fun interface MathuratLoading {
    /** The entries read at [time], in reading order. Throws [MathuratLoadException]. */
    @Throws(MathuratLoadException::class)
    fun entries(time: MathuratTime): List<MathuratEntry>
}

/** Reads the bundled Al-Mathurat Sughra from `assets/mathurat/sughra.json` (iOS `BundleMathuratLoader`). */
class AssetMathuratLoader(
    context: Context,
    private val path: String = FILE_PATH,
) : MathuratLoading {
    private val appContext = context.applicationContext

    @Volatile private var file: MathuratFileDTO? = null

    override fun entries(time: MathuratTime): List<MathuratEntry> = loadFile().entries(time)

    private fun loadFile(): MathuratFileDTO {
        file?.let { return it }
        val text = try {
            appContext.assets.open(path).bufferedReader().use { it.readText() }
        } catch (e: IOException) {
            Log.e(TAG, "Missing Al-Mathurat file", e)
            throw MathuratLoadException(MathuratLoadError.MISSING_RESOURCE, e)
        }
        return try {
            json.decodeFromString(MathuratFileDTO.serializer(), text).also { file = it }
        } catch (e: Exception) {
            Log.e(TAG, "Corrupt Al-Mathurat file", e)
            throw MathuratLoadException(MathuratLoadError.CORRUPT, e)
        }
    }

    companion object {
        const val FILE_PATH = "mathurat/sughra.json"
        private const val TAG = "Mathurat"
        private val json = Json { ignoreUnknownKeys = true }
    }
}
