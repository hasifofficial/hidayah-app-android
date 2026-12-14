package com.hasifofficial.hidayah.core.hisnulmuslim

import android.content.Context
import android.util.Log
import kotlinx.serialization.json.Json
import java.io.IOException

enum class HisnLoadError { MISSING_RESOURCE, CORRUPT }

class HisnLoadException(val error: HisnLoadError, cause: Throwable? = null) : Exception(error.name, cause)

/** Source of the Hisnul Muslim text, so ViewModels can take a fake. */
fun interface HisnLoading {
    /** Every chapter in book order, translated into [language]. Throws [HisnLoadException]. */
    @Throws(HisnLoadException::class)
    fun chapters(language: HisnLanguage): List<HisnChapter>
}

/** Reads the bundled Hisnul Muslim from `assets/hisnulmuslim/hisn.json`. The file is decoded once. */
class AssetHisnLoader(
    context: Context,
    private val path: String = FILE_PATH,
) : HisnLoading {
    private val appContext = context.applicationContext

    @Volatile private var file: HisnFileDTO? = null

    override fun chapters(language: HisnLanguage): List<HisnChapter> = loadFile().chapters(language)

    private fun loadFile(): HisnFileDTO {
        file?.let { return it }
        val text = try {
            appContext.assets.open(path).bufferedReader().use { it.readText() }
        } catch (e: IOException) {
            Log.e(TAG, "Missing Hisnul Muslim file", e)
            throw HisnLoadException(HisnLoadError.MISSING_RESOURCE, e)
        }
        return try {
            json.decodeFromString(HisnFileDTO.serializer(), text).also { file = it }
        } catch (e: Exception) {
            Log.e(TAG, "Corrupt Hisnul Muslim file", e)
            throw HisnLoadException(HisnLoadError.CORRUPT, e)
        }
    }

    companion object {
        const val FILE_PATH = "hisnulmuslim/hisn.json"
        private const val TAG = "HisnulMuslim"
        private val json = Json { ignoreUnknownKeys = true }
    }
}
