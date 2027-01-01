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

package westgerani.kestgmrany.sugarandsalt.data

import android.content.Context
import androidx.compose.runtime.Stable
import kotlinx.serialization.json.Json
import westgerani.kestgmrany.sugarandsalt.upscale.UpscalePresets

@Stable
@kotlinx.serialization.Serializable
data class State(

    val colorMode: Int = 0,


    val upscaleBackend: Int = 1,
    val upscaleXnnpackThreads: Int = 5,
    val upscaleNnapiFp16: Boolean = true,
    val upscaleNnapiNchw: Boolean = false,
    val upscaleIntraOpThreads: Int = 3,
    val upscaleInterOpThreads: Int = 3,
    val upscaleGraphOptLevel: Int = 3,
    val upscaleExecutionMode: Int = 1,
    val upscaleCpuMemArena: Boolean = true,
    val upscaleMemoryPattern: Boolean = true,
    val upscaleDeterministic: Boolean = false,
    val upscaleTileSize: Int = 256,
    val upscaleTileOverlap: Int = 16,
    val upscaleNnapiCpuDisabled: Boolean = false,
    val upscaleNnapiCpuOnly: Boolean = false,
    val upscaleDisablePerSessionThreads: Boolean = false,
    val upscaleDenormalAsZero: Boolean = false,
    val upscaleIntraOpSpinning: Boolean = true,
    val upscaleInterOpSpinning: Boolean = true,
    val upscaleMlasBf16Gemm: Boolean = false,
    val upscaleLogLevel: Int = 2,
    val upscaleLogVerbosity: Int = 0,
    val upscaleOptimizedModel: Boolean = false,
    val upscaleProfiling: Boolean = false,
    val upscaleDisableCpuEpFallback: Boolean = false,
    val upscaleDisablePrepacking: Boolean = false,
    val upscaleModelBytesDirectly: Boolean = false,
    val upscaleModelBytesForInitializers: Boolean = false,
    val upscaleIntraSpinDuration: Int = -1,
    val upscaleInterSpinDuration: Int = -1,
    val upscaleIntraSpinBackoff: Int = 0,
    val upscaleInterSpinBackoff: Int = 0,
    val upscaleForceSpinningStop: Boolean = false,
    val upscaleDynamicBlockBase: Int = 0,
    val upscaleGeluApproximation: Boolean = false,
    val upscaleCastChainElimination: Boolean = false,
    val upscalePrepackParallel: Boolean = false,
    val upscaleDeviceAllocatorInitializers: Boolean = false,
    val upscaleQuantQdqCleanup: Boolean = false,
    val upscaleDisableQuantQdq: Boolean = false,
    val upscaleDisableDoubleQdq: Boolean = false,
    val upscaleDisableQdqConstantFolding: Boolean = false,

    val outputFormat: Int = 0,
    val outputQuality: Int = 95,
    val followSourceFormat: Boolean = false,
    val mattingAutoCrop: Boolean = true,

    val blurEnabled: Boolean = true,

    val acceptedTerms: Boolean = false,

    /** Release version the user asked not to be prompted about again. */
    val ignoredUpdateVersion: String = "",

    /** Version the "not now" counter below refers to. */
    val updateOfferedVersion: String = "",

    /** How many times "not now" was tapped for [updateOfferedVersion]. */
    val updateDismissCount: Int = 0,

    val language: Int = 0,
)

object StateStore {

    private const val PREFS_NAME = "app_state"
    private const val KEY_STATE = "state"
    private const val DefaultTileSize = 256
    private const val DefaultTileOverlap = 16

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    fun load(context: Context): State {
        val text = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_STATE, null)
            ?: return State()
        val state = runCatching {
            json.decodeFromString(State.serializer(), text)
        }.getOrDefault(State())
        // Guard against stale or hand-edited preferences: anything outside the supported
        // ranges is folded back to a known good value instead of crashing downstream.
        return state.copy(
            colorMode = state.colorMode % 3,
            upscaleTileSize = state.upscaleTileSize.takeIf { it in UpscalePresets.TileSizes } ?: DefaultTileSize,
            upscaleTileOverlap = state.upscaleTileOverlap.takeIf { it in UpscalePresets.TileOverlaps } ?: DefaultTileOverlap,
        )
    }

    fun save(context: Context, state: State) {
        try {
            val text = json.encodeToString(State.serializer(), state)
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_STATE, text)
                .apply()
        } catch (_: Throwable) {
        }
    }
}
