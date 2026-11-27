package westgerani.kestgmrany.sugarandsalt.spatial


object SpatialInpaint {

    private const val LIB = "spatial_fill"

    const val DEFAULT_RADIUS = 1

    private val loaded: Boolean = runCatching {
        System.loadLibrary(LIB)
        true
    }.getOrDefault(false)

    val available: Boolean get() = loaded

    fun fill(
        px: IntArray,
        hole: ByteArray,
        w: Int,
        h: Int,
        radius: Int = DEFAULT_RADIUS,
        threads: Int = defaultThreads(),
    ): Long {
        if (!loaded) return -1L
        if (w <= 0 || h <= 0) return -1L
        val n = w * h
        if (px.size < n || hole.size < n) {
            return -1L
        }
        return try {
            nativeFill(px, hole, w, h, radius, threads)
        } catch (t: Throwable) {
            -1L
        }
    }

    private fun defaultThreads(): Int =
        (Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 4)

    private external fun nativeFill(
        px: IntArray,
        hole: ByteArray,
        w: Int,
        h: Int,
        radius: Int,
        threads: Int,
    ): Long
}
