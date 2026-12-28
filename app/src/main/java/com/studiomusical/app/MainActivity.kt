package com.studiomusical.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.studiomusical.app.ui.*
import com.studiomusical.app.ui.theme.BgDark
import com.studiomusical.app.ui.theme.StudioMusicalTheme
import com.studiomusical.app.ui.theme.SurfaceDark

class MainActivity : ComponentActivity() {
    private val viewModel: StudioViewModel by viewModels()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startAudioEngine()
        }
    }

    private val importAudioLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBeatFromUri(this, uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        viewModel.refreshAudioDevices(this)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            viewModel.startAudioEngine()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }

        setContent {
            StudioMusicalTheme {
                val state by viewModel.uiState.collectAsState()

                if (state.showAudioRoutingDialog) {
                    AudioRoutingDialog(
                        state = state,
                        onSelectInput = viewModel::selectInputDevice,
                        onSelectOutput = viewModel::selectOutputDevice,
                        onRefresh = { viewModel.refreshAudioDevices(this) },
                        onDismiss = { viewModel.setShowAudioRoutingDialog(false) }
                    )
                }

                Scaffold(
                    containerColor = BgDark,
                    bottomBar = {
                        Column {
                            TransportBar(
                                state = state,
                                onPlayPause = { viewModel.togglePlay() },
                                onStop = { viewModel.stop() },
                                onRecord = { viewModel.toggleRecord() },
                                onLoop = { viewModel.toggleLoop() },
                                onMetronome = { viewModel.toggleMetronome() },
                                onBpmChange = { viewModel.setBpm(it) },
                                onOpenAudioRouting = {
                                    viewModel.refreshAudioDevices(this@MainActivity)
                                    viewModel.setShowAudioRoutingDialog(true)
                                }
                            )
                            NavigationBar(containerColor = SurfaceDark) {
                                StudioTab.entries.forEach { tab ->
                                    val icon = when (tab) {
                                        StudioTab.PROJETS -> Icons.Default.ListAlt
                                        StudioTab.BEAT -> Icons.Default.GridView
                                        StudioTab.STUDIO -> Icons.Default.Waves
                                        StudioTab.VOIX -> Icons.Default.MusicNote
                                        StudioTab.MIX -> Icons.Default.Menu
                                    }
                                    NavigationBarItem(
                                        selected = state.currentTab == tab,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = { Icon(icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        when (state.currentTab) {
                            StudioTab.PROJETS -> ProjetsScreen(
                                state = state,
                                onSelectTemplate = viewModel::selectTemplate,
                                onImportBeat = { importAudioLauncher.launch(arrayOf("audio/*")) }
                            )
                            StudioTab.BEAT -> BeatScreen(state, viewModel::triggerPad, viewModel::toggleSequencerStep)
                            StudioTab.STUDIO -> StudioScreen(
                                state = state,
                                onAddTrack = viewModel::addTrack,
                                onToggleMute = viewModel::toggleTrackMute,
                                onToggleSolo = viewModel::toggleTrackSolo
                            )
                            StudioTab.VOIX -> VoixScreen(state)
                            StudioTab.MIX -> MixScreen(
                                state = state,
                                onTrackVolume = viewModel::updateTrackVolume,
                                onToggleMute = viewModel::toggleTrackMute,
                                onToggleSolo = viewModel::toggleTrackSolo,
                                onMasterVolume = viewModel::setMasterVolume,
                                onExportWav = { viewModel.exportMixdownWav(this@MainActivity) }
                            )
                        }
                    }
                }
            }
        }
    }
}
