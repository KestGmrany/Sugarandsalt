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

data class NcnnOptions(
    val threads: Int = 2,
    val vulkan: Boolean = true,
    val gpuDevice: Int = -1,
    val fp16Packed: Boolean = false,
    val fp16Storage: Boolean = false,
    val fp16Arithmetic: Boolean = false,
    val packingLayout: Boolean = true,
    val bf16Storage: Boolean = false,
    val bf16Packed: Boolean = false,
    val int8Inference: Boolean = false,
    val int8Storage: Boolean = false,
    val int8Packed: Boolean = false,
    val int8Arithmetic: Boolean = false,
    val winogradConvolution: Boolean = true,
    val sgemmConvolution: Boolean = true,
    val winograd23: Boolean = true,
    val winograd43: Boolean = true,
    val winograd63: Boolean = true,
    val openmpBlocktime: Int = 20,
    val localPoolAllocator: Boolean = true,
    val lightmode: Boolean = false,
    val shaderLocalMemory: Boolean = true,
    val cooperativeMatrix: Boolean = false,
    val subgroupOps: Boolean = false,
    val weightsInHostMemory: Boolean = false,
    val mappedModelLoading: Boolean = false,
    val a53a55Kernel: Boolean = false,
    val tensorStorage: Boolean = false,
    val fp16Uniform: Boolean = false,
    val int8Uniform: Boolean = false,
    val int16Packed: Boolean = false,
    val int16Storage: Boolean = false,
    val flushDenormals: Int = 3,
    val cpuPowersave: Int = 0,
    val tileSize: Int = 256,
    val tileOverlap: Int = 16,
) {

    fun encode(): IntArray = intArrayOf(
        threads,
        bit(vulkan),
        gpuDevice,
        bit(fp16Packed),
        bit(fp16Storage),
        bit(fp16Arithmetic),
        bit(packingLayout),
        bit(bf16Storage),
        bit(bf16Packed),
        bit(int8Inference),
        bit(int8Storage),
        bit(int8Packed),
        bit(int8Arithmetic),
        bit(winogradConvolution),
        bit(sgemmConvolution),
        bit(winograd23),
        bit(winograd43),
        bit(winograd63),
        openmpBlocktime,
        bit(localPoolAllocator),
        bit(lightmode),
        bit(shaderLocalMemory),
        bit(cooperativeMatrix),
        bit(subgroupOps),
        bit(weightsInHostMemory),
        bit(mappedModelLoading),
        bit(a53a55Kernel),
        bit(tensorStorage),
        bit(fp16Uniform),
        bit(int8Uniform),
        bit(int16Packed),
        bit(int16Storage),
        flushDenormals,
    )

    private fun bit(value: Boolean): Int = if (value) 1 else 0
}
