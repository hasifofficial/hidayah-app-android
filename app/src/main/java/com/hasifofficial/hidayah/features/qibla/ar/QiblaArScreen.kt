package com.hasifofficial.hidayah.features.qibla.ar

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.MotionEvent
import android.view.Surface
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Session
import com.google.ar.core.exceptions.CameraNotAvailableException
import com.google.ar.core.exceptions.UnavailableApkTooOldException
import com.google.ar.core.exceptions.UnavailableArcoreNotInstalledException
import com.google.ar.core.exceptions.UnavailableDeviceNotCompatibleException
import com.google.ar.core.exceptions.UnavailableException
import com.google.ar.core.exceptions.UnavailableSdkTooOldException
import com.google.ar.core.exceptions.UnavailableUserDeclinedInstallationException
import com.hasifofficial.hidayah.BuildConfig
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.qibla.QiblaCoordinate
import com.hasifofficial.hidayah.core.qibla.QiblaMath
import com.hasifofficial.hidayah.features.qibla.components.QiblaMessageView
import com.hasifofficial.hidayah.shared.services.AppHaptics
import com.hasifofficial.hidayah.shared.ui.components.SymbolIcon
import com.hasifofficial.hidayah.shared.ui.theme.AppColors
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class ArPhase { STARTING, NEEDS_CAMERA, CAMERA_DENIED, NEEDS_INSTALL, UNSUPPORTED, FAILED, RUNNING }

/**
 * Full-screen camera view that lays a prayer mat on the floor facing the Qibla, with a readout of
 * how far to turn. The Android counterpart of iOS's `QiblaARView`, built on ARCore.
 */
@Composable
fun QiblaArScreen(
    /** Qibla bearing in degrees clockwise from true north. */
    bearing: Double,
    coordinate: QiblaCoordinate,
    distanceText: String?,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val view = LocalView.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var phase by remember { mutableStateOf(ArPhase.STARTING) }
    var snapshot by remember { mutableStateOf(QiblaArSnapshot()) }
    var isAligned by remember { mutableStateOf(false) }

    val compass = remember(coordinate) { QiblaArCompass(context, coordinate) }
    val host = remember { ArSessionHost() }
    val renderer = remember(bearing, compass) {
        QiblaArRenderer(
            bearing = bearing,
            compass = compass,
            displayRotation = { view.display?.rotation ?: Surface.ROTATION_0 },
            onUpdate = { update -> mainHandler.post { snapshot = update } },
            onPlacedByTap = { mainHandler.post { AppHaptics.impact(view, 0.5) } },
            onFailure = { mainHandler.post { if (phase == ArPhase.RUNNING) phase = ArPhase.FAILED } },
        )
    }
    val surfaceView = remember(renderer) { makeSurfaceView(context, renderer) }

    // Starts ARCore once the camera is allowed and ARCore is installed. Called on resume and by the retry buttons.
    fun start() {
        val activity = activity ?: return
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return
        if (!compass.isAvailable) {
            phase = ArPhase.UNSUPPORTED
            return
        }
        phase = when (host.start(activity, renderer)) {
            ArSessionHost.Result.STARTED -> {
                surfaceView.onResume()
                compass.start()
                ArPhase.RUNNING
            }
            ArSessionHost.Result.PENDING -> ArPhase.STARTING
            ArSessionHost.Result.NEEDS_INSTALL -> ArPhase.NEEDS_INSTALL
            ArSessionHost.Result.UNSUPPORTED -> ArPhase.UNSUPPORTED
            ArSessionHost.Result.FAILED -> ArPhase.FAILED
        }
    }

    fun stop() {
        compass.stop()
        surfaceView.onPause()
        host.pause()
    }

    var askedForCamera by remember { mutableStateOf(false) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            val canAskAgain = activity?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true
            phase = if (canAskAgain) ArPhase.NEEDS_CAMERA else ArPhase.CAMERA_DENIED
        }
        // When granted, the resume that follows the permission dialog starts AR.
    }

    LifecycleResumeEffect(renderer) {
        val hasCamera = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasCamera) {
            start()
        } else if (!askedForCamera) {
            askedForCamera = true
            cameraLauncher.launch(Manifest.permission.CAMERA)
        }
        // Otherwise the camera is still off after the dialog or a trip to Settings: keep the message.
        onPauseOrDispose { stop() }
    }

    // ARCore's availability check can take a moment on first launch; poll until it settles.
    LaunchedEffect(phase, host.isCheckingAvailability) {
        while (phase == ArPhase.STARTING && host.isCheckingAvailability) {
            delay(200)
            start()
        }
    }

    DisposableEffect(host) {
        onDispose {
            // Effects dispose in reverse order, so the GL thread may still be drawing: pause it before closing the session.
            surfaceView.onPause()
            renderer.session = null
            host.close()
        }
    }

    // Full screen with the screen kept on, as on iOS.
    DisposableEffect(view) {
        view.keepScreenOn = true
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val lightStatus = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.statusBars())
        onDispose {
            view.keepScreenOn = false
            controller?.show(WindowInsetsCompat.Type.statusBars())
            lightStatus?.let { controller.isAppearanceLightStatusBars = it }
        }
    }

    BackHandler(onBack = onClose)

    val offset = snapshot.heading?.let { QiblaMath.signedDelta(it, bearing) }
    LaunchedEffect(offset) {
        val value = offset ?: return@LaunchedEffect
        val wasAligned = isAligned
        isAligned = QiblaArGeometry.isAligned(value, wasAligned)
        if (isAligned && !wasAligned) AppHaptics.success(view)
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (phase == ArPhase.RUNNING || phase == ArPhase.STARTING) {
            AndroidView(factory = { surfaceView }, modifier = Modifier.fillMaxSize())
            if (phase == ArPhase.RUNNING) {
                Hud(snapshot = snapshot, offset = offset, isAligned = isAligned)
            }
        } else {
            Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
                Failure(
                    phase = phase,
                    requestCamera = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                    openSettings = { context.openAppSettings() },
                    install = {
                        host.allowInstallPrompt()
                        start()
                    },
                    retry = {
                        stop()
                        renderer.session = null
                        host.close()
                        start()
                    },
                )
            }
        }

        TopBar(
            distanceText = distanceText,
            showsReset = phase == ArPhase.RUNNING,
            onClose = onClose,
            onReset = renderer::reset,
        )
    }
}

/** Owns the ARCore session: install checks, creation, resume and pause. Main thread only. */
private class ArSessionHost {
    enum class Result { STARTED, PENDING, NEEDS_INSTALL, UNSUPPORTED, FAILED }

    private var session: Session? = null
    private var installRequested = false

    /** True while ARCore is still finding out whether the device is supported. */
    var isCheckingAvailability by mutableStateOf(false)
        private set

    fun start(activity: Activity, renderer: QiblaArRenderer): Result {
        val existing = session
        if (existing == null) {
            val availability = ArCoreApk.getInstance().checkAvailability(activity)
            isCheckingAvailability = availability.isTransient
            if (availability.isTransient) return Result.PENDING
            if (availability == ArCoreApk.Availability.UNSUPPORTED_DEVICE_NOT_CAPABLE) return Result.UNSUPPORTED

            try {
                // The first request shows ARCore's own install prompt; the resume after it asks again without one.
                when (ArCoreApk.getInstance().requestInstall(activity, !installRequested)) {
                    ArCoreApk.InstallStatus.INSTALL_REQUESTED -> {
                        installRequested = true
                        return Result.PENDING
                    }
                    ArCoreApk.InstallStatus.INSTALLED -> Unit
                }
                session = Session(activity).also { configure(it) }
            } catch (_: UnavailableUserDeclinedInstallationException) {
                return Result.NEEDS_INSTALL
            } catch (_: UnavailableArcoreNotInstalledException) {
                return Result.NEEDS_INSTALL
            } catch (_: UnavailableApkTooOldException) {
                return Result.NEEDS_INSTALL
            } catch (_: UnavailableDeviceNotCompatibleException) {
                return Result.UNSUPPORTED
            } catch (_: UnavailableSdkTooOldException) {
                return Result.UNSUPPORTED
            } catch (_: UnavailableException) {
                return Result.FAILED
            } catch (_: RuntimeException) {
                return Result.FAILED
            }
        }

        val session = session ?: return Result.FAILED
        return try {
            session.resume()
            renderer.session = session
            Result.STARTED
        } catch (_: CameraNotAvailableException) {
            Result.FAILED
        } catch (_: RuntimeException) {
            Result.FAILED
        }
    }

    /** After the user turned down installing ARCore, lets the Install button show ARCore's prompt again. */
    fun allowInstallPrompt() {
        installRequested = false
    }

    fun pause() {
        session?.pause()
    }

    fun close() {
        session?.close()
        session = null
    }

    private fun configure(session: Session) {
        val config = Config(session).apply {
            planeFindingMode = Config.PlaneFindingMode.HORIZONTAL
            lightEstimationMode = Config.LightEstimationMode.AMBIENT_INTENSITY
            updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
            focusMode = Config.FocusMode.AUTO
            depthMode = Config.DepthMode.DISABLED
        }
        session.configure(config)
    }
}

@SuppressLint("ClickableViewAccessibility")
private fun makeSurfaceView(context: Context, renderer: QiblaArRenderer): GLSurfaceView =
    GLSurfaceView(context).apply {
        preserveEGLContextOnPause = true
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setRenderer(renderer)
        renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        setWillNotDraw(false)
        setOnTouchListener { view, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                renderer.tap(event.x, event.y)
                view.performClick()
            }
            true
        }
    }

// Pieces

private val TextShadow = Shadow(Color.Black.copy(alpha = 0.5f), blurRadius = 8f)

@Composable
private fun TopBar(distanceText: String?, showsReset: Boolean, onClose: () -> Unit, onReset: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        CircleButton("xmark", stringResource(R.string.qibla_ar_close), onClose)
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.semantics(mergeDescendants = true) { }) {
            Text(
                stringResource(R.string.qibla_header_title),
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(shadow = TextShadow),
            )
            distanceText?.let {
                Text(
                    stringResource(R.string.qibla_distance_format, it),
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    style = TextStyle(shadow = TextShadow),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        if (showsReset) {
            CircleButton("arrow.counterclockwise", stringResource(R.string.qibla_ar_reset), onReset)
        } else {
            Spacer(Modifier.size(44.dp))
        }
    }
}

@Composable
private fun CircleButton(icon: String, label: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp).background(Color.Black.copy(alpha = 0.35f), CircleShape),
    ) {
        Icon(SymbolIcon.vector(icon), contentDescription = label, tint = Color.White)
    }
}

@Composable
private fun Hud(snapshot: QiblaArSnapshot, offset: Double?, isAligned: Boolean) {
    val colors = AppColors.current
    val hint = when {
        snapshot.alignment == NorthAlignment.State.UNSTEADY -> stringResource(R.string.qibla_ar_interference_hint)
        snapshot.alignment == NorthAlignment.State.CALIBRATING -> stringResource(R.string.qibla_ar_calibrating_hint)
        !snapshot.isPlaced -> stringResource(R.string.qibla_ar_floor_hint)
        else -> stringResource(R.string.qibla_ar_move_hint)
    }
    val readoutBackground by animateColorAsState(
        if (isAligned) colors.lightGreen else Color.Black.copy(alpha = 0.45f),
        tween(250),
        label = "readout",
    )

    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (BuildConfig.DEBUG) {
                DebugLine(snapshot)
            }
            Text(
                hint,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                style = TextStyle(shadow = TextShadow),
            )
            Readout(offset = offset, isAligned = isAligned, background = readoutBackground)
        }
    }
}

@Composable
private fun Readout(offset: Double?, isAligned: Boolean, background: Color) {
    val icon = when {
        offset == null -> "location.north.line"
        isAligned -> "checkmark.circle.fill"
        offset > 0 -> "arrow.turn.up.right"
        else -> "arrow.turn.up.left"
    }
    val title = when {
        isAligned -> stringResource(R.string.qibla_aligned_title)
        offset == null -> "–"
        else -> "${abs(offset).roundToInt()}°"
    }
    val subtitle = when {
        isAligned -> stringResource(R.string.qibla_guidance_aligned)
        offset == null -> stringResource(R.string.qibla_ar_point_hint)
        offset > 0 -> stringResource(R.string.qibla_guidance_right)
        else -> stringResource(R.string.qibla_guidance_left)
    }
    Row(
        Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .background(background, RoundedCornerShape(22.dp))
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(SymbolIcon.vector(icon), contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            )
            Text(subtitle, color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Debug builds only: what the north alignment settled on, to compare phones. */
@Composable
private fun DebugLine(snapshot: QiblaArSnapshot) {
    val text = buildString {
        append(snapshot.alignment.name.lowercase())
        snapshot.northOffset?.let { append(" · north ${"%.1f".format(it)}°") }
        snapshot.spread?.let { append(" · spread ${"%.1f".format(it)}°") }
        snapshot.heading?.let { append(" · heading ${it.roundToInt()}°") }
        if (!snapshot.isTracking) append(" · not tracking")
    }
    Text(
        text,
        color = Color.White,
        fontSize = 11.sp,
        modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
private fun Failure(
    phase: ArPhase,
    requestCamera: () -> Unit,
    openSettings: () -> Unit,
    install: () -> Unit,
    retry: () -> Unit,
) {
    when (phase) {
        ArPhase.NEEDS_CAMERA -> QiblaMessageView(
            icon = "camera",
            title = stringResource(R.string.qibla_ar_camera_denied_title),
            message = stringResource(R.string.qibla_ar_camera_denied_message),
            actionTitle = stringResource(R.string.qibla_ar_camera_permission_action),
            action = requestCamera,
        )
        ArPhase.CAMERA_DENIED -> QiblaMessageView(
            icon = "camera",
            title = stringResource(R.string.qibla_ar_camera_denied_title),
            message = stringResource(R.string.qibla_ar_camera_denied_message),
            actionTitle = stringResource(R.string.qibla_denied_action),
            action = openSettings,
        )
        ArPhase.NEEDS_INSTALL -> QiblaMessageView(
            icon = "arkit",
            title = stringResource(R.string.qibla_ar_install_title),
            message = stringResource(R.string.qibla_ar_install_message),
            actionTitle = stringResource(R.string.qibla_ar_install_action),
            action = install,
        )
        ArPhase.UNSUPPORTED -> QiblaMessageView(
            icon = "arkit",
            title = stringResource(R.string.qibla_ar_unsupported_title),
            message = stringResource(R.string.qibla_ar_unsupported_message),
        )
        ArPhase.FAILED -> QiblaMessageView(
            icon = "exclamationmark.triangle",
            title = stringResource(R.string.qibla_ar_failed_title),
            message = stringResource(R.string.qibla_ar_failed_message),
            actionTitle = stringResource(R.string.qibla_ar_try_again),
            action = retry,
        )
        ArPhase.STARTING, ArPhase.RUNNING -> Unit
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
