package com.hasifofficial.hidayah.core.models.quran

import androidx.compose.runtime.Immutable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * One line of a Mushaf page. Each page has its own colour font in which every word on the page is
 * a single glyph, so a line of words is those glyphs set right to left.
 */
@Immutable
sealed interface MushafTajweedLine {
    /**
     * @property glyphs the word's glyph in its page's font. An ayah's last "word" is its number in
     *   an end-of-ayah marker.
     */
    data class Word(val glyphs: String, val surah: Int, val ayah: Int)

    /** The ornamented title above a surah's first ayah. */
    data class SurahTitle(val surah: Int) : MushafTajweedLine

    /**
     * The bismillah between a surah's title and its first ayah, drawn from Al-Fatiha's first ayah
     * on page 1.
     */
    data object Bismillah : MushafTajweedLine

    data class Words(val words: List<Word>) : MushafTajweedLine
}

/**
 * The lines of all 604 pages, from `assets/mushaf/tajweed-lines.json`. Pages 1 and 2 have 8 lines;
 * every other page has 15.
 */
@Immutable
class MushafTajweedLines(val pages: List<List<MushafTajweedLine>>) {
    val pageCount: Int get() = pages.size

    /** The page's lines, top to bottom, or null outside 1..pageCount. */
    fun lines(onPage: Int): List<MushafTajweedLine>? = pages.getOrNull(onPage - 1)

    /**
     * Whether the line is a surah's last, so it is centred rather than stretched when it is short:
     * the next line, here or on the next page, is a surah title, or there is none.
     */
    fun endsSurah(page: Int, line: Int): Boolean {
        val lines = lines(page) ?: return false
        val next = if (line + 1 < lines.size) lines[line + 1] else lines(page + 1)?.firstOrNull()
        return next == null || next is MushafTajweedLine.SurahTitle
    }

    /** The first ayah on each page, which `pages.json` lists too. */
    val pageStarts: List<MushafLayout.AyahReference>
        get() = pages.map { lines ->
            lines.firstNotNullOfOrNull { (it as? MushafTajweedLine.Words)?.words?.firstOrNull() }
                ?.let { MushafLayout.AyahReference(it.surah, it.ayah) }
                ?: MushafLayout.AyahReference(1, 1)
        }

    /**
     * Al-Fatiha's first ayah without its end marker: the bismillah every surah but At-Tawbah opens
     * with, in page 1's font.
     */
    val bismillahWords: List<MushafTajweedLine.Word> by lazy {
        val words = lines(1).orEmpty().flatMap { (it as? MushafTajweedLine.Words)?.words.orEmpty() }
        words.filter { it.surah == 1 && it.ayah == 1 }.dropLast(1)
    }

    companion object {
        const val FILE_NAME = "tajweed-lines.json"
        const val LINES_PER_PAGE = 15

        /**
         * A line is `{"t":"s","s":2}` for a surah title, `{"t":"b"}` for a bismillah, or
         * `{"t":"a","w":[["glyph",2,6], …]}` for words, each word as its glyph, surah and ayah.
         *
         * @throws IllegalArgumentException when the file isn't in that shape.
         */
        fun parse(text: String): MushafTajweedLines {
            val root = Json.parseToJsonElement(text).jsonObject
            val pageCount = root["pageCount"]?.jsonPrimitive?.intOrNull ?: 0
            val pages = root["pages"]?.jsonArray ?: JsonArray(emptyList())
            require(pageCount > 0 && pages.size == pageCount) { "Mushaf lines: page count" }
            return MushafTajweedLines(
                pages.map { page ->
                    val lines = page.jsonArray
                    require(lines.isNotEmpty() && lines.size <= LINES_PER_PAGE) { "Mushaf lines: lines on a page" }
                    lines.map { line(it.jsonObject) }
                },
            )
        }

        private fun line(line: JsonObject): MushafTajweedLine =
            when (line["t"]?.jsonPrimitive?.content) {
                "s" -> {
                    val surah = line["s"]?.jsonPrimitive?.intOrNull
                    require(surah != null && surah in 1..MushafLayout.SURAH_COUNT) { "Mushaf lines: surah" }
                    MushafTajweedLine.SurahTitle(surah)
                }
                "b" -> MushafTajweedLine.Bismillah
                "a" -> {
                    val words = line["w"]?.jsonArray
                    require(!words.isNullOrEmpty()) { "Mushaf lines: words" }
                    MushafTajweedLine.Words(
                        words.map { word ->
                            val parts = word.jsonArray
                            require(parts.size == 3) { "Mushaf lines: word" }
                            MushafTajweedLine.Word(
                                glyphs = parts[0].jsonPrimitive.content,
                                surah = parts[1].jsonPrimitive.int,
                                ayah = parts[2].jsonPrimitive.int,
                            )
                        },
                    )
                }
                else -> throw IllegalArgumentException("Mushaf lines: line type")
            }
    }
}
