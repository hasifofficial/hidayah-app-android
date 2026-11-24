package com.hasifofficial.hidayah.core.qibla

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class QiblaCoordinate(val latitude: Double, val longitude: Double)

/**
 * Great-circle maths for finding the Qibla (iOS `QiblaMath`). Angles are in degrees,
 * measured clockwise from true north.
 */
object QiblaMath {
    /** The Kaaba in Masjid al-Haram, Makkah. */
    val kaaba = QiblaCoordinate(latitude = 21.422487, longitude = 39.826206)

    private const val EARTH_RADIUS_METERS = 6_371_008.8

    /** The initial great-circle bearing from [origin] to [destination], in `0 until 360`. */
    fun bearing(origin: QiblaCoordinate, destination: QiblaCoordinate = kaaba): Double {
        val lat1 = Math.toRadians(origin.latitude)
        val lat2 = Math.toRadians(destination.latitude)
        val deltaLon = Math.toRadians(destination.longitude - origin.longitude)

        val y = sin(deltaLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLon)

        return normalized(Math.toDegrees(atan2(y, x)))
    }

    /** The great-circle distance in meters from [origin] to [destination]. */
    fun distance(origin: QiblaCoordinate, destination: QiblaCoordinate = kaaba): Double {
        val lat1 = Math.toRadians(origin.latitude)
        val lat2 = Math.toRadians(destination.latitude)
        val deltaLat = lat2 - lat1
        val deltaLon = Math.toRadians(destination.longitude - origin.longitude)

        val a = sin(deltaLat / 2) * sin(deltaLat / 2) +
            cos(lat1) * cos(lat2) * sin(deltaLon / 2) * sin(deltaLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))

        return EARTH_RADIUS_METERS * c
    }

    /** [angle] wrapped into `0 until 360`. */
    fun normalized(angle: Double): Double {
        val wrapped = angle % 360
        return if (wrapped < 0) wrapped + 360 else wrapped
    }

    /** The shortest turn from [start] to [end], in `-180 until 180`. Positive turns clockwise (right). */
    fun signedDelta(start: Double, end: Double): Double {
        val delta = normalized(end - start)
        return if (delta >= 180) delta - 360 else delta
    }
}
