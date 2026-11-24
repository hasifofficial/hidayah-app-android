package com.hasifofficial.hidayah.core.qibla

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.Surface
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import androidx.core.location.LocationManagerCompat
import kotlin.math.abs

enum class QiblaAuthorization { NOT_DETERMINED, DENIED, AUTHORIZED }

/** What the Qibla compass hears from the device (iOS `QiblaSensorEvent`). */
sealed interface QiblaSensorEvent {
    data class Authorization(val authorization: QiblaAuthorization) : QiblaSensorEvent
    data class Location(val latitude: Double, val longitude: Double) : QiblaSensorEvent

    /** [degrees] is clockwise from true north. A negative [accuracy] means the compass needs calibrating. */
    data class Heading(val degrees: Double, val accuracy: Double) : QiblaSensorEvent

    /** The device's location setting was turned on or off. */
    data class LocationServices(val enabled: Boolean) : QiblaSensorEvent
}

/**
 * Location and compass source for the Qibla screen (iOS `QiblaSensing`), so the ViewModel
 * can be driven by a fake. Android asks for the permission from the screen (an activity
 * result launcher), so this only reports whether it is granted: [authorization] is
 * [QiblaAuthorization.AUTHORIZED] or [QiblaAuthorization.NOT_DETERMINED].
 */
interface QiblaSensing {
    val authorization: QiblaAuthorization
    val isHeadingAvailable: Boolean
    val isLocationEnabled: Boolean
    var onEvent: ((QiblaSensorEvent) -> Unit)?

    fun start()
    fun stop()
}

/**
 * [QiblaSensing] backed by `SensorManager` (rotation vector, or accelerometer + magnetometer
 * where there is none) for the heading and `LocationManager` for the location, with no
 * Google Play Services. Holds only the application context, so a shared ViewModel can keep it.
 */
class AndroidQiblaSensor(context: Context) : QiblaSensing {
    private val context = context.applicationContext
    private val sensorManager = this.context.getSystemService(SensorManager::class.java)
    private val locationManager = this.context.getSystemService(LocationManager::class.java)
    private val displayManager = this.context.getSystemService(DisplayManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val rotationSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    override var onEvent: ((QiblaSensorEvent) -> Unit)? = null

    private var running = false
    private var declination: Float? = null
    private var magneticAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
    private var lastHeading: Double? = null
    private var lastAccuracy: Double? = null

    private val rotationMatrix = FloatArray(9)
    private val remapped = FloatArray(9)
    private val orientation = FloatArray(3)
    private var gravity: FloatArray? = null

    override val authorization: QiblaAuthorization
        get() = if (hasPermission()) QiblaAuthorization.AUTHORIZED else QiblaAuthorization.NOT_DETERMINED

    override val isHeadingAvailable: Boolean
        get() = rotationSensor != null || (accelerometer != null && magnetometer != null)

    override val isLocationEnabled: Boolean
        get() = locationManager?.let { LocationManagerCompat.isLocationEnabled(it) } ?: false

    override fun start() {
        if (running || !hasPermission()) return
        running = true
        startHeading()
        startLocation()
        ContextCompat.registerReceiver(
            context,
            providersReceiver,
            IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun stop() {
        if (!running) return
        running = false
        sensorManager?.unregisterListener(sensorListener)
        try {
            locationManager?.let { LocationManagerCompat.removeUpdates(it, locationListener) }
        } catch (_: SecurityException) {
        }
        try {
            context.unregisterReceiver(providersReceiver)
        } catch (_: IllegalArgumentException) {
        }
        lastHeading = null
        lastAccuracy = null
    }

    private fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun send(event: QiblaSensorEvent) {
        onEvent?.invoke(event)
    }

    // Heading

    private fun startHeading() {
        val manager = sensorManager ?: return
        if (rotationSensor != null) {
            manager.registerListener(sensorListener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else if (accelerometer != null && magnetometer != null) {
            manager.registerListener(sensorListener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        }
        // The magnetometer's accuracy says when the compass needs a figure-8 calibration.
        if (magnetometer != null) {
            manager.registerListener(sensorListener, magnetometer, SensorManager.SENSOR_DELAY_UI)
        }
    }

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_ROTATION_VECTOR -> {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    publishHeading()
                }
                Sensor.TYPE_ACCELEROMETER -> gravity = event.values.clone()
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    if (rotationSensor != null) return
                    val g = gravity ?: return
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, g, event.values)) publishHeading()
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
            if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                magneticAccuracy = accuracy
                lastHeading?.let { emitHeading(it, force = true) }
            }
        }
    }

    /** Turns the rotation matrix into the azimuth of the top of the screen, whatever the display rotation. */
    private fun publishHeading() {
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val (axisX, axisY) = when (rotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remapped)
        SensorManager.getOrientation(remapped, orientation)
        val magnetic = Math.toDegrees(orientation[0].toDouble())
        // True north needs a location fix; until then fall back to magnetic.
        emitHeading(QiblaMath.normalized(magnetic + (declination ?: 0f)), force = false)
    }

    private fun emitHeading(degrees: Double, force: Boolean) {
        val accuracy = when (magneticAccuracy) {
            SensorManager.SENSOR_STATUS_UNRELIABLE, SensorManager.SENSOR_STATUS_NO_CONTACT -> -1.0
            SensorManager.SENSOR_STATUS_ACCURACY_LOW -> 30.0
            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> 15.0
            else -> 5.0
        }
        // Like iOS `headingFilter = 1`: only report turns of a degree or more.
        val previous = lastHeading
        if (!force && previous != null && accuracy == lastAccuracy &&
            abs(QiblaMath.signedDelta(previous, degrees)) < 1.0
        ) return
        lastHeading = degrees
        lastAccuracy = accuracy
        send(QiblaSensorEvent.Heading(degrees, accuracy))
    }

    // Location

    private fun startLocation() {
        val manager = locationManager ?: return
        try {
            val providers = manager.getProviders(true)
            providers.mapNotNull { manager.getLastKnownLocation(it) }
                .maxByOrNull { it.time }
                ?.let { handle(it) }
            val wanted = buildList {
                if (Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
                add(LocationManager.NETWORK_PROVIDER)
                add(LocationManager.GPS_PROVIDER)
            }.filter { it in manager.allProviders }
            // Kilometre accuracy is plenty for a direction.
            val chosen = wanted.firstOrNull { it == LocationManager.FUSED_PROVIDER }?.let { listOf(it) } ?: wanted
            for (provider in chosen) {
                manager.requestLocationUpdates(provider, 5_000L, 100f, locationListener, Looper.getMainLooper())
            }
        } catch (_: SecurityException) {
            send(QiblaSensorEvent.Authorization(authorization))
        } catch (_: IllegalArgumentException) {
        }
    }

    private val locationListener = LocationListenerCompat { location -> handle(location) }

    private fun handle(location: Location) {
        declination = GeomagneticField(
            location.latitude.toFloat(),
            location.longitude.toFloat(),
            location.altitude.toFloat(),
            System.currentTimeMillis(),
        ).declination
        send(QiblaSensorEvent.Location(location.latitude, location.longitude))
    }

    private val providersReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val enabled = isLocationEnabled
            mainHandler.post {
                send(QiblaSensorEvent.LocationServices(enabled))
                if (enabled && running) {
                    try {
                        locationManager?.let { LocationManagerCompat.removeUpdates(it, locationListener) }
                    } catch (_: SecurityException) {
                    }
                    startLocation()
                }
            }
        }
    }
}
