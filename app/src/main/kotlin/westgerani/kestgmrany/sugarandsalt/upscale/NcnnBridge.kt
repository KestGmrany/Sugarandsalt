package westgerani.kestgmrany.sugarandsalt.upscale

internal object NcnnBridge {

    init {
        System.loadLibrary("sugarandsalt")
    }

    external fun create(
        paramPath: String,
        weightsPath: String,
        options: IntArray,
    ): Long

    external fun upscale(
        handle: Long,
        input: FloatArray,
        width: Int,
        height: Int,
    ): FloatArray?

    external fun release(handle: Long)

    external fun gpuCount(): Int

    external fun gpuName(index: Int): String

    external fun gpuFeatures(index: Int): BooleanArray

    external fun gpuInfo(index: Int): IntArray

    external fun cpuCoreCounts(): IntArray

    external fun cpuCaches(): IntArray

    external fun setCpuPowersave(mode: Int): Int
}
