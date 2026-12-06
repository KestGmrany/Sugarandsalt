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
    val upscaleXnnpackThreads: Int = 1,
    val upscaleNnapiFp16: Boolean = true,
    val upscaleNnapiNchw: Boolean = false,
    val upscaleIntraOpThreads: Int = 1,
    val upscaleInterOpThreads: Int = 0,
    val upscaleGraphOptLevel: Int = 3,
    val upscaleExecutionMode: Int = 0,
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
    val upscaleUseEnvAllocators: Boolean = false,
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
    val upscaleVulkan: Boolean = true,
    val upscaleNcnnThreads: Int = 1,
    val upscaleNcnnGpuDevice: Int = -1,
    val upscaleNcnnFp16Packed: Boolean = false,
    val upscaleNcnnFp16Storage: Boolean = false,
    val upscaleNcnnFp16Arithmetic: Boolean = false,
    val upscaleNcnnPackingLayout: Boolean = true,
    val upscaleNcnnBf16Storage: Boolean = false,
    val upscaleNcnnBf16Packed: Boolean = false,
    val upscaleNcnnInt8Inference: Boolean = false,
    val upscaleNcnnInt8Storage: Boolean = false,
    val upscaleNcnnInt8Packed: Boolean = false,
    val upscaleNcnnInt8Arithmetic: Boolean = false,
    val upscaleNcnnWinograd: Boolean = true,
    val upscaleNcnnSgemm: Boolean = true,
    val upscaleNcnnWinograd23: Boolean = true,
    val upscaleNcnnWinograd43: Boolean = true,
    val upscaleNcnnWinograd63: Boolean = true,
    val upscaleNcnnOpenmpBlocktime: Int = 3,
    val upscaleNcnnLocalPoolAllocator: Boolean = true,
    val upscaleNcnnLightmode: Boolean = false,
    val upscaleNcnnShaderLocalMemory: Boolean = true,
    val upscaleNcnnCooperativeMatrix: Boolean = false,
    val upscaleNcnnSubgroupOps: Boolean = false,
    val upscaleNcnnWeightsInHostMemory: Boolean = false,
    val upscaleNcnnMappedModelLoading: Boolean = false,
    val upscaleNcnnA53A55Kernel: Boolean = false,
    val upscaleNcnnTensorStorage: Boolean = false,
    val upscaleNcnnFp16Uniform: Boolean = false,
    val upscaleNcnnInt8Uniform: Boolean = false,
    val upscaleNcnnInt16Packed: Boolean = false,
    val upscaleNcnnInt16Storage: Boolean = false,
    val upscaleNcnnFlushDenormals: Int = 3,
    val upscaleNcnnCpuPowersave: Int = 0,
    val upscaleNcnnTileSize: Int = 256,
    val upscaleNcnnTileOverlap: Int = 16,
    val navTransitionStyle: Int = 0,

    val outputFormat: Int = 0,
    val outputQuality: Int = 95,
    val followSourceFormat: Boolean = false,
    val mattingAutoCrop: Boolean = true,

    val blurEnabled: Boolean = false,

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
            upscaleNcnnTileSize = state.upscaleNcnnTileSize.takeIf { it in UpscalePresets.TileSizes } ?: DefaultTileSize,
            upscaleNcnnTileOverlap = state.upscaleNcnnTileOverlap
                .takeIf { it in UpscalePresets.TileOverlaps } ?: DefaultTileOverlap,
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
