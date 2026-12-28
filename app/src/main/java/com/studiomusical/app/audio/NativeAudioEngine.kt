package com.studiomusical.app.audio

object NativeAudioEngine {
    init {
        System.loadLibrary("studiomusical")
    }

    external fun nativeStart(): Boolean
    external fun nativeStop()
    external fun nativeSetPlaying(playing: Boolean)
    external fun nativeSetRecording(recording: Boolean)
    external fun nativeSetMetronome(enabled: Boolean)
    external fun nativeSetBpm(bpm: Float)
    external fun nativeSetMasterVolume(volume: Float)
    external fun nativeTriggerPad(padIndex: Int, velocity: Float)
    external fun nativeSetSequencerStep(track: Int, step: Int, active: Boolean)
    external fun nativeGetMasterPeak(): Float
    external fun nativeGetInputPeak(): Float
    external fun nativeGetLatencyMs(): Int
    external fun nativeGetCurrentStep(): Int
}
