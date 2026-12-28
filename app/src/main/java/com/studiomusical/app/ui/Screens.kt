package com.studiomusical.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studiomusical.app.ui.theme.*

val AccentGreen = Color(0xFF10B981)

@Composable
fun TransportBar(
    state: StudioUiState,
    onPlayPause: () -> Unit,
    onStop: () -> Unit,
    onRecord: () -> Unit,
    onLoop: () -> Unit,
    onMetronome: () -> Unit,
    onBpmChange: (Int) -> Unit,
    onOpenAudioRouting: () -> Unit
) {
    val totalSec = state.playheadSeconds.toInt()
    val mins = totalSec / 60
    val secs = totalSec % 60
    val centis = ((state.playheadSeconds - totalSec) * 100).toInt().coerceIn(0, 99)
    val timecode = String.format("%02d:%02d:%02d", mins, secs, centis)

    Surface(
        color = SurfaceDark,
        tonalElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(timecode, color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    "${state.bpm} BPM · ${state.musicalKey}",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { onBpmChange(state.bpm + 2) }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.HeadsetMic,
                        contentDescription = "Micro & Écoute",
                        tint = AccentPink,
                        modifier = Modifier.size(22.dp).clickable { onOpenAudioRouting() }
                    )
                    Icon(Icons.Default.Undo, contentDescription = "Annuler", tint = TextSecondary, modifier = Modifier.size(20.dp))
                    Icon(Icons.Default.Redo, contentDescription = "Rétablir", tint = TextSecondary, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onLoop,
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(if (state.isLooping) AccentCyan.copy(0.25f) else SurfaceElevated)
                ) {
                    Icon(Icons.Default.Replay, contentDescription = "Boucle", tint = if (state.isLooping) AccentCyan else TextPrimary)
                }
                IconButton(
                    onClick = onStop,
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(SurfaceElevated)
                ) {
                    Icon(Icons.Default.Stop, contentDescription = "Stop", tint = TextPrimary)
                }
                IconButton(
                    onClick = onPlayPause,
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(AccentViolet)
                ) {
                    Icon(
                        if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Lecture",
                        tint = TextPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                IconButton(
                    onClick = onRecord,
                    modifier = Modifier.size(52.dp).clip(CircleShape).background(if (state.isRecording) RecordRed else RecordRed.copy(0.85f))
                ) {
                    Icon(Icons.Default.FiberManualRecord, contentDescription = "REC", tint = TextPrimary)
                }
                IconButton(
                    onClick = onMetronome,
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(if (state.metronomeEnabled) AccentPink.copy(0.25f) else SurfaceElevated)
                ) {
                    Icon(Icons.Default.Timer, contentDescription = "Métronome", tint = if (state.metronomeEnabled) AccentPink else TextPrimary)
                }
            }
        }
    }
}

@Composable
fun ProjetsScreen(state: StudioUiState, onSelectTemplate: (String) -> Unit, onImportBeat: () -> Unit) {
    val templates = listOf(
        "Afrobeat" to AccentPink,
        "Rap" to AccentViolet,
        "Trap" to AccentCyan,
        "Gospel" to AccentGreen,
        "R&B" to AccentPink
    )
    val recents = listOf(
        Triple("Soleil de Lomé", "104 BPM · Sol majeur", AccentPink),
        Triple("Nuit blanche", "140 BPM · La mineur", AccentViolet),
        Triple("Merci", "90 BPM · Do majeur", AccentGreen),
        Triple("Sans titre", "120 BPM · Ré mineur", AccentCyan)
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Projets", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
        item {
            Button(
                onClick = { onSelectTemplate("Afrobeat") },
                colors = ButtonDefaults.buttonColors(containerColor = AccentViolet),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("+ Nouveau projet", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Text("Modèles", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    templates.take(3).forEach { (name, color) ->
                        TemplateCard(name, color, state.selectedTemplate == name, Modifier.weight(1f)) { onSelectTemplate(name) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    templates.drop(3).forEach { (name, color) ->
                        TemplateCard(name, color, state.selectedTemplate == name, Modifier.weight(1f)) { onSelectTemplate(name) }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceDark)
                            .border(1.dp, SurfaceElevated, RoundedCornerShape(12.dp))
                            .clickable { onImportBeat() }
                    ) {
                        Text("Importer", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
            }
        }
        item {
            Text("Projets récents", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
        items(recents) { (title, meta, color) ->
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().clickable { }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(color))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(meta, color = TextSecondary, fontSize = 12.sp)
                    }
                    Icon(Icons.Default.PlayArrow, contentDescription = "Ouvrir", tint = TextPrimary)
                }
            }
        }
    }
}

@Composable
fun TemplateCard(name: String, color: Color, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDark)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) color else SurfaceElevated, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(modifier = Modifier.width(24.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Text(name, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
fun BeatScreen(
    state: StudioUiState,
    onTriggerPad: (Int) -> Unit,
    onToggleStep: (Int, Int) -> Unit
) {
    var subTab by remember { mutableStateOf("Pads") }
    val subTabs = listOf("Pads", "Séquenceur", "Piano roll", "Synthé")
    val padNames = listOf(
        "Kick" to AccentPink, "Snare" to AccentPink, "Clap" to AccentPink,
        "Rim" to AccentViolet, "Hat" to AccentViolet, "Open hat" to AccentViolet,
        "Shaker" to AccentCyan, "Conga" to AccentCyan, "808" to AccentCyan,
        "Tom" to AccentGreen, "Perc" to AccentGreen, "FX" to AccentGreen
    )
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Beat", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            subTabs.forEach { t ->
                val sel = subTab == t
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) AccentViolet else SurfaceDark)
                        .clickable { subTab = t }
                ) {
                    Text(t, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Kit : Afro 01 ▾", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text("Swing 56 %", color = TextSecondary, fontSize = 13.sp)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in 0 until 4) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 3) {
                        val idx = row * 3 + col
                        val (name, color) = padNames[idx]
                        val filled = idx == 0 || idx == 4
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (filled) color else SurfaceDark)
                                .border(1.5.dp, color, RoundedCornerShape(12.dp))
                                .clickable { onTriggerPad(idx) }
                        ) {
                            Text(name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text("Pattern A · 16 pas", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(modifier = Modifier.height(8.dp))
        val seqRows = listOf("Kick" to AccentPink, "Snare" to AccentViolet, "Hat" to AccentCyan, "808" to AccentGreen)
        seqRows.forEachIndexed { rIdx, (label, color) ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                Text(label, color = TextSecondary, fontSize = 11.sp, modifier = Modifier.width(46.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                    for (step in 0 until 16) {
                        val active = state.sequencerGrid.getOrNull(rIdx)?.getOrNull(step) == true
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) color else SurfaceElevated)
                                .clickable { onToggleStep(rIdx, step) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StudioScreen(
    state: StudioUiState,
    onAddTrack: () -> Unit,
    onToggleMute: (Int) -> Unit,
    onToggleSolo: (Int) -> Unit
) {
    val actions = listOf("Sélect.", "Couper", "Fondu", "Copier", "+ Piste")
    var selectedAction by remember { mutableStateOf("Sélect.") }
    val trackColors = listOf(AccentViolet, AccentPink, AccentCyan, AccentGreen, AccentPink)

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Studio", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            actions.forEach { act ->
                val sel = selectedAction == act
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) AccentViolet else SurfaceDark)
                        .clickable {
                            selectedAction = act
                            if (act == "+ Piste") onAddTrack()
                        }
                        .padding(horizontal = 12.dp)
                ) {
                    Text(act, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.tracks.size) { idx ->
                val track = state.tracks[idx]
                val color = trackColors[idx % trackColors.size]
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().height(82.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .width(104.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SurfaceDark)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(track.name, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (track.muted) RecordRed else SurfaceElevated)
                                    .clickable { onToggleMute(track.id) }
                            ) { Text("M", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (track.solo) AccentCyan else SurfaceElevated)
                                    .clickable { onToggleSolo(track.id) }
                            ) { Text("S", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SurfaceDark)
                            .border(1.dp, color, RoundedCornerShape(10.dp))
                            .padding(8.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val bars = 28
                            val step = size.width / bars
                            for (i in 0 until bars) {
                                val h = (0.2f + 0.7f * kotlin.math.abs(kotlin.math.sin((i + idx) * 0.7f))) * size.height
                                drawLine(
                                    color = color,
                                    start = Offset(i * step + 4f, (size.height - h) / 2f),
                                    end = Offset(i * step + 4f, (size.height + h) / 2f),
                                    strokeWidth = 4f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VoixScreen(state: StudioUiState) {
    var subTab by remember { mutableStateOf("Auto-tune") }
    var mode by remember { mutableStateOf("Robot") }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Voix lead", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("Auto-tune", "Nettoyage", "Effets").forEach { t ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (subTab == t) AccentViolet else SurfaceDark).clickable { subTab = t }
                ) { Text(t, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("Naturel", "Robot").forEach { m ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (mode == m) AccentPink else SurfaceDark).clickable { mode = m }
                ) { Text(m, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        // Pitch curve card
        Box(
            modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceDark).padding(12.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val path = Path().apply {
                    moveTo(0f, size.height * 0.8f)
                    cubicTo(size.width * 0.25f, size.height * 0.2f, size.width * 0.4f, size.height * 0.9f, size.width * 0.6f, size.height * 0.3f)
                    cubicTo(size.width * 0.75f, size.height * 0.1f, size.width * 0.85f, size.height * 0.6f, size.width, size.height * 0.4f)
                }
                drawPath(path, color = AccentCyan, style = Stroke(width = 5f, cap = StrokeCap.Round))
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            KnobBadge("0 ms", "Retune speed", AccentPink)
            KnobBadge("20 %", "Humanize", AccentPink)
            KnobBadge("40 %", "Vibrato", AccentPink)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            KnobBadge("0", "Formants", AccentCyan)
            KnobBadge("100 %", "Intensité", AccentCyan)
            KnobBadge("80 %", "Dry / Wet", AccentCyan)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = { },
            colors = ButtonDefaults.buttonColors(containerColor = AccentViolet),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("Appliquer à la piste", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@Composable
fun KnobBadge(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(64.dp).clip(CircleShape).background(SurfaceDark).border(3.dp, color, CircleShape)
        ) {
            Text(value, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, color = TextSecondary, fontSize = 11.sp)
    }
}

@Composable
fun MixScreen(
    state: StudioUiState,
    onTrackVolume: (Int, Float) -> Unit,
    onToggleMute: (Int) -> Unit,
    onToggleSolo: (Int) -> Unit,
    onMasterVolume: (Float) -> Unit,
    onExportWav: () -> Unit
) {
    var subTab by remember { mutableStateOf("Console") }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(if (subTab == "Mastering") "Mastering" else "Mix", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("Console", "Mastering", "Export").forEach { t ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (subTab == t) AccentViolet else SurfaceDark).clickable { subTab = t }
                ) { Text(t, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        when (subTab) {
            "Console" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                    val channels = listOf("Beat" to AccentViolet, "Lead" to AccentPink, "Double" to AccentCyan, "Chœurs" to AccentGreen, "Master" to TextPrimary)
                    channels.forEachIndexed { idx, (name, color) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(SurfaceDark).padding(6.dp)
                        ) {
                            Text(name, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("EQ", "Comp", "Reverb").forEach { fx ->
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxWidth().height(24.dp).clip(RoundedCornerShape(6.dp)).background(SurfaceElevated)
                                    ) { Text(fx, color = TextPrimary, fontSize = 10.sp) }
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(36.dp).clip(CircleShape).border(2.dp, color, CircleShape)
                            ) { Text("C", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            Box(
                                modifier = Modifier.width(14.dp).weight(1f).padding(vertical = 8.dp).clip(RoundedCornerShape(7.dp)).background(SurfaceElevated)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().fillMaxHeight(0.65f).align(Alignment.BottomCenter).clip(RoundedCornerShape(7.dp)).background(AccentGreen)
                                )
                            }
                            Text(if (idx == 1) "+0.0 dB" else "-3.9 dB", color = TextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }
            "Mastering" -> {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("Afro", "Rap", "Gospel", "R&B").forEachIndexed { i, p ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(10.dp))
                                    .background(if (i == 0) AccentPink else SurfaceDark)
                            ) { Text(p, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                            Text("Volume perçu", color = TextSecondary, fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("-14,0 LUFS", color = AccentGreen, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                Text("True peak -1,0 dB", color = TextPrimary, fontSize = 13.sp)
                            }
                        }
                    }
                    Button(
                        onClick = { subTab = "Export" },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentViolet),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) { Text("Exporter le morceau", fontWeight = FontWeight.Bold) }
                }
            }
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf("WAV 24-bit / 48 kHz", "MP3 320 kbps", "FLAC Sans perte", "AAC 256 kbps", "Stems multipistes (ZIP)").forEach { fmt ->
                        Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), modifier = Modifier.fillMaxWidth().clickable { onExportWav() }) {
                            Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(fmt, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                Icon(Icons.Default.FileUpload, contentDescription = null, tint = AccentCyan)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AudioRoutingDialog(
    state: StudioUiState,
    onSelectInput: (com.studiomusical.app.audio.AudioDeviceItem) -> Unit,
    onSelectOutput: (com.studiomusical.app.audio.AudioDeviceItem) -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = {
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Micro & Écoute", color = TextPrimary, fontWeight = FontWeight.Bold)
                TextButton(onClick = onRefresh) { Text("Actualiser", color = AccentCyan) }
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Microphone (Entrée)", color = AccentPink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                state.inputDevices.forEach { dev ->
                    val sel = dev.id == state.selectedInputId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) AccentViolet.copy(0.3f) else SurfaceElevated)
                            .clickable { onSelectInput(dev) }
                            .padding(10.dp)
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null, tint = if (sel) AccentPink else TextSecondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(dev.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(dev.typeLabel, color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Écoute / Casque (Sortie)", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                state.outputDevices.forEach { dev ->
                    val sel = dev.id == state.selectedOutputId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) AccentCyan.copy(0.25f) else SurfaceElevated)
                            .clickable { onSelectOutput(dev) }
                            .padding(10.dp)
                    ) {
                        Icon(Icons.Default.Headphones, contentDescription = null, tint = if (sel) AccentCyan else TextSecondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(dev.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(dev.typeLabel, color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)) {
                Text("Fermer")
            }
        }
    )
}
