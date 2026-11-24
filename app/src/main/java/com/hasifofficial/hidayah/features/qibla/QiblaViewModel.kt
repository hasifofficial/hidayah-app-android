package com.hasifofficial.hidayah.features.qibla

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.qibla.QiblaAuthorization
import com.hasifofficial.hidayah.core.qibla.QiblaCoordinate
import com.hasifofficial.hidayah.core.qibla.QiblaMath
import com.hasifofficial.hidayah.core.qibla.QiblaSensing
import com.hasifofficial.hidayah.core.qibla.QiblaSensorEvent
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Haptics the compass plays while turning (iOS `QiblaHaptics`); set by the screen while it is shown. */
class QiblaHaptics(
    /** A tick each time the offset crosses a step; `closeness` runs from 0 (facing away) to 1 (almost aligned). */
    val step: (closeness: Double) -> Unit,
    val aligned: () -> Unit,
) {
    companion object {
        val none = QiblaHaptics(step = {}, aligned = {})
    }
}

/** The Qibla compass (iOS `QiblaViewModel`). */
class QiblaViewModel(
    private val sensor: QiblaSensing,
    private val formatDistance: (kilometers: Double) -> String = ::defaultDistanceText,
) : ViewModel() {
    enum class Status { NEEDS_PERMISSION, DENIED, LOCATION_OFF, HEADING_UNAVAILABLE, LOCATING, READY }

    enum class TurnDirection { LEFT, RIGHT }

    var haptics: QiblaHaptics = QiblaHaptics.none

    var authorization by mutableStateOf(sensor.authorization)
        private set
    var isLocationEnabled by mutableStateOf(sensor.isLocationEnabled)
        private set
    var coordinate by mutableStateOf<QiblaCoordinate?>(null)
        private set
    var heading by mutableStateOf<Double?>(null)
        private set
    var headingAccuracy by mutableStateOf<Double?>(null)
        private set
    var isAligned by mutableStateOf(false)
        private set

    /** The arrow's rotation in degrees, unwrapped so animating across north takes the short way round. */
    var arrowRotation by mutableDoubleStateOf(0.0)
        private set

    private var lastHapticBucket: Int? = null
    private var hasRequestedPermission = false

    // Derived state

    val status: Status
        get() {
            when (authorization) {
                QiblaAuthorization.NOT_DETERMINED -> return Status.NEEDS_PERMISSION
                QiblaAuthorization.DENIED -> return Status.DENIED
                QiblaAuthorization.AUTHORIZED -> Unit
            }
            if (!sensor.isHeadingAvailable) return Status.HEADING_UNAVAILABLE
            if (coordinate == null && !isLocationEnabled) return Status.LOCATION_OFF
            if (coordinate == null || heading == null) return Status.LOCATING
            return Status.READY
        }

    val qiblaBearing: Double? get() = coordinate?.let { QiblaMath.bearing(it) }

    val distanceKilometers: Double? get() = coordinate?.let { QiblaMath.distance(it) / 1000 }

    /** How far to turn to face the Qibla, in `-180 until 180`. Positive means turn right. */
    val offset: Double?
        get() {
            val heading = heading ?: return null
            val bearing = qiblaBearing ?: return null
            return QiblaMath.signedDelta(heading, bearing)
        }

    val turnDirection: TurnDirection?
        get() {
            val offset = offset ?: return null
            if (isAligned) return null
            return if (offset > 0) TurnDirection.RIGHT else TurnDirection.LEFT
        }

    val needsCalibration: Boolean
        get() {
            val accuracy = headingAccuracy ?: return false
            return accuracy < 0 || accuracy > CALIBRATION_THRESHOLD
        }

    /** 0 when facing directly away, 1 when facing the Qibla. */
    val closeness: Double get() = offset?.let { 1 - abs(it) / 180 } ?: 0.0

    val offsetText: String get() = offset?.let { "${abs(it).roundToInt()}°" } ?: "–"

    @get:StringRes
    val guidanceRes: Int?
        get() = when {
            isAligned -> R.string.qibla_guidance_aligned
            turnDirection == TurnDirection.LEFT -> R.string.qibla_guidance_left
            turnDirection == TurnDirection.RIGHT -> R.string.qibla_guidance_right
            else -> null
        }

    /** The distance to Makkah, formatted, e.g. "8,123 km"; the screen puts it in `qibla_distance_format`. */
    val distanceText: String? get() = distanceKilometers?.let(formatDistance)

    /** The bearing in whole degrees, for `qibla_bearing_format`. */
    val bearingDegrees: Int? get() = qiblaBearing?.roundToInt()

    // Actions

    /**
     * Starts the sensors when the screen shows. Returns true when the screen should ask for the
     * location permission straight away, as iOS does the first time.
     */
    fun onAppear(): Boolean {
        sensor.onEvent = { handle(it) }
        refreshAuthorization()
        isLocationEnabled = sensor.isLocationEnabled
        sensor.start()
        if (authorization == QiblaAuthorization.NOT_DETERMINED && !hasRequestedPermission) {
            hasRequestedPermission = true
            return true
        }
        return false
    }

    fun onDisappear() {
        sensor.stop()
        sensor.onEvent = null
    }

    /**
     * The permission dialog's answer. [canAskAgain] is false once Android stops showing the
     * dialog (denied twice, or "Don't ask again"), and only Settings can turn it back on.
     */
    fun onPermissionResult(granted: Boolean, canAskAgain: Boolean) {
        hasRequestedPermission = true
        authorization = when {
            granted -> QiblaAuthorization.AUTHORIZED
            canAskAgain -> QiblaAuthorization.NOT_DETERMINED
            else -> QiblaAuthorization.DENIED
        }
        if (granted) {
            isLocationEnabled = sensor.isLocationEnabled
            sensor.start()
        }
    }

    private fun refreshAuthorization() {
        val current = sensor.authorization
        authorization = when {
            current == QiblaAuthorization.AUTHORIZED -> QiblaAuthorization.AUTHORIZED
            // Android can't tell "never asked" from "denied for good" without asking, so keep
            // what the last answer said.
            authorization == QiblaAuthorization.DENIED -> QiblaAuthorization.DENIED
            else -> QiblaAuthorization.NOT_DETERMINED
        }
    }

    fun handle(event: QiblaSensorEvent) {
        when (event) {
            is QiblaSensorEvent.Authorization -> {
                authorization = event.authorization
            }
            is QiblaSensorEvent.LocationServices -> isLocationEnabled = event.enabled
            is QiblaSensorEvent.Location -> {
                coordinate = QiblaCoordinate(event.latitude, event.longitude)
                update()
            }
            is QiblaSensorEvent.Heading -> {
                heading = QiblaMath.normalized(event.degrees)
                headingAccuracy = event.accuracy
                update()
            }
        }
    }

    private fun update() {
        val offset = offset ?: return

        arrowRotation += QiblaMath.signedDelta(QiblaMath.normalized(arrowRotation), offset)

        val distance = abs(offset)
        val wasAligned = isAligned
        isAligned = if (wasAligned) distance <= RELEASE_TOLERANCE else distance <= ALIGN_TOLERANCE

        if (isAligned && !wasAligned) haptics.aligned()

        val bucket = (distance / HAPTIC_STEP).toInt()
        val last = lastHapticBucket
        if (!isAligned && last != null && bucket != last) haptics.step(closeness)
        lastHapticBucket = bucket
    }

    override fun onCleared() {
        sensor.stop()
        sensor.onEvent = null
    }

    companion object {
        /** Within this many degrees the user counts as facing the Qibla. */
        const val ALIGN_TOLERANCE = 5.0
        /** Once aligned, the user must drift past this to lose alignment, so the screen doesn't flicker. */
        const val RELEASE_TOLERANCE = 8.0
        /** Degrees between haptic ticks while turning. */
        const val HAPTIC_STEP = 10.0
        /** Heading accuracy (degrees) worse than this asks for calibration. */
        const val CALIBRATION_THRESHOLD = 25.0
    }
}

private fun defaultDistanceText(kilometers: Double): String =
    MeasureFormat.getInstance(Locale.getDefault(), MeasureFormat.FormatWidth.SHORT)
        .format(Measure(kilometers.roundToInt(), MeasureUnit.KILOMETER))
