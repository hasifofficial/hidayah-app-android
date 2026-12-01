package com.hasifofficial.hidayah.core.networking

import android.util.Log
import androidx.annotation.StringRes
import com.hasifofficial.hidayah.BuildConfig
import com.hasifofficial.hidayah.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

enum class RequestError(@StringRes val messageRes: Int) {
    DECODE(R.string.request_error_decode),
    INVALID_URL(R.string.request_error_invalid_url),
    NO_RESPONSE(R.string.request_error_no_response),
    UNAUTHORIZED(R.string.request_error_unauthorized),
    UNEXPECTED_STATUS_CODE(R.string.request_error_unexpected_status_code),
    UNKNOWN(R.string.request_error_unknown),
}

class RequestException(val error: RequestError, cause: Throwable? = null) : Exception(error.name, cause)

/** Maps any failure from a request to the string a screen should show. */
@StringRes
fun Throwable.requestErrorMessageRes(): Int = when (this) {
    is RequestException -> error.messageRes
    is IOException -> RequestError.NO_RESPONSE.messageRes
    else -> RequestError.UNKNOWN.messageRes
}

interface Endpoint {
    val scheme: String get() = "https"
    val host: String get() = "api.alquran.cloud"
    val path: String
    val method: String get() = "GET"
    val headers: Map<String, String> get() = emptyMap()
    /** Sent as a web form when set; [method] should then be POST. */
    val formBody: String? get() = null
    /** False to always ask the server instead of answering from the HTTP cache. */
    val useCaches: Boolean get() = true
    val connectTimeoutMillis: Int get() = 20_000
    val readTimeoutMillis: Int get() = 30_000
}

/**
 * Stateless HTTP client. Requests and decoding run on [Dispatchers.IO].
 * Tests pass [openConnection] to answer without the network.
 */
class ApiClient(
    private val openConnection: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection },
) {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    suspend fun <T> request(endpoint: Endpoint, serializer: KSerializer<T>): T = withContext(Dispatchers.IO) {
        val url = runCatching { URL("${endpoint.scheme}://${endpoint.host}${endpoint.path}") }
            .getOrElse { throw RequestException(RequestError.INVALID_URL, it) }
        val connection = openConnection(url).apply {
            requestMethod = endpoint.method
            connectTimeout = endpoint.connectTimeoutMillis
            readTimeout = endpoint.readTimeoutMillis
            useCaches = endpoint.useCaches
            endpoint.headers.forEach { (name, value) -> setRequestProperty(name, value) }
        }
        try {
            endpoint.formBody?.let { form ->
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                connection.outputStream.use { it.write(form.toByteArray()) }
            }
            val code = connection.responseCode
            if (BuildConfig.DEBUG) Log.d("ApiClient", "${endpoint.method} ${url.host}${url.path} -> $code")
            when (code) {
                in 200..299 -> Unit
                401 -> throw RequestException(RequestError.UNAUTHORIZED)
                else -> throw RequestException(RequestError.UNEXPECTED_STATUS_CODE)
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            runCatching { json.decodeFromString(serializer, body) }
                .getOrElse { throw RequestException(RequestError.DECODE, it) }
        } finally {
            connection.disconnect()
        }
    }
}
