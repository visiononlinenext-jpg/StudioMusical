package com.studiomusical.app.audio

object NativeAudioEngine {
    init {
        System.loadLibrary("studiomusical")
    }

    external fun nativeStart(): Boolean
    external fun nativeStop()
    external fun nativeSetInputDevice(deviceId: Int)
    external fun nativeSetOutputDevice(deviceId: Int)
    external fun nativeSetPlaying(playing: Boolean)
    external fun nativeSetRecording(recording: Boolean)
    external fun nativeSetMetronome(enabled: Boolean)
    external fun nativeSetBpm(bpm: Float)
    external fun nativeSetMasterVolume(volume: Float)
    external fun nativeTriggerPad(padIndex: Int, velocity: Float)
    external fun nativeSetSequencerStep(track: Int, step: Int, active: Boolean)
    external fun nativeLoadTrackAudio(trackIndex: Int, data: FloatArray)
    external fun nativeSetTrackParams(trackIndex: Int, volume: Float, muted: Boolean, solo: Boolean)
    external fun nativeGetMasterPeak(): Float
    external fun nativeGetInputPeak(): Float
    external fun nativeGetLatencyMs(): Int
    external fun nativeGetCurrentStep(): Int
    external fun nativeReadRecordedSamples(dest: FloatArray): Int
    external fun nativeGetPlayheadSeconds(): Float
}
