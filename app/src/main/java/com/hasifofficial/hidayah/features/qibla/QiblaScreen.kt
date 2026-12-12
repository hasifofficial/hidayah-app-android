package com.hasifofficial.hidayah.features.qibla

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.app.LocalAppContainer
import com.hasifofficial.hidayah.core.qibla.AndroidQiblaSensor
import com.hasifofficial.hidayah.features.qibla.ar.QiblaArScreen
import com.hasifofficial.hidayah.features.qibla.components.QiblaMessageView
import com.hasifofficial.hidayah.features.qibla.components.QiblaPointerView
import com.hasifofficial.hidayah.features.qibla.components.QiblaSearchingDots
import com.hasifofficial.hidayah.shared.services.AppHaptics
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.components.sharedViewModel
import com.hasifofficial.hidayah.shared.ui.theme.AppColors

private val LocationPermissions = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

/**
 * A full-screen Qibla finder: a big arrow and degree readout on black, turning green with a pulsing disc once facing the Qibla.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaScreen(
    onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel = sharedViewModel { QiblaViewModel(AndroidQiblaSensor(container.context)) }
    val context = LocalContext.current

    // The AR view takes over the whole screen. Leaving this composition stops the compass and its haptics meanwhile.
    val isArEnabled = container.featureFlags.isQiblaAREnabled
    var showsAr by rememberSaveable { mutableStateOf(false) }
    // The config turned AR off while it was open.
    if (!isArEnabled) showsAr = false
    val arBearing = viewModel.qiblaBearing
    val arCoordinate = viewModel.coordinate
    if (showsAr && arBearing != null && arCoordinate != null) {
        QiblaArScreen(
            bearing = arBearing,
            coordinate = arCoordinate,
            distanceText = viewModel.distanceText,
            onClose = { showsAr = false },
        )
        return
    }
    val showsArButton = isArEnabled && viewModel.status == QiblaViewModel.Status.READY

    val view = LocalView.current
    val colors = AppColors.current

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result.values.any { it }
        val activity = context.findActivity()
        val canAskAgain = activity != null && LocationPermissions.any { activity.shouldShowRequestPermissionRationale(it) }
        viewModel.onPermissionResult(granted, canAskAgain)
    }
    val requestPermission = { permissionLauncher.launch(LocationPermissions) }

    // Sensors run only while the screen is resumed.
    LifecycleResumeEffect(viewModel) {
        if (viewModel.onAppear()) requestPermission()
        onPauseOrDispose { viewModel.onDisappear() }
    }

    // Keeps the screen on, plays haptics while shown, and uses light system bar icons on black.
    DisposableEffect(viewModel, view) {
        view.keepScreenOn = true
        viewModel.haptics = QiblaHaptics(
            step = { AppHaptics.impact(view, 0.35 + 0.65 * it) },
            aligned = { AppHaptics.success(view) },
        )
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val lightStatus = controller?.isAppearanceLightStatusBars
        val lightNavigation = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            view.keepScreenOn = false
            viewModel.haptics = QiblaHaptics.none
            lightStatus?.let { controller.isAppearanceLightStatusBars = it }
            lightNavigation?.let { controller.isAppearanceLightNavigationBars = it }
        }
    }

    val background by animateColorAsState(
        if (viewModel.isAligned) colors.lightGreen else Color.Black,
        tween(350),
        label = "background",
    )

    Scaffold(
        containerColor = background,
        contentColor = Color.White,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.semantics(mergeDescendants = true) { },
                    ) {
                        Text(stringResource(R.string.qibla_header_title), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        viewModel.distanceText?.let {
                            Text(
                                stringResource(R.string.qibla_distance_format, it),
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.7f),
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(SymbolIcon.vector("chevron.backward"), contentDescription = stringResource(R.string.common_back), tint = Color.White)
                    }
                },
                actions = {
                    if (showsArButton) {
                        IconButton(onClick = { showsAr = true }) {
                            Icon(SymbolIcon.vector("arkit"), contentDescription = stringResource(R.string.qibla_ar_button), tint = Color.White)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, scrolledContainerColor = Color.Transparent),
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            when (viewModel.status) {
                QiblaViewModel.Status.READY -> Compass(viewModel)
                QiblaViewModel.Status.LOCATING -> Locating()
                QiblaViewModel.Status.NEEDS_PERMISSION -> QiblaMessageView(
                    icon = "location.circle",
                    title = stringResource(R.string.qibla_permission_title),
                    message = stringResource(R.string.qibla_permission_message),
                    actionTitle = stringResource(R.string.qibla_permission_action),
                    action = requestPermission,
                )
                QiblaViewModel.Status.DENIED -> QiblaMessageView(
                    icon = "location.slash",
                    title = stringResource(R.string.qibla_denied_title),
                    message = stringResource(R.string.qibla_denied_message),
                    actionTitle = stringResource(R.string.qibla_denied_action),
                    action = { context.openAppSettings() },
                )
                QiblaViewModel.Status.LOCATION_OFF -> QiblaMessageView(
                    icon = "location.slash",
                    title = stringResource(R.string.qibla_location_off_title),
                    message = stringResource(R.string.qibla_location_off_message),
                    actionTitle = stringResource(R.string.qibla_location_off_action),
                    action = { context.openLocationSettings() },
                )
                QiblaViewModel.Status.HEADING_UNAVAILABLE -> QiblaMessageView(
                    icon = "safari",
                    title = stringResource(R.string.qibla_unavailable_title),
                    message = stringResource(R.string.qibla_unavailable_message),
                )
            }
        }
    }
}

@Composable
private fun Compass(viewModel: QiblaViewModel) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight * 1.15f
        // Big enough to read at arm's length, without filling a tablet.
        val pointerMax: Dp = if (maxWidth >= 600.dp && maxHeight >= 600.dp) 520.dp else 420.dp

        Column(Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = viewModel.needsCalibration,
                enter = slideInVertically(tween(250)) { -it } + fadeIn(tween(250)),
                exit = slideOutVertically(tween(250)) { -it } + fadeOut(tween(250)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                    CalibrationBanner()
                }
            }

            if (landscape) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Pointer(viewModel, pointerMax)
                    }
                    Readout(viewModel, Modifier.weight(1f).padding(horizontal = 28.dp, vertical = 16.dp))
                }
            } else {
                Box(
                    Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Pointer(viewModel, pointerMax)
                }
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Readout(
                        viewModel,
                        Modifier.widthIn(max = 640.dp).padding(start = 28.dp, end = 28.dp, bottom = 32.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Pointer(viewModel: QiblaViewModel, maxSize: Dp) {
    QiblaPointerView(
        rotation = viewModel.arrowRotation,
        closeness = viewModel.closeness,
        isAligned = viewModel.isAligned,
        modifier = Modifier.sizeIn(maxWidth = maxSize, maxHeight = maxSize).aspectRatio(1f),
    )
}

@Composable
private fun Readout(viewModel: QiblaViewModel, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (viewModel.isAligned) {
            Text(
                stringResource(R.string.qibla_aligned_title),
                fontSize = 64.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Text(
                viewModel.offsetText,
                fontSize = 96.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            )
        }
        Text(
            viewModel.guidanceRes?.let { stringResource(it) } ?: "",
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = if (viewModel.isAligned) 0.9f else 0.6f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        viewModel.bearingDegrees?.let {
            Text(
                stringResource(R.string.qibla_bearing_format, it),
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.5f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun CalibrationBanner() {
    Row(
        Modifier
            .background(Color(0xFFFFCC00), CircleShape)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(SymbolIcon.vector("infinity"), contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            stringResource(R.string.qibla_calibration_hint),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.Black,
        )
    }
}

@Composable
private fun Locating() {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight * 1.15f
        if (landscape) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    QiblaSearchingDots(Modifier.sizeIn(maxWidth = 360.dp, maxHeight = 360.dp).aspectRatio(1f))
                }
                LocatingText(Modifier.weight(1f).padding(horizontal = 28.dp))
            }
        } else {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                QiblaSearchingDots(Modifier.sizeIn(maxWidth = 360.dp, maxHeight = 360.dp).aspectRatio(1f))
            }
            LocatingText(
                Modifier
                    .align(Alignment.BottomStart)
                    .widthIn(max = 640.dp)
                    .padding(start = 28.dp, end = 28.dp, bottom = 32.dp),
            )
        }
    }
}

@Composable
private fun LocatingText(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.qibla_locating_title), fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text(stringResource(R.string.qibla_locating_message), fontSize = 20.sp, color = Color.White.copy(alpha = 0.6f))
        Spacer(Modifier.height(0.dp))
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private fun Context.openAppSettings() {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

private fun Context.openLocationSettings() {
    startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
