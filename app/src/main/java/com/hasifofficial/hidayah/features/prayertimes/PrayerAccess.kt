package com.hasifofficial.hidayah.features.prayertimes

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.hasifofficial.hidayah.core.prayer.AndroidPrayerLocator
import com.hasifofficial.hidayah.core.prayer.PrayerNotificationScheduler

/** Runs [onGranted] with location access, asking for it first when needed. */
@Composable
fun rememberLocationRequest(onGranted: () -> Unit, onDenied: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val granted = rememberUpdatedState(onGranted)
    val denied = rememberUpdatedState(onDenied)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) granted.value() else denied.value()
    }
    return remember(context, launcher) {
        {
            if (AndroidPrayerLocator.hasPermission(context)) granted.value() else launcher.launch(AndroidPrayerLocator.PERMISSION)
        }
    }
}

/** [read] again each time the screen comes back, for example from the system settings. */
@Composable
fun <T> rememberOnResume(read: () -> T): State<T> {
    val state = remember { mutableStateOf(read()) }
    LifecycleResumeEffect(Unit) {
        state.value = read()
        onPauseOrDispose { }
    }
    return state
}

@Composable
fun rememberCanScheduleExact(): State<Boolean> {
    val context = LocalContext.current
    return rememberOnResume { PrayerNotificationScheduler.canScheduleExact(context) }
}

/** The system screens the prayer screens lead to. */
object PrayerSystemSettings {
    fun openApp(context: Context) = open(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri(context)))

    fun openNotifications(context: Context) = open(
        context,
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
    )

    /** "Alarms & reminders" for the app. */
    fun openExactAlarms(context: Context) {
        if (Build.VERSION.SDK_INT >= 31) open(context, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri(context)))
    }

    private fun packageUri(context: Context) = Uri.fromParts("package", context.packageName, null)

    private fun open(context: Context, intent: Intent) {
        if (context.findActivity() == null) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // Some devices leave the screen out.
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
