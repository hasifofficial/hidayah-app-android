package com.hasifofficial.hidayah.shared.services

import android.os.LocaleList
import java.util.Locale

/**
 * The language the app's strings are shown in: English, Malay, Simplified Chinese, Tamil or
 * Indonesian.
 *
 * Use it rather than `Locale.getDefault()` for text that sits next to translated strings,
 * such as Hijri month names: a device set to a language the app doesn't translate falls back
 * to English strings, and the month names should match them. Follows the iOS
 * `Locale.appLanguage`.
 */
object AppLocale {
    /** Languages with their own `values-` folder, besides the English default. */
    val translatedLanguages: Set<String> = setOf("ms", "zh", "ta", "id")

    /** The app's language for the user's preferred languages (the app's own, when one is picked). */
    fun current(): Locale = resolve(LocaleList.getDefault().toList())

    /**
     * Matches resource lookup: the first preferred language the app has strings for wins, and
     * English counts as supported, so English before Malay stays English.
     */
    fun resolve(preferred: List<Locale>): Locale {
        for (locale in preferred) {
            val code = languageCode(locale)
            if (code == "en") return Locale.ENGLISH
            if (code == "zh") {
                // Only Simplified Chinese is translated; Traditional falls back to English, as resources do.
                if (isTraditionalChinese(locale)) continue
                return Locale.forLanguageTag("zh-Hans")
            }
            if (code in translatedLanguages) return Locale.forLanguageTag(code)
        }
        return Locale.ENGLISH
    }

    /** Written in Traditional script: marked Hant, or from Taiwan, Hong Kong or Macau without a script. */
    private fun isTraditionalChinese(locale: Locale): Boolean =
        locale.script == "Hant" || (locale.script.isEmpty() && locale.country in setOf("TW", "HK", "MO"))

    /** The ISO 639 code, with Android's legacy "in" for Indonesian read as "id". */
    fun languageCode(locale: Locale): String = when (val language = locale.language) {
        "in" -> "id"
        else -> language
    }

    private fun LocaleList.toList(): List<Locale> = (0 until size()).map { get(it) }
}
