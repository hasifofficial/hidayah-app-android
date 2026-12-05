package com.hasifofficial.hidayah.shared.services

import android.view.HapticFeedbackConstants
import android.view.View

/** Haptic feedback through the view, so it follows the user's system haptics setting. */
object AppHaptics {
    fun tap(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    /** A firm tap; Android has no adjustable strength, so stronger taps use a heavier constant. */
    fun impact(view: View, intensity: Double) {
        view.performHapticFeedback(
            if (intensity > 0.7) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP,
        )
    }

    fun selection(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun success(view: View) {
        view.performHapticFeedback(
            if (android.os.Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS,
        )
    }

    /**
     * A strong, long buzz that stands apart from the per-tap click, so it can be felt without
     * looking at the screen. Goes through the view like the others, so it follows the system haptics setting.
     */
    fun milestone(view: View) {
        view.performHapticFeedback(
            if (android.os.Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS,
        )
    }
}
