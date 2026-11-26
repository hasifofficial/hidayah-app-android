package com.hasifofficial.hidayah.core.diagnostics

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * Firebase Crashlytics. Crashes are reported automatically once Firebase starts (it starts itself
 * from google-services.json); this records errors the app handled but should still hear about.
 *
 * Builds made without google-services.json have no Firebase app, so every call here does nothing
 * rather than throwing.
 */
object CrashReporting {
    private const val TAG = "CrashReporting"

    /** Records a handled error as a non-fatal issue in Crashlytics. */
    fun record(context: Context, error: Throwable) {
        if (FirebaseApp.getApps(context).isEmpty()) {
            Log.w(TAG, "Crashlytics is not configured; not reporting", error)
            return
        }
        FirebaseCrashlytics.getInstance().recordException(error)
    }
}
