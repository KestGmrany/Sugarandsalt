package westgerani.kestgmrany.sugarandsalt.ui.background

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.view.Surface
import android.view.TextureView
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import org.json.JSONObject
import westgerani.kestgmrany.sugarandsalt.spatial.SpatialCrop
import westgerani.kestgmrany.sugarandsalt.spatial.SpatialDepth
import westgerani.kestgmrany.sugarandsalt.spatial.SpatialGlCore
import westgerani.kestgmrany.sugarandsalt.spatial.SpatialLayers
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.abs


@Composable
fun SpatialBackground(
    dir: File?,
    panScale: Float = 1f,
    spatial: Boolean = true,
    modifier: Modifier = Modifier,
) {
    if (dir == null) return
    val source = File(dir, "source")
    if (source.isFile) {
        AsyncImage(
            model = source,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
    if (!spatial) return
    AndroidView(
        modifier = modifier,
        factory = { context -> SpatialTextureView(context) },
        update = { view ->
            view.setPanScale(panScale)
            view.setContent(dir)
        },
    )
}

private class SpatialTextureView(context: Context) : TextureView(context), TextureView.SurfaceTextureListener {

    private val thread = HandlerThread("he-spatial-bg").apply { start() }
    private var gl: Handler? = Handler(thread.looper)

    private var eglDisplay: EGLDisplay? = null
    private var eglContext: EGLContext? = null
    private var eglConfig: EGLConfig? = null
    private var eglSurface: EGLSurface? = null
    private var windowSurface: Surface? = null

    private var program = 0
    private var aPos = 0
    private var uTex = 0
    private var uDepth = 0
    private var uK = 0
    private var uSpan = 0
    private var uShift = 0
    private var uOpaque = 0
    private var uUseDepth = 0
    private var uRigidK = 0
    private var uDepthCh = 0
    private var uDkTh = 0
    private var uDim = 0
    private var uUvScale = 0
    private var uUvOffset = 0
    private var cropScale = 1f
    private var cropOffX = 0f
    private var cropOffY = 0f
    private var loadedCropStamp = Long.MIN_VALUE
    private var quad: FloatBuffer? = null

    private var textures = IntArray(0)
    private var depthTex = 0
    private var layerCount = 0
    private var layerW = 0
    private var layerH = 0
    private var bodyK = 0.35f
    private var isPremultiplied = true
    private var loadedKey: String? = null
    private var loadedStamp = 0L

    private var screenW = 0
    private var screenH = 0
    private var surfaceReady = false
    private var visible = false
    private var destroyed = false

    private var yaw = 0f
    private var pitch = 0f
    private var rateYaw = 0f
    private var ratePitch = 0f
    private var homing = false
    private var homeStartAt = 0L
    private var homeStartYaw = 0f
    private var homeStartPitch = 0f
    private var lastAt = 0L
    private var stopSince = 0L
    private var lastDrawAt = 0L
    private var lastDrawnYaw = 0f
    private var lastDrawnPitch = 0f
    private var hasDrawn = false

    private var sm: SensorManager? = null
    private var gyroListener: SensorEventListener? = null

    @Volatile private var dirPath = ""

    init {
        isOpaque = false
        surfaceTextureListener = this
    }

    fun setPanScale(value: Float) = Unit

    fun setContent(dir: File) {
        dirPath = dir.absolutePath
        val h = gl ?: return
        h.post { runCatching { ensureContent(force = false) } }
    }

    override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
        updateVisible()
        val h = gl ?: return
        h.post {
            runCatching {
                ensureEgl(st, width, height)
                screenW = width
                screenH = height
                ensureContent(force = false)
                surfaceReady = true
                if (visible) drawFrame()
            }
        }
    }

    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
        val h = gl ?: return
        h.post {
            runCatching {
                if (!surfaceReady) {
                    screenW = width
                    screenH = height
                    return@runCatching
                }
                ensureEgl(st, width, height)
                screenW = width
                screenH = height
                if (visible) drawFrame()
            }
        }
    }

    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
        val h = gl ?: return true
        val latch = CountDownLatch(1)
        h.post {
            surfaceReady = false
            runCatching {
                eglDisplay?.let { d ->
                    EGL14.eglMakeCurrent(
                        d, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT,
                    )
                    eglSurface?.let { s ->
                        if (s != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(d, s)
                    }
                }
                eglSurface = null
                windowSurface?.release()
                windowSurface = null
            }
            latch.countDown()
        }
        runCatching { latch.await(500, TimeUnit.MILLISECONDS) }
        return true
    }

    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateVisible()
    }

    override fun onDetachedFromWindow() {
        destroyed = true
        visible = false
        unregisterSensor()
        val h = gl
        h?.post { runCatching { releaseGl() } }
        gl = null
        runCatching { thread.quitSafely() }
        super.onDetachedFromWindow()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        updateVisible()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        updateVisible()
    }

    private fun updateVisible() {
        val v = isShown
        if (v == visible) return
        visible = v
        if (v) {
            val h = gl ?: return
            h.post {
                runCatching {
                    ensureContent(force = false)
                    resetAttitudeIfNeeded()
                    if (surfaceReady) {
                        if (layerCount == 0) drawEmpty() else drawFrame()
                    }
                }
            }
            registerSensor()
        } else {
            unregisterSensor()
        }
    }

    private fun registerSensor() {
        if (gyroListener != null) return
        runCatching {
            val mgr = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val gyro = mgr.getDefaultSensor(Sensor.TYPE_GYROSCOPE) ?: return
            val l = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    onGyro(event.values[0], event.values[1])
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            mgr.registerListener(l, gyro, SensorManager.SENSOR_DELAY_GAME)
            sm = mgr
            gyroListener = l
        }
    }

    private fun unregisterSensor() {
        runCatching { gyroListener?.let { sm?.unregisterListener(it) } }
        gyroListener = null
        sm = null
        lastAt = 0L
    }

    private fun onGyro(gyroX: Float, gyroY: Float) {
        if (!visible || destroyed) return
        val now = SystemClock.elapsedRealtime()
        val dt = if (lastAt == 0L) 20f else (now - lastAt).coerceIn(5L, 200L).toFloat()
        lastAt = now
        val a = dt / (dt + SpatialGlCore.GYRO_TAU_MS)
        rateYaw += (gyroY - rateYaw) * a
        ratePitch += (gyroX - ratePitch) * a
        val moving = abs(rateYaw) > SpatialGlCore.MOVE_EPS ||
            abs(ratePitch) > SpatialGlCore.MOVE_EPS

        if (homing) {
            if (moving) {
                homing = false
                stopSince = 0L
            } else {
                val t = ((now - homeStartAt) / SpatialGlCore.HOME_DURATION_MS).coerceIn(0f, 1f)
                val u = 1f - t
                val u2 = u * u
                val eased = 1f - u2 * u2
                yaw = homeStartYaw * (1f - eased)
                pitch = homeStartPitch * (1f - eased)
                if (t >= 1f) {
                    yaw = 0f
                    pitch = 0f
                    homing = false
                }
                requestDraw()
                return
            }
        }

        if (moving) {
            stopSince = 0L
            yaw = (yaw - rateYaw * (dt / 1000f))
                .coerceIn(-SpatialGlCore.FULL_SCALE_RAD, SpatialGlCore.FULL_SCALE_RAD)
            pitch = (pitch + ratePitch * (dt / 1000f))
                .coerceIn(-SpatialGlCore.FULL_SCALE_RAD, SpatialGlCore.FULL_SCALE_RAD)
            if (abs(yaw) >= SpatialGlCore.FULL_SCALE_RAD * 0.98f ||
                abs(pitch) >= SpatialGlCore.FULL_SCALE_RAD * 0.98f
            ) {
                startHoming(now)
            }
        } else {
            if (stopSince == 0L) stopSince = now
            if (now - stopSince >= SpatialGlCore.STOP_HOLD_MS && (yaw != 0f || pitch != 0f)) {
                startHoming(now)
            }
        }
        requestDraw()
    }

    private fun startHoming(now: Long) {
        homing = true
        homeStartAt = now
        homeStartYaw = yaw
        homeStartPitch = pitch
    }

    private fun resetAttitudeIfNeeded() {
        if (yaw != 0f || pitch != 0f) startHoming(SystemClock.elapsedRealtime())
    }

    private fun requestDraw(force: Boolean = false) {
        if (!visible || !surfaceReady || destroyed) return
        val now = SystemClock.elapsedRealtime()
        if (!force) {
            if (hasDrawn &&
                abs(yaw - lastDrawnYaw) < SpatialGlCore.DRAW_EPS &&
                abs(pitch - lastDrawnPitch) < SpatialGlCore.DRAW_EPS
            ) {
                return
            }
            if (now - lastDrawAt < 16) return
        }
        lastDrawAt = now
        lastDrawnYaw = yaw
        lastDrawnPitch = pitch
        hasDrawn = true
        val h = gl ?: return
        h.post { runCatching { drawFrame() } }
    }

    private fun ensureEgl(st: SurfaceTexture, w: Int, h: Int) {
        if (eglDisplay == null) {
            val d = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            check(d != EGL14.EGL_NO_DISPLAY) { "eglGetDisplay 失败" }
            val ver = IntArray(2)
            check(EGL14.eglInitialize(d, ver, 0, ver, 1)) { "eglInitialize 失败" }
            eglDisplay = d
            val attrs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_NONE,
            )
            val cfgs = arrayOfNulls<EGLConfig>(1)
            val n = IntArray(1)
            check(EGL14.eglChooseConfig(d, attrs, 0, cfgs, 0, 1, n, 0) && n[0] > 0) {
                "eglChooseConfig 失败"
            }
            eglConfig = cfgs[0]
            val ctxAttrs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            val c = EGL14.eglCreateContext(d, eglConfig, EGL14.EGL_NO_CONTEXT, ctxAttrs, 0)
            check(c != null && c != EGL14.EGL_NO_CONTEXT) { "eglCreateContext 失败" }
            eglContext = c
        }
        val d = eglDisplay ?: return
        eglSurface?.let { old ->
            if (old != EGL14.EGL_NO_SURFACE) {
                EGL14.eglMakeCurrent(d, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                EGL14.eglDestroySurface(d, old)
            }
        }
        st.setDefaultBufferSize(w, h)
        windowSurface?.release()
        val ws = Surface(st)
        windowSurface = ws
        val s = EGL14.eglCreateWindowSurface(d, eglConfig, ws, intArrayOf(EGL14.EGL_NONE), 0)
        check(s != null && s != EGL14.EGL_NO_SURFACE) { "eglCreateWindowSurface 失败" }
        eglSurface = s
        check(EGL14.eglMakeCurrent(d, s, s, eglContext)) { "eglMakeCurrent 失败" }
        if (program == 0) buildProgram()
    }

    private fun buildProgram() {
        val vs = compile(GLES20.GL_VERTEX_SHADER, SpatialGlCore.VERT)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, SpatialGlCore.FRAG)
        val p = GLES20.glCreateProgram()
        GLES20.glAttachShader(p, vs)
        GLES20.glAttachShader(p, fs)
        GLES20.glLinkProgram(p)
        val st = IntArray(1)
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, st, 0)
        check(st[0] == GLES20.GL_TRUE) { "link 失败：${GLES20.glGetProgramInfoLog(p)}" }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        program = p
        aPos = GLES20.glGetAttribLocation(p, "aPos")
        uTex = GLES20.glGetUniformLocation(p, "uTex")
        uDepth = GLES20.glGetUniformLocation(p, "uDepth")
        uK = GLES20.glGetUniformLocation(p, "uK")
        uSpan = GLES20.glGetUniformLocation(p, "uSpan")
        uShift = GLES20.glGetUniformLocation(p, "uShift")
        uOpaque = GLES20.glGetUniformLocation(p, "uOpaque")
        uUseDepth = GLES20.glGetUniformLocation(p, "uUseDepth")
        uRigidK = GLES20.glGetUniformLocation(p, "uRigidK")
        uDepthCh = GLES20.glGetUniformLocation(p, "uDepthCh")
        uDkTh = GLES20.glGetUniformLocation(p, "uDkTh")
        uDim = GLES20.glGetUniformLocation(p, "uDim")
        uUvScale = GLES20.glGetUniformLocation(p, "uUvScale")
        uUvOffset = GLES20.glGetUniformLocation(p, "uUvOffset")
        val verts = floatArrayOf(
            -1f, -1f, 0f, 1f,
            1f, -1f, 1f, 1f,
            -1f, 1f, 0f, 0f,
            1f, 1f, 1f, 0f,
        )
        quad = ByteBuffer.allocateDirect(verts.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply { put(verts); position(0) }
    }

    private fun compile(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        val ok = IntArray(1)
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
        check(ok[0] == GLES20.GL_TRUE) { "shader 编译失败：${GLES20.glGetShaderInfoLog(s)}" }
        return s
    }

    private fun releaseGl() {
        runCatching {
            eglDisplay?.let { d ->
                EGL14.eglMakeCurrent(d, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                eglSurface?.let { if (it != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(d, it) }
                eglContext?.let { if (it != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(d, it) }
                EGL14.eglTerminate(d)
            }
        }
        eglSurface = null
        eglContext = null
        eglDisplay = null
        program = 0
        windowSurface?.release()
        windowSurface = null
        textures.forEach { runCatching { GLES20.glDeleteTextures(1, intArrayOf(it), 0) } }
        textures = IntArray(0)
        if (depthTex != 0) {
            runCatching { GLES20.glDeleteTextures(1, intArrayOf(depthTex), 0) }
            depthTex = 0
        }
        layerCount = 0
    }

    private fun ensureContent(force: Boolean) {
        if (program == 0) return
        val path = dirPath
        if (path.isEmpty()) return
        val ctx = context.applicationContext
        val key = File(path).name
        if (key.isEmpty()) return
        val dir = File(SpatialDepth.cacheRoot(ctx), key)
        val stamp = File(SpatialLayers.layersDir(dir), "meta.json").lastModified()
        val cropStamp = SpatialCrop.fileOf(ctx, key).lastModified()
        if (!force && key == loadedKey && stamp == loadedStamp &&
            cropStamp == loadedCropStamp
        ) {
            return
        }
        val cropUpdated = cropStamp != loadedCropStamp
        if (cropUpdated) {
            val crop = SpatialCrop.read(ctx, key)
            cropScale = SpatialCrop.scaleOf(crop)
            cropOffX = SpatialCrop.offsetXOf(crop)
            cropOffY = SpatialCrop.offsetYOf(crop)
            loadedCropStamp = cropStamp
        }
        if (!force && key == loadedKey && stamp == loadedStamp) return
        if (!SpatialLayers.hasLayers(dir)) {
            dropTextures()
            loadedKey = key
            loadedStamp = stamp
            drawEmpty()
            return
        }
        loadLayers(dir, key)
        loadedKey = key
        loadedStamp = stamp
        if (surfaceReady && visible) drawFrame()
    }

    private fun loadLayers(dir: File, key: String) {
        val layersDir = SpatialLayers.layersDir(dir)
        dropTextures()
        runCatching {
            val meta = File(layersDir, "meta.json")
            var count = SpatialGlCore.MAX_LAYERS
            if (meta.isFile) {
                val j = JSONObject(meta.readText())
                count = j.optInt("layers", SpatialGlCore.MAX_LAYERS)
                    .coerceIn(1, SpatialGlCore.MAX_LAYERS)
                bodyK = j.optDouble("bodyK", 0.35).toFloat().coerceIn(0f, 1f)
            }
            val tex = IntArray(count)
            var loaded = 0
            for (i in 0 until count) {
                val f = File(layersDir, "layer$i.png")
                if (!f.isFile) break
                val bmp = BitmapFactory.decodeFile(f.absolutePath) ?: break
                if (i == 0) {
                    layerW = bmp.width
                    layerH = bmp.height
                    isPremultiplied = bmp.isPremultiplied
                }
                tex[i] = uploadTexture(bmp)
                bmp.recycle()
                loaded++
            }
            check(loaded > 0) { "一张层图都没读到" }
            textures = if (loaded == count) tex else tex.copyOf(loaded)
            layerCount = loaded
            val d = File(layersDir, "depth.png")
            depthTex = if (d.isFile) {
                val opt = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeFile(d.absolutePath, opt)?.let { b ->
                    val t = uploadDepth(b); b.recycle(); t
                } ?: 0
            } else 0
        }
    }

    private fun dropTextures() {
        textures.forEach { runCatching { GLES20.glDeleteTextures(1, intArrayOf(it), 0) } }
        textures = IntArray(0)
        if (depthTex != 0) {
            runCatching { GLES20.glDeleteTextures(1, intArrayOf(depthTex), 0) }
            depthTex = 0
        }
        layerCount = 0
    }

    private fun uploadTexture(bmp: Bitmap): Int {
        val t = IntArray(1)
        GLES20.glGenTextures(1, t, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        return t[0]
    }

    private fun uploadDepth(bmp: Bitmap): Int {
        val w = bmp.width
        val h = bmp.height
        val argb = IntArray(w * h)
        bmp.getPixels(argb, 0, w, 0, 0, w, h)
        val lum = ByteBuffer.allocateDirect(w * h * 2).order(ByteOrder.nativeOrder())
        for (p in argb) {
            lum.put(((p shr 16) and 0xFF).toByte())
            lum.put(((p shr 8) and 0xFF).toByte())
        }
        lum.position(0)
        val t = IntArray(1)
        GLES20.glGenTextures(1, t, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
        GLES20.glTexImage2D(
            GLES20.GL_TEXTURE_2D, 0, GLES20.GL_LUMINANCE_ALPHA, w, h, 0,
            GLES20.GL_LUMINANCE_ALPHA, GLES20.GL_UNSIGNED_BYTE, lum,
        )
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 4)
        return t[0]
    }

    private fun drawFrame() {
        if (!visible || !surfaceReady || destroyed) return
        if (program == 0 || screenW <= 0 || screenH <= 0 || layerCount == 0) return
        val d = eglDisplay ?: return
        val s = eglSurface ?: return
        if (!EGL14.eglMakeCurrent(d, s, s, eglContext)) return
        drawScene()
        EGL14.eglSwapBuffers(d, s)
    }

    private fun drawEmpty() {
        if (!visible || !surfaceReady || destroyed) return
        if (screenW <= 0 || screenH <= 0) return
        val d = eglDisplay ?: return
        val s = eglSurface ?: return
        if (!EGL14.eglMakeCurrent(d, s, s, eglContext)) return
        GLES20.glViewport(0, 0, screenW, screenH)
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        EGL14.eglSwapBuffers(d, s)
    }

    private fun drawScene() {
        GLES20.glViewport(0, 0, screenW, screenH)
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glEnable(GLES20.GL_BLEND)
        val rgbSrc = if (isPremultiplied) GLES20.GL_ONE else GLES20.GL_SRC_ALPHA
        GLES20.glBlendFuncSeparate(
            rgbSrc, GLES20.GL_ONE_MINUS_SRC_ALPHA,
            GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA,
        )
        GLES20.glUseProgram(program)
        GLES20.glEnableVertexAttribArray(aPos)
        quad?.position(0)
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 16, quad)
        GLES20.glUniform1i(uTex, 0)
        GLES20.glUniform1i(uDepth, 1)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)

        val g = SpatialGlCore.geometry(screenW, screenH, layerW, layerH)
        GLES20.glUniform2f(uK, g.kx, g.ky)
        GLES20.glUniform2f(uSpan, g.spanX, g.spanY)
        GLES20.glUniform2f(uUvScale, cropScale, cropScale)
        GLES20.glUniform2f(uUvOffset, cropOffX, cropOffY)

        val nx = (yaw / SpatialGlCore.FULL_SCALE_RAD).coerceIn(-1f, 1f)
        val np = (pitch / SpatialGlCore.FULL_SCALE_RAD).coerceIn(-1f, 1f)

        val hasDepth = depthTex != 0
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, depthTex)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1f(uDkTh, SpatialGlCore.DK_TH)
        GLES20.glUniform1f(uDim, 1f)

        for (i in 0 until layerCount) {
            GLES20.glUniform2f(
                uShift,
                nx * SpatialGlCore.PAN_RAD / g.spanX,
                np * SpatialGlCore.PAN_RAD / g.spanY,
            )
            if (hasDepth) {
                GLES20.glUniform1f(uUseDepth, 1f)
                GLES20.glUniform1f(uDepthCh, if (i == 0) 0f else 1f)
                GLES20.glUniform1f(uRigidK, 1f)
            } else {
                GLES20.glUniform1f(uUseDepth, 0f)
                GLES20.glUniform1f(uDepthCh, 0f)
                GLES20.glUniform1f(uRigidK, if (i == 0) 1f else bodyK)
            }
            GLES20.glUniform1f(uOpaque, if (i == 0) 1f else 0f)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures[i])
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisable(GLES20.GL_BLEND)
    }
}
