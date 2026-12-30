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

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/*
 * Minimal processing indicator. It reuses the cutout particle layer (SegmentParticleView) with its
 * own 15% black dim, without the scan line, glow border, UDF halo and subject reveal, so upscaling
 * and cutout share one animation language while only the cutout adds the subject effects.
 *
 * The overlay is only composed while it is actually visible: the particle view fades its own
 * background and dots in via start() and out via fadeOut(), so there is no extra black layer here
 * that could accidentally cover the imported image.
 */
@Composable
fun SegmentProcessingOverlay(
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    var particleView by remember { mutableStateOf<SegmentParticleView?>(null) }

    AndroidView(
        factory = { context ->
            SegmentParticleView(context).also { particle ->
                particleView = particle
                if (active) particle.start()
            }
        },
        onRelease = { particle ->
            particle.stop()
            if (particleView === particle) particleView = null
        },
        modifier = modifier.fillMaxSize(),
    )

    LaunchedEffect(active) {
        if (active) particleView?.start() else particleView?.fadeOut()
    }

    DisposableEffect(Unit) {
        onDispose {
            particleView?.stop()
        }
    }
}
