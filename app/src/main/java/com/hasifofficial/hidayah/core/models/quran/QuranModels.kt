package com.hasifofficial.hidayah.core.models.quran

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Responses from api.alquran.cloud. Every field is optional.

@Serializable
data class Surah(val code: Int? = null, val status: String? = null, val data: List<SurahResponse>? = null)

@Serializable
data class SurahResponse(
    val number: Int? = null,
    val name: String? = null,
    val englishName: String? = null,
    val englishNameTranslation: String? = null,
    val revelationType: String? = null,
    val numberOfAyahs: Int? = null,
    val ayahs: List<Ayah>? = null,
    val edition: EditionResponse? = null,
)

@Serializable
data class Ayah(
    val number: Int? = null,
    val audio: String? = null,
    val text: String? = null,
    val numberInSurah: Int? = null,
    val juz: Int? = null,
    val manzil: Int? = null,
    val page: Int? = null,
    val ruku: Int? = null,
    val hizbQuarter: Int? = null,
)

@Serializable
data class SurahList(val code: Int? = null, val status: String? = null, val data: List<SurahListResponse>? = null)

@Serializable
data class SurahListResponse(
    val number: Int? = null,
    val name: String? = null,
    val englishName: String? = null,
    val englishNameTranslation: String? = null,
    val numberOfAyahs: Int? = null,
    val revelationType: String? = null,
)

@Serializable
data class Edition(val code: Int? = null, val status: String? = null, val data: List<EditionResponse>? = null)

@Serializable
data class EditionResponse(
    val identifier: String? = null,
    val language: String? = null,
    val name: String? = null,
    val englishName: String? = null,
    val format: Format? = null,
    val type: String? = null,
    val direction: TextDirection? = null,
)

@Serializable
enum class TextDirection { @SerialName("ltr") LEFT_TO_RIGHT, @SerialName("rtl") RIGHT_TO_LEFT }

@Serializable
enum class Format { @SerialName("text") TEXT, @SerialName("audio") AUDIO }

@Serializable
data class SurahBookmark(val surahNumber: Int, val numberInSurah: Int)

/** Free text the reader wrote on one ayah. Each ayah holds at most one note; writing again edits it. */
data class QuranNote(
    val id: String,
    val surahNumber: Int,
    val numberInSurah: Int,
    val text: String,
    /** Epoch milliseconds. */
    val createdAt: Long,
    /** Epoch milliseconds. */
    val updatedAt: Long,
) {
    /** "18:10", the way readers cite an ayah. */
    val reference: String get() = "$surahNumber:$numberInSurah"
}

/** Where the reader last stopped, in List or Mushaf mode. */
@Serializable
data class QuranLastRead(val surahNumber: Int, val numberInSurah: Int, val updatedAt: Long)
