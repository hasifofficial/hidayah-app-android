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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.prayer.AndroidPrayerLocator
import com.hasifofficial.hidayah.core.prayer.PrayerNotificationScheduler
import com.hasifofficial.hidayah.core.prayer.PrayerTimesManager
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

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

/** Leads to the system screen that fixes a location [problem]; nothing for the ones it can't. */
@Composable
fun LocationSettingsButton(problem: PrayerTimesManager.Problem?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val openSettings = when (problem) {
        PrayerTimesManager.Problem.LOCATION_DENIED -> PrayerSystemSettings::openApp
        PrayerTimesManager.Problem.LOCATION_TURNED_OFF -> PrayerSystemSettings::openLocation
        else -> return
    }
    TextButton(onClick = { openSettings(context) }, modifier = modifier) {
        Text(
            stringResource(R.string.prayer_open_system_settings),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.current.lightGreen,
        )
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

    /** Location for the whole device. */
    fun openLocation(context: Context) = open(context, Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))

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
