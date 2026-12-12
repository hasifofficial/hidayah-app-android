package com.hasifofficial.hidayah.features.qibla.ar

import com.hasifofficial.hidayah.core.qibla.QiblaMath
import com.hasifofficial.hidayah.features.qibla.QiblaViewModel
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Maths for placing the Qibla in an ARCore world. ARCore's world has `+y` up, but unlike ARKit's
 * `.gravityAndHeading` its `-z` is wherever the camera faced when the session started, not north.
 * The compass gives the missing turn: see [NorthAlignment].
 *
 * An "AR bearing" is measured like a compass bearing (degrees, clockwise seen from above) but from
 * the world's `-z` instead of true north. True bearing = AR bearing + north offset.
 */
object QiblaArGeometry {
    /**
     * Below this, a unit vector is too close to vertical to give a heading (the phone points at the
     * floor or ceiling), so another axis of the phone is used instead.
     */
    private const val MINIMUM_HORIZONTAL_LENGTH = 0.3

    /** The AR bearing of a world vector flattened onto the floor, or null if it points nearly straight up or down. */
    fun arBearing(x: Float, y: Float, z: Float): Double? {
        val length = sqrt(x * x + y * y + z * z)
        if (length == 0f) return null
        val horizontal = hypot(x, z) / length
        if (horizontal < MINIMUM_HORIZONTAL_LENGTH) return null
        return QiblaMath.normalized(Math.toDegrees(atan2(x.toDouble(), -z.toDouble())))
    }

    /** The compass bearing of an east-north-up vector, or null if it points nearly straight up or down. */
    fun compassBearing(east: Float, north: Float, up: Float): Double? {
        val length = sqrt(east * east + north * north + up * up)
        if (length == 0f) return null
        val horizontal = hypot(east, north) / length
        if (horizontal < MINIMUM_HORIZONTAL_LENGTH) return null
        return QiblaMath.normalized(Math.toDegrees(atan2(east.toDouble(), north.toDouble())))
    }

    /** How far the AR world's `-z` is turned from true north: true bearing = AR bearing + offset. */
    fun northOffset(compassBearing: Double, arBearing: Double): Double =
        QiblaMath.normalized(compassBearing - arBearing)

    /** A unit vector along the floor pointing at [arBearing]. */
    fun direction(arBearing: Double): FloatArray {
        val radians = Math.toRadians(arBearing)
        return floatArrayOf(sin(radians).toFloat(), 0f, -cos(radians).toFloat())
    }

    /**
     * The turn about `+y`, in degrees counter-clockwise as `android.opengl.Matrix.rotateM` takes it,
     * that points a model's `-z` at [arBearing].
     */
    fun yawDegrees(arBearing: Double): Float = (-arBearing).toFloat()

    /** Whether the user faces the Qibla, with the compass's hysteresis so the readout doesn't flicker at the edge. */
    fun isAligned(offset: Double, wasAligned: Boolean): Boolean {
        val tolerance = if (wasAligned) QiblaViewModel.RELEASE_TOLERANCE else QiblaViewModel.ALIGN_TOLERANCE
        return abs(offset) <= tolerance
    }
}

/**
 * Works out how far the AR world is turned from true north, by comparing the compass bearing and
 * the AR bearing of the same axis of the phone over many frames.
 *
 * A single pair is noisy: the compass jitters, lags ARCore when the phone turns, and is pulled by
 * nearby metal. So only pairs taken while the phone is steady count, and the offset locks once the
 * last [windowSize] of them agree within [maxSpread] degrees. Once locked it stays put, since ARCore
 * doesn't drift much in a few minutes but the compass does wander; [reset] starts over.
 */
class NorthAlignment(
    private val windowSize: Int = 40,
    private val maxSpread: Double = 6.0,
) {
    enum class State {
        /** Collecting samples. */
        CALIBRATING,

        /** Enough samples, but they disagree: likely magnetic interference or an uncalibrated compass. */
        UNSTEADY,

        /** [offset] is set. */
        LOCKED,
    }

    var state: State = State.CALIBRATING
        private set

    /** The locked offset (true bearing = AR bearing + offset), or null until [State.LOCKED]. */
    var offset: Double? = null
        private set

    /** The circular spread of the current window in degrees, for debugging; null until the window fills. */
    var spread: Double? = null
        private set

    private val samples = ArrayDeque<Double>()

    /** Adds one offset sample, taken while the phone was steady and the compass reliable. */
    fun add(sample: Double) {
        if (state == State.LOCKED) return
        samples.addLast(sample)
        if (samples.size > windowSize) samples.removeFirst()
        if (samples.size < windowSize) return

        val (mean, deviation) = circularMeanAndSpread(samples)
        spread = deviation
        if (deviation <= maxSpread) {
            offset = mean
            state = State.LOCKED
        } else {
            state = State.UNSTEADY
        }
    }

    fun reset() {
        samples.clear()
        offset = null
        spread = null
        state = State.CALIBRATING
    }

    companion object {
        /** The mean of [angles] (degrees) on the circle, and their angular deviation in degrees. */
        fun circularMeanAndSpread(angles: Collection<Double>): Pair<Double, Double> {
            var sumSin = 0.0
            var sumCos = 0.0
            for (angle in angles) {
                val radians = Math.toRadians(angle)
                sumSin += sin(radians)
                sumCos += cos(radians)
            }
            val n = angles.size.toDouble()
            val mean = QiblaMath.normalized(Math.toDegrees(atan2(sumSin, sumCos)))
            // Mean resultant length: 1 when every angle agrees, 0 when they cancel out.
            val r = (hypot(sumSin, sumCos) / n).coerceIn(0.0, 1.0)
            val deviation = Math.toDegrees(sqrt(2 * (1 - r)))
            return mean to deviation
        }
    }
}
