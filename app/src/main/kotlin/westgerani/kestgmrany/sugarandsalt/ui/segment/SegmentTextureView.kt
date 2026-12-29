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

import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.util.AttributeSet
import android.util.Log
import android.view.TextureView

class SegmentTextureView @JvmOverloads constructor(
    context: android.content.Context,
    attrs: AttributeSet? = null,
) : TextureView(context, attrs), TextureView.SurfaceTextureListener {

    @Volatile
    var progress: Float = 0f

    private var thread: RenderThread? = null
    private var pendingBitmap: Bitmap? = null
    private var pendingGeometry: SegmentPath.Geometry? = null
    private var pendingFrameOnly: Boolean = false
    private var pendingPlain: Boolean = false
    private val pendingLock = Any()

    init {
        isOpaque = false
        surfaceTextureListener = this
    }

    fun submitPlainFrame(bitmap: Bitmap) {
        synchronized(pendingLock) {
            pendingBitmap = bitmap
            pendingGeometry = null
            pendingFrameOnly = true
            pendingPlain = true
        }
        thread?.wake()
    }

    fun submitFrame(bitmap: Bitmap) {
        synchronized(pendingLock) {
            pendingBitmap = bitmap
            pendingGeometry = null
            pendingFrameOnly = true
            pendingPlain = false
        }
        thread?.wake()
    }

    fun submit(bitmap: Bitmap, geometry: SegmentPath.Geometry) {
        synchronized(pendingLock) {
            pendingFrameOnly = false
            pendingPlain = false
            pendingBitmap = bitmap
            pendingGeometry = geometry
        }
        thread?.wake()
    }

    fun startRendering() {
        thread?.wake()
    }

    fun stopRendering() {
        thread?.let { renderThread ->
            renderThread.active = false
            renderThread.wake()
            thread = null
        }
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        startThread(surface, width, height)
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        thread?.resize(width, height)
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        stopRendering()
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
    }

    override fun onDetachedFromWindow() {
        stopRendering()
        super.onDetachedFromWindow()
    }

    private fun startThread(surface: SurfaceTexture, width: Int, height: Int) {
        stopRendering()
        if (width <= 0 || height <= 0) return
        val renderThread = RenderThread(surface, width, height)
        thread = renderThread
        renderThread.start()
    }

    private inner class RenderThread(
        private val surface: SurfaceTexture,
        width: Int,
        height: Int,
    ) : Thread("SegmentGl") {

        @Volatile
        var active = true

        @Volatile
        private var surfaceWidth = width

        @Volatile
        private var surfaceHeight = height

        fun wake() {
        }

        fun resize(width: Int, height: Int) {
            surfaceWidth = width
            surfaceHeight = height
        }

        override fun run() {
            val core = SegmentEglCore()
            if (!core.init()) {
                Log.w("SegmentGl", "egl init failed")
                return
            }
            if (!core.createWindowSurface(surface, surfaceWidth, surfaceHeight)) {
                Log.w("SegmentGl", "egl surface failed")
                core.release()
                return
            }
            val renderer = SegmentRenderer(context)
            try {
                renderer.init()
            } catch (error: Throwable) {
                Log.e("SegmentGl", "renderer init failed", error)
                core.release()
                return
            }
            var appliedWidth = surfaceWidth
            var appliedHeight = surfaceHeight
            while (active) {
                var bitmap: Bitmap? = null
                var geometry: SegmentPath.Geometry? = null
                var frameOnly = false
                var plain = false
                synchronized(pendingLock) {
                    if (pendingBitmap != null) {
                        bitmap = pendingBitmap
                        geometry = pendingGeometry
                        frameOnly = pendingFrameOnly
                        plain = pendingPlain
                        pendingBitmap = null
                        pendingGeometry = null
                        pendingFrameOnly = false
                        pendingPlain = false
                    }
                }
                val readyBitmap = bitmap
                val readyGeometry = geometry
                if (readyBitmap != null && plain) {
                    runCatching { renderer.setPlainFrame(readyBitmap) }
                        .onFailure { Log.e("SegmentGl", "setPlainFrame failed", it) }
                } else if (readyBitmap != null && frameOnly) {
                    runCatching { renderer.setFrame(readyBitmap) }
                        .onFailure { Log.e("SegmentGl", "setFrame failed", it) }
                } else if (readyBitmap != null && readyGeometry != null) {
                    runCatching { renderer.setSubject(readyBitmap, readyGeometry) }
                        .onFailure { Log.e("SegmentGl", "setSubject failed", it) }
                }
                val width = surfaceWidth
                val height = surfaceHeight
                if (width <= 0 || height <= 0) {
                    try {
                        sleep(16L)
                    } catch (_: InterruptedException) {
                    }
                    continue
                }
                if (width != appliedWidth || height != appliedHeight) {
                    if (core.createWindowSurface(surface, width, height)) {
                        appliedWidth = width
                        appliedHeight = height
                    }
                }
                runCatching {
                    core.makeCurrent()
                    renderer.resize(width, height)
                    renderer.draw(progress)
                    core.setPresentationTime(System.nanoTime())
                    core.swapBuffers()
                }.onFailure { Log.e("SegmentGl", "draw failed", it) }
                try {
                    sleep(8L)
                } catch (_: InterruptedException) {
                }
            }
            runCatching { renderer.release() }.onFailure { Log.w("SegmentGl", "release failed", it) }
            core.release()
        }
    }
}
