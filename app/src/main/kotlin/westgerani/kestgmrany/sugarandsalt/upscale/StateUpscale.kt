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

import westgerani.kestgmrany.sugarandsalt.data.State
import westgerani.kestgmrany.sugarandsalt.upscale.ncnn.NcnnOptions

fun State.toUpscaleConfig(): UpscaleConfig = UpscaleConfig(
    backend = UpscaleBackend.entries.getOrElse(upscaleBackend) { UpscaleBackend.Xnnpack },
    xnnpackThreads = UpscalePresets.intAt(UpscalePresets.XnnpackThreads, upscaleXnnpackThreads, 2),
    nnapiFp16 = upscaleNnapiFp16,
    nnapiNchw = upscaleNnapiNchw,
    nnapiCpuDisabled = upscaleNnapiCpuDisabled,
    nnapiCpuOnly = upscaleNnapiCpuOnly,
    intraOpThreads = UpscalePresets.intAt(UpscalePresets.IntraOpThreads, upscaleIntraOpThreads, 2),
    interOpThreads = UpscalePresets.intAt(UpscalePresets.InterOpThreads, upscaleInterOpThreads, 1),
    graphOptLevel = UpscaleGraphOptLevel.entries.getOrElse(upscaleGraphOptLevel) {
        UpscaleGraphOptLevel.All
    },
    executionMode = UpscaleExecutionMode.entries.getOrElse(upscaleExecutionMode) {
        UpscaleExecutionMode.Sequential
    },
    cpuMemArena = upscaleCpuMemArena,
    memoryPattern = upscaleMemoryPattern,
    deterministicCompute = upscaleDeterministic,
    disablePerSessionThreads = upscaleDisablePerSessionThreads,
    denormalAsZero = upscaleDenormalAsZero,
    intraOpAllowSpinning = upscaleIntraOpSpinning,
    interOpAllowSpinning = upscaleInterOpSpinning,
    mlasBf16Gemm = upscaleMlasBf16Gemm,
    logLevel = UpscaleLogLevel.entries.getOrElse(upscaleLogLevel) { UpscaleLogLevel.Warning },
    logVerbosity = UpscalePresets.intAt(UpscalePresets.LogVerbosity, upscaleLogVerbosity, 0),
    optimizedModelCopy = upscaleOptimizedModel,
    profiling = upscaleProfiling,
    disableCpuEpFallback = upscaleDisableCpuEpFallback,
    disablePrepacking = upscaleDisablePrepacking,
    useEnvAllocators = upscaleUseEnvAllocators,
    useModelBytesDirectly = upscaleModelBytesDirectly,
    useModelBytesForInitializers = upscaleModelBytesForInitializers,
    intraOpSpinDurationUs = upscaleIntraSpinDuration,
    interOpSpinDurationUs = upscaleInterSpinDuration,
    intraOpSpinBackoffMax = upscaleIntraSpinBackoff,
    interOpSpinBackoffMax = upscaleInterSpinBackoff,
    forceSpinningStop = upscaleForceSpinningStop,
    dynamicBlockBase = upscaleDynamicBlockBase,
    geluApproximation = upscaleGeluApproximation,
    castChainElimination = upscaleCastChainElimination,
    prepackParallel = upscalePrepackParallel,
    deviceAllocatorForInitializers = upscaleDeviceAllocatorInitializers,
    quantQdqCleanup = upscaleQuantQdqCleanup,
    disableQuantQdq = upscaleDisableQuantQdq,
    disableDoubleQdqRemover = upscaleDisableDoubleQdq,
    disableQdqConstantFolding = upscaleDisableQdqConstantFolding,
    tileSize = upscaleTileSize,
    tileOverlap = upscaleTileOverlap,
)

fun State.toNcnnOptions(): NcnnOptions = NcnnOptions(
    threads = UpscalePresets.intAt(UpscalePresets.IntraOpThreads, upscaleNcnnThreads, 2),
    vulkan = upscaleVulkan,
    gpuDevice = upscaleNcnnGpuDevice,
    fp16Packed = upscaleNcnnFp16Packed,
    fp16Storage = upscaleNcnnFp16Storage,
    fp16Arithmetic = upscaleNcnnFp16Arithmetic,
    packingLayout = upscaleNcnnPackingLayout,
    bf16Storage = upscaleNcnnBf16Storage,
    bf16Packed = upscaleNcnnBf16Packed,
    int8Inference = upscaleNcnnInt8Inference,
    int8Storage = upscaleNcnnInt8Storage,
    int8Packed = upscaleNcnnInt8Packed,
    int8Arithmetic = upscaleNcnnInt8Arithmetic,
    winogradConvolution = upscaleNcnnWinograd,
    sgemmConvolution = upscaleNcnnSgemm,
    winograd23 = upscaleNcnnWinograd23,
    winograd43 = upscaleNcnnWinograd43,
    winograd63 = upscaleNcnnWinograd63,
    openmpBlocktime = UpscalePresets.intAt(UpscalePresets.OpenmpBlocktime, upscaleNcnnOpenmpBlocktime, 20),
    localPoolAllocator = upscaleNcnnLocalPoolAllocator,
    lightmode = upscaleNcnnLightmode,
    shaderLocalMemory = upscaleNcnnShaderLocalMemory,
    cooperativeMatrix = upscaleNcnnCooperativeMatrix,
    subgroupOps = upscaleNcnnSubgroupOps,
    weightsInHostMemory = upscaleNcnnWeightsInHostMemory,
    mappedModelLoading = upscaleNcnnMappedModelLoading,
    a53a55Kernel = upscaleNcnnA53A55Kernel,
    tensorStorage = upscaleNcnnTensorStorage,
    fp16Uniform = upscaleNcnnFp16Uniform,
    int8Uniform = upscaleNcnnInt8Uniform,
    int16Packed = upscaleNcnnInt16Packed,
    int16Storage = upscaleNcnnInt16Storage,
    flushDenormals = upscaleNcnnFlushDenormals.coerceIn(0, 3),
    cpuPowersave = upscaleNcnnCpuPowersave.coerceIn(0, 2),
    tileSize = upscaleNcnnTileSize,
    tileOverlap = upscaleNcnnTileOverlap,
)
