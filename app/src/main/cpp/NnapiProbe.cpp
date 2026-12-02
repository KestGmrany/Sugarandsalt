#include <jni.h>
#include <dlfcn.h>

#include <cstdint>

namespace {

constexpr int32_t kDeviceAccelerator = 4;

typedef int (*GetDeviceCountFn)(uint32_t*);
typedef int (*GetDeviceFn)(uint32_t, void**);
typedef int (*GetDeviceTypeFn)(const void*, int32_t*);

}

extern "C" {

JNIEXPORT jint JNICALL
Java_westgerani_kestgmrany_sugarandsalt_upscale_NnapiProbe_acceleratorCount(
        JNIEnv* /*env*/, jobject /*thiz*/) {
    void* handle = dlopen("libneuralnetworks.so", RTLD_NOW);
    if (handle == nullptr) {
        return 0;
    }
    auto getDeviceCount = reinterpret_cast<GetDeviceCountFn>(
            dlsym(handle, "ANeuralNetworks_getDeviceCount"));
    auto getDevice = reinterpret_cast<GetDeviceFn>(
            dlsym(handle, "ANeuralNetworks_getDevice"));
    auto getDeviceType = reinterpret_cast<GetDeviceTypeFn>(
            dlsym(handle, "ANeuralNetworksDevice_getType"));

    jint accelerators = 0;
    if (getDeviceCount != nullptr && getDevice != nullptr && getDeviceType != nullptr) {
        uint32_t deviceCount = 0;
        if (getDeviceCount(&deviceCount) == 0) {
            for (uint32_t index = 0; index < deviceCount; index++) {
                void* device = nullptr;
                if (getDevice(index, &device) != 0 || device == nullptr) {
                    continue;
                }
                int32_t type = 0;
                if (getDeviceType(device, &type) == 0 && type == kDeviceAccelerator) {
                    accelerators++;
                }
            }
        }
    }
    dlclose(handle);
    return accelerators;
}
}
