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
) : ViewModel() {
    private val saved = HomeShortcuts.load(storage)

    var selected by mutableStateOf(saved.filter(availability::isEnabled))
        private set

    /** Saved shortcuts whose feature is turned off: not listed, but saved back so they return when it is on again. */
    private var hiddenSelected = saved.filterNot(availability::isEnabled)

    /** Features not on Home yet, in Explore order. */
    val available: List<AppFeature> get() = availability.exploreFeatures.filter { it !in selected }

    val canAdd: Boolean get() = selected.size < HomeShortcuts.LIMIT

    /** Home always keeps at least one shortcut beside "All". */
    val canRemove: Boolean get() = selected.size > 1

    val isDefault: Boolean get() = selected == HomeShortcuts.defaults.filter(availability::isEnabled)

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
        selected = HomeShortcuts.defaults.filter(availability::isEnabled)
        hiddenSelected = HomeShortcuts.defaults.filterNot(availability::isEnabled)
        save()
    }

    private fun save() = HomeShortcuts.save(storage, selected + hiddenSelected)
}
