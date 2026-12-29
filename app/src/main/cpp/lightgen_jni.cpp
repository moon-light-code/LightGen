#include <jni.h>
#include <string>

#include "frame_engine.h"
#include "native_probe.h"

namespace {
lightgen::OpticalFrameEngine gEngine;
}

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_lightgen_app_engine_NativeEngineBridge_nativeRunHardwareProbe(
    JNIEnv* env,
    jobject /* thiz */) {
    const lightgen::ProbeResult probe = lightgen::runHardwareProbe();
    const std::string json = lightgen::probeResultToJson(probe);
    return env->NewStringUTF(json.c_str());
}

JNIEXPORT jboolean JNICALL
Java_com_lightgen_app_engine_NativeEngineBridge_nativeInitEngine(
    JNIEnv* /* env */,
    jobject /* thiz */) {
    return gEngine.initShaders() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_lightgen_app_engine_NativeEngineBridge_nativeUpdateConfig(
    JNIEnv* /* env */,
    jobject /* thiz */,
    jfloat multiplier,
    jint flowScalePct,
    jint effectiveFlowCap,
    jint sharpnessPct,
    jint hdrVibrancePct,
    jint visualFilterMode,
    jboolean lowLatencyMode,
    jboolean paused) {
    lightgen::FrameEngineConfig cfg;
    cfg.multiplier = multiplier;
    cfg.flowScalePct = flowScalePct;
    cfg.effectiveFlowCap = effectiveFlowCap;
    cfg.sharpnessPct = sharpnessPct;
    cfg.hdrVibrancePct = hdrVibrancePct;
    cfg.visualFilterMode = visualFilterMode;
    cfg.lowLatencyMode = (lowLatencyMode == JNI_TRUE);
    cfg.paused = (paused == JNI_TRUE);
    gEngine.updateConfig(cfg);
}

JNIEXPORT void JNICALL
Java_com_lightgen_app_engine_NativeEngineBridge_nativeOnFramePresented(
    JNIEnv* /* env */,
    jobject /* thiz */,
    jlong timestampNs) {
    gEngine.onFramePresented(static_cast<int64_t>(timestampNs));
}

JNIEXPORT jfloat JNICALL
Java_com_lightgen_app_engine_NativeEngineBridge_nativeGetOutputFps(
    JNIEnv* /* env */,
    jobject /* thiz */) {
    return gEngine.getCurrentOutputFps();
}

JNIEXPORT jfloat JNICALL
Java_com_lightgen_app_engine_NativeEngineBridge_nativeGetOnePercentLow(
    JNIEnv* /* env */,
    jobject /* thiz */) {
    return gEngine.getOnePercentLowFps();
}

JNIEXPORT void JNICALL
Java_com_lightgen_app_engine_NativeEngineBridge_nativeResetStats(
    JNIEnv* /* env */,
    jobject /* thiz */) {
    gEngine.resetStats();
}

} // extern "C"
