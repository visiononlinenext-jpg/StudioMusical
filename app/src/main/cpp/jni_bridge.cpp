#include <jni.h>
#include "AudioEngine.h"

static studiomusical::AudioEngine gEngine;

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeStart(JNIEnv *, jobject) {
    return gEngine.start() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeStop(JNIEnv *, jobject) {
    gEngine.stop();
}

JNIEXPORT void JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeSetInputDevice(JNIEnv *, jobject, jint deviceId) {
    gEngine.setInputDeviceId(deviceId);
}

JNIEXPORT void JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeSetOutputDevice(JNIEnv *, jobject, jint deviceId) {
    gEngine.setOutputDeviceId(deviceId);
}

JNIEXPORT void JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeSetPlaying(JNIEnv *, jobject, jboolean playing) {
    gEngine.setPlaying(playing == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeSetRecording(JNIEnv *, jobject, jboolean recording) {
    gEngine.setRecording(recording == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeSetMetronome(JNIEnv *, jobject, jboolean enabled) {
    gEngine.setMetronomeEnabled(enabled == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeSetBpm(JNIEnv *, jobject, jfloat bpm) {
    gEngine.setBpm(bpm);
}

JNIEXPORT void JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeSetMasterVolume(JNIEnv *, jobject, jfloat volume) {
    gEngine.setMasterVolume(volume);
}

JNIEXPORT void JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeTriggerPad(JNIEnv *, jobject, jint padIndex, jfloat velocity) {
    gEngine.triggerPad(padIndex, velocity);
}

JNIEXPORT void JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeSetSequencerStep(JNIEnv *, jobject, jint track, jint step, jboolean active) {
    gEngine.setSequencerStep(track, step, active == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeLoadTrackAudio(JNIEnv *env, jobject, jint trackIndex, jfloatArray data) {
    if (!data) return;
    jsize len = env->GetArrayLength(data);
    jfloat *ptr = env->GetFloatArrayElements(data, nullptr);
    if (ptr) {
        gEngine.loadTrackAudio(trackIndex, ptr, len);
        env->ReleaseFloatArrayElements(data, ptr, JNI_ABORT);
    }
}

JNIEXPORT void JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeSetTrackParams(JNIEnv *, jobject, jint trackIndex, jfloat volume, jboolean muted, jboolean solo) {
    gEngine.setTrackParams(trackIndex, volume, muted == JNI_TRUE, solo == JNI_TRUE);
}

JNIEXPORT jfloat JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeGetMasterPeak(JNIEnv *, jobject) {
    return gEngine.getMasterPeak();
}

JNIEXPORT jfloat JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeGetInputPeak(JNIEnv *, jobject) {
    return gEngine.getInputPeak();
}

JNIEXPORT jint JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeGetLatencyMs(JNIEnv *, jobject) {
    return gEngine.getLatencyMs();
}

JNIEXPORT jint JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeGetCurrentStep(JNIEnv *, jobject) {
    return gEngine.getCurrentStep();
}

JNIEXPORT jint JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeReadRecordedSamples(JNIEnv *env, jobject, jfloatArray dest) {
    if (!dest) return 0;
    jsize maxLen = env->GetArrayLength(dest);
    jfloat *ptr = env->GetFloatArrayElements(dest, nullptr);
    if (!ptr) return 0;
    int32_t readCount = gEngine.readRecordedSamples(ptr, maxLen);
    env->ReleaseFloatArrayElements(dest, ptr, 0);
    return readCount;
}

JNIEXPORT jfloat JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeGetPlayheadSeconds(JNIEnv *, jobject) {
    return gEngine.getPlayheadSeconds();
}

} // extern "C"
