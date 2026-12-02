#include <jni.h>
#include <android/log.h>
#include <android/neuralnetworks.h>

#include <cstdint>

#define LOG_TAG "NnapiProbe"

extern "C" {

JNIEXPORT jint JNICALL
Java_westgerani_kestgmrany_sugarandsalt_upscale_NnapiProbe_acceleratorCount(
        JNIEnv* /*env*/, jobject /*thiz*/) {
    uint32_t deviceCount = 0;
    if (ANeuralNetworks_getDeviceCount(&deviceCount) != ANEURALNETWORKS_NO_ERROR) {
        return 0;
    }
    jint accelerators = 0;
    for (uint32_t index = 0; index < deviceCount; index++) {
        ANeuralNetworksDevice* device = nullptr;
        if (ANeuralNetworks_getDevice(index, &device) != ANEURALNETWORKS_NO_ERROR || device == nullptr) {
            continue;
        }
        int32_t type = ANEURALNETWORKS_DEVICE_UNKNOWN;
        if (ANeuralNetworksDevice_getType(device, &type) == ANEURALNETWORKS_NO_ERROR &&
            type == ANEURALNETWORKS_DEVICE_ACCELERATOR) {
            accelerators++;
        }
    }
    return accelerators;
}
}
