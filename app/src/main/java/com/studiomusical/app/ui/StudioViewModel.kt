package com.studiomusical.app.ui

import androidx.lifecycle.ViewModel
import com.studiomusical.app.audio.NativeAudioEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class StudioTab(val label: String) {
    PROJETS("Projets"),
    BEAT("Beat"),
    STUDIO("Studio"),
    VOIX("Voix"),
    MIX("Mix")
}

data class TrackState(
    val id: Int,
    val name: String,
    val volume: Float = 0.8f,
    val pan: Float = 0.0f,
    val muted: Boolean = false,
    val solo: Boolean = false,
    val armed: Boolean = false
)

data class StudioUiState(
    val currentTab: StudioTab = StudioTab.PROJETS,
    val projectName: String = "Nouveau Morceau",
    val selectedTemplate: String = "Afrobeat",
    val isPlaying: Boolean = false,
    val isRecording: Boolean = false,
    val isLooping: Boolean = false,
    val metronomeEnabled: Boolean = true,
    val bpm: Int = 120,
    val musicalKey: String = "Do min",
    val masterVolume: Float = 0.85f,
    val autoTuneRetuneSpeed: Float = 0.5f,
    val autoTuneHumanize: Float = 0.3f,
    val reverbAmount: Float = 0.25f,
    val delayAmount: Float = 0.15f,
    val compressorAmount: Float = 0.4f,
    val noiseGateThreshold: Float = -45f,
    val latencyMs: Int = 10,
    val tracks: List<TrackState> = listOf(
        TrackState(0, "Instrumental", volume = 0.85f),
        TrackState(1, "Voix Lead", volume = 0.9f, armed = true),
        TrackState(2, "Ad-libs", volume = 0.7f),
        TrackState(3, "Chœurs", volume = 0.65f)
    ),
    val statusMessage: String = "Moteur audio prêt (48 kHz / 32-bit float)"
)

class StudioViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    fun startAudioEngine() {
        val ok = NativeAudioEngine.nativeStart()
        val latency = NativeAudioEngine.nativeGetLatencyMs()
        _uiState.update {
            it.copy(
                latencyMs = latency,
                statusMessage = if (ok) "Oboe actif • Latence ${latency} ms" else "Erreur moteur audio"
            )
        }
    }

    fun selectTab(tab: StudioTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun togglePlay() {
        val next = !_uiState.value.isPlaying
        NativeAudioEngine.nativeSetPlaying(next)
        _uiState.update { it.copy(isPlaying = next) }
    }

    fun stop() {
        NativeAudioEngine.nativeSetPlaying(false)
        NativeAudioEngine.nativeSetRecording(false)
        _uiState.update { it.copy(isPlaying = false, isRecording = false) }
    }

    fun toggleRecord() {
        val next = !_uiState.value.isRecording
        NativeAudioEngine.nativeSetRecording(next)
        if (next && !_uiState.value.isPlaying) {
            NativeAudioEngine.nativeSetPlaying(true)
            _uiState.update { it.copy(isRecording = true, isPlaying = true) }
        } else {
            _uiState.update { it.copy(isRecording = next) }
        }
    }

    fun toggleLoop() {
        _uiState.update { it.copy(isLooping = !it.isLooping) }
    }

    fun toggleMetronome() {
        val next = !_uiState.value.metronomeEnabled
        NativeAudioEngine.nativeSetMetronome(next)
        _uiState.update { it.copy(metronomeEnabled = next) }
    }

    fun setBpm(bpm: Int) {
        val clamped = bpm.coerceIn(40, 240)
        NativeAudioEngine.nativeSetBpm(clamped.toFloat())
        _uiState.update { it.copy(bpm = clamped) }
    }

    fun setMasterVolume(vol: Float) {
        NativeAudioEngine.nativeSetMasterVolume(vol)
        _uiState.update { it.copy(masterVolume = vol) }
    }

    fun triggerPad(padIndex: Int) {
        NativeAudioEngine.nativeTriggerPad(padIndex, 0.9f)
    }

    fun selectTemplate(template: String) {
        val defaultBpm = when (template) {
            "Afrobeat" -> 104
            "Rap" -> 92
            "Trap" -> 140
            "Gospel" -> 76
            "R&B" -> 84
            else -> 120
        }
        NativeAudioEngine.nativeSetBpm(defaultBpm.toFloat())
        _uiState.update {
            it.copy(
                selectedTemplate = template,
                bpm = defaultBpm,
                projectName = "Projet $template"
            )
        }
    }

    fun updateTrackVolume(trackId: Int, volume: Float) {
        _uiState.update { state ->
            state.copy(tracks = state.tracks.map { if (it.id == trackId) it.copy(volume = volume) else it })
        }
    }

    fun toggleTrackMute(trackId: Int) {
        _uiState.update { state ->
            state.copy(tracks = state.tracks.map { if (it.id == trackId) it.copy(muted = !it.muted) else it })
        }
    }

    fun toggleTrackSolo(trackId: Int) {
        _uiState.update { state ->
            state.copy(tracks = state.tracks.map { if (it.id == trackId) it.copy(solo = !it.solo) else it })
        }
    }

    override fun onCleared() {
        super.onCleared()
        NativeAudioEngine.nativeStop()
    }
}
