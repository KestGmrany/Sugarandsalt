package westgerani.kestgmrany.sugarandsalt.ui.settings

import westgerani.kestgmrany.sugarandsalt.upscale.UpscalePresets

internal val UpscaleBackendOptions = listOf("CPU", "XNNPACK", "NNAPI")
internal val UpscaleGraphOptOptions = listOf("关闭", "基础", "扩展", "全部", "仅布局")
internal val UpscaleExecutionModeOptions = listOf("顺序", "并行")
internal val UpscaleThreadOptions = UpscalePresets.XnnpackThreads.map { "$it 线程" }
internal val UpscaleInterOpOptions = UpscalePresets.InterOpThreads.map { "$it 线程" }
internal val UpscaleTileSizeOptions = UpscalePresets.TileSizes.map { "$it px" }
internal val UpscaleTileOverlapOptions = UpscalePresets.TileOverlaps.map { "$it px" }
internal val UpscaleOpenmpOptions = UpscalePresets.OpenmpBlocktime.map { "$it ms" }
internal val UpscaleLogLevelOptions = listOf("Fatal", "Error", "Warning", "Info", "Verbose")
internal val UpscaleLogVerbosityOptions = UpscalePresets.LogVerbosity.map { "等级 $it" }
