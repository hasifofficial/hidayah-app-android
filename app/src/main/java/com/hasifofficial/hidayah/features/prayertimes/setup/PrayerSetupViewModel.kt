package com.hasifofficial.hidayah.features.prayertimes.setup

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.core.models.prayer.Prayer
import com.hasifofficial.hidayah.core.models.prayer.PrayerMessageTone
import com.hasifofficial.hidayah.core.prayer.PrayerTimesManager
import com.hasifofficial.hidayah.features.prayertimes.settings.PrayerSettingsViewModel

/**
 * The setup for prayer times: whether prayers notify, the azan, how notifications are worded and
 * whether Israk and Dhuha show. A new user chooses the place after, on the Prayer Times screen's
 * own set-up page; someone who already has a place goes straight to the times.
 *
 * Every choice is saved as it is made, so leaving halfway keeps what was chosen; the setup only
 * counts as done once the last step is passed. Asking Android for notifications needs the screen,
 * so [startAskingForNotifications] and [notificationsAnswered] wrap the request it makes.
 */
class PrayerSetupViewModel(val settings: PrayerSettingsViewModel) : ViewModel() {
    enum class Step { NOTIFICATIONS, AZAN, TONE, SHOWN_TIMES }

    var step by mutableStateOf(Step.NOTIFICATIONS)
        private set

    /** Which way the last step change went, for the slide. */
    var isMovingForward by mutableStateOf(true)
        private set

    /** True once Android has said no to notifications. */
    var isNotificationDenied by mutableStateOf(false)
        private set

    var isAskingForNotifications by mutableStateOf(false)
        private set

    private val manager: PrayerTimesManager get() = settings.manager

    // region Steps

    /** The azan and wording only matter when prayers notify. */
    val steps: List<Step>
        get() = if (manager.settings.notificationsEnabled) Step.entries else listOf(Step.NOTIFICATIONS, Step.SHOWN_TIMES)

    val stepIndex: Int get() = steps.indexOf(step).coerceAtLeast(0)

    val canGoBack: Boolean get() = stepIndex > 0

    val isLastStep: Boolean get() = step == steps.last()

    /** Whether the place is already chosen, so the setup ends at the times rather than at choosing a place. */
    val hasPlace: Boolean get() = manager.hasPlace

    fun goBack() {
        if (!canGoBack) return
        settings.stopPreview()
        isMovingForward = false
        step = steps[stepIndex - 1]
    }

    /** The next step, or the end of the setup after the last. */
    fun next() {
        settings.stopPreview()
        if (isLastStep) {
            manager.update { it.copy(hasCompletedSetup = true) }
            return
        }
        isMovingForward = true
        step = steps[stepIndex + 1]
    }

    // endregion

    // region Notifications

    val notificationsEnabled: Boolean get() = manager.settings.notificationsEnabled

    /** Turns prayer notifications on; returns false while an answer is already awaited. */
    fun startAskingForNotifications(): Boolean {
        if (isAskingForNotifications) return false
        isAskingForNotifications = true
        manager.update { it.copy(notificationsEnabled = true) }
        return true
    }

    /** Moves on once Android allows notifications; otherwise shows how to allow them. */
    fun notificationsAnswered(allowed: Boolean) {
        isAskingForNotifications = false
        isNotificationDenied = !allowed
        if (allowed) next()
    }

    fun skipNotifications() {
        manager.update { it.copy(notificationsEnabled = false) }
        isNotificationDenied = false
        next()
    }

    /** After Android said no: keeps notifications on for when they are allowed in Settings, and moves on. */
    fun continueWithoutAccess() = next()

    // endregion

    // region Tone

    val tone: PrayerMessageTone get() = manager.settings.messageTone

    fun selectTone(tone: PrayerMessageTone) = manager.update { it.copy(messageTone = tone) }

    // endregion

    // region Shown times

    fun isShown(prayer: Prayer): Boolean = settings.isShown(prayer)

    fun setShown(prayer: Prayer, shown: Boolean) = settings.setShown(prayer, shown)

    /** Whether a sunnah time notifies too; only offered while notifications are on and the time shows. */
    fun notifies(prayer: Prayer): Boolean = manager.settings.notifies(prayer)

    fun setNotifies(prayer: Prayer, notifies: Boolean) = settings.setNotifies(prayer, notifies)

    // endregion

    override fun onCleared() = settings.stopPreview()
}
