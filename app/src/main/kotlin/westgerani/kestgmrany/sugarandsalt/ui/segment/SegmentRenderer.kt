/*
 * Copyright 2026 KestGmrany
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package westgerani.kestgmrany.sugarandsalt.ui.segment

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES30
import android.opengl.GLUtils
import android.util.Log
import westgerani.kestgmrany.sugarandsalt.R
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.pow

class SegmentRenderer(private val context: Context) {

    private var glowProgram = 0
    private var pathProgram = 0
    private var hBlurProgram = 0
    private var vBlurProgram = 0
    private var udfMaskProgram = 0
    private var udfBlurProgram = 0
    private val glowLocations = HashMap<String, Int>()
    private val pathLocations = HashMap<String, Int>()
    private val hBlurLocations = HashMap<String, Int>()
    private val vBlurLocations = HashMap<String, Int>()
    private val udfMaskLocations = HashMap<String, Int>()
    private val udfBlurLocations = HashMap<String, Int>()

    private var quadBuffer = 0
    private var pathBuffer = 0
    private var pathVertexCount = 0
    private var frameOnly = false
    private var pathRanges = IntArray(0)

    private var cropTexture = 0
    private var wandTexture = 0
    private var glowTexture = 0
    private var perlinTexture = 0
    private var particleTexture = 0
    private var particleSmallTexture = 0

    private var pathTarget: SegmentTarget? = null
    private var hBlurTarget: SegmentTarget? = null
    private var vBlurTarget: SegmentTarget? = null
    private var udfTargetA: SegmentTarget? = null
    private var udfTargetB: SegmentTarget? = null

    private var viewWidth = 0
    private var viewHeight = 0
    private var maxLength = 0f
    private var lineLength = 0f
    private var highlightWidth = 3f
    private var udfDirty = false

    private var startNanos = 0L
    private var lastDrawNanos = 0L
    private var pathProgress = 0f
    private var loggedFrame = false

    fun init() {
        glowProgram = createProgram(
            R.raw.segment_glow_vertex,
            R.raw.segment_glow_frag,
            listOf("aPosition", "aUv"),
            glowLocations,
        )
        pathProgram = createProgram(
            R.raw.segment_path_vertex,
            R.raw.segment_path_frag,
            listOf("position", "mappedposition"),
            pathLocations,
        )
        hBlurProgram = createProgram(
            R.raw.segment_hblur_vertex,
            R.raw.segment_hblur_frag,
            listOf("aPosition", "aUv"),
            hBlurLocations,
        )
        vBlurProgram = createProgram(
            R.raw.segment_vblur_vertex,
            R.raw.segment_vblur_frag,
            listOf("aPosition", "aUv"),
            vBlurLocations,
        )
        udfMaskProgram = createProgram(
            R.raw.segment_udf_mask_vertex,
            R.raw.segment_udf_mask_frag,
            listOf("aPosition", "aUv"),
            udfMaskLocations,
        )
        udfBlurProgram = createProgram(
            R.raw.segment_udf_blur_vertex,
            R.raw.segment_udf_blur_frag,
            listOf("aPosition", "aUv"),
            udfBlurLocations,
        )
        quadBuffer = createQuadBuffer()
        val options = BitmapFactory.Options().apply { inScaled = false }
        wandTexture =
            loadTexture(
                BitmapFactory.decodeResource(context.resources, R.drawable.segment_wand, options),
                true,
                false,
                false,
            )
        glowTexture =
            loadTexture(
                BitmapFactory.decodeResource(context.resources, R.drawable.segment_glow, options),
                true,
                false,
                false,
            )
        perlinTexture =
            loadTexture(
                BitmapFactory.decodeResource(context.resources, R.drawable.segment_perlin, options),
                true,
                true,
                false,
            )
        particleTexture =
            loadTexture(
                BitmapFactory.decodeResource(context.resources, R.drawable.segment_particle, options),
                true,
                true,
                false,
            )
        particleSmallTexture = loadTexture(
            BitmapFactory.decodeResource(context.resources, R.drawable.segment_particle_small, options),
            true,
            true,
            false,
        )
        val identity = floatArrayOf(
            1f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f,
            0f, 0f, 1f, 0f,
            0f, 0f, 0f, 1f,
        )
        setMatrix(glowProgram, glowLocations, identity)
        setMatrix(pathProgram, pathLocations, identity)
        setMatrix(hBlurProgram, hBlurLocations, identity)
        setMatrix(vBlurProgram, vBlurLocations, identity)
        setMatrix(udfMaskProgram, udfMaskLocations, identity)
        setMatrix(udfBlurProgram, udfBlurLocations, identity)
        ensurePlainProgram()
        setMatrix(plainProgram, plainLocations, identity)
        Log.d(
            "SegmentGl",
            "init glow=$glowProgram path=$pathProgram hblur=$hBlurProgram vblur=$vBlurProgram " +
                "mask=$udfMaskProgram blur=$udfBlurProgram",
        )
        Log.d(
            "SegmentGl",
            "tex wand=$wandTexture glow=$glowTexture perlin=$perlinTexture " +
                "particle=$particleTexture small=$particleSmallTexture",
        )
        startNanos = System.nanoTime()
    }

    private fun setMatrix(program: Int, locations: HashMap<String, Int>, matrix: FloatArray) {
        GLES30.glUseProgram(program)
        GLES30.glUniformMatrix4fv(location(locations, program, "uMatrix"), 1, false, matrix, 0)
    }

    // Frame-only mode: the glow pass is driven by a full-frame quad instead of a subject path,
    // so the reveal animation can be reused without a matte.
    fun setFrame(bitmap: Bitmap) {
        plainFrame = false
        if (cropTexture != 0) {
            GLES30.glDeleteTextures(1, intArrayOf(cropTexture), 0)
            cropTexture = 0
        }
        cropTexture = loadTexture(bitmap, false)
        frameOnly = true
        maxLength = 0f
        lineLength = 0f
        highlightWidth = 4f
        pathVertexCount = 0
        udfDirty = true
        Log.d("SegmentGl", "frame ${bitmap.width}x${bitmap.height}")
    }

    fun setSubject(bitmap: Bitmap, geometry: SegmentPath.Geometry) {
        plainFrame = false
        frameOnly = false
        if (cropTexture != 0) {
            GLES30.glDeleteTextures(1, intArrayOf(cropTexture), 0)
            cropTexture = 0
        }
        cropTexture = loadTexture(bitmap, false)
        maxLength = geometry.maxLength
        lineLength = geometry.lineLength
        highlightWidth = geometry.highlightWidth
        uploadPath(geometry.vertices, geometry.ranges)
        udfDirty = true
        Log.d(
            "SegmentGl",
            "subject ${bitmap.width}x${bitmap.height} verts=$pathVertexCount max=$maxLength line=$lineLength",
        )
    }

    fun resize(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        if (width == viewWidth && height == viewHeight) return
        viewWidth = width
        viewHeight = height
        pathTarget?.release()
        hBlurTarget?.release()
        vBlurTarget?.release()
        udfTargetA?.release()
        udfTargetB?.release()
        pathTarget = SegmentTarget(max(width / 2, 1), max(height / 2, 1)).also { it.create() }
        hBlurTarget = SegmentTarget(max(width / 4, 1), max(height / 4, 1)).also { it.create() }
        vBlurTarget = SegmentTarget(max(width / 4, 1), max(height / 4, 1)).also { it.create() }
        udfTargetA = SegmentTarget(width, height).also { it.create() }
        udfTargetB = SegmentTarget(width, height).also { it.create() }
        udfDirty = true
    }

    private var plainFrame = false

    // Plain frame mode: draw the image as-is with no glow, scan or outline pass.
    fun setPlainFrame(bitmap: Bitmap) {
        plainFrame = true
        frameOnly = false
        if (cropTexture != 0) {
            GLES30.glDeleteTextures(1, intArrayOf(cropTexture), 0)
            cropTexture = 0
        }
        cropTexture = loadTexture(bitmap, false)
        maxLength = 0f
        lineLength = 0f
        highlightWidth = 4f
        pathVertexCount = 0
        Log.d("SegmentGl", "plain frame ${bitmap.width}x${bitmap.height}")
    }

    fun draw(progress: Float) {
        val target = pathTarget ?: return
        val hBlur = hBlurTarget ?: return
        val vBlur = vBlurTarget ?: return
        val udfA = udfTargetA ?: return
        val udfB = udfTargetB ?: return
        if (cropTexture != 0 && plainFrame) {
            drawPlainFrame()
            return
        }
        if (cropTexture == 0 || (pathVertexCount == 0 && !frameOnly)) {
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            GLES30.glViewport(0, 0, viewWidth, viewHeight)
            GLES30.glClearColor(0f, 0f, 0f, 0f)
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
            return
        }
        if (udfDirty) {
            buildUdf(udfA, udfB)
            udfDirty = false
        }
        if (!loggedFrame) {
            loggedFrame = true
            val error = GLES30.glGetError()
            Log.d(
                "SegmentGl",
                "frame ${viewWidth}x$viewHeight crop=$cropTexture path=$pathVertexCount " +
                    "max=$maxLength line=$lineLength gl=$error",
            )
        }
        val value = progress.coerceIn(0f, 1f)
        val now = System.nanoTime()
        val deltaMillis = if (lastDrawNanos == 0L) 0f else (now - lastDrawNanos) / 1_000_000f
        lastDrawNanos = now
        if (maxLength > 0f) {
            val loopTime = maxLength / 0.5f
            val speed = 4f - 3f * value.pow(4)
            pathProgress = (pathProgress + deltaMillis * speed / loopTime) % 1f
        }
        val time = (now - startNanos) / 1_000_000_000f
        val scan = max((1f - value) * 1.6f - 0.6f, 0f)

        target.bind()
        GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glClearColor(0f, 0f, 0f, 0f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        if (frameOnly) {
            // No subject outline to draw, the glow pass below is already driven by the full frame.
        } else {
        GLES30.glUseProgram(pathProgram)
        GLES30.glUniform1f(location(pathLocations, pathProgram, "uProgress"), pathProgress)
        GLES30.glUniform1f(location(pathLocations, pathProgram, "uLineAlpha"), value)
        GLES30.glUniform1f(location(pathLocations, pathProgram, "uRegionAlpha"), 1f)
        GLES30.glUniform1f(location(pathLocations, pathProgram, "uHighlightWidth"), highlightWidth)
        GLES30.glUniform1f(location(pathLocations, pathProgram, "uLineLength"), lineLength)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, wandTexture)
        GLES30.glUniform1i(location(pathLocations, pathProgram, "uWandTex"), 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, glowTexture)
        GLES30.glUniform1i(location(pathLocations, pathProgram, "uGlowTex"), 1)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, pathBuffer)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 20, 0)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 20, 12)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, pathVertexCount)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        }

        hBlur.bind()
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        GLES30.glUseProgram(hBlurProgram)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, target.texture)
        GLES30.glUniform1i(location(hBlurLocations, hBlurProgram, "uTex"), 0)
        GLES30.glUniform1f(location(hBlurLocations, hBlurProgram, "uAspectRatio1"), 0f)
        drawQuad()

        vBlur.bind()
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        GLES30.glUseProgram(vBlurProgram)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, hBlur.texture)
        GLES30.glUniform1i(location(vBlurLocations, vBlurProgram, "uTex"), 0)
        drawQuad()

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glViewport(0, 0, viewWidth, viewHeight)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glClearColor(0f, 0f, 0f, 0f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        GLES30.glUseProgram(glowProgram)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, vBlur.texture)
        GLES30.glUniform1i(location(glowLocations, glowProgram, "uPreTex"), 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, cropTexture)
        GLES30.glUniform1i(location(glowLocations, glowProgram, "uCropTex"), 1)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, udfA.texture)
        GLES30.glUniform1i(location(glowLocations, glowProgram, "uUdfTex"), 2)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE3)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, perlinTexture)
        GLES30.glUniform1i(location(glowLocations, glowProgram, "uPerlinTex"), 3)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE4)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, particleTexture)
        GLES30.glUniform1i(location(glowLocations, glowProgram, "uParticleTex"), 4)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE5)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, particleSmallTexture)
        GLES30.glUniform1i(location(glowLocations, glowProgram, "uParticleSmallTex"), 5)
        GLES30.glUniform1f(location(glowLocations, glowProgram, "uGlowStart"), 0f)
        GLES30.glUniform1f(location(glowLocations, glowProgram, "uGlowWidth"), 0.4f)
        GLES30.glUniform1f(location(glowLocations, glowProgram, "uGlowAlpha"), value)
        GLES30.glUniform1f(location(glowLocations, glowProgram, "uParticalSmallAlpha"), 1.4f)
        GLES30.glUniform1f(location(glowLocations, glowProgram, "uAlpha"), value)
        GLES30.glUniform1f(location(glowLocations, glowProgram, "uDark"), 0.2f)
        GLES30.glUniform1f(location(glowLocations, glowProgram, "uReveal"), 1f)
        GLES30.glUniform1f(location(glowLocations, glowProgram, "uScanProgress"), scan)
        GLES30.glUniform1f(location(glowLocations, glowProgram, "uScanLuminance"), 0.35f)
        GLES30.glUniform1f(location(glowLocations, glowProgram, "uTime"), time)
        drawQuad()
    }

    private var plainProgram = 0
    private val plainLocations = HashMap<String, Int>()

    private fun ensurePlainProgram() {
        if (plainProgram != 0) return
        val program = createProgram(
            R.raw.segment_plain_vertex,
            R.raw.segment_plain_frag,
            listOf("aPosition", "aUv"),
            plainLocations,
        )
        plainLocations["uTex"] = GLES30.glGetUniformLocation(program, "uTex")
        plainProgram = program
    }

    private fun drawPlainFrame() {
        ensurePlainProgram()
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glViewport(0, 0, viewWidth, viewHeight)
        GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glClearColor(0f, 0f, 0f, 0f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        GLES30.glUseProgram(plainProgram)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, cropTexture)
        GLES30.glUniform1i(location(plainLocations, plainProgram, "uTex"), 0)
        drawQuad()
    }

    private fun buildUdf(targetA: SegmentTarget, targetB: SegmentTarget) {
        targetA.bind()
        GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glClearColor(0f, 0f, 0f, 0f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        GLES30.glUseProgram(udfMaskProgram)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, cropTexture)
        GLES30.glUniform1i(location(udfMaskLocations, udfMaskProgram, "uTex"), 0)
        drawQuad()
        GLES30.glUseProgram(udfBlurProgram)
        GLES30.glUniform1f(location(udfBlurLocations, udfBlurProgram, "uDist"), 0.01f)
        GLES30.glUniform2f(
            location(udfBlurLocations, udfBlurProgram, "uSize"),
            targetA.width / 1.5f,
            targetA.height / 1.5f,
        )
        GLES30.glUniform1i(location(udfBlurLocations, udfBlurProgram, "uTex"), 0)
        for (index in 0 until 80) {
            val source = if (index % 2 == 0) targetA else targetB
            val destination = if (index % 2 == 0) targetB else targetA
            destination.bind()
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, source.texture)
            drawQuad()
        }
        Log.d("SegmentGl", "udf done ${targetA.width}x${targetA.height}")
    }

    private fun uploadPath(vertices: FloatArray, ranges: IntArray) {
        if (pathBuffer != 0) {
            GLES30.glDeleteBuffers(1, intArrayOf(pathBuffer), 0)
        }
        pathVertexCount = vertices.size / 5
        pathRanges = ranges
        val buffers = IntArray(1)
        GLES30.glGenBuffers(1, buffers, 0)
        pathBuffer = buffers[0]
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, pathBuffer)
        val data = ByteBuffer.allocateDirect(vertices.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        data.put(vertices)
        data.position(0)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, data, GLES30.GL_STATIC_DRAW)
    }

    private fun createQuadBuffer(): Int {
        val buffers = IntArray(1)
        GLES30.glGenBuffers(1, buffers, 0)
        val quad = floatArrayOf(
            -1f, -1f, 0f, 0f, 0f,
            1f, -1f, 0f, 1f, 0f,
            1f, 1f, 0f, 1f, 1f,
            -1f, -1f, 0f, 0f, 0f,
            1f, 1f, 0f, 1f, 1f,
            -1f, 1f, 0f, 0f, 1f,
        )
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, buffers[0])
        val data = ByteBuffer.allocateDirect(quad.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        data.put(quad)
        data.position(0)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, quad.size * 4, data, GLES30.GL_STATIC_DRAW)
        return buffers[0]
    }

    private fun drawQuad() {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, quadBuffer)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 20, 0)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 20, 12)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 6)
    }

    private fun loadTexture(
        bitmap: Bitmap?,
        recycle: Boolean,
        mirror: Boolean = false,
        flip: Boolean = true,
    ): Int {
        if (bitmap == null) return 0
        val texture = IntArray(1)
        GLES30.glGenTextures(1, texture, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture[0])
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        val wrap = if (mirror) GLES30.GL_MIRRORED_REPEAT else GLES30.GL_CLAMP_TO_EDGE
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, wrap)
        val upload = if (flip) {
            val matrix = android.graphics.Matrix()
            matrix.setScale(1f, -1f)
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, false)
        } else {
            bitmap
        }
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, upload, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        if (upload !== bitmap) upload.recycle()
        if (recycle) bitmap.recycle()
        return texture[0]
    }

    private fun createProgram(
        vertexRes: Int,
        fragmentRes: Int,
        attributes: List<String>,
        locations: HashMap<String, Int>,
    ): Int {
        val vertex = compile(GLES30.GL_VERTEX_SHADER, readRaw(vertexRes))
        val fragment = compile(GLES30.GL_FRAGMENT_SHADER, readRaw(fragmentRes))
        val program = GLES30.glCreateProgram()
        GLES30.glAttachShader(program, vertex)
        GLES30.glAttachShader(program, fragment)
        attributes.forEachIndexed { index, name ->
            GLES30.glBindAttribLocation(program, index, name)
        }
        GLES30.glLinkProgram(program)
        val status = IntArray(1)
        GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES30.glGetProgramInfoLog(program)
            GLES30.glDeleteProgram(program)
            throw IllegalStateException(log)
        }
        GLES30.glDeleteShader(vertex)
        GLES30.glDeleteShader(fragment)
        locations.clear()
        return program
    }

    private fun compile(type: Int, source: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, source)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES30.glGetShaderInfoLog(shader)
            GLES30.glDeleteShader(shader)
            throw IllegalStateException(log)
        }
        return shader
    }

    private fun readRaw(id: Int): String =
        context.resources.openRawResource(id).bufferedReader().use { it.readText() }

    private fun location(cache: HashMap<String, Int>, program: Int, name: String): Int {
        cache[name]?.let { return it }
        val value = GLES30.glGetUniformLocation(program, name)
        cache[name] = value
        return value
    }

    fun release() {
        if (plainProgram != 0) {
            GLES30.glDeleteProgram(plainProgram)
            plainProgram = 0
        }
        pathTarget?.release()
        hBlurTarget?.release()
        vBlurTarget?.release()
        udfTargetA?.release()
        udfTargetB?.release()
        pathTarget = null
        hBlurTarget = null
        vBlurTarget = null
        udfTargetA = null
        udfTargetB = null
        val textures = intArrayOf(
            cropTexture,
            wandTexture,
            glowTexture,
            perlinTexture,
            particleTexture,
            particleSmallTexture,
        )
        GLES30.glDeleteTextures(textures.size, textures, 0)
        cropTexture = 0
        wandTexture = 0
        glowTexture = 0
        perlinTexture = 0
        particleTexture = 0
        particleSmallTexture = 0
        if (pathBuffer != 0) {
            GLES30.glDeleteBuffers(1, intArrayOf(pathBuffer), 0)
            pathBuffer = 0
        }
        if (quadBuffer != 0) {
            GLES30.glDeleteBuffers(1, intArrayOf(quadBuffer), 0)
            quadBuffer = 0
        }
        val programs = intArrayOf(
            glowProgram,
            pathProgram,
            hBlurProgram,
            vBlurProgram,
            udfMaskProgram,
            udfBlurProgram,
        )
        for (program in programs) {
            if (program != 0) GLES30.glDeleteProgram(program)
        }
        glowProgram = 0
        pathProgram = 0
        hBlurProgram = 0
        vBlurProgram = 0
        udfMaskProgram = 0
        udfBlurProgram = 0
        pathVertexCount = 0
        viewWidth = 0
        viewHeight = 0
        lastDrawNanos = 0L
        pathProgress = 0f
    }
}
