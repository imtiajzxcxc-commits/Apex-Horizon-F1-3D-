package com.example.game3d

import android.opengl.GLES20
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class MeshBuffer(data: FloatArray) {
    // Interleaved: pos(3) + normal(3) + color(4) = 10 floats per vertex
    val vertexCount: Int = data.size / 10
    val buffer: FloatBuffer = ByteBuffer.allocateDirect(data.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(data)
            position(0)
        }
}

class MeshBuilder {
    private val vertices = ArrayList<Float>(1024)

    private fun push(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float, a: Float) {
        vertices.add(x); vertices.add(y); vertices.add(z)
        vertices.add(nx); vertices.add(ny); vertices.add(nz)
        vertices.add(r); vertices.add(g); vertices.add(b); vertices.add(a)
    }

    fun addTri(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
        val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz)
        if (len > 1e-6f) {
            nx /= len; ny /= len; nz /= len
        } else {
            nx = 0f; ny = 1f; nz = 0f
        }
        push(x1, y1, z1, nx, ny, nz, r, g, b, a)
        push(x2, y2, z2, nx, ny, nz, r, g, b, a)
        push(x3, y3, z3, nx, ny, nz, r, g, b, a)
    }

    fun addQuad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        addTri(x1, y1, z1, x2, y2, z2, x3, y3, z3, r, g, b, a)
        addTri(x1, y1, z1, x3, y3, z3, x4, y4, z4, r, g, b, a)
    }

    fun addQuadNormal(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        push(x1, y1, z1, nx, ny, nz, r, g, b, a)
        push(x2, y2, z2, nx, ny, nz, r, g, b, a)
        push(x3, y3, z3, nx, ny, nz, r, g, b, a)
        push(x1, y1, z1, nx, ny, nz, r, g, b, a)
        push(x3, y3, z3, nx, ny, nz, r, g, b, a)
        push(x4, y4, z4, nx, ny, nz, r, g, b, a)
    }

    fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, a: Float = 1f) {
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        // Front (+Z)
        addQuadNormal(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, r, g, b, a)
        // Back (-Z)
        addQuadNormal(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, r, g, b, a)
        // Right (+X)
        addQuadNormal(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, r, g, b, a)
        // Left (-X)
        addQuadNormal(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, r, g, b, a)
        // Top (+Y)
        addQuadNormal(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, r, g, b, a)
        // Bottom (-Y)
        addQuadNormal(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, r, g, b, a)
    }

    /** Tapered box along Z (z0 = rear, z1 = front) */
    fun addTaperedZ(
        cx: Float, y0: Float, y1Rear: Float, y1Front: Float,
        z0: Float, z1: Float,
        wRear: Float, wFront: Float,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        val hwr = wRear * 0.5f; val hwf = wFront * 0.5f
        val x0r = cx - hwr; val x1r = cx + hwr
        val x0f = cx - hwf; val x1f = cx + hwf
        // Top
        addQuad(x0f, y1Front, z1, x1f, y1Front, z1, x1r, y1Rear, z0, x0r, y1Rear, z0, r, g, b, a)
        // Bottom
        addQuad(x0r, y0, z0, x1r, y0, z0, x1f, y0, z1, x0f, y0, z1, r, g, b, a)
        // Right
        addQuad(x1f, y0, z1, x1r, y0, z0, x1r, y1Rear, z0, x1f, y1Front, z1, r, g, b, a)
        // Left
        addQuad(x0r, y0, z0, x0f, y0, z1, x0f, y1Front, z1, x0r, y1Rear, z0, r, g, b, a)
        // Rear
        addQuad(x1r, y0, z0, x0r, y0, z0, x0r, y1Rear, z0, x1r, y1Rear, z0, r, g, b, a)
        // Front
        addQuad(x0f, y0, z1, x1f, y0, z1, x1f, y1Front, z1, x0f, y1Front, z1, r, g, b, a)
    }

    /** Cylinder aligned along X axis (wheels!) */
    fun addCylinderX(
        cx: Float, cy: Float, cz: Float,
        radius: Float, width: Float, segments: Int,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        val hw = width * 0.5f
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val y0 = cy + sin(a0) * radius; val z0 = cz + cos(a0) * radius
            val y1 = cy + sin(a1) * radius; val z1 = cz + cos(a1) * radius
            val ny0 = sin(a0); val nz0 = cos(a0)
            val ny1 = sin(a1); val nz1 = cos(a1)
            // Outer tread
            push(cx - hw, y0, z0, 0f, ny0, nz0, r, g, b, a)
            push(cx + hw, y0, z0, 0f, ny0, nz0, r, g, b, a)
            push(cx + hw, y1, z1, 0f, ny1, nz1, r, g, b, a)
            push(cx - hw, y0, z0, 0f, ny0, nz0, r, g, b, a)
            push(cx + hw, y1, z1, 0f, ny1, nz1, r, g, b, a)
            push(cx - hw, y1, z1, 0f, ny1, nz1, r, g, b, a)
            // Right cap (+X)
            push(cx + hw, cy, cz, 1f, 0f, 0f, r * 0.9f, g * 0.9f, b * 0.9f, a)
            push(cx + hw, y0, z0, 1f, 0f, 0f, r * 0.9f, g * 0.9f, b * 0.9f, a)
            push(cx + hw, y1, z1, 1f, 0f, 0f, r * 0.9f, g * 0.9f, b * 0.9f, a)
            // Left cap (-X)
            push(cx - hw, cy, cz, -1f, 0f, 0f, r * 0.9f, g * 0.9f, b * 0.9f, a)
            push(cx - hw, y1, z1, -1f, 0f, 0f, r * 0.9f, g * 0.9f, b * 0.9f, a)
            push(cx - hw, y0, z0, -1f, 0f, 0f, r * 0.9f, g * 0.9f, b * 0.9f, a)
        }
    }

    /** Flat ring aligned on X plane for tire compound sidewall markings */
    fun addRingX(
        x: Float, cy: Float, cz: Float,
        innerR: Float, outerR: Float, segments: Int, normalSign: Float,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step; val a1 = (i + 1) * step
            val si0 = sin(a0); val co0 = cos(a0)
            val si1 = sin(a1); val co1 = cos(a1)
            val iy0 = cy + si0 * innerR; val iz0 = cz + co0 * innerR
            val oy0 = cy + si0 * outerR; val oz0 = cz + co0 * outerR
            val oy1 = cy + si1 * outerR; val oz1 = cz + co1 * outerR
            val iy1 = cy + si1 * innerR; val iz1 = cz + co1 * innerR
            if (normalSign > 0f) {
                addQuadNormal(x, iy0, iz0, x, oy0, oz0, x, oy1, oz1, x, iy1, iz1, 1f, 0f, 0f, r, g, b, a)
            } else {
                addQuadNormal(x, iy1, iz1, x, oy1, oz1, x, oy0, oz0, x, iy0, iz0, -1f, 0f, 0f, r, g, b, a)
            }
        }
    }

    /** Cone pointing along +Y (trees, mountains) */
    fun addConeY(
        cx: Float, baseY: Float, cz: Float,
        radius: Float, height: Float, segments: Int,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        val tipY = baseY + height
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step; val a1 = (i + 1) * step
            val x0 = cx + cos(a0) * radius; val z0 = cz + sin(a0) * radius
            val x1 = cx + cos(a1) * radius; val z1 = cz + sin(a1) * radius
            addTri(cx, tipY, cz, x1, baseY, z1, x0, baseY, z0, r, g, b, a)
        }
    }

    /** Cone pointing along -Z (exhaust flame!) */
    fun addConeNegZ(
        cx: Float, cy: Float, baseZ: Float,
        radius: Float, length: Float, segments: Int,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        val tipZ = baseZ - length
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step; val a1 = (i + 1) * step
            val x0 = cx + cos(a0) * radius; val y0 = cy + sin(a0) * radius
            val x1 = cx + cos(a1) * radius; val y1 = cy + sin(a1) * radius
            addTri(cx, cy, tipZ, x0, y0, baseZ, x1, y1, baseZ, r, g, b, a)
        }
    }

    /** Upright cylinder along Y (podium, trunks, light poles) */
    fun addCylinderY(
        cx: Float, baseY: Float, cz: Float,
        rBottom: Float, rTop: Float, height: Float, segments: Int,
        r: Float, g: Float, b: Float, a: Float = 1f,
        capTop: Boolean = true
    ) {
        val topY = baseY + height
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step; val a1 = (i + 1) * step
            val bx0 = cx + cos(a0) * rBottom; val bz0 = cz + sin(a0) * rBottom
            val bx1 = cx + cos(a1) * rBottom; val bz1 = cz + sin(a1) * rBottom
            val tx0 = cx + cos(a0) * rTop; val tz0 = cz + sin(a0) * rTop
            val tx1 = cx + cos(a1) * rTop; val tz1 = cz + sin(a1) * rTop
            addQuad(bx0, baseY, bz0, bx1, baseY, bz1, tx1, topY, tz1, tx0, topY, tz0, r, g, b, a)
            if (capTop) {
                addTri(cx, topY, cz, tx1, topY, tz1, tx0, topY, tz0, r, g, b, a)
            }
        }
    }

    fun build(): MeshBuffer = MeshBuffer(vertices.toFloatArray())
}

class LitShader {
    private val vertexCode = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        attribute vec3 aPos;
        attribute vec3 aNormal;
        attribute vec4 aColor;
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec4 vColor;
        void main() {
            vec4 wp = uModel * vec4(aPos, 1.0);
            vWorldPos = wp.xyz;
            vNormal = normalize(mat3(uModel) * aNormal);
            vColor = aColor;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """.trimIndent()

    private val fragmentCode = """
        precision mediump float;
        uniform vec3 uLightDir;
        uniform vec3 uLightColor;
        uniform vec3 uAmbientColor;
        uniform vec3 uCamPos;
        uniform vec3 uFogColor;
        uniform float uFogStart;
        uniform float uFogEnd;
        uniform vec4 uTint;
        uniform float uUseTint;
        uniform float uShininess;
        uniform float uSpecularStrength;
        uniform float uEmissive;
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec4 vColor;
        void main() {
            vec4 baseCol = mix(vColor, uTint, uUseTint);
            vec3 n = normalize(vNormal);
            vec3 l = normalize(uLightDir);
            vec3 v = normalize(uCamPos - vWorldPos);
            float ndl = max(dot(n, l), 0.0);
            float rim = pow(1.0 - max(dot(n, v), 0.0), 3.0) * 0.22 * uSpecularStrength;
            vec3 h = normalize(l + v);
            float spec = pow(max(dot(n, h), 0.0), uShininess) * uSpecularStrength;
            vec3 lit = baseCol.rgb * (uAmbientColor + uLightColor * ndl)
                     + uLightColor * (spec * 0.65 + rim)
                     + baseCol.rgb * uEmissive;
            float dist = length(uCamPos - vWorldPos);
            float fogF = clamp((dist - uFogStart) / max(1.0, (uFogEnd - uFogStart)), 0.0, 1.0);
            vec3 finalCol = mix(lit, uFogColor, fogF * (1.0 - clamp(uEmissive * 0.6, 0.0, 0.85)));
            gl_FragColor = vec4(finalCol, baseCol.a);
        }
    """.trimIndent()

    val program: Int
    private val uMVP: Int
    private val uModel: Int
    private val uLightDir: Int
    private val uLightColor: Int
    private val uAmbientColor: Int
    private val uCamPos: Int
    private val uFogColor: Int
    private val uFogStart: Int
    private val uFogEnd: Int
    private val uTint: Int
    private val uUseTint: Int
    private val uShininess: Int
    private val uSpecularStrength: Int
    private val uEmissive: Int
    private val aPos: Int
    private val aNormal: Int
    private val aColor: Int

    private val mvpMatrix = FloatArray(16)

    init {
        val vs = compile(GLES20.GL_VERTEX_SHADER, vertexCode)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, fragmentCode)
        program = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vs)
            GLES20.glAttachShader(it, fs)
            GLES20.glLinkProgram(it)
        }
        uMVP = GLES20.glGetUniformLocation(program, "uMVP")
        uModel = GLES20.glGetUniformLocation(program, "uModel")
        uLightDir = GLES20.glGetUniformLocation(program, "uLightDir")
        uLightColor = GLES20.glGetUniformLocation(program, "uLightColor")
        uAmbientColor = GLES20.glGetUniformLocation(program, "uAmbientColor")
        uCamPos = GLES20.glGetUniformLocation(program, "uCamPos")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogStart = GLES20.glGetUniformLocation(program, "uFogStart")
        uFogEnd = GLES20.glGetUniformLocation(program, "uFogEnd")
        uTint = GLES20.glGetUniformLocation(program, "uTint")
        uUseTint = GLES20.glGetUniformLocation(program, "uUseTint")
        uShininess = GLES20.glGetUniformLocation(program, "uShininess")
        uSpecularStrength = GLES20.glGetUniformLocation(program, "uSpecularStrength")
        uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        aColor = GLES20.glGetAttribLocation(program, "aColor")
    }

    private fun compile(type: Int, src: String): Int = GLES20.glCreateShader(type).also {
        GLES20.glShaderSource(it, src)
        GLES20.glCompileShader(it)
    }

    fun beginFrame(
        lightDirX: Float, lightDirY: Float, lightDirZ: Float,
        lightR: Float, lightG: Float, lightB: Float,
        ambR: Float, ambG: Float, ambB: Float,
        camX: Float, camY: Float, camZ: Float,
        fogR: Float, fogG: Float, fogB: Float,
        fogStart: Float, fogEnd: Float
    ) {
        GLES20.glUseProgram(program)
        GLES20.glUniform3f(uLightDir, lightDirX, lightDirY, lightDirZ)
        GLES20.glUniform3f(uLightColor, lightR, lightG, lightB)
        GLES20.glUniform3f(uAmbientColor, ambR, ambG, ambB)
        GLES20.glUniform3f(uCamPos, camX, camY, camZ)
        GLES20.glUniform3f(uFogColor, fogR, fogG, fogB)
        GLES20.glUniform1f(uFogStart, fogStart)
        GLES20.glUniform1f(uFogEnd, fogEnd)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glEnableVertexAttribArray(aColor)
    }

    fun draw(
        mesh: MeshBuffer,
        vpMatrix: FloatArray,
        modelMatrix: FloatArray,
        tintArgb: Long? = null,
        shininess: Float = 24f,
        specular: Float = 0.25f,
        emissive: Float = 0f,
        alphaOverride: Float = 1f
    ) {
        if (mesh.vertexCount == 0) return
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        if (tintArgb != null) {
            val r = ((tintArgb shr 16) and 0xFF) / 255f
            val g = ((tintArgb shr 8) and 0xFF) / 255f
            val b = (tintArgb and 0xFF) / 255f
            GLES20.glUniform4f(uTint, r, g, b, alphaOverride)
            GLES20.glUniform1f(uUseTint, 1f)
        } else {
            GLES20.glUniform4f(uTint, 1f, 1f, 1f, alphaOverride)
            GLES20.glUniform1f(uUseTint, 0f)
        }
        GLES20.glUniform1f(uShininess, shininess)
        GLES20.glUniform1f(uSpecularStrength, specular)
        GLES20.glUniform1f(uEmissive, emissive)

        val stride = 10 * 4
        mesh.buffer.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        mesh.buffer.position(3)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        mesh.buffer.position(6)
        GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    fun endFrame() {
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNormal)
        GLES20.glDisableVertexAttribArray(aColor)
    }
}

fun argbR(c: Long): Float = ((c shr 16) and 0xFF) / 255f
fun argbG(c: Long): Float = ((c shr 8) and 0xFF) / 255f
fun argbB(c: Long): Float = (c and 0xFF) / 255f
