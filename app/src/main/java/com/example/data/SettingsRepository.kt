package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CameraPerspective
import com.example.model.GameMapId
import com.example.model.GameSettings
import com.example.model.GraphicsQuality
import com.example.model.HudButtonConfig
import com.example.model.HudButtonId
import com.example.model.OperatorSkin
import com.example.model.OperatorTier
import com.example.model.WeaponFinishTier
import com.example.model.WeaponSkin
import com.example.model.WeaponType
import com.example.model.defaultHudLayout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "call_of_fire_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val PLAYER_NAME = stringPreferencesKey("player_name")
        val LOOK_SENS = floatPreferencesKey("look_sens")
        val ADS_SENS = floatPreferencesKey("ads_sens")
        val SNIPER_SENS = floatPreferencesKey("sniper_sens")
        val GRAPHICS = stringPreferencesKey("graphics")
        val TARGET_FPS = intPreferencesKey("target_fps")
        val FOV = floatPreferencesKey("fov")
        val VIEWMODEL_FOV = floatPreferencesKey("viewmodel_fov")
        val CAMERA_PERSPECTIVE = stringPreferencesKey("camera_perspective")
        val TPP_DISTANCE = floatPreferencesKey("tpp_distance")
        val TPP_SHOULDER = floatPreferencesKey("tpp_shoulder")
        val TPP_HEIGHT = floatPreferencesKey("tpp_height")
        val AIM_ASSIST = booleanPreferencesKey("aim_assist")
        val SHOW_FPS = booleanPreferencesKey("show_fps")
        val DYNAMIC_SHADOWS = booleanPreferencesKey("dynamic_shadows")
        val MUZZLE_PARTICLES = booleanPreferencesKey("muzzle_particles")
        val MASTER_VOL = floatPreferencesKey("master_vol")
        val SFX_VOL = floatPreferencesKey("sfx_vol")
        val HITMARKER_SND = booleanPreferencesKey("hitmarker_snd")
        val AUTO_SPRINT = booleanPreferencesKey("auto_sprint")
        val LEFT_FIRE = booleanPreferencesKey("left_fire")
        val PRIMARY_WEAPON = stringPreferencesKey("primary_weapon")
        val SECONDARY_WEAPON = stringPreferencesKey("secondary_weapon")
        val WEAPON_FINISH_TIER = stringPreferencesKey("weapon_finish_tier")
        val OPERATOR_TIER = stringPreferencesKey("operator_tier")
        val SNIPER_SKIN = stringPreferencesKey("sniper_skin")
        val SHOTGUN_SKIN = stringPreferencesKey("shotgun_skin")
        val KARAMBIT_SKIN = stringPreferencesKey("karambit_skin")
        val SABER_SKIN = stringPreferencesKey("saber_skin")
        val OPERATOR_SKIN = stringPreferencesKey("operator_skin")
        val SELECTED_MAP = stringPreferencesKey("selected_map")

        fun hudX(id: HudButtonId) = floatPreferencesKey("hud_${id.name}_x")
        fun hudY(id: HudButtonId) = floatPreferencesKey("hud_${id.name}_y")
        fun hudScale(id: HudButtonId) = floatPreferencesKey("hud_${id.name}_scale")
        fun hudAlpha(id: HudButtonId) = floatPreferencesKey("hud_${id.name}_alpha")
    }

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        val hud = HudButtonId.entries.associateWith { id ->
            HudButtonConfig(
                xFraction = prefs[Keys.hudX(id)] ?: id.defaultX,
                yFraction = prefs[Keys.hudY(id)] ?: id.defaultY,
                scale = prefs[Keys.hudScale(id)] ?: id.defaultScale,
                alpha = prefs[Keys.hudAlpha(id)] ?: id.defaultAlpha
            )
        }
        GameSettings(
            playerName = prefs[Keys.PLAYER_NAME] ?: "GHOST-01",
            lookSensitivity = prefs[Keys.LOOK_SENS] ?: 1.0f,
            adsSensitivity = prefs[Keys.ADS_SENS] ?: 0.75f,
            sniperScopeSensitivity = prefs[Keys.SNIPER_SENS] ?: 0.52f,
            graphicsQuality = prefs[Keys.GRAPHICS]?.let {
                runCatching { GraphicsQuality.valueOf(it) }.getOrNull()
            } ?: GraphicsQuality.HIGH,
            targetFps = prefs[Keys.TARGET_FPS] ?: 60,
            fovDegrees = prefs[Keys.FOV] ?: 82f,
            viewmodelFovDegrees = prefs[Keys.VIEWMODEL_FOV] ?: 74f,
            cameraPerspective = prefs[Keys.CAMERA_PERSPECTIVE]?.let {
                runCatching { CameraPerspective.valueOf(it) }.getOrNull()
            } ?: CameraPerspective.FIRST_PERSON,
            tppDistance = prefs[Keys.TPP_DISTANCE] ?: 2.95f,
            tppShoulderOffset = prefs[Keys.TPP_SHOULDER] ?: 0.56f,
            tppHeightOffset = prefs[Keys.TPP_HEIGHT] ?: 0.26f,
            aimAssistEnabled = prefs[Keys.AIM_ASSIST] ?: true,
            showFps = prefs[Keys.SHOW_FPS] ?: true,
            dynamicShadows = prefs[Keys.DYNAMIC_SHADOWS] ?: true,
            muzzleParticles = prefs[Keys.MUZZLE_PARTICLES] ?: true,
            masterVolume = prefs[Keys.MASTER_VOL] ?: 0.85f,
            sfxVolume = prefs[Keys.SFX_VOL] ?: 0.90f,
            hitmarkerSound = prefs[Keys.HITMARKER_SND] ?: true,
            autoSprint = prefs[Keys.AUTO_SPRINT] ?: true,
            leftFireEnabled = prefs[Keys.LEFT_FIRE] ?: false,
            primaryWeapon = prefs[Keys.PRIMARY_WEAPON]?.let { runCatching { WeaponType.valueOf(it) }.getOrNull() }
                ?: WeaponType.M4,
            secondaryWeapon = prefs[Keys.SECONDARY_WEAPON]?.let { runCatching { WeaponType.valueOf(it) }.getOrNull() }
                ?: WeaponType.DL_Q33,
            weaponFinishTier = prefs[Keys.WEAPON_FINISH_TIER]?.let { runCatching { WeaponFinishTier.valueOf(it) }.getOrNull() }
                ?: WeaponFinishTier.MYTHIC,
            operatorTier = prefs[Keys.OPERATOR_TIER]?.let { runCatching { OperatorTier.valueOf(it) }.getOrNull() }
                ?: OperatorTier.MYTHIC,
            sniperSkin = prefs[Keys.SNIPER_SKIN]?.let { runCatching { WeaponSkin.valueOf(it) }.getOrNull() }
                ?: WeaponSkin.SNIPER_LOTUS_FLAMES,
            shotgunSkin = prefs[Keys.SHOTGUN_SKIN]?.let { runCatching { WeaponSkin.valueOf(it) }.getOrNull() }
                ?: WeaponSkin.SHOTGUN_GLORIOUS_BLAZE,
            karambitSkin = prefs[Keys.KARAMBIT_SKIN]?.let { runCatching { WeaponSkin.valueOf(it) }.getOrNull() }
                ?: WeaponSkin.KARAMBIT_CRIMSON_CLAW,
            saberSkin = prefs[Keys.SABER_SKIN]?.let { runCatching { WeaponSkin.valueOf(it) }.getOrNull() }
                ?: WeaponSkin.SABER_KYBER_CYAN,
            operatorSkin = prefs[Keys.OPERATOR_SKIN]?.let { runCatching { OperatorSkin.valueOf(it) }.getOrNull() }
                ?: OperatorSkin.GHOST_ETERNAL,
            selectedMap = prefs[Keys.SELECTED_MAP]?.let { runCatching { GameMapId.valueOf(it) }.getOrNull() }
                ?: GameMapId.CROSSFIRE,
            hudLayout = hud
        )
    }

    suspend fun saveSettings(settings: GameSettings) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PLAYER_NAME] = settings.playerName
            prefs[Keys.LOOK_SENS] = settings.lookSensitivity
            prefs[Keys.ADS_SENS] = settings.adsSensitivity
            prefs[Keys.SNIPER_SENS] = settings.sniperScopeSensitivity
            prefs[Keys.GRAPHICS] = settings.graphicsQuality.name
            prefs[Keys.TARGET_FPS] = settings.targetFps
            prefs[Keys.FOV] = settings.fovDegrees
            prefs[Keys.VIEWMODEL_FOV] = settings.viewmodelFovDegrees
            prefs[Keys.CAMERA_PERSPECTIVE] = settings.cameraPerspective.name
            prefs[Keys.TPP_DISTANCE] = settings.tppDistance
            prefs[Keys.TPP_SHOULDER] = settings.tppShoulderOffset
            prefs[Keys.TPP_HEIGHT] = settings.tppHeightOffset
            prefs[Keys.AIM_ASSIST] = settings.aimAssistEnabled
            prefs[Keys.SHOW_FPS] = settings.showFps
            prefs[Keys.DYNAMIC_SHADOWS] = settings.dynamicShadows
            prefs[Keys.MUZZLE_PARTICLES] = settings.muzzleParticles
            prefs[Keys.MASTER_VOL] = settings.masterVolume
            prefs[Keys.SFX_VOL] = settings.sfxVolume
            prefs[Keys.HITMARKER_SND] = settings.hitmarkerSound
            prefs[Keys.AUTO_SPRINT] = settings.autoSprint
            prefs[Keys.LEFT_FIRE] = settings.leftFireEnabled
            prefs[Keys.PRIMARY_WEAPON] = settings.primaryWeapon.name
            prefs[Keys.SECONDARY_WEAPON] = settings.secondaryWeapon.name
            prefs[Keys.WEAPON_FINISH_TIER] = settings.weaponFinishTier.name
            prefs[Keys.OPERATOR_TIER] = settings.operatorTier.name
            prefs[Keys.SNIPER_SKIN] = settings.sniperSkin.name
            prefs[Keys.SHOTGUN_SKIN] = settings.shotgunSkin.name
            prefs[Keys.KARAMBIT_SKIN] = settings.karambitSkin.name
            prefs[Keys.SABER_SKIN] = settings.saberSkin.name
            prefs[Keys.OPERATOR_SKIN] = settings.operatorSkin.name
            prefs[Keys.SELECTED_MAP] = settings.selectedMap.name
            settings.hudLayout.forEach { (id, cfg) ->
                prefs[Keys.hudX(id)] = cfg.xFraction
                prefs[Keys.hudY(id)] = cfg.yFraction
                prefs[Keys.hudScale(id)] = cfg.scale
                prefs[Keys.hudAlpha(id)] = cfg.alpha
            }
        }
    }

    suspend fun resetHudLayout(current: GameSettings) {
        saveSettings(current.copy(hudLayout = defaultHudLayout()))
    }
}
