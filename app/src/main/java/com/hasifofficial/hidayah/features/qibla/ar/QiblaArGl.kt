package com.hasifofficial.hidayah.features.qibla.ar

import android.graphics.Bitmap
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import com.google.ar.core.Coordinates2d
import com.google.ar.core.Frame
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer

/** Small OpenGL ES 2 helpers for the AR Qibla view. Everything here runs on the GL thread. */
internal object Gl {
    fun program(vertexSource: String, fragmentSource: String): Int {
        val vertex = shader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fragment = shader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vertex)
        GLES20.glAttachShader(program, fragment)
        GLES20.glLinkProgram(program)
        val status = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0)
        check(status[0] == GLES20.GL_TRUE) { "Program link failed: ${GLES20.glGetProgramInfoLog(program)}" }
        GLES20.glDeleteShader(vertex)
        GLES20.glDeleteShader(fragment)
        return program
    }

    private fun shader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        check(status[0] == GLES20.GL_TRUE) { "Shader compile failed: ${GLES20.glGetShaderInfoLog(shader)}" }
        return shader
    }

    fun floatBuffer(values: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(values.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(values)
            position(0)
        }

    fun shortBuffer(values: ShortArray): ShortBuffer =
        ByteBuffer.allocateDirect(values.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().apply {
            put(values)
            position(0)
        }

    /** Uploads [bitmap] as a mipmapped, repeat-free texture and recycles it. Row 0 of the bitmap is `v = 0`. */
    fun texture(bitmap: Bitmap): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bitmap.recycle()
        return ids[0]
    }

    /** A 1 × 1 white texture, for meshes drawn in a flat colour. */
    fun whiteTexture(): Int {
        val bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.WHITE)
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        bitmap.recycle()
        return ids[0]
    }
}

/** Draws the camera image behind everything. */
internal class CameraBackground {
    /** The texture ARCore writes each camera frame into. */
    val textureId: Int

    private val program: Int
    private val positionAttribute: Int
    private val texCoordAttribute: Int
    private val textureUniform: Int

    private val quadCoords = Gl.floatBuffer(floatArrayOf(-1f, -1f, +1f, -1f, -1f, +1f, +1f, +1f))
    private val quadTexCoords = Gl.floatBuffer(FloatArray(8))

    init {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        textureId = ids[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)

        program = Gl.program(
            """
            attribute vec4 a_Position;
            attribute vec2 a_TexCoord;
            varying vec2 v_TexCoord;
            void main() {
                gl_Position = a_Position;
                v_TexCoord = a_TexCoord;
            }
            """.trimIndent(),
            """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            varying vec2 v_TexCoord;
            uniform samplerExternalOES u_Texture;
            void main() {
                gl_FragColor = texture2D(u_Texture, v_TexCoord);
            }
            """.trimIndent(),
        )
        positionAttribute = GLES20.glGetAttribLocation(program, "a_Position")
        texCoordAttribute = GLES20.glGetAttribLocation(program, "a_TexCoord")
        textureUniform = GLES20.glGetUniformLocation(program, "u_Texture")
    }

    fun draw(frame: Frame) {
        // The camera image is cropped and rotated to fit the screen; ARCore says how.
        if (frame.hasDisplayGeometryChanged()) {
            quadCoords.position(0)
            quadTexCoords.position(0)
            frame.transformCoordinates2d(
                Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES,
                quadCoords,
                Coordinates2d.TEXTURE_NORMALIZED,
                quadTexCoords,
            )
            quadCoords.position(0)
            quadTexCoords.position(0)
        }
        // Before the first camera image there is nothing to draw.
        if (frame.timestamp == 0L) return

        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(program)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)
        GLES20.glUniform1i(textureUniform, 0)
        GLES20.glVertexAttribPointer(positionAttribute, 2, GLES20.GL_FLOAT, false, 0, quadCoords)
        GLES20.glVertexAttribPointer(texCoordAttribute, 2, GLES20.GL_FLOAT, false, 0, quadTexCoords)
        GLES20.glEnableVertexAttribArray(positionAttribute)
        GLES20.glEnableVertexAttribArray(texCoordAttribute)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(positionAttribute)
        GLES20.glDisableVertexAttribArray(texCoordAttribute)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }
}

/** Triangles with positions, normals and texture coordinates, built on the CPU then drawn as one batch. */
internal class MeshBuilder {
    private val vertices = ArrayList<Float>()
    private val indices = ArrayList<Short>()
    private val vertexCount get() = vertices.size / STRIDE

    /** Adds a quad from four corners in order, facing [normal]. [uv] holds four (u, v) pairs. */
    fun quad(corners: Array<FloatArray>, normal: FloatArray, uv: FloatArray = DEFAULT_UV, transform: FloatArray? = null) {
        val first = vertexCount
        for (i in 0 until 4) {
            val p = apply(transform, corners[i], 1f)
            val n = apply(transform, normal, 0f)
            vertices += listOf(p[0], p[1], p[2], n[0], n[1], n[2], uv[i * 2], uv[i * 2 + 1])
        }
        indices += listOf(first, first + 1, first + 2, first, first + 2, first + 3).map { it.toShort() }
    }

    /** Adds an axis-aligned box centred on (0, 0, 0) before [transform]. */
    fun box(width: Float, height: Float, depth: Float, transform: FloatArray? = null) {
        val x = width / 2
        val y = height / 2
        val z = depth / 2
        // Each face listed counter-clockwise seen from outside.
        quad(arrayOf(floatArrayOf(-x, y, z), floatArrayOf(x, y, z), floatArrayOf(x, y, -z), floatArrayOf(-x, y, -z)), floatArrayOf(0f, 1f, 0f), transform = transform)
        quad(arrayOf(floatArrayOf(-x, -y, -z), floatArrayOf(x, -y, -z), floatArrayOf(x, -y, z), floatArrayOf(-x, -y, z)), floatArrayOf(0f, -1f, 0f), transform = transform)
        quad(arrayOf(floatArrayOf(-x, -y, z), floatArrayOf(x, -y, z), floatArrayOf(x, y, z), floatArrayOf(-x, y, z)), floatArrayOf(0f, 0f, 1f), transform = transform)
        quad(arrayOf(floatArrayOf(x, -y, -z), floatArrayOf(-x, -y, -z), floatArrayOf(-x, y, -z), floatArrayOf(x, y, -z)), floatArrayOf(0f, 0f, -1f), transform = transform)
        quad(arrayOf(floatArrayOf(x, -y, z), floatArrayOf(x, -y, -z), floatArrayOf(x, y, -z), floatArrayOf(x, y, z)), floatArrayOf(1f, 0f, 0f), transform = transform)
        quad(arrayOf(floatArrayOf(-x, -y, -z), floatArrayOf(-x, -y, z), floatArrayOf(-x, y, z), floatArrayOf(-x, y, -z)), floatArrayOf(-1f, 0f, 0f), transform = transform)
    }

    fun build(): Mesh = Mesh(Gl.floatBuffer(vertices.toFloatArray()), Gl.shortBuffer(indices.toShortArray()), indices.size)

    private fun apply(transform: FloatArray?, v: FloatArray, w: Float): FloatArray {
        if (transform == null) return v
        val out = FloatArray(4)
        Matrix.multiplyMV(out, 0, transform, 0, floatArrayOf(v[0], v[1], v[2], w), 0)
        return out
    }

    companion object {
        const val STRIDE = 8
        private val DEFAULT_UV = floatArrayOf(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f)

        /** A translation then a turn about `+y`, in degrees. */
        fun transform(x: Float = 0f, y: Float = 0f, z: Float = 0f, yawDegrees: Float = 0f): FloatArray {
            val m = FloatArray(16)
            Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, x, y, z)
            if (yawDegrees != 0f) Matrix.rotateM(m, 0, yawDegrees, 0f, 1f, 0f)
            return m
        }
    }
}

internal class Mesh(val vertices: FloatBuffer, val indices: ShortBuffer, val indexCount: Int)

/** How a [Mesh] looks: a colour (multiplied by [texture]), whether light affects it, and whether it blends. */
internal class Part(
    val mesh: Mesh,
    val color: FloatArray,
    val texture: Int,
    val lit: Boolean = true,
    val transparent: Boolean = false,
)

/** Draws [Part]s lit by ARCore's estimate of the room's brightness and tint. */
internal class PartRenderer {
    private val program = Gl.program(
        """
        uniform mat4 u_ModelViewProjection;
        uniform mat4 u_Model;
        attribute vec3 a_Position;
        attribute vec3 a_Normal;
        attribute vec2 a_TexCoord;
        varying vec3 v_Normal;
        varying vec2 v_TexCoord;
        void main() {
            v_Normal = normalize((u_Model * vec4(a_Normal, 0.0)).xyz);
            v_TexCoord = a_TexCoord;
            gl_Position = u_ModelViewProjection * vec4(a_Position, 1.0);
        }
        """.trimIndent(),
        """
        precision mediump float;
        uniform sampler2D u_Texture;
        uniform vec4 u_Color;
        uniform vec4 u_ColorCorrection;
        uniform float u_Lit;
        varying vec3 v_Normal;
        varying vec2 v_TexCoord;
        void main() {
            vec4 base = texture2D(u_Texture, v_TexCoord) * u_Color;
            // Light from above and a little in front, plus ambient fill.
            vec3 light = normalize(vec3(0.3, 1.0, 0.4));
            float shade = 0.6 + 0.4 * max(dot(normalize(v_Normal), light), 0.0);
            // ARCore's colour correction: rgb tint and average pixel intensity (0.466 is mid-grey).
            vec3 room = u_ColorCorrection.rgb * (u_ColorCorrection.a / 0.466);
            vec3 lit = base.rgb * shade * clamp(room, 0.35, 1.6);
            gl_FragColor = vec4(mix(base.rgb, lit, u_Lit), base.a);
        }
        """.trimIndent(),
    )
    private val positionAttribute = GLES20.glGetAttribLocation(program, "a_Position")
    private val normalAttribute = GLES20.glGetAttribLocation(program, "a_Normal")
    private val texCoordAttribute = GLES20.glGetAttribLocation(program, "a_TexCoord")
    private val mvpUniform = GLES20.glGetUniformLocation(program, "u_ModelViewProjection")
    private val modelUniform = GLES20.glGetUniformLocation(program, "u_Model")
    private val textureUniform = GLES20.glGetUniformLocation(program, "u_Texture")
    private val colorUniform = GLES20.glGetUniformLocation(program, "u_Color")
    private val colorCorrectionUniform = GLES20.glGetUniformLocation(program, "u_ColorCorrection")
    private val litUniform = GLES20.glGetUniformLocation(program, "u_Lit")

    private val modelView = FloatArray(16)
    private val modelViewProjection = FloatArray(16)

    fun draw(parts: List<Part>, model: FloatArray, view: FloatArray, projection: FloatArray, colorCorrection: FloatArray) {
        Matrix.multiplyMM(modelView, 0, view, 0, model, 0)
        Matrix.multiplyMM(modelViewProjection, 0, projection, 0, modelView, 0)

        GLES20.glUseProgram(program)
        GLES20.glUniformMatrix4fv(mvpUniform, 1, false, modelViewProjection, 0)
        GLES20.glUniformMatrix4fv(modelUniform, 1, false, model, 0)
        GLES20.glUniform4fv(colorCorrectionUniform, 1, colorCorrection, 0)
        GLES20.glUniform1i(textureUniform, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glEnableVertexAttribArray(positionAttribute)
        GLES20.glEnableVertexAttribArray(normalAttribute)
        GLES20.glEnableVertexAttribArray(texCoordAttribute)

        for (part in parts) {
            if (part.transparent) {
                GLES20.glEnable(GLES20.GL_BLEND)
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                GLES20.glDepthMask(false)
            }
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, part.texture)
            GLES20.glUniform4fv(colorUniform, 1, part.color, 0)
            GLES20.glUniform1f(litUniform, if (part.lit) 1f else 0f)

            val stride = MeshBuilder.STRIDE * 4
            val vertices = part.mesh.vertices
            vertices.position(0)
            GLES20.glVertexAttribPointer(positionAttribute, 3, GLES20.GL_FLOAT, false, stride, vertices)
            vertices.position(3)
            GLES20.glVertexAttribPointer(normalAttribute, 3, GLES20.GL_FLOAT, false, stride, vertices)
            vertices.position(6)
            GLES20.glVertexAttribPointer(texCoordAttribute, 2, GLES20.GL_FLOAT, false, stride, vertices)
            part.mesh.indices.position(0)
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, part.mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, part.mesh.indices)

            if (part.transparent) {
                GLES20.glDisable(GLES20.GL_BLEND)
                GLES20.glDepthMask(true)
            }
        }

        GLES20.glDisableVertexAttribArray(positionAttribute)
        GLES20.glDisableVertexAttribArray(normalAttribute)
        GLES20.glDisableVertexAttribArray(texCoordAttribute)
    }
}
