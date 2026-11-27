package westgerani.kestgmrany.sugarandsalt.upscale

object UpscalePresets {
    val XnnpackThreads = listOf(1, 2, 3, 4, 6, 8)
    val IntraOpThreads = listOf(1, 2, 3, 4, 6, 8)
    val InterOpThreads = listOf(1, 2, 3, 4)
    val TileSizes = listOf(128, 192, 256, 384, 512, 64, 96, 768, 1024)
    val TileOverlaps = listOf(4, 8, 16, 32, 0, 64)
    val OpenmpBlocktime = listOf(0, 5, 10, 20, 50)
    val LogVerbosity = listOf(0, 1, 2, 3, 4)

    fun intAt(values: List<Int>, index: Int, fallback: Int): Int = values.getOrElse(index) { fallback }
}
