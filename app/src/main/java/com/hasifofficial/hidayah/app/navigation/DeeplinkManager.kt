package com.hasifofficial.hidayah.app.navigation

import android.net.Uri
import android.util.Log
import com.hasifofficial.hidayah.core.mathurat.MathuratEdition
import com.hasifofficial.hidayah.features.explore.AppFeature

/**
 * Maps `hidayahapp://inAppDeeplink/...` links to router destinations:
 * `quran[/<surah>[/<ayah>]]`, `bookmark`, `tracker`, `mathurat[/<order>]` (a Sughra entry, as links were before
 * Kubra), `mathurat/kubra/<order>`, `hisn[/<chapter>]`, `prayer`, `qibla`
 * or `qada`.
 */
class DeeplinkManager(private val router: AppRouter) {
    sealed interface DeepLink {
        data object Quran : DeepLink
        data class QuranDetail(val surahNumber: Int, val ayahNumber: Int?) : DeepLink
        data object Bookmark : DeepLink
        data object Tracker : DeepLink
        data class Mathurat(val edition: MathuratEdition?, val order: Int?) : DeepLink
        data class Hisn(val chapter: Int?) : DeepLink
        data object Qibla : DeepLink
        data object Qada : DeepLink
        data object Prayer : DeepLink

        /** The main feature the link opens. */
        val feature: AppFeature
            get() = when (this) {
                Quran, is QuranDetail, Bookmark -> AppFeature.QURAN
                Tracker -> AppFeature.TRACKER
                is Mathurat -> AppFeature.MATHURAT
                is Hisn -> AppFeature.HISN
                Qibla -> AppFeature.QIBLA
                Qada -> AppFeature.QADA
                Prayer -> AppFeature.PRAYER
            }

        companion object {
            fun build(uri: Uri): DeepLink? {
                if (uri.scheme != "hidayahapp" || uri.host != "inAppDeeplink") return null
                val parts = uri.pathSegments.filter { it.isNotEmpty() }
                return when (parts.firstOrNull()) {
                    "quran" -> parts.getOrNull(1)?.toIntOrNull()
                        ?.let { QuranDetail(it, parts.getOrNull(2)?.toIntOrNull()) } ?: Quran
                    "bookmark" -> Bookmark
                    "tracker" -> Tracker
                    "mathurat" -> {
                        val edition = MathuratEdition.fromRawValue(parts.getOrNull(1))
                        Mathurat(
                            edition = edition ?: MathuratEdition.SUGHRA.takeIf { parts.size > 1 },
                            order = parts.getOrNull(if (edition == null) 1 else 2)?.toIntOrNull(),
                        )
                    }
                    "hisn" -> Hisn(parts.getOrNull(1)?.toIntOrNull())
                    "qibla" -> Qibla
                    "qada" -> Qada
                    "prayer" -> Prayer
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
        // A feature turned off by its flag can't be opened from a link either, such as an old notification.
        if (!router.availability.isEnabled(link.feature)) {
            Log.w("DeeplinkManager", "Ignored $uri: ${link.feature} is turned off")
            return false
        }
        router.settingsPresented = false
        when (link) {
            DeepLink.Quran -> router.openReading(listOf(AppRoute.QuranList))
            DeepLink.Bookmark -> router.openReading(listOf(AppRoute.QuranList, AppRoute.BookmarkList))
            DeepLink.Tracker -> { router.popToRoot(AppTab.TRACKER); router.selectTab(AppTab.TRACKER) }
            is DeepLink.Mathurat -> router.openMathurat(link.edition, link.order)
            is DeepLink.Hisn -> router.openHisnulMuslim(link.chapter)
            DeepLink.Qibla -> router.openHome(listOf(AppRoute.Explore, AppRoute.Qibla))
            DeepLink.Qada -> router.openHome(listOf(AppRoute.Explore, AppRoute.QadaFasting))
            DeepLink.Prayer -> router.openHome(listOf(AppRoute.PrayerTimes))
            is DeepLink.QuranDetail -> router.openReading(
                listOf(AppRoute.QuranList, AppRoute.SurahDetail(link.surahNumber, null, link.ayahNumber)),
            )
        }
        return true
    }
}
