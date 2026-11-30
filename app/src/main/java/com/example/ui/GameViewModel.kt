package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.TacticalAudioEngine
import com.example.data.SettingsRepository
import com.example.engine.GameEngine
import com.example.model.BotDifficulty
import com.example.model.CameraPerspective
import com.example.model.GameMapId
import com.example.model.GameSettings
import com.example.model.HudButtonConfig
import com.example.model.HudButtonId
import com.example.model.HudState
import com.example.model.MatchMode
import com.example.model.OperatorSkin
import com.example.model.OperatorTier
import com.example.model.Team
import com.example.model.WeaponFinishTier
import com.example.model.WeaponSkin
import com.example.model.WeaponType
import com.example.network.HotspotMultiplayerManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class AppScreen {
    HOME,
    HOTSPOT_LOBBY,
    SETTINGS,
    IN_GAME
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    val audioEngine = TacticalAudioEngine()
    val gameEngine = GameEngine(audioEngine)
    val hotspotManager = HotspotMultiplayerManager(gameEngine)

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _returnScreenFromSettings = MutableStateFlow(AppScreen.HOME)

    private val _settings = MutableStateFlow(GameSettings())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val _selectedWeapon = MutableStateFlow(WeaponType.M4)
    val selectedWeapon: StateFlow<WeaponType> = _selectedWeapon.asStateFlow()

    private val _selectedDifficulty = MutableStateFlow(BotDifficulty.NORMAL)
    val selectedDifficulty: StateFlow<BotDifficulty> = _selectedDifficulty.asStateFlow()

    private val _selectedTeam = MutableStateFlow(Team.BLUE)
    val selectedTeam: StateFlow<Team> = _selectedTeam.asStateFlow()

    private val _selectedScoreLimit = MutableStateFlow(40)
    val selectedScoreLimit: StateFlow<Int> = _selectedScoreLimit.asStateFlow()

    private val _hudState = MutableStateFlow(HudState())
    val hudState: StateFlow<HudState> = _hudState.asStateFlow()

    private val _fps = MutableStateFlow(60)
    val fps: StateFlow<Int> = _fps.asStateFlow()

    private val _frameMs = MutableStateFlow(16.6f)
    val frameMs: StateFlow<Float> = _frameMs.asStateFlow()

    private val _isMatchPaused = MutableStateFlow(false)
    val isMatchPaused: StateFlow<Boolean> = _isMatchPaused.asStateFlow()

    private val settingsWriteMutex = Mutex()
    @Volatile
    private var hasLocalSettingsMutation = false

    init {
        audioEngine.startMixer()
        viewModelScope.launch {
            val loaded = runCatching { settingsRepo.settingsFlow.first() }.getOrNull()
            if (loaded != null && !hasLocalSettingsMutation) {
                _settings.value = loaded
                _selectedWeapon.value = loaded.primaryWeapon
                gameEngine.settings = loaded
                audioEngine.updateVolumes(loaded.masterVolume, loaded.sfxVolume, loaded.hitmarkerSound)
            }
        }

        // Poll HudState smoothly at ~30Hz while in-game
        viewModelScope.launch {
            while (isActive) {
                if (_currentScreen.value == AppScreen.IN_GAME) {
                    _hudState.value = gameEngine.captureHudState()
                }
                delay(33L)
            }
        }

        // Auto-enter IN_GAME when Hotspot lobby launches
        viewModelScope.launch {
            hotspotManager.matchLaunched.collect { launched ->
                if (launched) {
                    _isMatchPaused.value = false
                    _currentScreen.value = AppScreen.IN_GAME
                }
            }
        }
    }

    fun selectWeapon(weapon: WeaponType) {
        selectPrimaryWeapon(weapon)
    }

    fun selectPrimaryWeapon(weapon: WeaponType) {
        audioEngine.playUiClick()
        updateSettings { cur ->
            val nextSec = if (cur.secondaryWeapon == weapon) cur.primaryWeapon else cur.secondaryWeapon
            cur.copy(primaryWeapon = weapon, secondaryWeapon = nextSec)
        }
        _selectedWeapon.value = weapon
        hotspotManager.updateLocalWeapon(weapon)
    }

    fun selectSecondaryWeapon(weapon: WeaponType) {
        audioEngine.playUiClick()
        updateSettings { cur ->
            val nextPrim = if (cur.primaryWeapon == weapon) cur.secondaryWeapon else cur.primaryWeapon
            cur.copy(primaryWeapon = nextPrim, secondaryWeapon = weapon)
        }
        _selectedWeapon.value = _settings.value.primaryWeapon
        hotspotManager.updateLocalWeapon(_settings.value.primaryWeapon)
    }

    fun selectWeaponFinishTier(tier: WeaponFinishTier) {
        audioEngine.playUiClick()
        updateSettings { cur -> cur.copy(weaponFinishTier = tier) }
    }

    fun selectOperatorTier(tier: OperatorTier) {
        audioEngine.playUiClick()
        updateSettings { cur -> cur.copy(operatorTier = tier) }
    }

    fun selectWeaponSkin(skin: WeaponSkin) {
        audioEngine.playUiClick()
        updateSettings { cur ->
            when (skin.weapon) {
                WeaponType.DL_Q33 -> cur.copy(sniperSkin = skin)
                WeaponType.KRM_262 -> cur.copy(shotgunSkin = skin)
                WeaponType.KARAMBIT -> cur.copy(karambitSkin = skin)
                WeaponType.STAR_SABER -> cur.copy(saberSkin = skin)
                else -> cur
            }
        }
    }

    fun selectOperator(skin: OperatorSkin) {
        audioEngine.playUiClick()
        updateSettings { cur -> cur.copy(operatorSkin = skin) }
    }

    fun selectMap(mapId: GameMapId) {
        audioEngine.playUiClick()
        updateSettings { cur -> cur.copy(selectedMap = mapId) }
    }

    fun updatePlayerName(name: String) {
        val cleaned = name.take(16)
        updateSettings { cur -> cur.copy(playerName = cleaned.ifBlank { "GHOST-01" }) }
    }

    fun selectDifficulty(difficulty: BotDifficulty) {
        audioEngine.playUiClick()
        _selectedDifficulty.value = difficulty
        hotspotManager.updateDifficulty(difficulty)
    }

    fun selectTeam(team: Team) {
        audioEngine.playUiClick()
        _selectedTeam.value = team
    }

    fun selectScoreLimit(limit: Int) {
        audioEngine.playUiClick()
        _selectedScoreLimit.value = limit
    }

    fun deployOffline5v5() {
        audioEngine.playUiClick()
        hotspotManager.stopAll()
        val cur = _settings.value
        gameEngine.startOfflineMatch(
            difficulty = _selectedDifficulty.value,
            playerWeapon = cur.primaryWeapon,
            playerTeam = _selectedTeam.value,
            targetScore = _selectedScoreLimit.value,
            mapId = cur.selectedMap,
            secondaryWeapon = cur.secondaryWeapon
        )
        _isMatchPaused.value = false
        _currentScreen.value = AppScreen.IN_GAME
    }

    fun openHotspotLobby() {
        hotspotManager.startDiscoveryScan()
        _currentScreen.value = AppScreen.HOTSPOT_LOBBY
    }

    fun openSettings(from: AppScreen = _currentScreen.value) {
        _returnScreenFromSettings.value = from
        if (from == AppScreen.IN_GAME) {
            _isMatchPaused.value = true
        }
        _currentScreen.value = AppScreen.SETTINGS
    }

    fun closeSettings() {
        val dest = _returnScreenFromSettings.value
        if (dest == AppScreen.IN_GAME) {
            _isMatchPaused.value = false
        }
        _currentScreen.value = dest
    }

    fun exitToHome() {
        hotspotManager.stopAll()
        _isMatchPaused.value = false
        _currentScreen.value = AppScreen.HOME
    }

    fun togglePause() {
        _isMatchPaused.value = !_isMatchPaused.value
    }

    fun setPaused(paused: Boolean) {
        _isMatchPaused.value = paused
    }

    fun updateFps(fpsVal: Int, frameTimeMs: Float) {
        _fps.value = fpsVal
        _frameMs.value = frameTimeMs
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        hasLocalSettingsMutation = true
        val updated = transform(_settings.value)
        _settings.value = updated
        _selectedWeapon.value = updated.primaryWeapon
        gameEngine.settings = updated
        audioEngine.updateVolumes(updated.masterVolume, updated.sfxVolume, updated.hitmarkerSound)
        viewModelScope.launch {
            settingsWriteMutex.withLock {
                settingsRepo.saveSettings(_settings.value)
            }
        }
    }

    fun togglePerspective() {
        audioEngine.playUiClick()
        updateSettings { cur ->
            val next = if (cur.cameraPerspective == CameraPerspective.FIRST_PERSON) {
                CameraPerspective.THIRD_PERSON
            } else {
                CameraPerspective.FIRST_PERSON
            }
            cur.copy(cameraPerspective = next)
        }
    }

    fun swapTppShoulder() {
        audioEngine.playUiClick()
        updateSettings { cur ->
            val flipped = if (kotlin.math.abs(cur.tppShoulderOffset) < 0.12f) 0.56f else -cur.tppShoulderOffset
            cur.copy(tppShoulderOffset = flipped)
        }
    }

    fun updateHudButton(id: HudButtonId, config: HudButtonConfig) {
        updateSettings { cur ->
            cur.copy(hudLayout = cur.hudLayout + (id to config))
        }
    }

    fun resetHudLayout() {
        updateSettings { cur ->
            cur.copy(hudLayout = com.example.model.defaultHudLayout())
        }
    }

    override fun onCleared() {
        super.onCleared()
        hotspotManager.stopAll()
        audioEngine.shutdown()
    }
}
