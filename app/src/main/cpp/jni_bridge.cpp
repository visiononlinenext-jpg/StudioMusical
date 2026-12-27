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

JNIEXPORT jfloat JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeGetMasterPeak(JNIEnv *, jobject) {
    return gEngine.getMasterPeak();
}

JNIEXPORT jint JNICALL
Java_com_studiomusical_app_audio_NativeAudioEngine_nativeGetLatencyMs(JNIEnv *, jobject) {
    return gEngine.getLatencyMs();
}

} // extern "C"
