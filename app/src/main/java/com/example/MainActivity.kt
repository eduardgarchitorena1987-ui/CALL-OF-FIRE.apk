package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppScreen
import com.example.ui.GameScreenWrapper
import com.example.ui.GameViewModel
import com.example.ui.HomeScreen
import com.example.ui.HotspotLobbyScreen
import com.example.ui.SettingsScreen
import com.example.ui.theme.CallOfFireTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        enableEdgeToEdge()

        // Immersive edge-to-edge tactical experience while preserving safe-drawing padding in menus
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            runCatching {
                display?.supportedModes?.maxByOrNull { it.refreshRate }?.let { bestMode ->
                    window.attributes = window.attributes.apply {
                        preferredDisplayModeId = bestMode.modeId
                    }
                }
            }
        }

        setContent {
            CallOfFireTheme {
                val vm: GameViewModel = viewModel()
                val screen by vm.currentScreen.collectAsState()
                val settings by vm.settings.collectAsState()
                val selectedWeapon by vm.selectedWeapon.collectAsState()
                val selectedDifficulty by vm.selectedDifficulty.collectAsState()
                val selectedTeam by vm.selectedTeam.collectAsState()
                val selectedScoreLimit by vm.selectedScoreLimit.collectAsState()
                val hudState by vm.hudState.collectAsState()
                val fps by vm.fps.collectAsState()
                val frameMs by vm.frameMs.collectAsState()
                val isPaused by vm.isMatchPaused.collectAsState()

                when (screen) {
                    AppScreen.HOME -> HomeScreen(
                        selectedWeapon = settings.primaryWeapon,
                        selectedDifficulty = selectedDifficulty,
                        selectedTeam = selectedTeam,
                        selectedScoreLimit = selectedScoreLimit,
                        settings = settings,
                        onSelectWeapon = vm::selectPrimaryWeapon,
                        onSelectSecondaryWeapon = vm::selectSecondaryWeapon,
                        onSelectFinishTier = vm::selectWeaponFinishTier,
                        onSelectOperatorTier = vm::selectOperatorTier,
                        onSelectSkin = vm::selectWeaponSkin,
                        onSelectOperator = vm::selectOperator,
                        onSelectMap = vm::selectMap,
                        onUpdatePlayerName = vm::updatePlayerName,
                        onTogglePerspective = vm::togglePerspective,
                        onSelectDifficulty = vm::selectDifficulty,
                        onSelectTeam = vm::selectTeam,
                        onSelectScoreLimit = vm::selectScoreLimit,
                        onDeployOffline = vm::deployOffline5v5,
                        onOpenHotspot = vm::openHotspotLobby,
                        onOpenSettings = { vm.openSettings(AppScreen.HOME) }
                    )

                    AppScreen.HOTSPOT_LOBBY -> HotspotLobbyScreen(
                        hotspotManager = vm.hotspotManager,
                        playerName = settings.playerName,
                        selectedWeapon = selectedWeapon,
                        selectedDifficulty = selectedDifficulty,
                        selectedMap = settings.selectedMap,
                        scoreLimit = selectedScoreLimit,
                        onSelectDifficulty = vm::selectDifficulty,
                        onBack = vm::exitToHome
                    )

                    AppScreen.SETTINGS -> SettingsScreen(
                        settings = settings,
                        onUpdateSettings = vm::updateSettings,
                        onUpdateHudButton = vm::updateHudButton,
                        onResetHud = vm::resetHudLayout,
                        onBack = vm::closeSettings
                    )

                    AppScreen.IN_GAME -> GameScreenWrapper(
                        viewModel = vm,
                        settings = settings,
                        hudState = hudState,
                        fps = fps,
                        frameMs = frameMs,
                        isPaused = isPaused
                    )
                }
            }
        }
    }
}
