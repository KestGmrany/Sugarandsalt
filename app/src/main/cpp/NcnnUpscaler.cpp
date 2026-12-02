#include <jni.h>
#include <android/log.h>

#include <cstring>
#include <string>
#include <vector>

#include "net.h"
#include "cpu.h"

#ifdef NCNN_VULKAN
#include "gpu.h"
#endif

#define LOG_TAG "NcnnUpscaler"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

enum OptionIndex {
    OPT_THREADS = 0,
    OPT_VULKAN = 1,
    OPT_GPU_DEVICE = 2,
    OPT_FP16_PACKED = 3,
    OPT_FP16_STORAGE = 4,
    OPT_FP16_ARITHMETIC = 5,
    OPT_PACKING_LAYOUT = 6,
    OPT_BF16_STORAGE = 7,
    OPT_BF16_PACKED = 8,
    OPT_INT8_INFERENCE = 9,
    OPT_INT8_STORAGE = 10,
    OPT_INT8_PACKED = 11,
    OPT_INT8_ARITHMETIC = 12,
    OPT_WINOGRAD_CONVOLUTION = 13,
    OPT_SGEMM_CONVOLUTION = 14,
    OPT_WINOGRAD23 = 15,
    OPT_WINOGRAD43 = 16,
    OPT_WINOGRAD63 = 17,
    OPT_OPENMP_BLOCKTIME = 18,
    OPT_LOCAL_POOL_ALLOCATOR = 19,
    OPT_LIGHTMODE = 20,
    OPT_SHADER_LOCAL_MEMORY = 21,
    OPT_COOPERATIVE_MATRIX = 22,
    OPT_SUBGROUP_OPS = 23,
    OPT_WEIGHTS_IN_HOST_MEMORY = 24,
    OPT_MAPPED_MODEL_LOADING = 25,
    OPT_A53A55_KERNEL = 26,
    OPT_TENSOR_STORAGE = 27,
    OPT_FP16_UNIFORM = 28,
    OPT_INT8_UNIFORM = 29,
    OPT_INT16_PACKED = 30,
    OPT_INT16_STORAGE = 31,
    OPT_FLUSH_DENORMALS = 32,
    OPT_COUNT = 33
};

enum GpuFeatureIndex {
    GPU_FP16_PACKED = 0,
    GPU_FP16_STORAGE = 1,
    GPU_FP16_ARITHMETIC = 2,
    GPU_FP16_UNIFORM = 3,
    GPU_INT8_PACKED = 4,
    GPU_INT8_STORAGE = 5,
    GPU_INT8_ARITHMETIC = 6,
    GPU_INT8_UNIFORM = 7,
    GPU_INT16_PACKED = 8,
    GPU_INT16_STORAGE = 9,
    GPU_BF16_PACKED = 10,
    GPU_BF16_STORAGE = 11,
    GPU_COOPERATIVE_MATRIX = 12,
    GPU_SUBGROUP_OPS = 13,
    GPU_FEATURE_COUNT = 14
};

ncnn::Net* toNet(jlong handle) {
    return reinterpret_cast<ncnn::Net*>(handle);
}

std::string firstName(const std::vector<const char*>& names, const char* fallback) {
    if (names.empty() || names[0] == nullptr) {
        return std::string(fallback);
    }
    return std::string(names[0]);
}

bool flag(const jint* data, int index) {
    return data[index] != 0;
}

void applyOptions(ncnn::Option& opt, const jint* data) {
    opt.num_threads = data[OPT_THREADS] > 0 ? data[OPT_THREADS] : 1;
    opt.use_packing_layout = flag(data, OPT_PACKING_LAYOUT);
    opt.use_bf16_storage = flag(data, OPT_BF16_STORAGE);
    opt.use_bf16_packed = flag(data, OPT_BF16_PACKED);
    opt.use_fp16_packed = flag(data, OPT_FP16_PACKED);
    opt.use_fp16_storage = flag(data, OPT_FP16_STORAGE);
    opt.use_fp16_arithmetic = flag(data, OPT_FP16_ARITHMETIC);
    opt.use_int8_inference = flag(data, OPT_INT8_INFERENCE);
    opt.use_int8_storage = flag(data, OPT_INT8_STORAGE);
    opt.use_int8_packed = flag(data, OPT_INT8_PACKED);
    opt.use_int8_arithmetic = flag(data, OPT_INT8_ARITHMETIC);
    opt.use_winograd_convolution = flag(data, OPT_WINOGRAD_CONVOLUTION);
    opt.use_sgemm_convolution = flag(data, OPT_SGEMM_CONVOLUTION);
    opt.use_winograd23_convolution = flag(data, OPT_WINOGRAD23);
    opt.use_winograd43_convolution = flag(data, OPT_WINOGRAD43);
    opt.use_winograd63_convolution = flag(data, OPT_WINOGRAD63);
    opt.openmp_blocktime = data[OPT_OPENMP_BLOCKTIME];
    opt.use_local_pool_allocator = flag(data, OPT_LOCAL_POOL_ALLOCATOR);
    opt.lightmode = flag(data, OPT_LIGHTMODE);
    opt.use_shader_local_memory = flag(data, OPT_SHADER_LOCAL_MEMORY);
    opt.use_cooperative_matrix = flag(data, OPT_COOPERATIVE_MATRIX);
    opt.use_subgroup_ops = flag(data, OPT_SUBGROUP_OPS);
    opt.use_weights_in_host_memory = flag(data, OPT_WEIGHTS_IN_HOST_MEMORY);
    opt.use_mapped_model_loading = flag(data, OPT_MAPPED_MODEL_LOADING);
    opt.use_a53_a55_optimized_kernel = flag(data, OPT_A53A55_KERNEL);
    opt.use_tensor_storage = flag(data, OPT_TENSOR_STORAGE);
    opt.use_fp16_uniform = flag(data, OPT_FP16_UNIFORM);
    opt.use_int8_uniform = flag(data, OPT_INT8_UNIFORM);
    opt.use_int16_packed = flag(data, OPT_INT16_PACKED);
    opt.use_int16_storage = flag(data, OPT_INT16_STORAGE);
    const jint flushDenormals = data[OPT_FLUSH_DENORMALS];
    opt.flush_denormals = static_cast<unsigned char>(
            flushDenormals < 0 ? 0 : (flushDenormals > 3 ? 3 : flushDenormals));
}

#ifdef NCNN_VULKAN
void ensureGpuInstance() {
    static bool initialized = false;
    if (!initialized) {
        ncnn::create_gpu_instance();
        initialized = true;
    }
}
#endif

}  // namespace

extern "C" {

JNIEXPORT jint JNICALL
Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_gpuCount(JNIEnv* /*env*/, jobject /*thiz*/) {
#ifdef NCNN_VULKAN
    ensureGpuInstance();
    return ncnn::get_gpu_count();
#else
    return 0;
#endif
}

JNIEXPORT jstring JNICALL
Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_gpuName(
        JNIEnv* env, jobject /*thiz*/, jint index) {
#ifdef NCNN_VULKAN
    ensureGpuInstance();
    if (index < 0 || index >= ncnn::get_gpu_count()) {
        return env->NewStringUTF("");
    }
    const char* name = ncnn::get_gpu_info(index).device_name();
    return env->NewStringUTF(name != nullptr ? name : "");
#else
    return env->NewStringUTF("");
#endif
}

JNIEXPORT jbooleanArray JNICALL
Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_gpuFeatures(
        JNIEnv* env, jobject /*thiz*/, jint index) {
    jboolean values[GPU_FEATURE_COUNT];
    for (int i = 0; i < GPU_FEATURE_COUNT; i++) {
        values[i] = JNI_TRUE;
    }
#ifdef NCNN_VULKAN
    ensureGpuInstance();
    if (index >= 0 && index < ncnn::get_gpu_count()) {
        const ncnn::GpuInfo& info = ncnn::get_gpu_info(index);
        values[GPU_FP16_PACKED] = info.support_fp16_packed() ? JNI_TRUE : JNI_FALSE;
        values[GPU_FP16_STORAGE] = info.support_fp16_storage() ? JNI_TRUE : JNI_FALSE;
        values[GPU_FP16_ARITHMETIC] = info.support_fp16_arithmetic() ? JNI_TRUE : JNI_FALSE;
        values[GPU_FP16_UNIFORM] = info.support_fp16_uniform() ? JNI_TRUE : JNI_FALSE;
        values[GPU_INT8_PACKED] = info.support_int8_packed() ? JNI_TRUE : JNI_FALSE;
        values[GPU_INT8_STORAGE] = info.support_int8_storage() ? JNI_TRUE : JNI_FALSE;
        values[GPU_INT8_ARITHMETIC] = info.support_int8_arithmetic() ? JNI_TRUE : JNI_FALSE;
        values[GPU_INT8_UNIFORM] = info.support_int8_uniform() ? JNI_TRUE : JNI_FALSE;
        values[GPU_INT16_PACKED] = info.support_int16_packed() ? JNI_TRUE : JNI_FALSE;
        values[GPU_INT16_STORAGE] = info.support_int16_storage() ? JNI_TRUE : JNI_FALSE;
        values[GPU_BF16_PACKED] = info.support_bf16_packed() ? JNI_TRUE : JNI_FALSE;
        values[GPU_BF16_STORAGE] = info.support_bf16_storage() ? JNI_TRUE : JNI_FALSE;
        values[GPU_COOPERATIVE_MATRIX] = info.support_cooperative_matrix() ? JNI_TRUE : JNI_FALSE;
        values[GPU_SUBGROUP_OPS] = info.support_subgroup_ops() != 0 ? JNI_TRUE : JNI_FALSE;
    }
#else
    (void) index;
#endif
    jbooleanArray result = env->NewBooleanArray(GPU_FEATURE_COUNT);
    if (result == nullptr) return nullptr;
    env->SetBooleanArrayRegion(result, 0, GPU_FEATURE_COUNT, values);
    return result;
}

JNIEXPORT jintArray JNICALL
Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_gpuInfo(
        JNIEnv* env, jobject /*thiz*/, jint index) {
    jint values[3] = {0, 0, 0};
#ifdef NCNN_VULKAN
    ensureGpuInstance();
    if (index >= 0 && index < ncnn::get_gpu_count()) {
        const ncnn::GpuInfo& info = ncnn::get_gpu_info(index);
        values[0] = static_cast<jint>(info.api_version());
        values[1] = static_cast<jint>(info.max_workgroup_size_x());
        values[2] = static_cast<jint>(info.max_shared_memory_size());
    }
#else
    (void) index;
#endif
    jintArray result = env->NewIntArray(3);
    if (result == nullptr) return nullptr;
    env->SetIntArrayRegion(result, 0, 3, values);
    return result;
}

JNIEXPORT jintArray JNICALL
Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_cpuCoreCounts(
        JNIEnv* env, jobject /*thiz*/) {
    jint values[3] = {
            ncnn::get_cpu_count(),
            ncnn::get_big_cpu_count(),
            ncnn::get_little_cpu_count(),
    };
    jintArray result = env->NewIntArray(3);
    if (result == nullptr) return nullptr;
    env->SetIntArrayRegion(result, 0, 3, values);
    return result;
}

JNIEXPORT jintArray JNICALL
Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_cpuCaches(
        JNIEnv* env, jobject /*thiz*/) {
    jint values[2] = {
            ncnn::get_cpu_level2_cache_size(),
            ncnn::get_cpu_level3_cache_size(),
    };
    jintArray result = env->NewIntArray(2);
    if (result == nullptr) return nullptr;
    env->SetIntArrayRegion(result, 0, 2, values);
    return result;
}

JNIEXPORT jint JNICALL
Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_setCpuPowersave(
        JNIEnv* /*env*/, jobject /*thiz*/, jint mode) {
    if (mode < 0 || mode > 2) return -1;
    if (ncnn::get_cpu_powersave() == mode) return 0;
    return ncnn::set_cpu_powersave(mode);
}

JNIEXPORT jlong JNICALL
Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_create(
        JNIEnv* env, jobject /*thiz*/, jstring paramPath, jstring binPath, jintArray options) {
    jint values[OPT_COUNT] = {0};
    if (options != nullptr) {
        const jsize length = env->GetArrayLength(options);
        if (length > 0) {
            env->GetIntArrayRegion(options, 0, length < OPT_COUNT ? length : OPT_COUNT, values);
        }
    }

    bool wantVulkan = flag(values, OPT_VULKAN);
    int gpuDevice = values[OPT_GPU_DEVICE];

#ifdef NCNN_VULKAN
    if (wantVulkan) {
        ensureGpuInstance();
        const int count = ncnn::get_gpu_count();
        if (count <= 0) {
            LOGE("vulkan requested but no gpu device found, falling back to cpu");
            wantVulkan = false;
        } else if (gpuDevice < 0 || gpuDevice >= count) {
            gpuDevice = ncnn::get_default_gpu_index();
            if (gpuDevice < 0) {
                gpuDevice = 0;
            }
        }
    }
#else
    wantVulkan = false;
#endif

    auto* net = new ncnn::Net();
    applyOptions(net->opt, values);
    net->opt.use_vulkan_compute = wantVulkan;
#ifdef NCNN_VULKAN
    if (wantVulkan && gpuDevice >= 0) {
        net->opt.vulkan_device_index = gpuDevice;
    }
#endif

    const char* param = env->GetStringUTFChars(paramPath, nullptr);
    const char* bin = env->GetStringUTFChars(binPath, nullptr);
    if (param == nullptr || bin == nullptr) {
        if (param != nullptr) env->ReleaseStringUTFChars(paramPath, param);
        if (bin != nullptr) env->ReleaseStringUTFChars(binPath, bin);
        delete net;
        return 0;
    }

    const int paramResult = net->load_param(param);
    const int modelResult = net->load_model(bin);
    env->ReleaseStringUTFChars(paramPath, param);
    env->ReleaseStringUTFChars(binPath, bin);

    if (paramResult != 0 || modelResult != 0) {
        LOGE("load failed: param=%d model=%d", paramResult, modelResult);
        delete net;
        return 0;
    }
    return reinterpret_cast<jlong>(net);
}

JNIEXPORT jfloatArray JNICALL
Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_upscale(
        JNIEnv* env, jobject /*thiz*/, jlong handle, jfloatArray input, jint width, jint height) {
    ncnn::Net* net = toNet(handle);
    if (net == nullptr || width <= 0 || height <= 0) return nullptr;

    const jsize inputLength = env->GetArrayLength(input);
    const int plane = width * height;
    if (inputLength < plane * 3) {
        LOGE("input too short: %d < %d", inputLength, plane * 3);
        return nullptr;
    }

    jfloat* data = env->GetFloatArrayElements(input, nullptr);
    if (data == nullptr) return nullptr;

    ncnn::Mat in(width, height, 3);
    if (in.empty()) {
        env->ReleaseFloatArrayElements(input, data, JNI_ABORT);
        return nullptr;
    }
    std::memcpy(in.channel(0), data, static_cast<size_t>(plane) * sizeof(float));
    std::memcpy(in.channel(1), data + plane, static_cast<size_t>(plane) * sizeof(float));
    std::memcpy(in.channel(2), data + 2 * plane, static_cast<size_t>(plane) * sizeof(float));
    env->ReleaseFloatArrayElements(input, data, JNI_ABORT);

    const std::string inputName = firstName(net->input_names(), "input");
    const std::string outputName = firstName(net->output_names(), "output");

    ncnn::Extractor extractor = net->create_extractor();
    extractor.input(inputName.c_str(), in);

    ncnn::Mat out;
    if (extractor.extract(outputName.c_str(), out) != 0 || out.empty() || out.elempack != 1) {
        LOGE("extract failed");
        return nullptr;
    }

    const int outWidth = out.w;
    const int outHeight = out.h;
    const int outChannels = out.c;
    const size_t outPlane = static_cast<size_t>(outWidth) * outHeight;

    std::vector<float> buffer(outPlane * outChannels);
    for (int channel = 0; channel < outChannels; channel++) {
        std::memcpy(
                buffer.data() + outPlane * channel,
                out.channel(channel),
                outPlane * sizeof(float));
    }

    jfloatArray result = env->NewFloatArray(static_cast<jsize>(buffer.size()));
    if (result == nullptr) return nullptr;
    env->SetFloatArrayRegion(result, 0, static_cast<jsize>(buffer.size()), buffer.data());
    return result;
}

JNIEXPORT void JNICALL
Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_release(
        JNIEnv* /*env*/, jobject /*thiz*/, jlong handle) {
    delete toNet(handle);
}

JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void* /*reserved*/) {
    static const char* kBuildMarker = "sugarandsalt-ncnn-bridge-v3";
    JNIEnv* env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || env == nullptr) {
        LOGE("JNI_OnLoad: GetEnv failed (%s)", kBuildMarker);
        return JNI_ERR;
    }
    jclass clazz = env->FindClass("westgerani/kestgmrany/sugarandsalt/upscale/NcnnBridge");
    if (clazz == nullptr) {
        env->ExceptionClear();
        LOGE("JNI_OnLoad: NcnnBridge class not found (%s)", kBuildMarker);
        return JNI_ERR;
    }
    JNINativeMethod methods[] = {
            {const_cast<char*>("create"),
             const_cast<char*>("(Ljava/lang/String;Ljava/lang/String;[I)J"),
             reinterpret_cast<void*>(Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_create)},
            {const_cast<char*>("upscale"),
             const_cast<char*>("(J[FII)[F"),
             reinterpret_cast<void*>(Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_upscale)},
            {const_cast<char*>("release"),
             const_cast<char*>("(J)V"),
             reinterpret_cast<void*>(Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_release)},
            {const_cast<char*>("gpuCount"),
             const_cast<char*>("()I"),
             reinterpret_cast<void*>(Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_gpuCount)},
            {const_cast<char*>("gpuName"),
             const_cast<char*>("(I)Ljava/lang/String;"),
             reinterpret_cast<void*>(Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_gpuName)},
            {const_cast<char*>("gpuFeatures"),
             const_cast<char*>("(I)[Z"),
             reinterpret_cast<void*>(Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_gpuFeatures)},
            {const_cast<char*>("cpuCoreCounts"),
             const_cast<char*>("()[I"),
             reinterpret_cast<void*>(Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_cpuCoreCounts)},
            {const_cast<char*>("gpuInfo"),
             const_cast<char*>("(I)[I"),
             reinterpret_cast<void*>(Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_gpuInfo)},
            {const_cast<char*>("cpuCaches"),
             const_cast<char*>("()[I"),
             reinterpret_cast<void*>(Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_cpuCaches)},
            {const_cast<char*>("setCpuPowersave"),
             const_cast<char*>("(I)I"),
             reinterpret_cast<void*>(Java_westgerani_kestgmrany_sugarandsalt_upscale_NcnnBridge_setCpuPowersave)},
    };
    if (env->RegisterNatives(clazz, methods, 10) != 0) {
        env->ExceptionClear();
        LOGE("JNI_OnLoad: RegisterNatives failed");
        return JNI_ERR;
    }
    return JNI_VERSION_1_6;
}

}
