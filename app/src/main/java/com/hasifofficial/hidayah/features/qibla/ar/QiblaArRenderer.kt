package com.hasifofficial.hidayah.features.qibla.ar

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.google.ar.core.Anchor
import com.google.ar.core.Camera
import com.google.ar.core.Frame
import com.google.ar.core.Plane
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import com.google.ar.core.exceptions.CameraNotAvailableException
import com.google.ar.core.exceptions.SessionPausedException
import com.hasifofficial.hidayah.core.qibla.QiblaMath
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

/** What the AR view tells the screen, sent only when something it shows changes. */
internal data class QiblaArSnapshot(
    /** The true compass heading the phone faces, once the world is lined up with north. */
    val heading: Double? = null,
    val alignment: NorthAlignment.State = NorthAlignment.State.CALIBRATING,
    val isTracking: Boolean = false,
    val isPlaced: Boolean = false,
    /** North offset and compass spread, for judging the prototype on real phones. */
    val northOffset: Double? = null,
    val spread: Double? = null,
)

/**
 * Draws the camera with a prayer mat on the floor facing the Qibla, chevrons leading away from it
 * and a Kaaba marker in the distance, the same scene as iOS.
 *
 * ARCore's world isn't tied to north, so each steady frame compares the compass bearing of one axis
 * of the phone with ARCore's bearing of the same axis ([NorthAlignment]). Once they agree the mat is
 * laid on the first floor found, turned by the Qibla bearing less that offset.
 *
 * Every callback here runs on the GL thread; [onUpdate], [onPlacedByTap] and [onFailure] must hop
 * to the main thread themselves.
 */
internal class QiblaArRenderer(
    /** Qibla bearing in degrees clockwise from true north. */
    private val bearing: Double,
    private val compass: QiblaArCompass,
    private val displayRotation: () -> Int,
    private val onUpdate: (QiblaArSnapshot) -> Unit,
    private val onPlacedByTap: () -> Unit,
    private val onFailure: (Throwable) -> Unit,
) : GLSurfaceView.Renderer {
    /** Set from the main thread while the GL thread is paused, or before it first draws. */
    @Volatile var session: Session? = null

    private val taps = ConcurrentLinkedQueue<FloatArray>()
    @Volatile private var resetRequested = false

    private lateinit var background: CameraBackground
    private lateinit var partRenderer: PartRenderer
    private var parts: List<Part> = emptyList()
    private var sessionWithTexture: Session? = null

    private var viewportWidth = 0
    private var viewportHeight = 0
    private var viewportChanged = false
    private var lastRotation = -1

    private val alignment = NorthAlignment()
    private var anchor: Anchor? = null
    private var previousSensorRotation: FloatArray? = null
    private var previousTimestamp = 0L

    private val view = FloatArray(16)
    private val projection = FloatArray(16)
    private val model = FloatArray(16)
    private val colorCorrection = floatArrayOf(1f, 1f, 1f, 0.466f)

    private var lastSnapshot: QiblaArSnapshot? = null

    /** Queues a tap, in view pixels, to move the mat to the floor there. */
    fun tap(x: Float, y: Float) {
        taps.offer(floatArrayOf(x, y))
    }

    /** Starts the north alignment over and picks the mat up, for when the compass was off at first. */
    fun reset() {
        resetRequested = true
    }

    // GLSurfaceView.Renderer

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        background = CameraBackground()
        partRenderer = PartRenderer()
        parts = QiblaArModel.makeParts()
        // A new GL context needs the camera texture handed to ARCore again.
        sessionWithTexture = null
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        viewportWidth = width
        viewportHeight = height
        viewportChanged = true
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val session = session ?: return

        if (sessionWithTexture !== session) {
            session.setCameraTextureName(background.textureId)
            sessionWithTexture = session
        }
        val rotation = displayRotation()
        if (viewportChanged || rotation != lastRotation) {
            session.setDisplayGeometry(rotation, viewportWidth, viewportHeight)
            viewportChanged = false
            lastRotation = rotation
        }

        val frame = try {
            session.update()
        } catch (_: SessionPausedException) {
            return
        } catch (e: CameraNotAvailableException) {
            onFailure(e)
            return
        } catch (e: RuntimeException) {
            onFailure(e)
            return
        }

        background.draw(frame)

        if (resetRequested) {
            resetRequested = false
            anchor?.detach()
            anchor = null
            alignment.reset()
            previousSensorRotation = null
        }

        val camera = frame.camera
        if (camera.trackingState != TrackingState.TRACKING) {
            report(heading = null, isTracking = false)
            return
        }

        sampleNorth(frame)
        val offset = alignment.offset
        if (offset != null) {
            handleTaps(frame)
            placeIfReady(session, camera, offset)
        } else {
            taps.clear()
        }
        if (anchor?.trackingState == TrackingState.STOPPED) {
            anchor = null
        }

        report(heading = offset?.let { heading(camera, it) }, isTracking = true)
        drawScene(frame, camera, offset)
    }

    // North

    private fun sampleNorth(frame: Frame) {
        if (alignment.state == NorthAlignment.State.LOCKED) return
        val sensorPose = frame.androidSensorPose
        val rotation = FloatArray(4).also { sensorPose.getRotationQuaternion(it, 0) }
        val timestamp = frame.timestamp
        val steady = isSteady(rotation, timestamp)
        previousSensorRotation = rotation
        previousTimestamp = timestamp
        if (!steady) return

        // Whichever of the camera's line of sight or the top edge lies flatter gives a firmer bearing.
        val forward = sensorPose.rotateVector(floatArrayOf(0f, 0f, -1f))
        val top = sensorPose.rotateVector(floatArrayOf(0f, 1f, 0f))
        val useForward = hypot(forward[0], forward[2]) >= hypot(top[0], top[2])
        val world = if (useForward) forward else top
        val arBearing = QiblaArGeometry.arBearing(world[0], world[1], world[2]) ?: return
        val compassBearing = (if (useForward) compass.bearing(0f, 0f, -1f) else compass.bearing(0f, 1f, 0f)) ?: return
        alignment.add(QiblaArGeometry.northOffset(compassBearing, arBearing))
    }

    /** Whether the phone turned slower than [MAX_TURN_RATE] since the last frame, so the compass has caught up. */
    private fun isSteady(rotation: FloatArray, timestamp: Long): Boolean {
        val previous = previousSensorRotation ?: return false
        val seconds = (timestamp - previousTimestamp) / 1e9
        if (seconds <= 0) return false
        val dot = abs(previous[0] * rotation[0] + previous[1] * rotation[1] + previous[2] * rotation[2] + previous[3] * rotation[3])
        val degrees = Math.toDegrees(2 * acos(min(1f, dot).toDouble()))
        return degrees / seconds < MAX_TURN_RATE
    }

    /** The true heading the screen faces: the camera's line of sight, or the top edge when it points at the floor. */
    private fun heading(camera: Camera, offset: Double): Double? {
        val pose = camera.displayOrientedPose
        val z = pose.zAxis
        val y = pose.yAxis
        val arBearing = QiblaArGeometry.arBearing(-z[0], -z[1], -z[2])
            ?: QiblaArGeometry.arBearing(y[0], y[1], y[2])
            ?: return null
        return QiblaMath.normalized(arBearing + offset)
    }

    // Placement

    private fun handleTaps(frame: Frame) {
        val tap = taps.poll() ?: return
        taps.clear()
        val hit = frame.hitTest(tap[0], tap[1]).firstOrNull {
            val plane = it.trackable as? Plane ?: return@firstOrNull false
            plane.type == Plane.Type.HORIZONTAL_UPWARD_FACING && plane.isPoseInPolygon(it.hitPose)
        } ?: return
        anchor?.detach()
        anchor = hit.createAnchor()
        onPlacedByTap()
    }

    /** Lays the mat a step ahead toward the Qibla, on the lowest floor found well below the phone. */
    private fun placeIfReady(session: Session, camera: Camera, offset: Double) {
        if (anchor != null) return
        val cameraPose = camera.pose
        val floor = session.getAllTrackables(Plane::class.java)
            .filter {
                it.trackingState == TrackingState.TRACKING &&
                    it.type == Plane.Type.HORIZONTAL_UPWARD_FACING &&
                    it.subsumedBy == null &&
                    cameraPose.ty() - it.centerPose.ty() >= MINIMUM_FLOOR_DROP
            }
            .minByOrNull { it.centerPose.ty() }
            ?: return
        val direction = QiblaArGeometry.direction(bearing - offset)
        val pose = Pose.makeTranslation(
            cameraPose.tx() + direction[0] * MAT_DISTANCE,
            floor.centerPose.ty(),
            cameraPose.tz() + direction[2] * MAT_DISTANCE,
        )
        anchor = floor.createAnchor(pose)
    }

    // Drawing

    private fun drawScene(frame: Frame, camera: Camera, offset: Double?) {
        val anchor = anchor ?: return
        offset ?: return
        if (anchor.trackingState != TrackingState.TRACKING) return

        camera.getViewMatrix(view, 0)
        camera.getProjectionMatrix(projection, 0, NEAR, FAR)
        frame.lightEstimate.takeIf { it.state == com.google.ar.core.LightEstimate.State.VALID }
            ?.getColorCorrection(colorCorrection, 0)

        // The anchor fixes where the mat lies; the turn comes from the Qibla, not the anchor.
        val pose = anchor.pose
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, pose.tx(), pose.ty(), pose.tz())
        Matrix.rotateM(model, 0, QiblaArGeometry.yawDegrees(bearing - offset), 0f, 1f, 0f)
        partRenderer.draw(parts, model, view, projection, colorCorrection)
    }

    private fun report(heading: Double?, isTracking: Boolean) {
        val snapshot = QiblaArSnapshot(
            // Frames come at 30–60 Hz; only wake Compose when the whole degree changes.
            heading = heading?.let { (it.roundToInt() % 360).toDouble() },
            alignment = alignment.state,
            isTracking = isTracking,
            isPlaced = anchor != null,
            northOffset = alignment.offset?.let { (it * 10).roundToInt() / 10.0 },
            spread = alignment.spread?.let { (it * 10).roundToInt() / 10.0 },
        )
        if (snapshot == lastSnapshot) return
        lastSnapshot = snapshot
        onUpdate(snapshot)
    }

    private companion object {
        /** Faster than this and the compass lags ARCore enough to skew the offset. */
        const val MAX_TURN_RATE = 25.0
        /** How far ahead of the user the centre of the mat is laid. */
        const val MAT_DISTANCE = 0.9f
        /** A floor must be at least this far below the phone to count, so a table doesn't. */
        const val MINIMUM_FLOOR_DROP = 0.4f
        const val NEAR = 0.05f
        const val FAR = 50f
    }
}

/** Builds the scene laid toward the Qibla, in one frame whose `-z` faces the Qibla and whose origin is the mat's centre on the floor. */
internal object QiblaArModel {
    const val MAT_LENGTH = 1.1f
    val MAT_WIDTH = MAT_LENGTH * PrayerMatTexture.ASPECT_RATIO
    private const val MAT_THICKNESS = 0.008f
    private const val KAABA_DISTANCE = 6f

    private val gold = floatArrayOf(0.85f, 0.69f, 0.30f, 1f)
    private val white = floatArrayOf(1f, 1f, 1f, 1f)

    /** GL thread only: uploads textures. */
    fun makeParts(): List<Part> {
        val plain = Gl.whiteTexture()
        val halfWidth = MAT_WIDTH / 2
        val halfLength = MAT_LENGTH / 2

        // A soft shadow under the mat, drawn first since it writes no depth.
        val shadowWidth = MAT_WIDTH / 2 + 0.05f
        val shadowLength = MAT_LENGTH / 2 + 0.08f
        val shadow = MeshBuilder().apply {
            quad(
                arrayOf(
                    floatArrayOf(-shadowWidth, 0.0008f, -shadowLength),
                    floatArrayOf(shadowWidth, 0.0008f, -shadowLength),
                    floatArrayOf(shadowWidth, 0.0008f, shadowLength),
                    floatArrayOf(-shadowWidth, 0.0008f, shadowLength),
                ),
                floatArrayOf(0f, 1f, 0f),
            )
        }.build()

        // The body of the mat, so its edge shows from a low angle.
        val body = MeshBuilder().apply {
            box(MAT_WIDTH, MAT_THICKNESS, MAT_LENGTH, MeshBuilder.transform(y = MAT_THICKNESS / 2))
        }.build()

        // The top face: the head of the texture (v = 0) at -z, toward the Qibla.
        val topY = MAT_THICKNESS + 0.0005f
        val top = MeshBuilder().apply {
            quad(
                arrayOf(
                    floatArrayOf(-halfWidth, topY, -halfLength),
                    floatArrayOf(halfWidth, topY, -halfLength),
                    floatArrayOf(halfWidth, topY, halfLength),
                    floatArrayOf(-halfWidth, topY, halfLength),
                ),
                floatArrayOf(0f, 1f, 0f),
                uv = floatArrayOf(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f),
            )
        }.build()

        // Flat gold chevrons leading away from the mat, each a little larger.
        val chevrons = MeshBuilder().apply {
            listOf(0.85f, 1.35f, 1.85f, 2.35f).forEachIndexed { index, distance ->
                val scale = 1 + index * 0.15f
                for (side in listOf(-1f, 1f)) {
                    val m = FloatArray(16)
                    Matrix.setIdentityM(m, 0)
                    Matrix.translateM(m, 0, 0f, 0.005f, -distance)
                    Matrix.scaleM(m, 0, scale, scale, scale)
                    Matrix.translateM(m, 0, side * 0.05f, 0f, -0.03f)
                    Matrix.rotateM(m, 0, side * -45f, 0f, 1f, 0f)
                    box(0.15f, 0.006f, 0.035f, m)
                }
            }
        }.build()

        // A black cube with a gold band standing in the distance.
        val kaaba = MeshBuilder().apply {
            box(1f, 1.2f, 1f, MeshBuilder.transform(y = 0.6f, z = -KAABA_DISTANCE))
        }.build()
        val band = MeshBuilder().apply {
            box(1.02f, 0.1f, 1.02f, MeshBuilder.transform(y = 1.2f * 0.74f, z = -KAABA_DISTANCE))
        }.build()

        return listOf(
            Part(shadow, white, Gl.texture(PrayerMatTexture.shadowBitmap()), lit = false, transparent = true),
            Part(body, floatArrayOf(0.04f, 0.19f, 0.14f, 1f), plain),
            Part(top, white, Gl.texture(PrayerMatTexture.colorBitmap())),
            Part(chevrons, gold, plain, lit = false),
            Part(kaaba, floatArrayOf(0.06f, 0.06f, 0.06f, 1f), plain),
            Part(band, gold, plain),
        )
    }
}
