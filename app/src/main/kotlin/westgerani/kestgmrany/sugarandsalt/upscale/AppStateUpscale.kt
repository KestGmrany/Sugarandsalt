package westgerani.kestgmrany.sugarandsalt.upscale

import westgerani.kestgmrany.sugarandsalt.AppState

fun AppState.toUpscaleConfig(): UpscaleConfig = UpscaleConfig(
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
    tileSize = UpscalePresets.intAt(UpscalePresets.TileSizes, upscaleTileSize, 256),
    tileOverlap = UpscalePresets.intAt(UpscalePresets.TileOverlaps, upscaleTileOverlap, 16),
)

fun AppState.toNcnnOptions(): NcnnOptions = NcnnOptions(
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
    tileSize = UpscalePresets.intAt(UpscalePresets.TileSizes, upscaleNcnnTileSize, 256),
    tileOverlap = UpscalePresets.intAt(UpscalePresets.TileOverlaps, upscaleNcnnTileOverlap, 16),
)
