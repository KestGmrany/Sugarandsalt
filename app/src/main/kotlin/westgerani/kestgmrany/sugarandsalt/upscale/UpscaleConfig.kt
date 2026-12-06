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

package westgerani.kestgmrany.sugarandsalt.upscale

enum class UpscaleBackend {
    Cpu,
    Xnnpack,
    Nnapi,
}

enum class UpscaleGraphOptLevel {
    Disable,
    Basic,
    Extended,
    All,
    Layout,
}

enum class UpscaleExecutionMode {
    Sequential,
    Parallel,
}

enum class UpscaleLogLevel {
    Fatal,
    Error,
    Warning,
    Info,
    Verbose,
}

data class UpscaleConfig(
    val backend: UpscaleBackend = UpscaleBackend.Xnnpack,
    val xnnpackThreads: Int = 2,
    val nnapiFp16: Boolean = true,
    val nnapiNchw: Boolean = false,
    val nnapiCpuDisabled: Boolean = false,
    val nnapiCpuOnly: Boolean = false,
    val intraOpThreads: Int = 2,
    val interOpThreads: Int = 1,
    val graphOptLevel: UpscaleGraphOptLevel = UpscaleGraphOptLevel.All,
    val executionMode: UpscaleExecutionMode = UpscaleExecutionMode.Sequential,
    val cpuMemArena: Boolean = true,
    val memoryPattern: Boolean = true,
    val deterministicCompute: Boolean = false,
    val disablePerSessionThreads: Boolean = false,
    val denormalAsZero: Boolean = false,
    val intraOpAllowSpinning: Boolean = true,
    val interOpAllowSpinning: Boolean = true,
    val mlasBf16Gemm: Boolean = false,
    val logLevel: UpscaleLogLevel = UpscaleLogLevel.Warning,
    val logVerbosity: Int = 0,
    val optimizedModelCopy: Boolean = false,
    val profiling: Boolean = false,
    val disableCpuEpFallback: Boolean = false,
    val disablePrepacking: Boolean = false,
    val useEnvAllocators: Boolean = false,
    val useModelBytesDirectly: Boolean = false,
    val useModelBytesForInitializers: Boolean = false,
    val intraOpSpinDurationUs: Int = -1,
    val interOpSpinDurationUs: Int = -1,
    val intraOpSpinBackoffMax: Int = 0,
    val interOpSpinBackoffMax: Int = 0,
    val forceSpinningStop: Boolean = false,
    val dynamicBlockBase: Int = 0,
    val geluApproximation: Boolean = false,
    val castChainElimination: Boolean = false,
    val prepackParallel: Boolean = false,
    val deviceAllocatorForInitializers: Boolean = false,
    val quantQdqCleanup: Boolean = false,
    val disableQuantQdq: Boolean = false,
    val disableDoubleQdqRemover: Boolean = false,
    val disableQdqConstantFolding: Boolean = false,
    val tileSize: Int = 256,
    val tileOverlap: Int = 16,
    val scale: Int = 4,
)
