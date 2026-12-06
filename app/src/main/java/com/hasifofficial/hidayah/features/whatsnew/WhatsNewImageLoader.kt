package com.hasifofficial.hidayah.features.whatsnew

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Log
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.hasifofficial.hidayah.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Loads What's New illustrations hosted by the backend (a page's `imageUrl`). Kept in memory while
 * the app runs, and on disk in the cache directory so the screen opens from Settings without the
 * network. A file on disk older than [MAX_AGE_MILLIS] is fetched again; if that fails, the old
 * file is still used.
 */
object WhatsNewImageLoader {
    /** Matches the backend's `Cache-Control: max-age` of a week. */
    private const val MAX_AGE_MILLIS = 7L * 24 * 60 * 60 * 1000
    /** Larger downloads are ignored; the illustrations are around 200 KB. */
    private const val MAX_BYTES = 5 * 1024 * 1024

    private val memory = object : LruCache<String, ImageBitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    /** The image if it's already in memory, so a page shows it on its first frame. */
    fun cached(url: String): ImageBitmap? = memory.get(url)

    /** The image at [url], or null when it can't be fetched or decoded. */
    suspend fun load(context: Context, url: String): ImageBitmap? {
        memory.get(url)?.let { return it }
        return withContext(Dispatchers.IO) {
            val file = File(File(context.cacheDir, "whatsnew"), sha1(url) + ".png")
            val isFresh = file.exists() && System.currentTimeMillis() - file.lastModified() < MAX_AGE_MILLIS
            val bytes = (if (isFresh) null else download(url)?.also { save(it, file) })
                ?: file.takeIf { it.exists() }?.readBytes()
                ?: return@withContext null
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
            bitmap.asImageBitmap().also { memory.put(url, it) }
        }
    }

    private fun download(url: String): ByteArray? = runCatching {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        try {
            if (connection.responseCode !in 200..299) return@runCatching null
            connection.inputStream.use { input ->
                val bytes = input.readNBytesCompat(MAX_BYTES + 1)
                bytes.takeIf { it.size <= MAX_BYTES }
            }
        } finally {
            connection.disconnect()
        }
    }.onFailure {
        if (BuildConfig.DEBUG) Log.d("WhatsNewImageLoader", "Couldn't load $url", it)
    }.getOrNull()

    /** Writes through a temporary file, so a half-written image is never read back. */
    private fun save(bytes: ByteArray, file: File) {
        runCatching {
            file.parentFile?.mkdirs()
            val temp = File(file.parentFile, file.name + ".tmp")
            temp.writeBytes(bytes)
            if (!temp.renameTo(file)) temp.delete()
        }
    }

    private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (out.size() < limit) {
            val read = read(buffer, 0, minOf(buffer.size, limit - out.size()))
            if (read < 0) break
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun sha1(text: String): String =
        MessageDigest.getInstance("SHA-1").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
}
