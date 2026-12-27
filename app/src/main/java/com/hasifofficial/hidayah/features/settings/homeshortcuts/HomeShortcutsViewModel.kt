package com.hasifofficial.hidayah.features.settings.homeshortcuts

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.core.featureflags.FeatureAvailability
import com.hasifofficial.hidayah.core.persistence.Storage
import com.hasifofficial.hidayah.features.explore.AppFeature
import com.hasifofficial.hidayah.features.home.HomeShortcuts

/**
 * Picks and orders the Home shortcuts, saving every change straight away. Features the feature
 * flags turn off are not offered.
 */
class HomeShortcutsViewModel(
    private val storage: Storage,
    private val availability: FeatureAvailability = FeatureAvailability.ALL,
    isWide: Boolean = false,
) : ViewModel() {
    private val saved = HomeShortcuts.load(storage)

    private val picked = saved.filter(availability::isEnabled)

    /**
     * Whether the wide screen's range applies. A folded phone keeps it while more than a phone's
     * worth is picked.
     */
    val isWide: Boolean = isWide || picked.size > HomeShortcuts.LIMIT

    /** How many can be picked: more on a wide screen. */
    val range: IntRange = if (this.isWide) HomeShortcuts.WIDE_RANGE else 1..HomeShortcuts.LIMIT

    /** Lists what Home shows, extras included, so any of it can be removed. */
    var selected by mutableStateOf(shown(picked))
        private set

    /** Saved shortcuts whose feature is turned off: not listed, but saved back so they return when it is on again. */
    private var hiddenSelected = saved.filterNot(availability::isEnabled)

    /** Features not on Home yet, in Explore order. */
    val available: List<AppFeature> get() = availability.exploreFeatures.filter { it !in selected }

    val canAdd: Boolean get() = selected.size < range.last

    /** Home always keeps at least one shortcut beside "All", and enough to fill the row on a wide screen. */
    val canRemove: Boolean get() = selected.size > range.first

    val isDefault: Boolean get() = selected == shown(HomeShortcuts.defaults)

    fun add(feature: AppFeature) {
        if (!canAdd || feature in selected) return
        selected = selected + feature
        save()
    }

    fun remove(feature: AppFeature) {
        if (!canRemove || feature !in selected) return
        selected = selected - feature
        save()
    }

    /** Moves the shortcut at [from] to [to] (both indices in [selected]). */
    fun move(from: Int, to: Int) {
        if (from !in selected.indices || to !in selected.indices || from == to) return
        selected = selected.toMutableList().apply { add(to, removeAt(from)) }
        save()
    }

    fun resetToDefault() {
        selected = shown(HomeShortcuts.defaults)
        hiddenSelected = HomeShortcuts.defaults.filterNot(availability::isEnabled)
        save()
    }

    private fun shown(features: List<AppFeature>): List<AppFeature> =
        if (isWide) HomeShortcuts.wideFeatures(features, availability::isEnabled) else features.filter(availability::isEnabled)

    private fun save() = HomeShortcuts.save(storage, selected + hiddenSelected)
}
