package com.hasifofficial.hidayah

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.app.root.RootScreen
import com.hasifofficial.hidayah.shared.ui.theme.AppAppearanceActivity
import com.hasifofficial.hidayah.shared.ui.theme.HidayahTheme

class MainActivity : ComponentActivity() {
    private val container get() = (application as HidayahApplication).container

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) container.syncNotifications()
        }

    private var appearanceListener: SharedPreferences.OnSharedPreferenceChangeListener? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        AppAppearanceActivity.applyTo(this, newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Not only on a fresh start: when Android restores the app (after an update, or after it
        // was killed in the background and a notification is tapped) the link must still open.
        handleIntent(intent)
        appearanceListener = AppAppearanceActivity.observe(this, container.storage)
        // Only on a fresh start, and only when still needed. Folding, unfolding and rotating
        // recreate the activity; asking then put Android's permission screen over the app on
        // every fold, and on foldables it could be left on top and swallow taps.
        if (savedInstanceState == null && needsNotificationPermission()) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                HidayahTheme {
                    RootScreen()
                }
            }
        }
    }

    override fun onDestroy() {
        appearanceListener?.let { AppAppearanceActivity.stopObserving(container.storage, it) }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        container.taskManager.refreshForCurrentDay()
    }

    private fun needsNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    /** Opens the intent's deep link once; the mark stops a rotation from opening it again. */
    private fun handleIntent(intent: Intent?) {
        if (intent == null || intent.getBooleanExtra(EXTRA_DEEPLINK_HANDLED, false)) return
        intent.data?.let { container.deeplinkManager.handleDeepLink(it) }
        intent.putExtra(EXTRA_DEEPLINK_HANDLED, true)
    }

    private companion object {
        const val EXTRA_DEEPLINK_HANDLED = "com.hasifofficial.hidayah.DEEPLINK_HANDLED"
    }
}
