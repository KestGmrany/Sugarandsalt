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
