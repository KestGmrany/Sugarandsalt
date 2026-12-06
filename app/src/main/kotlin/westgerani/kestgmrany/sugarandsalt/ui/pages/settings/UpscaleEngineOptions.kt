package westgerani.kestgmrany.sugarandsalt.ui.pages.settings

import westgerani.kestgmrany.sugarandsalt.R
import westgerani.kestgmrany.sugarandsalt.upscale.UpscalePresets

internal val UpscaleBackendOptions = listOf("CPU", "XNNPACK", "NNAPI")
internal val UpscaleGraphOptOptions = listOf(
    R.string.graph_opt_disable,
    R.string.graph_opt_basic,
    R.string.graph_opt_extended,
    R.string.graph_opt_all,
    R.string.graph_opt_layout,
)
internal val UpscaleExecutionModeOptions = listOf(
    R.string.execution_sequential,
    R.string.execution_parallel,
)
internal val UpscaleLogLevelOptions = listOf("Fatal", "Error", "Warning", "Info", "Verbose")
internal val UpscaleLogVerbosityOptions = (0..4).map { it.toString() }
internal val UpscaleThreadValues = UpscalePresets.XnnpackThreads
internal val UpscaleInterOpValues = UpscalePresets.InterOpThreads
internal val UpscaleTileValues = UpscalePresets.TileSizes
internal val UpscaleTileOverlapValues = UpscalePresets.TileOverlaps
internal val UpscaleTileSizeOptions = UpscalePresets.TileSizes.map { "$it px" }
internal val UpscaleTileOverlapOptions = UpscalePresets.TileOverlaps.map { "$it px" }
internal val UpscaleOpenmpOptions = UpscalePresets.OpenmpBlocktime.map { "$it ms" }
internal val UpscaleSpinDurationValues = listOf(-1, 0, 200, 500, 1000, 2000, 5000)
internal val UpscaleSpinBackoffValues = listOf(0, 1, 2, 4, 8, 16, 32, 64)
internal val UpscaleDynamicBlockValues = listOf(0, 1, 2, 4, 8, 16)
