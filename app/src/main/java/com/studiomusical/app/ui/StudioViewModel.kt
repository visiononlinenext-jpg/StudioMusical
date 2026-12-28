package com.studiomusical.app.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studiomusical.app.audio.AudioDeviceItem
import com.studiomusical.app.audio.AudioDeviceManager
import com.studiomusical.app.audio.NativeAudioEngine
import com.studiomusical.app.audio.WavFileHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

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
    val volume: Float = 0.85f,
    val pan: Float = 0.0f,
    val muted: Boolean = false,
    val solo: Boolean = false,
    val armed: Boolean = false,
    val hasAudio: Boolean = false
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
    val playheadSeconds: Float = 0f,
    val inputPeak: Float = 0f,
    val masterVolume: Float = 0.85f,
    val latencyMs: Int = 10,
    val inputDevices: List<AudioDeviceItem> = emptyList(),
    val outputDevices: List<AudioDeviceItem> = emptyList(),
    val selectedInputId: Int? = null,
    val selectedOutputId: Int? = null,
    val showAudioRoutingDialog: Boolean = false,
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

    private var beatSamples: FloatArray? = null
    private var vocalSamples: FloatArray? = null
    private val recordingAccumulator = ArrayList<Float>(48000 * 10)
    private val drainBuffer = FloatArray(4096)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                val state = _uiState.value
                if (state.isRecording) {
                    var read = NativeAudioEngine.nativeReadRecordedSamples(drainBuffer)
                    while (read > 0) {
                        for (i in 0 until read) {
                            recordingAccumulator.add(drainBuffer[i])
                        }
                        read = NativeAudioEngine.nativeReadRecordedSamples(drainBuffer)
                    }
                }
                if (state.isPlaying || state.isRecording) {
                    val sec = NativeAudioEngine.nativeGetPlayheadSeconds()
                    val peak = NativeAudioEngine.nativeGetInputPeak()
                    _uiState.update { it.copy(playheadSeconds = sec, inputPeak = peak) }
                }
                delay(40)
            }
        }
    }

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

    fun refreshAudioDevices(context: Context) {
        val inputs = AudioDeviceManager.getInputDevices(context)
        val outputs = AudioDeviceManager.getOutputDevices(context)
        _uiState.update {
            it.copy(
                inputDevices = inputs,
                outputDevices = outputs,
                selectedInputId = it.selectedInputId ?: inputs.firstOrNull()?.id,
                selectedOutputId = it.selectedOutputId ?: outputs.firstOrNull()?.id
            )
        }
    }

    fun setShowAudioRoutingDialog(show: Boolean) {
        _uiState.update { it.copy(showAudioRoutingDialog = show) }
    }

    fun selectInputDevice(device: AudioDeviceItem) {
        NativeAudioEngine.nativeSetInputDevice(device.id)
        _uiState.update {
            it.copy(
                selectedInputId = device.id,
                statusMessage = "Micro : ${device.name}"
            )
        }
    }

    fun selectOutputDevice(device: AudioDeviceItem) {
        NativeAudioEngine.nativeSetOutputDevice(device.id)
        val warn = if (device.isBluetooth) " (Attention : latence Bluetooth)" else if (device.isSpeaker) " (Risque de larsen en enregistrement)" else ""
        _uiState.update {
            it.copy(
                selectedOutputId = device.id,
                statusMessage = "Écoute : ${device.name}$warn"
            )
        }
    }

    fun importBeatFromUri(context: Context, uri: Uri) {
        _uiState.update { it.copy(statusMessage = "Importation de l'instrumental en cours...") }
        viewModelScope.launch(Dispatchers.IO) {
            val decoded = WavFileHelper.decodeUriToMonoFloat(context, uri)
            if (decoded != null && decoded.isNotEmpty()) {
                beatSamples = decoded
                NativeAudioEngine.nativeLoadTrackAudio(0, decoded)
                _uiState.update { state ->
                    state.copy(
                        tracks = state.tracks.map { if (it.id == 0) it.copy(hasAudio = true) else it },
                        statusMessage = "Beat importé (${decoded.size / 48000}s) sur la piste Beat"
                    )
                }
            } else {
                _uiState.update { it.copy(statusMessage = "Erreur : impossible de décoder ce fichier audio") }
            }
        }
    }

    fun exportMixdownWav(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val beat = beatSamples
            val vocal = vocalSamples
            val maxLen = maxOf(beat?.size ?: 0, vocal?.size ?: 0, 48000 * 2)
            val mix = FloatArray(maxLen)
            val state = _uiState.value
            val beatTrack = state.tracks.getOrNull(0)
            val vocalTrack = state.tracks.getOrNull(1)
            val beatVol = if (beatTrack?.muted == true) 0f else (beatTrack?.volume ?: 0.85f)
            val vocalVol = if (vocalTrack?.muted == true) 0f else (vocalTrack?.volume ?: 0.9f)
            val master = state.masterVolume

            for (i in 0 until maxLen) {
                var s = 0f
                if (beat != null && i < beat.size) s += beat[i] * beatVol
                if (vocal != null && i < vocal.size) s += vocal[i] * vocalVol
                mix[i] = (s * master).coerceIn(-1f, 1f)
            }

            val outDir = context.getExternalFilesDir(null) ?: context.filesDir
            val file = File(outDir, "${state.projectName.replace(" ", "_")}_master.wav")
            val ok = WavFileHelper.writeWav16(file, mix, 48000)
            _uiState.update {
                it.copy(
                    statusMessage = if (ok) "Exporté : ${file.name} (${maxLen / 48000}s)" else "Erreur lors de l'export WAV"
                )
            }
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

    private fun finalizeRecording() {
        if (recordingAccumulator.isNotEmpty()) {
            val arr = recordingAccumulator.toFloatArray()
            vocalSamples = arr
            NativeAudioEngine.nativeLoadTrackAudio(1, arr)
            _uiState.update { state ->
                state.copy(
                    tracks = state.tracks.map { if (it.id == 1) it.copy(hasAudio = true) else it },
                    statusMessage = "Voix enregistrée (${arr.size / 48000}s) sur Voix lead"
                )
            }
        }
    }

    fun stop() {
        val wasRecording = _uiState.value.isRecording
        NativeAudioEngine.nativeSetPlaying(false)
        NativeAudioEngine.nativeSetRecording(false)
        _uiState.update { it.copy(isPlaying = false, isRecording = false, playheadSeconds = 0f) }
        if (wasRecording) finalizeRecording()
    }

    fun toggleRecord() {
        val next = !_uiState.value.isRecording
        if (next) {
            recordingAccumulator.clear()
            NativeAudioEngine.nativeSetRecording(true)
            if (!_uiState.value.isPlaying) {
                NativeAudioEngine.nativeSetPlaying(true)
            }
            _uiState.update { it.copy(isRecording = true, isPlaying = true, statusMessage = "Enregistrement micro actif...") }
        } else {
            NativeAudioEngine.nativeSetRecording(false)
            _uiState.update { it.copy(isRecording = false) }
            finalizeRecording()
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
            val updated = state.tracks.map {
                if (it.id == trackId) {
                    NativeAudioEngine.nativeSetTrackParams(trackId, volume, it.muted, it.solo)
                    it.copy(volume = volume)
                } else it
            }
            state.copy(tracks = updated)
        }
    }

    fun toggleTrackMute(trackId: Int) {
        _uiState.update { state ->
            val updated = state.tracks.map {
                if (it.id == trackId) {
                    val m = !it.muted
                    NativeAudioEngine.nativeSetTrackParams(trackId, it.volume, m, it.solo)
                    it.copy(muted = m)
                } else it
            }
            state.copy(tracks = updated)
        }
    }

    fun toggleTrackSolo(trackId: Int) {
        _uiState.update { state ->
            val updated = state.tracks.map {
                if (it.id == trackId) {
                    val s = !it.solo
                    NativeAudioEngine.nativeSetTrackParams(trackId, it.volume, it.muted, s)
                    it.copy(solo = s)
                } else it
            }
            state.copy(tracks = updated)
        }
    }

    override fun onCleared() {
        super.onCleared()
        NativeAudioEngine.nativeStop()
    }
}
