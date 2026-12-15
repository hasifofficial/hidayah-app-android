package com.hasifofficial.hidayah.features.quran.detail

import com.hasifofficial.hidayah.shared.ui.forms.ReadingPreferences
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.models.quran.EditionResponse
import com.hasifofficial.hidayah.core.models.quran.QuranNote
import com.hasifofficial.hidayah.core.models.quran.Surah
import com.hasifofficial.hidayah.core.models.quran.SurahBookmark
import com.hasifofficial.hidayah.core.models.quran.TajweedText
import com.hasifofficial.hidayah.core.models.quran.TextDirection
import com.hasifofficial.hidayah.core.networking.RequestError
import com.hasifofficial.hidayah.core.networking.SurahServiceable
import com.hasifofficial.hidayah.core.networking.requestErrorMessageRes
import com.hasifofficial.hidayah.core.persistence.HidayahStore
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.shared.services.QuranEditions
import com.hasifofficial.hidayah.shared.ui.forms.ItemSelector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** One ayah as the list reader shows it. */
data class SurahDetailAyah(
    val id: Int,
    val numberInSurah: Int,
    val arabic: String,
    val translation: String,
    val audioUrl: String?,
    val translationIsRTL: Boolean,
    /**
     * The ayah with tajweed marks, for display only: it spells some marks differently from
     * [arabic], which sharing and notes keep using.
     */
    val tajweed: TajweedText? = null,
)

/**
 * The list reader for one surah: loads the Arabic text with the
 * chosen recitation and translation, plays each ayah's recitation, bookmarks ayahs, holds the
 * reader's notes on them, scrolls to a bookmarked ayah and records where the reader stopped.
 *
 * Audio plays through a [MediaPlayer] owned here and released in [onCleared]. A
 * recitation stops at the end of its ayah.
 *
 * @param formatString resolves a string resource with format arguments (`Context.getString`).
 * @param languageName the display name for a translation's language code.
 * @param onError shows a message to the user (the app-wide error alert).
 */
class SurahDetailViewModel(
    val surahNumber: Int,
    initialTitle: String?,
    private val bookmarkedAyah: Int?,
    private val surahService: SurahServiceable,
    private val storage: Storage,
    private val store: HidayahStore,
    private val formatString: (resId: Int, args: Array<out Any>) -> String,
    private val languageName: (code: String) -> String,
    private val onError: (String) -> Unit,
) : ViewModel() {
    var title by mutableStateOf(initialTitle.orEmpty())
        private set
    var surahName by mutableStateOf(initialTitle.orEmpty())
        private set
    var descriptionText by mutableStateOf("")
        private set
    var reciterName by mutableStateOf(QuranEditions.DEFAULT_RECITATION_NAME)
        private set
    var translationName by mutableStateOf(QuranEditions.DEFAULT_TRANSLATION_LANGUAGE)
        private set
    var ayahs by mutableStateOf<List<SurahDetailAyah>>(emptyList())
        private set
    var bookmarkedAyahs by mutableStateOf<Set<Int>>(emptySet())
        private set
    var isLoading by mutableStateOf(false)
        private set

    /** The reader's notes in this surah, by ayah number. */
    var notesByAyah by mutableStateOf<Map<Int, QuranNote>>(emptyMap())
        private set

    /** The ayah whose recitation is playing (or preparing), if any. */
    var playingAyahId by mutableStateOf<Int?>(null)
        private set

    /** True while the playing ayah's audio is buffering, before it starts. */
    var isPreparingAudio by mutableStateOf(false)
        private set

    /** An ayah the screen should scroll to; call [consumeScrollToAyah] once done. */
    var scrollToAyah by mutableStateOf<Int?>(null)
        private set

    var recitationItems by mutableStateOf<List<ItemSelector<EditionResponse>>>(emptyList())
        private set
    var translationItems by mutableStateOf<List<ItemSelector<EditionResponse>>>(emptyList())
        private set
    var selectedRecitationValue by mutableStateOf<String?>(null)
        private set
    var selectedTranslationValue by mutableStateOf<String?>(null)
        private set

    private var hasLoaded = false
    private var hasLoadedEditions = false
    private var hasScrolledToBookmark = false
    private var hasRecordedOpening = false
    private var loadJob: Job? = null
    private var player: MediaPlayer? = null

    init {
        applySelectedEditions()
    }

    fun loadIfNeeded() {
        loadEditionsIfNeeded()
        if (hasLoaded || isLoading) return
        load()
    }

    fun reload() {
        hasLoaded = false
        load()
    }

    private fun load() {
        loadJob?.cancel()
        stopAudio()
        isLoading = true
        val recitationId = QuranEditions.recitationId(storage)
        val translationId = QuranEditions.translationId(storage)
        val includeTajweed = storage.getBoolean(Storage.Key.quranShowTajweed, ReadingPreferences.SHOWS_TAJWEED_BY_DEFAULT)
        loadJob = viewModelScope.launch {
            try {
                val surah = surahService.getSurahDetail(surahNumber, recitationId, translationId, includeTajweed)
                isLoading = false
                handleSurahDetail(surah)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                isLoading = false
                showError(formatString(e.requestErrorMessageRes(), emptyArray()))
            }
        }
    }

    /**
     * Fetches the tajweed text when the Tajweed Colors setting is turned on after the surah
     * loaded without it. Turning it off needs no request.
     */
    fun showTajweedChanged(isOn: Boolean) {
        if (!isOn || ayahs.isEmpty() || ayahs.any { it.tajweed != null }) return
        reload()
    }

    private fun handleSurahDetail(surah: Surah) {
        val editions = surah.data ?: return
        val first = editions.firstOrNull() ?: return
        val name = first.englishName ?: return
        val number = first.number ?: return
        val origin = first.revelationType ?: return
        val numberOfAyahs = first.numberOfAyahs ?: return
        val meaning = first.englishNameTranslation ?: return
        val arabicAyahs = first.ayahs ?: return
        val translationAyahs = editions.last().ayahs ?: return
        val translationEdition = editions.last().edition ?: return

        title = name
        surahName = name
        applySelectedEditions()

        descriptionText = formatString(
            R.string.surah_description,
            arrayOf(
                name,
                meaning,
                numberOfAyahs.toString(),
                number.toString(),
                if (origin.lowercase() == "meccan") "Makkah" else "Madinah",
            ),
        )

        val translationIsRTL = translationEdition.direction == TextDirection.RIGHT_TO_LEFT
        // The tajweed edition leaves the basmala out of each first ayah but Al-Fatiha's, so it
        // needs no stripping.
        val tajweedByAyah = editions
            .firstOrNull { it.edition?.identifier == TajweedText.EDITION_IDENTIFIER }
            ?.ayahs.orEmpty()
            .mapNotNull { ayah ->
                val n = ayah.numberInSurah ?: return@mapNotNull null
                val text = ayah.text ?: return@mapNotNull null
                n to TajweedText.parse(text)
            }
            .distinctBy { it.first }
            .toMap()
        ayahs = arabicAyahs.mapIndexedNotNull { index, ayah ->
            val arabic = ayah.text ?: return@mapIndexedNotNull null
            val numberInSurah = ayah.numberInSurah ?: return@mapIndexedNotNull null
            val translation = translationAyahs.getOrNull(index)?.text ?: return@mapIndexedNotNull null
            // The API puts the basmala at the start of each surah's first ayah; the header shows it.
            val displayArabic = if (number != 1 && numberInSurah == 1) arabic.replace(BASMALA_PREFIX, "") else arabic
            SurahDetailAyah(
                id = numberInSurah,
                numberInSurah = numberInSurah,
                arabic = displayArabic,
                translation = translation,
                audioUrl = ayah.audio,
                translationIsRTL = translationIsRTL,
                tajweed = tajweedByAyah[numberInSurah],
            )
        }
        bookmarkedAyahs = bookmarkedNumbers()
        refreshNotes()
        hasLoaded = true

        // Opening a surah counts as reading it, from the ayah it opens on. Scrolling then moves
        // the position along (see [onTopVisibleAyah]). A reload for a new edition keeps it.
        if (!hasRecordedOpening) {
            hasRecordedOpening = true
            val opening = bookmarkedAyah?.takeIf { target -> ayahs.any { it.numberInSurah == target } }
            (opening ?: ayahs.firstOrNull()?.numberInSurah)?.let(::recordLastRead)
        }

        val target = bookmarkedAyah ?: return
        if (hasScrolledToBookmark) return
        hasScrolledToBookmark = true
        when {
            target <= 0 -> showError(formatString(R.string.common_error_content, emptyArray()))
            ayahs.none { it.numberInSurah == target } -> showError(
                formatString(
                    R.string.surah_scroll_to_ayah_out_of_range_error,
                    arrayOf(target.toString(), ayahs.size.toString()),
                ),
            )
            else -> scrollToAyah = target
        }
    }

    fun consumeScrollToAyah() {
        scrollToAyah = null
    }

    private fun applySelectedEditions() {
        val recitation = QuranEditions.selectedRecitation(storage)
        reciterName = recitation?.englishName ?: QuranEditions.DEFAULT_RECITATION_NAME
        selectedRecitationValue = recitation?.identifier

        val translation = QuranEditions.selectedTranslation(storage)
        translationName = translation?.let { languageName(it.language.orEmpty()) }
            ?: QuranEditions.DEFAULT_TRANSLATION_LANGUAGE
        selectedTranslationValue = translation?.identifier
    }

    private fun loadEditionsIfNeeded() {
        if (hasLoadedEditions) return
        hasLoadedEditions = true
        viewModelScope.launch {
            try {
                val editions = surahService.getSurahEdition().data ?: return@launch
                recitationItems = QuranEditions.recitationItems(editions)
                translationItems = QuranEditions.translationItems(editions, languageName)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                // Allow another try next time the screen appears.
                hasLoadedEditions = false
                showError(formatString(e.requestErrorMessageRes(), emptyArray()))
            }
        }
    }

    fun selectRecitation(item: ItemSelector<EditionResponse>) {
        val recitation = item.item ?: return
        QuranEditions.saveRecitation(storage, recitation)
        reciterName = recitation.englishName ?: QuranEditions.DEFAULT_RECITATION_NAME
        selectedRecitationValue = recitation.identifier
        reload()
    }

    fun selectTranslation(item: ItemSelector<EditionResponse>) {
        val translation = item.item ?: return
        QuranEditions.saveTranslation(storage, translation)
        translationName = languageName(translation.language.orEmpty())
        selectedTranslationValue = translation.identifier
        reload()
    }

    fun isBookmarked(ayah: SurahDetailAyah): Boolean = ayah.numberInSurah in bookmarkedAyahs

    fun toggleBookmark(ayah: SurahDetailAyah) {
        val bookmarks = store.toggleBookmark(SurahBookmark(surahNumber, ayah.numberInSurah))
        bookmarkedAyahs = bookmarks.filter { it.surahNumber == surahNumber }.map { it.numberInSurah }.toSet()
    }

    // region Notes and last read

    fun note(ayah: SurahDetailAyah): QuranNote? = notesByAyah[ayah.numberInSurah]

    /** Re-reads notes, which the editor and the Notes list change. */
    fun refreshNotes() {
        notesByAyah = store.quranNotes(surahNumber).associateBy { it.numberInSurah }
    }

    /** The ayah at the top of the screen changed as the reader scrolled. */
    fun onTopVisibleAyah(numberInSurah: Int) = recordLastRead(numberInSurah)

    private fun recordLastRead(numberInSurah: Int) {
        if (ayahs.isEmpty()) return
        store.saveQuranLastRead(surahNumber, numberInSurah)
    }

    // endregion

    // region Audio

    fun toggleAudio(ayah: SurahDetailAyah) {
        if (playingAyahId == ayah.id) {
            stopAudio()
            return
        }
        stopAudio()
        val url = ayah.audioUrl ?: return

        val mediaPlayer = MediaPlayer()
        player = mediaPlayer
        playingAyahId = ayah.id
        isPreparingAudio = true
        try {
            mediaPlayer.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            mediaPlayer.setDataSource(url)
            mediaPlayer.setOnPreparedListener {
                if (player === it) {
                    isPreparingAudio = false
                    it.start()
                }
            }
            mediaPlayer.setOnCompletionListener {
                if (player === it) stopAudio()
            }
            mediaPlayer.setOnErrorListener { mp, what, extra ->
                Log.w(TAG, "Recitation failed ($what, $extra)")
                if (player === mp) {
                    stopAudio()
                    showError(formatString(RequestError.NO_RESPONSE.messageRes, emptyArray()))
                }
                true
            }
            mediaPlayer.prepareAsync()
        } catch (e: Exception) {
            Log.w(TAG, "Recitation could not start", e)
            stopAudio()
            showError(formatString(RequestError.UNKNOWN.messageRes, emptyArray()))
        }
    }

    /** Stops and releases any recitation. */
    fun stopAudio() {
        player?.let {
            it.setOnPreparedListener(null)
            it.setOnCompletionListener(null)
            it.setOnErrorListener(null)
            runCatching { it.stop() }
            it.release()
        }
        player = null
        playingAyahId = null
        isPreparingAudio = false
    }

    override fun onCleared() {
        stopAudio()
        super.onCleared()
    }

    // endregion

    fun shareText(ayah: SurahDetailAyah): String =
        "${ayah.arabic}\n${ayah.translation} [$surahNumber:${ayah.numberInSurah}]\n\n" +
            "Shared from Hidayah App\nhidayahapp://inAppDeeplink/quran/$surahNumber/${ayah.numberInSurah}"

    private fun showError(message: String) = onError(message)

    private fun bookmarkedNumbers(): Set<Int> =
        store.bookmarks().filter { it.surahNumber == surahNumber }.map { it.numberInSurah }.toSet()

    private companion object {
        const val TAG = "SurahDetail"
        const val BASMALA_PREFIX = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ "
    }
}
