package com.hasifofficial.hidayah.core.models

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi

/**
 * The language the app's own text is shown in: the device's, or one the app is translated into.
 *
 * @property tag the tag Android's per-app language list (`generateLocaleConfig`) holds it under
 *   (Chinese is the Simplified `zh-Hans`, from `values-b+zh+Hans`),
 *   so the app and Settings › Apps › Hidayah › Language agree.
 * @property languages the language codes that mean it; Android still names Indonesian `in`.
 */
enum class AppLanguage(val tag: String, private val languages: Set<String>) {
    SYSTEM("", emptySet()),
    ENGLISH("en-US", setOf("en")),
    MALAY("ms", setOf("ms")),
    CHINESE("zh-Hans", setOf("zh")),
    TAMIL("ta", setOf("ta")),
    INDONESIAN("in", setOf("in", "id")),
    ;

    /** Each language by its own name, so it can be found whatever language the app is in; null for Follow Device, which is translated. */
    val nativeName: String?
        get() = when (this) {
            SYSTEM -> null
            ENGLISH -> "English"
            MALAY -> "Bahasa Melayu"
            CHINESE -> "简体中文"
            TAMIL -> "தமிழ்"
            INDONESIAN -> "Bahasa Indonesia"
        }

    companion object {
        fun forLanguage(language: String?): AppLanguage =
            entries.firstOrNull { language != null && language.lowercase() in it.languages } ?: SYSTEM
    }
}

/**
 * Keeps the app's language where Android looks for it: the per-app language `LocaleManager` keeps,
 * the same value Settings › Apps › Hidayah › Language writes. Android 13 and later only; Android
 * applies a change straight away, recreating the app's activities in the new language.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
class AppLanguageStore(context: Context) {
    private val localeManager = context.getSystemService(LocaleManager::class.java)

    val language: AppLanguage
        get() = AppLanguage.forLanguage(localeManager.applicationLocales.get(0)?.language)

    fun setLanguage(language: AppLanguage) {
        localeManager.applicationLocales =
            if (language == AppLanguage.SYSTEM) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(language.tag)
    }

    companion object {
        val isAvailable: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    }
}
