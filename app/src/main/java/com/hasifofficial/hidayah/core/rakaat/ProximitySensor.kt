package com.hasifofficial.hidayah.core.rakaat

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * Tells the rakaat counter when something is close to the top of the phone: the forehead in
 * sujood, with the phone face up on the mat.
 */
interface ProximitySensing {
    /** False on devices without the sensor, such as most tablets. */
    val isAvailable: Boolean
    fun start(onChange: (isNear: Boolean) -> Unit)
    fun stop()
}

/** The phone's proximity sensor, reported on the main thread. */
class AndroidProximitySensor(context: Context) : ProximitySensing {
    private val sensorManager = context.applicationContext.getSystemService(SensorManager::class.java)
    private val sensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    private var listener: SensorEventListener? = null

    override val isAvailable: Boolean get() = sensor != null

    override fun start(onChange: (isNear: Boolean) -> Unit) {
        val sensor = sensor ?: return
        if (listener != null) return
        // Many sensors only report "near" (0) or "far" (their maximum range); others report
        // centimetres. Anything under 5cm, or under the maximum range, counts as near.
        val threshold = minOf(sensor.maximumRange, 5f)
        var lastNear: Boolean? = null
        listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val isNear = event.values[0] < threshold
                if (isNear == lastNear) return
                lastNear = isNear
                onChange(isNear)
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        sensorManager?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
    }

    override fun stop() {
        listener?.let { sensorManager?.unregisterListener(it) }
        listener = null
    }
}
