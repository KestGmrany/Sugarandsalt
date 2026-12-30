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

package westgerani.kestgmrany.sugarandsalt.upscale.onnx

import ai.onnxruntime.OrtLoggingLevel
import ai.onnxruntime.OrtSession
import ai.onnxruntime.providers.NNAPIFlags
import java.io.File
import java.util.EnumSet
import westgerani.kestgmrany.sugarandsalt.upscale.UpscaleBackend
import westgerani.kestgmrany.sugarandsalt.upscale.UpscaleConfig
import westgerani.kestgmrany.sugarandsalt.upscale.UpscaleExecutionMode
import westgerani.kestgmrany.sugarandsalt.upscale.UpscaleGraphOptLevel
import westgerani.kestgmrany.sugarandsalt.upscale.UpscaleLogLevel

internal fun buildOnnxSessionOptions(
    config: UpscaleConfig,
    modelPath: String,
    workDir: File?,
    backend: UpscaleBackend = config.backend,
): OrtSession.SessionOptions = OrtSession.SessionOptions().apply {
    setOptimizationLevel(
        when (config.graphOptLevel) {
            UpscaleGraphOptLevel.Disable -> OrtSession.SessionOptions.OptLevel.NO_OPT
            UpscaleGraphOptLevel.Basic -> OrtSession.SessionOptions.OptLevel.BASIC_OPT
            UpscaleGraphOptLevel.Extended -> OrtSession.SessionOptions.OptLevel.EXTENDED_OPT
            UpscaleGraphOptLevel.All -> OrtSession.SessionOptions.OptLevel.ALL_OPT
            UpscaleGraphOptLevel.Layout -> OrtSession.SessionOptions.OptLevel.LAYOUT_OPT
        },
    )
    setExecutionMode(
        when (config.executionMode) {
            UpscaleExecutionMode.Sequential -> OrtSession.SessionOptions.ExecutionMode.SEQUENTIAL
            UpscaleExecutionMode.Parallel -> OrtSession.SessionOptions.ExecutionMode.PARALLEL
        },
    )
    // XNNPACK runs its own pthread thread pool; ORT's intra-op pool spinning on top of it makes
    // the two fight for the same cores (ORT warns about this at session creation). Keep the ORT
    // pool at one thread when XNNPACK is the selected provider.
    val ortxnnpack = backend == UpscaleBackend.Xnnpack
    setIntraOpNumThreads(if (ortxnnpack) 1 else config.intraOpThreads.coerceAtLeast(1))
    setInterOpNumThreads(if (ortxnnpack) 1 else config.interOpThreads.coerceAtLeast(1))
    setMemoryPatternOptimization(config.memoryPattern)
    setCPUArenaAllocator(config.cpuMemArena)
    setDeterministicCompute(config.deterministicCompute)
    if (config.disablePerSessionThreads) {
        disablePerSessionThreads()
    }
    setSessionLogLevel(
        when (config.logLevel) {
            UpscaleLogLevel.Fatal -> OrtLoggingLevel.ORT_LOGGING_LEVEL_FATAL
            UpscaleLogLevel.Error -> OrtLoggingLevel.ORT_LOGGING_LEVEL_ERROR
            UpscaleLogLevel.Warning -> OrtLoggingLevel.ORT_LOGGING_LEVEL_WARNING
            UpscaleLogLevel.Info -> OrtLoggingLevel.ORT_LOGGING_LEVEL_INFO
            UpscaleLogLevel.Verbose -> OrtLoggingLevel.ORT_LOGGING_LEVEL_VERBOSE
        },
    )
    setSessionLogVerbosityLevel(config.logVerbosity.coerceAtLeast(0))
    if (config.denormalAsZero) {
        addConfigEntry("session.set_denormal_as_zero", "1")
    }
    addConfigEntry(
        "session.intra_op.allow_spinning",
        if (config.intraOpAllowSpinning) "1" else "0",
    )
    addConfigEntry(
        "session.inter_op.allow_spinning",
        if (config.interOpAllowSpinning) "1" else "0",
    )
    if (config.mlasBf16Gemm) {
        addConfigEntry("mlas.enable_gemm_fastmath_arm64_bfloat16", "1")
    }
    if (config.disableCpuEpFallback) {
        addConfigEntry("session.disable_cpu_ep_fallback", "1")
    }
    if (config.disablePrepacking) {
        addConfigEntry("session.disable_prepacking", "1")
    }
    if (config.useEnvAllocators) {
        addConfigEntry("session.use_env_allocators", "1")
    }
    if (config.useModelBytesDirectly) {
        addConfigEntry("session.use_ort_model_bytes_directly", "1")
    }
    if (config.useModelBytesForInitializers) {
        addConfigEntry("session.use_ort_model_bytes_for_initializers", "1")
    }
    if (config.intraOpSpinDurationUs >= 0) {
        addConfigEntry("session.intra_op.spin_duration_us", config.intraOpSpinDurationUs.toString())
    }
    if (config.interOpSpinDurationUs >= 0) {
        addConfigEntry("session.inter_op.spin_duration_us", config.interOpSpinDurationUs.toString())
    }
    if (config.intraOpSpinBackoffMax > 0) {
        addConfigEntry("session.intra_op.spin_backoff_max", config.intraOpSpinBackoffMax.toString())
    }
    if (config.interOpSpinBackoffMax > 0) {
        addConfigEntry("session.inter_op.spin_backoff_max", config.interOpSpinBackoffMax.toString())
    }
    if (config.forceSpinningStop) {
        addConfigEntry("session.force_spinning_stop", "1")
    }
    if (config.dynamicBlockBase > 0) {
        addConfigEntry("session.dynamic_block_base", config.dynamicBlockBase.toString())
    }
    if (config.geluApproximation) {
        addConfigEntry("optimization.enable_gelu_approximation", "1")
    }
    if (config.castChainElimination) {
        addConfigEntry("optimization.enable_cast_chain_elimination", "1")
    }
    if (config.prepackParallel) {
        addConfigEntry("session.prepack.enable_parallel", "1")
    }
    if (config.deviceAllocatorForInitializers) {
        addConfigEntry("session.use_device_allocator_for_initializers", "1")
    }
    if (config.quantQdqCleanup) {
        addConfigEntry("session.enable_quant_qdq_cleanup", "1")
    }
    if (config.disableQuantQdq) {
        addConfigEntry("session.disable_quant_qdq", "1")
    }
    if (config.disableDoubleQdqRemover) {
        addConfigEntry("session.disable_double_qdq_remover", "1")
    }
    if (config.disableQdqConstantFolding) {
        addConfigEntry("session.disable_qdq_constant_folding", "1")
    }
    if (config.optimizedModelCopy && workDir != null) {
        val dir = File(workDir, "optimized").apply { mkdirs() }
        val name = File(modelPath).nameWithoutExtension + ".onnx"
        setOptimizedModelFilePath(File(dir, name).absolutePath)
    }
    if (config.profiling && workDir != null) {
        val dir = File(workDir, "profiles").apply { mkdirs() }
        enableProfiling(File(dir, "profile").absolutePath)
    }
    when (backend) {
        UpscaleBackend.Cpu -> Unit
        UpscaleBackend.Xnnpack -> addXnnpack(
            mapOf("intra_op_num_threads" to config.xnnpackThreads.toString()),
        )
        UpscaleBackend.Nnapi -> {
            val flags = EnumSet.noneOf(NNAPIFlags::class.java)
            if (config.nnapiFp16) flags.add(NNAPIFlags.USE_FP16)
            if (config.nnapiNchw) flags.add(NNAPIFlags.USE_NCHW)
            if (config.nnapiCpuOnly) {
                flags.add(NNAPIFlags.CPU_ONLY)
            } else if (config.nnapiCpuDisabled) {
                flags.add(NNAPIFlags.CPU_DISABLED)
            }
            if (flags.isEmpty()) addNnapi() else addNnapi(flags)
        }
    }
}
