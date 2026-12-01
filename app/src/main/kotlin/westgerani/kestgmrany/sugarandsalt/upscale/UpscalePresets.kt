package westgerani.kestgmrany.sugarandsalt.upscale

object UpscalePresets {
    val XnnpackThreads = listOf(1, 2, 3, 4, 6, 8)
    val IntraOpThreads = listOf(1, 2, 3, 4, 6, 8)
    val InterOpThreads = listOf(1, 2, 3, 4)
    val TileSizes = listOf(64, 96, 128, 192, 256, 384, 512, 768, 1024)
    val TileOverlaps = listOf(0, 4, 8, 16, 32, 64)
    val OpenmpBlocktime = listOf(0, 5, 10, 20, 50)
    val LogVerbosity = listOf(0, 1, 2, 3, 4)

    fun intAt(values: List<Int>, index: Int, fallback: Int): Int = values.getOrElse(index) { fallback }
}
