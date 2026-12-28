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
    val projectName: String = "Soleil de Lomé",
    val selectedTemplate: String = "Afrobeat",
    val isPlaying: Boolean = false,
    val isRecording: Boolean = false,
    val isLooping: Boolean = false,
    val metronomeEnabled: Boolean = true,
    val bpm: Int = 104,
    val musicalKey: String = "Sol majeur",
    val masterVolume: Float = 0.85f,
    val autoTuneRetuneSpeed: Float = 0.5f,
    val autoTuneHumanize: Float = 0.2f,
    val reverbAmount: Float = 0.25f,
    val delayAmount: Float = 0.15f,
    val compressorAmount: Float = 0.4f,
    val latencyMs: Int = 10,
    val sequencerGrid: List<List<Boolean>> = List(4) { track ->
        List(16) { step ->
            when (track) {
                0 -> step % 4 == 0
                1 -> step == 4 || step == 12
                2 -> step % 2 == 0
                3 -> step == 0 || step == 7 || step == 10
                else -> false
            }
        }
    },
    val tracks: List<TrackState> = listOf(
        TrackState(0, "Beat", volume = 0.85f),
        TrackState(1, "Voix lead", volume = 0.9f, armed = true),
        TrackState(2, "Doublage", volume = 0.7f),
        TrackState(3, "Chœurs", volume = 0.65f),
        TrackState(4, "Adlibs", volume = 0.6f)
    ),
    val statusMessage: String = "KoraStudio prêt • 48 kHz / 32-bit float"
)

class StudioViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    fun startAudioEngine() {
        val ok = NativeAudioEngine.nativeStart()
        val latency = NativeAudioEngine.nativeGetLatencyMs()
        syncSequencerToNative(_uiState.value.sequencerGrid)
        NativeAudioEngine.nativeSetBpm(_uiState.value.bpm.toFloat())
        _uiState.update {
            it.copy(
                latencyMs = latency,
                statusMessage = if (ok) "Oboe actif • Latence ${latency} ms" else "Erreur moteur audio"
            )
        }
    }

    private fun syncSequencerToNative(grid: List<List<Boolean>>) {
        grid.forEachIndexed { t, steps ->
            steps.forEachIndexed { s, active ->
                NativeAudioEngine.nativeSetSequencerStep(t, s, active)
            }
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
            _uiState.update { it.copy(isRecording = true, isPlaying = true, statusMessage = "Enregistrement micro actif...") }
        } else {
            _uiState.update { it.copy(isRecording = next, statusMessage = if (next) "Enregistrement micro actif..." else "Enregistrement arrêté") }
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

    fun toggleSequencerStep(track: Int, step: Int) {
        _uiState.update { state ->
            val newGrid = state.sequencerGrid.mapIndexed { t, steps ->
                if (t == track) steps.mapIndexed { s, active ->
                    if (s == step) {
                        NativeAudioEngine.nativeSetSequencerStep(t, s, !active)
                        !active
                    } else active
                } else steps
            }
            state.copy(sequencerGrid = newGrid)
        }
    }

    fun addTrack() {
        _uiState.update { state ->
            val nextId = (state.tracks.maxOfOrNull { it.id } ?: 0) + 1
            state.copy(tracks = state.tracks + TrackState(nextId, "Piste $nextId"))
        }
    }

    fun selectTemplate(template: String) {
        val (defaultBpm, defaultKey) = when (template) {
            "Afrobeat", "Afrobeats" -> 104 to "Sol majeur"
            "Amapiano" -> 112 to "Fa mineur"
            "Rap", "Rap français" -> 92 to "Do mineur"
            "Trap", "Drill" -> 140 to "La mineur"
            "Gospel", "Worship" -> 76 to "Ré majeur"
            "R&B" -> 84 to "Mi mineur"
            else -> 120 to "Do majeur"
        }
        NativeAudioEngine.nativeSetBpm(defaultBpm.toFloat())
        _uiState.update {
            it.copy(
                selectedTemplate = template,
                bpm = defaultBpm,
                musicalKey = defaultKey,
                projectName = "Projet $template",
                statusMessage = "Modèle $template chargé ($defaultBpm BPM)"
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
