package com.hasifofficial.hidayah.core.models

import com.hasifofficial.hidayah.core.persistence.Storage

/**
 * A book with its own reading settings: the Quran, Al-Mathurat and Hisnul Muslim each keep their
 * Arabic text size and translation switch. The rest of Reading Settings (List or Mushaf, notes,
 * tajweed) belongs to the Quran.
 */
enum class ReadingBook(val arabicFontSizeKey: Storage.Key, val showTranslationKey: Storage.Key) {
    QURAN(Storage.Key.quranArabicFontSize, Storage.Key.quranShowTranslation),
    MATHURAT(Storage.Key.mathuratArabicFontSize, Storage.Key.mathuratShowTranslation),
    HISN(Storage.Key.hisnArabicFontSize, Storage.Key.hisnShowTranslation),
    ;

    companion object {
        /**
         * Before this, Al-Mathurat and Hisnul Muslim used the Quran's text size and translation
         * switch. Once, on the first launch since, they start from the Quran's values so nothing
         * looks different; from then on each is set on its own. Call before any screen reads them.
         */
        fun splitReadingSettingsIfNeeded(storage: Storage) {
            if (storage.getBoolean(Storage.Key.hasSplitReadingSettings, false)) return
            val prefs = storage.prefs
            for (book in entries) {
                if (book == QURAN) continue
                if (!prefs.contains(book.arabicFontSizeKey.name) && prefs.contains(QURAN.arabicFontSizeKey.name)) {
                    storage.putFloat(book.arabicFontSizeKey, storage.getFloat(QURAN.arabicFontSizeKey, 0f))
                }
                if (!prefs.contains(book.showTranslationKey.name) && prefs.contains(QURAN.showTranslationKey.name)) {
                    storage.putBoolean(book.showTranslationKey, storage.getBoolean(QURAN.showTranslationKey, true))
                }
            }
            storage.putBoolean(Storage.Key.hasSplitReadingSettings, true)
        }
    }
}
