package com.hasifofficial.hidayah.features.qibla.ar

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.hasifofficial.hidayah.core.qibla.QiblaCoordinate
import com.hasifofficial.hidayah.core.qibla.QiblaMath

/**
 * The phone's orientation against true north, for lining the AR world up with the compass. Unlike
 * the Qibla compass, which only needs the azimuth of the screen's top, this keeps the whole rotation
 * so any axis of the phone can be compared with ARCore's pose of the same axis.
 *
 * Sensor callbacks arrive on the main thread and [sample] is read from the GL thread, so the latest
 * rotation is kept under a lock.
 */
class QiblaArCompass(context: Context, coordinate: QiblaCoordinate) {
    private val sensorManager = context.applicationContext.getSystemService(SensorManager::class.java)
    private val rotationSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    /** Magnetic north to true north, in degrees east. */
    private val declination = GeomagneticField(
        coordinate.latitude.toFloat(),
        coordinate.longitude.toFloat(),
        0f,
        System.currentTimeMillis(),
    ).declination.toDouble()

    val isAvailable: Boolean get() = rotationSensor != null

    private val lock = Any()
    private val rotation = FloatArray(9)
    private var hasRotation = false
    private var accuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            synchronized(lock) {
                SensorManager.getRotationMatrixFromVector(rotation, event.values)
                hasRotation = true
            }
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
            synchronized(lock) { this@QiblaArCompass.accuracy = accuracy }
        }
    }

    fun start() {
        val sensor = rotationSensor ?: return
        // About 50 Hz, close to the camera's frame rate.
        sensorManager?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() {
        sensorManager?.unregisterListener(listener)
        synchronized(lock) { hasRotation = false }
    }

    /**
     * The true compass bearing of a vector in the phone's own axes (x right, y up the screen, z out
     * of the screen, as `SensorManager` and ARCore's `androidSensorPose` both use), or null when
     * there is no reading yet, the compass needs calibrating, or the vector is nearly vertical.
     */
    fun bearing(deviceX: Float, deviceY: Float, deviceZ: Float): Double? {
        val east: Float
        val north: Float
        val up: Float
        synchronized(lock) {
            if (!hasRotation) return null
            if (accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE) return null
            // The matrix turns device axes into east-north-up.
            east = rotation[0] * deviceX + rotation[1] * deviceY + rotation[2] * deviceZ
            north = rotation[3] * deviceX + rotation[4] * deviceY + rotation[5] * deviceZ
            up = rotation[6] * deviceX + rotation[7] * deviceY + rotation[8] * deviceZ
        }
        val magnetic = QiblaArGeometry.compassBearing(east, north, up) ?: return null
        return QiblaMath.normalized(magnetic + declination)
    }
}
