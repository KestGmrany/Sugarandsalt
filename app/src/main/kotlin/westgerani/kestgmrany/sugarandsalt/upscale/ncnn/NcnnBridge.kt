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

package westgerani.kestgmrany.sugarandsalt.upscale.ncnn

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

    external fun cpuCoreCounts(): IntArray

    external fun setCpuPowersave(mode: Int): Int
}
