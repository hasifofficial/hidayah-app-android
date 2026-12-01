package com.hasifofficial.hidayah.features.settings.widgetguide

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.featureflags.FeatureAvailability
import com.hasifofficial.hidayah.core.models.prayer.PrayerSchedule
import com.hasifofficial.hidayah.core.prayer.PrayerTimesManager
import com.hasifofficial.hidayah.core.tracker.TaskManager
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.widget.prayer.PrayerWidgetReceiver
import com.hasifofficial.hidayah.widget.quicksurah.QuickSurahWidgetReceiver
import com.hasifofficial.hidayah.widget.tracker.TrackerWidgetReceiver
import com.hasifofficial.hidayah.widget.tracker.TrackerWidgetState
import java.time.Instant

enum class WidgetGuideKind(
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
    @DrawableRes val illustration: Int,
    val receiver: Class<*>,
) {
    TRACKER(R.string.widget_guide_tracker_title, R.string.widget_guide_tracker_body, R.drawable.illustration_tracker, TrackerWidgetReceiver::class.java),
    QUICK_SURAHS(R.string.widget_guide_quick_title, R.string.widget_guide_quick_body, R.drawable.illustration_quran_closed, QuickSurahWidgetReceiver::class.java),
    PRAYER(R.string.widget_guide_prayer_title, R.string.widget_guide_prayer_body, R.drawable.illustration_prayer, PrayerWidgetReceiver::class.java),
}

/** The Widget Guide: which widget is being shown, and the data its live preview draws. */
class WidgetGuideViewModel(private val taskManager: TaskManager, private val prayerManager: PrayerTimesManager) : ViewModel() {
    var selected by mutableStateOf(WidgetGuideKind.TRACKER)
        private set

    /** Today's tracker, so the Tracker preview shows the user's own progress. */
    val trackerState: TrackerWidgetState get() = TrackerWidgetState.from(taskManager)

    /** The user's prayer times, or made-up ones before there are any. */
    val prayerSchedule: PrayerSchedule
        get() {
            val now = Instant.now()
            return prayerManager.sharedSchedule?.takeIf { it.day(now) != null && it.next(now) != null } ?: PrayerSchedule.sample(now)
        }

    fun kinds(availability: FeatureAvailability): List<WidgetGuideKind> =
        WidgetGuideKind.entries.filter { it != WidgetGuideKind.PRAYER || availability.isEnabled(AppFeature.PRAYER) }

    fun select(kind: WidgetGuideKind) {
        selected = kind
    }
}
