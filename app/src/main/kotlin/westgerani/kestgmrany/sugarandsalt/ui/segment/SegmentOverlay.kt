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
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import westgerani.kestgmrany.sugarandsalt.R
import westgerani.kestgmrany.sugarandsalt.data.MattingSpec
import westgerani.kestgmrany.sugarandsalt.upscale.UpscaleConfig
import westgerani.kestgmrany.sugarandsalt.data.UpscaleModel

@Composable
fun SegmentOverlay(
    source: Bitmap,
    model: UpscaleModel?,
    config: UpscaleConfig,
    closing: Boolean,
    modifier: Modifier = Modifier,
    onResult: (Bitmap) -> Unit,
    onClosed: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val effect = remember { SegmentEffectView(context) }

    DisposableEffect(Unit) {
        effect.onDismiss = onDismiss
        onDispose { effect.release() }
    }

    LaunchedEffect(closing) {
        if (closing) {
            effect.dismiss { onClosed() }
        }
    }

    AndroidView(
        factory = { effect },
        modifier = modifier,
    )

    LaunchedEffect(source, model) {
        effect.showParticles()
        if (model == null) {
            Toast.makeText(context, resources.getString(R.string.segment_no_model), Toast.LENGTH_SHORT).show()
            delay(600L)
            effect.hideParticles()
            onDismiss()
            return@LaunchedEffect
        }
        val result = withContext(Dispatchers.Default) {
            try {
                SegmentModel(
                    modelPath = model.modelFile.absolutePath,
                    spec = model.manifest.matting ?: MattingSpec(),
                    config = config,
                    workDir = context.cacheDir,
                ).use { it.segment(source) }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Throwable) {
                Log.e("SegmentGl", "segment failed", error)
                null
            }
        }
        // A stop cancels this effect while the model is still running; never publish a result for
        // a run the user already aborted.
        if (!isActive) return@LaunchedEffect
        if (result != null) {
            effect.hideParticles()
            effect.showSubject(result.bitmap, result.contours)
            onResult(result.bitmap)
        } else {
            Toast.makeText(context, resources.getString(R.string.segment_no_subject), Toast.LENGTH_SHORT).show()
            effect.hideParticles()
            delay(300L)
            onDismiss()
        }
    }
}
