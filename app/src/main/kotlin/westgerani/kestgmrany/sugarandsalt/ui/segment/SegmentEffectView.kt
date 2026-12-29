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

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.Toast
import westgerani.kestgmrany.sugarandsalt.R
import kotlin.math.max
import kotlin.math.min

class SegmentEffectView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {

    private val dimView = View(context).apply {
        setBackgroundColor(Color.BLACK)
        alpha = 0f
    }
    private val glView = SegmentTextureView(context)
    private val particleView = SegmentParticleView(context)
    private var animator: ValueAnimator? = null
    private var dismissAnimator: ValueAnimator? = null

    var onDismiss: (() -> Unit)? = null

    init {
        addView(dimView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(glView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(particleView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        glView.visibility = INVISIBLE
    }

    fun showParticles() {
        dismissAnimator?.cancel()
        dismissAnimator = null
        dimView.animate().cancel()
        particleView.start()
        dimView.animate().alpha(0.15f).setDuration(320L).start()
    }

    fun hideParticles() {
        particleView.fadeOut()
    }

    // Fade the field out without leaving the dim layer behind, for failed runs.
    fun fadeOutParticles() {
        particleView.fadeOut()
        dimView.animate().cancel()
        dimView.animate().alpha(0f).setDuration(320L).start()
    }

    // Reveal without a subject outline: dim the frame and flash it back, but never run the
    // glow / scan pass that belongs to the cutout outline animation.
    fun showFrameOnly(bitmap: Bitmap) {
        dismissAnimator?.cancel()
        dismissAnimator = null
        post {
            glView.visibility = VISIBLE
            glView.submitPlainFrame(bitmap)
            glView.startRendering()
            startOutline()
        }
    }

    // Same run and reveal rhythm as showSubject(), for frames that have no subject outline:
    // the renderer draws the full frame and runs the glow pass without a path.
    fun showFrame(bitmap: Bitmap) {
        dismissAnimator?.cancel()
        dismissAnimator = null
        post {
            glView.visibility = VISIBLE
            glView.submitFrame(bitmap)
            glView.startRendering()
            startOutline()
        }
    }

    fun showSubject(bitmap: Bitmap, contours: List<FloatArray>) {
        dismissAnimator?.cancel()
        dismissAnimator = null
        post {
            val viewWidth = width.toFloat()
            val viewHeight = height.toFloat()
            if (viewWidth <= 0f || viewHeight <= 0f) return@post
            val geometry = SegmentPath.build(
                contours = contours,
                bitmapWidth = bitmap.width.toFloat(),
                bitmapHeight = bitmap.height.toFloat(),
                viewWidth = viewWidth,
                viewHeight = viewHeight,
            )
            if (geometry == null) {
                Toast.makeText(context, context.getString(R.string.segment_no_subject), Toast.LENGTH_SHORT).show()
                onDismiss?.invoke()
                return@post
            }
            glView.visibility = VISIBLE
            glView.submit(bitmap, geometry)
            glView.startRendering()
            startOutline()
        }
    }

    private fun startOutline() {
        dimView.animate().cancel()
        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1400L
            addUpdateListener {
                val progress = it.animatedValue as Float
                glView.progress = progress
                glView.alpha = if (progress > 0.05f) 1f else 0f
                val fade = (1f - progress / 0.2f).coerceAtLeast(0f)
                dimView.alpha = max(0.15f * fade, min(progress * 2f, 0.4f))
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    glView.alpha = 1f
                    dimView.alpha = 0.4f
                }
            })
            start()
        }
    }

    fun dismiss(onEnd: () -> Unit) {
        animator?.cancel()
        dismissAnimator?.cancel()
        particleView.fadeOut()
        val startDim = dimView.alpha
        val startGl = glView.alpha
        var cancelled = false
        dismissAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 520L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                val remain = 1f - (it.animatedValue as Float)
                dimView.alpha = startDim * remain
                glView.alpha = startGl * remain
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationCancel(animation: Animator) {
                    cancelled = true
                }

                override fun onAnimationEnd(animation: Animator) {
                    if (!cancelled) onEnd()
                }
            })
            start()
        }
    }

    fun release() {
        animator?.cancel()
        animator = null
        dismissAnimator?.cancel()
        dismissAnimator = null
        particleView.stop()
        glView.stopRendering()
        glView.visibility = INVISIBLE
        dimView.alpha = 0f
    }

    override fun onDetachedFromWindow() {
        release()
        super.onDetachedFromWindow()
    }
}
