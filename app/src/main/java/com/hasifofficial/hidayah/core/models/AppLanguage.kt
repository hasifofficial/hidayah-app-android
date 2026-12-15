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
 * the same value Settings › Apps › Hidayah › Language writes. Android applies a change straight
 * away, recreating the app's activities in the new language. Per-app languages need Android 13;
 * on earlier versions ([isAvailable] false) the app follows the device, [language] is
 * [AppLanguage.SYSTEM] and [setLanguage] does nothing.
 */
class AppLanguageStore(context: Context) {
    private val context = context.applicationContext

    val language: AppLanguage
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            AppLanguage.forLanguage(localeManager().applicationLocales.get(0)?.language)
        } else {
            AppLanguage.SYSTEM
        }

    fun setLanguage(language: AppLanguage) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        localeManager().applicationLocales =
            if (language == AppLanguage.SYSTEM) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(language.tag)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun localeManager(): LocaleManager = context.getSystemService(LocaleManager::class.java)

    companion object {
        /** Whether Android keeps a language for each app (Android 13 and later). */
        val isAvailable: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    }
}
