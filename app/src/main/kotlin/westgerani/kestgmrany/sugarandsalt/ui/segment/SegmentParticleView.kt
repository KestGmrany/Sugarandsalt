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

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import android.view.animation.Interpolator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class SegmentParticleView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private class Bean {
        var alpha = 0f
        var targetAlpha = 0f
        var scale = 0f
        var targetScale = 0f
        var x = 0f
        var y = 0f
        var counter = 0L
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val beans = ArrayList<Bean>()
    private val random = Random(SystemClock.elapsedRealtime().toInt())
    private var pointRadius = 0f
    private var backgroundAlpha = 0f
    private var running = false
    private var animator: ValueAnimator? = null

    private class FolmeSpringInterpolator(
        private val damping: Float,
        private val response: Float,
        private val durationSeconds: Float,
    ) : Interpolator {
        override fun getInterpolation(input: Float): Float {
            val t = input * durationSeconds
            val omega = (2.0 * PI / response).toFloat()
            val value = if (damping >= 1f) {
                1f - (1f + omega * t) * exp(-omega * t)
            } else {
                val omegaD = omega * sqrt(1f - damping * damping)
                1f - exp(-damping * omega * t) *
                    (cos(omegaD * t) + damping * omega / omegaD * sin(omegaD * t))
            }
            return value.coerceIn(0f, 1f)
        }
    }

    private val springInterpolator = FolmeSpringInterpolator(0.95f, 0.35f, 0.6f)

    private val ticker = object : Runnable {
        override fun run() {
            if (!running) return
            for (bean in beans) {
                bean.counter += 10
                if (bean.counter <= 0) {
                    bean.alpha = 0f
                    continue
                }
                val cycle = (bean.counter % 1200L).toInt()
                val factor = (if (cycle < 600) cycle else 1200 - cycle).toFloat() / 600f
                bean.alpha = bean.targetAlpha * factor
                bean.scale = max(bean.targetScale * factor, 0.2f)
                if (cycle < 10) {
                    bean.x = random.nextFloat() * width
                    bean.y = random.nextFloat() * height
                    bean.targetScale = 0.2f + random.nextFloat() * 0.4f
                }
            }
            invalidate()
            postDelayed(this, 10L)
        }
    }

    init {
        pointRadius = 5.8f * resources.displayMetrics.density
        setWillNotDraw(false)
    }

    fun start() {
        if (running) return
        running = true
        reset()
        animateBackground(1f)
        ticker.run()
    }

    fun fadeOut(onEnd: (() -> Unit)? = null) {
        running = false
        removeCallbacks(ticker)
        animator?.cancel()
        animator = null
        val start = backgroundAlpha
        ValueAnimator.ofFloat(start, 0f).apply {
            duration = 600L
            interpolator = springInterpolator
            addUpdateListener {
                backgroundAlpha = it.animatedValue as Float
                invalidate()
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    onEnd?.invoke()
                }
            })
            start()
        }
    }

    fun stop() {
        running = false
        removeCallbacks(ticker)
        animator?.cancel()
        animator = null
        backgroundAlpha = 0f
        invalidate()
    }

    private fun animateBackground(target: Float) {
        animator?.cancel()
        animator = ValueAnimator.ofFloat(backgroundAlpha, target).apply {
            duration = 600L
            interpolator = springInterpolator
            addUpdateListener {
                backgroundAlpha = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun reset() {
        val screenHeight = resources.displayMetrics.heightPixels
        val perScreen = screenHeight / 3
        val target = height
        val count = ((target / perScreen.coerceAtLeast(1)) + 1) * 80
        beans.clear()
        repeat(count) {
            val bean = Bean()
            bean.targetAlpha = 0.3f + random.nextFloat() * 0.6f
            bean.alpha = 0f
            bean.counter = -(random.nextFloat() * 1400f).toLong()
            bean.scale = 0.1f
            bean.targetScale = 0.2f + random.nextFloat() * 0.4f
            bean.x = random.nextFloat() * width
            bean.y = random.nextFloat() * height
            beans.add(bean)
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (running) reset()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (backgroundAlpha <= 0.001f) return
        paint.color = Color.BLACK
        paint.alpha = (backgroundAlpha * 0.15f * 255f).toInt()
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.color = Color.WHITE
        for (bean in beans) {
            val alpha = bean.alpha * 255f * backgroundAlpha
            if (alpha < 0.5f) continue
            paint.alpha = alpha.toInt().coerceIn(0, 255)
            val radius = pointRadius * bean.scale * backgroundAlpha
            if (radius < 0.1f) continue
            canvas.drawCircle(bean.x, bean.y, radius, paint)
        }
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }
}
