#include <jni.h>

#include <cstdio>
#include <string>

namespace {

std::string toUtf8(JNIEnv* env, jstring value) {
    if (value == nullptr) return {};
    const char* chars = env->GetStringUTFChars(value, nullptr);
    if (chars == nullptr) return {};
    std::string result(chars);
    env->ReleaseStringUTFChars(value, chars);
    return result;
}

}

extern "C" {

JNIEXPORT jboolean JNICALL
Java_westgerani_kestgmrany_sugarandsalt_diagnostics_DiagLog_nativeRedirectStderr(
        JNIEnv* env, jobject /*thiz*/, jstring path) {
    const std::string file = toUtf8(env, path);
    if (file.empty()) return JNI_FALSE;
    if (freopen(file.c_str(), "a", stderr) == nullptr) return JNI_FALSE;
    setvbuf(stderr, nullptr, _IOLBF, 0);
    return JNI_TRUE;
}

}
