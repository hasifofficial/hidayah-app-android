package com.hasifofficial.hidayah.app.navigation

import android.net.Uri
import android.util.Log

/**
 * Maps `hidayahapp://inAppDeeplink/...` links to router destinations:
 * `quran[/<surah>[/<ayah>]]`, `bookmark`, `tracker`, `mathurat[/<order>]`, `qibla` or `qada`.
 */
class DeeplinkManager(private val router: AppRouter) {
    sealed interface DeepLink {
        data object Quran : DeepLink
        data class QuranDetail(val surahNumber: Int, val ayahNumber: Int?) : DeepLink
        data object Bookmark : DeepLink
        data object Tracker : DeepLink
        data class Mathurat(val order: Int?) : DeepLink
        data object Qibla : DeepLink
        data object Qada : DeepLink

        companion object {
            fun build(uri: Uri): DeepLink? {
                if (uri.scheme != "hidayahapp" || uri.host != "inAppDeeplink") return null
                val parts = uri.pathSegments.filter { it.isNotEmpty() }
                return when (parts.firstOrNull()) {
                    "quran" -> parts.getOrNull(1)?.toIntOrNull()
                        ?.let { QuranDetail(it, parts.getOrNull(2)?.toIntOrNull()) } ?: Quran
                    "bookmark" -> Bookmark
                    "tracker" -> Tracker
                    "mathurat" -> Mathurat(parts.getOrNull(1)?.toIntOrNull())
                    "qibla" -> Qibla
                    "qada" -> Qada
                    else -> null
                }
            }
        }
    }

    fun handleDeepLink(uri: Uri): Boolean {
        val link = DeepLink.build(uri) ?: run {
            Log.w("DeeplinkManager", "Could not parse $uri")
            return false
        }
        router.settingsPresented = false
        when (link) {
            DeepLink.Quran -> router.openReading(listOf(AppRoute.QuranList))
            DeepLink.Bookmark -> router.openReading(listOf(AppRoute.QuranList, AppRoute.BookmarkList))
            DeepLink.Tracker -> { router.popToRoot(AppTab.TRACKER); router.selectTab(AppTab.TRACKER) }
            is DeepLink.Mathurat -> router.openMathurat(link.order)
            DeepLink.Qibla -> router.openHome(listOf(AppRoute.Explore, AppRoute.Qibla))
            DeepLink.Qada -> router.openHome(listOf(AppRoute.Explore, AppRoute.QadaFasting))
            is DeepLink.QuranDetail -> router.openReading(
                listOf(AppRoute.QuranList, AppRoute.SurahDetail(link.surahNumber, null, link.ayahNumber)),
            )
        }
        return true
    }
}
