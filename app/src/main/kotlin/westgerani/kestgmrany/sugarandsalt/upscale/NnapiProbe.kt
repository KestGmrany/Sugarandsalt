package westgerani.kestgmrany.sugarandsalt.upscale

internal object NnapiProbe {

    private var cachedAccelerators: Int? = null

    init {
        runCatching { System.loadLibrary("sugarandsalt") }
    }

    external fun acceleratorCount(): Int

    fun hasAccelerator(): Boolean {
        cachedAccelerators?.let { return it > 0 }
        val count = runCatching { acceleratorCount() }.getOrDefault(0)
        cachedAccelerators = count
        return count > 0
    }
}
