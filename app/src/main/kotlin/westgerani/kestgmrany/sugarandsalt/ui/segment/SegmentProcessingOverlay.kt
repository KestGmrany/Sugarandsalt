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

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.viewinterop.AndroidView

/*
 * Minimal processing indicator. It is the particle layer of the cutout overlay without the scan
 * line, the glow border, the UDF halo and the subject reveal, so upscaling and cutout share one
 * animation language while only the cutout adds the subject effects.
 */
private const val ProcessingFadeInMillis = 320
private const val ProcessingFadeOutMillis = 260
private const val ProcessingDimAlpha = 0.15f

@Composable
fun SegmentProcessingOverlay(
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val dim = remember { Animatable(0f) }
    var particleView by remember { mutableStateOf<SegmentParticleView?>(null) }
    val activeState = rememberUpdatedState(active)

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .graphicsLayer { alpha = dim.value * ProcessingDimAlpha },
        )
        AndroidView(
            factory = { context ->
                SegmentParticleView(context).also { particle ->
                    particleView = particle
                    if (activeState.value) particle.start()
                }
            },
            onRelease = { particle ->
                particle.stop()
                if (particleView === particle) particleView = null
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = dim.value },
        )
    }

    LaunchedEffect(active) {
        if (active) particleView?.start() else particleView?.fadeOut()
        if (active) {
            dim.animateTo(1f, tween(ProcessingFadeInMillis, easing = LinearEasing))
        } else {
            dim.animateTo(0f, tween(ProcessingFadeOutMillis, easing = LinearEasing))
        }
    }
}
