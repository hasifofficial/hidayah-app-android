package com.hasifofficial.hidayah.core.networking

import com.hasifofficial.hidayah.core.models.quran.Edition
import com.hasifofficial.hidayah.core.models.quran.Surah
import com.hasifofficial.hidayah.core.models.quran.SurahList
import com.hasifofficial.hidayah.core.models.quran.SurahListResponse
import com.hasifofficial.hidayah.core.models.quran.TajweedText
import com.hasifofficial.hidayah.core.persistence.Storage
import kotlinx.serialization.builtins.ListSerializer
import java.io.File

sealed class SurahEndpoints(override val path: String) : Endpoint {
    data object GetSurahEdition : SurahEndpoints("/v1/edition")
    data object GetSurahList : SurahEndpoints("/v1/surah")
    /**
     * With [includeTajweed], the tajweed text comes between the recitation and the
     * translation, so the translation stays last.
     */
    data class GetSurahDetail(
        val surahNo: Int,
        val recitationId: String,
        val translationId: String,
        val includeTajweed: Boolean = false,
    ) : SurahEndpoints(
        "/v1/surah/$surahNo/editions/" +
            (if (includeTajweed) listOf(recitationId, TajweedText.EDITION_IDENTIFIER, translationId) else listOf(recitationId, translationId))
                .joinToString(","),
    )

    /** Only the recitation, for each ayah's audio. */
    data class GetSurahRecitation(val surahNo: Int, val recitationId: String) :
        SurahEndpoints("/v1/surah/$surahNo/editions/$recitationId")
}

interface SurahServiceable {
    suspend fun getSurahEdition(): Edition
    suspend fun getSurahList(): SurahList
    suspend fun getSurahDetail(surahNo: Int, recitationId: String, translationId: String, includeTajweed: Boolean = false): Surah
    suspend fun getSurahRecitation(surahNo: Int, recitationId: String): Surah
}

class SurahService(private val apiClient: ApiClient) : SurahServiceable {
    override suspend fun getSurahEdition(): Edition =
        apiClient.request(SurahEndpoints.GetSurahEdition, Edition.serializer())

    override suspend fun getSurahList(): SurahList =
        apiClient.request(SurahEndpoints.GetSurahList, SurahList.serializer())

    override suspend fun getSurahDetail(surahNo: Int, recitationId: String, translationId: String, includeTajweed: Boolean): Surah =
        apiClient.request(SurahEndpoints.GetSurahDetail(surahNo, recitationId, translationId, includeTajweed), Surah.serializer())

    override suspend fun getSurahRecitation(surahNo: Int, recitationId: String): Surah =
        apiClient.request(SurahEndpoints.GetSurahRecitation(surahNo, recitationId), Surah.serializer())
}

/** Caches the surah list on disk so lists work offline after the first load. Main thread only. */
class SurahCatalog(private val cacheFile: File?) {
    var surahs: List<SurahListResponse> = emptyList()
        private set
    val isLoaded: Boolean get() = surahs.isNotEmpty()

    private val serializer = ListSerializer(SurahListResponse.serializer())

    init {
        cacheFile?.takeIf { it.exists() }?.let { file ->
            runCatching { Storage.json.decodeFromString(serializer, file.readText()) }.getOrNull()?.let { surahs = it }
        }
    }

    fun store(list: List<SurahListResponse>) {
        surahs = list
        cacheFile?.let { file -> runCatching { file.writeText(Storage.json.encodeToString(serializer, list)) } }
    }
}
