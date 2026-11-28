package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.MythicGold
import com.example.ui.theme.PhantomRed
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.VanguardBlue

enum class WeaponType(
    val displayName: String,
    val subtitle: String,
    val code: String,
    val magSize: Int,
    val reserveAmmo: Int,
    val fireIntervalSec: Float,
    val reloadDurationSec: Float,
    val baseDamage: Int,
    val headshotMultiplier: Float,
    val pellets: Int,
    val hipSpreadRad: Float,
    val adsSpreadRad: Float,
    val adsFovDeg: Float,
    val recoilPitchDeg: Float,
    val recoilYawDeg: Float,
    val maxRange: Float,
    val statDamage: Float,
    val statRange: Float,
    val statFireRate: Float,
    val statMobility: Float,
    val statControl: Float
) {
    SNIPER(
        displayName = "DL-Q33 LOTUS FLAMES",
        subtitle = "Mythic Bolt-Action Sniper Rifle",
        code = "SNIPER",
        magSize = 5,
        reserveAmmo = 30,
        fireIntervalSec = 1.05f,
        reloadDurationSec = 2.0f,
        baseDamage = 120,
        headshotMultiplier = 2.4f,
        pellets = 1,
        hipSpreadRad = 0.020f,
        adsSpreadRad = 0.0004f,
        adsFovDeg = 22f,
        recoilPitchDeg = 4.2f,
        recoilYawDeg = 0.8f,
        maxRange = 140f,
        statDamage = 0.96f,
        statRange = 0.98f,
        statFireRate = 0.34f,
        statMobility = 0.56f,
        statControl = 0.62f
    ),
    SHOTGUN(
        displayName = "KRM-262 GLORIOUS BLAZE",
        subtitle = "Mythic Mecha Pump Shotgun",
        code = "SHOTGUN",
        magSize = 8,
        reserveAmmo = 40,
        fireIntervalSec = 0.72f,
        reloadDurationSec = 1.75f,
        baseDamage = 26,
        headshotMultiplier = 1.65f,
        pellets = 10,
        hipSpreadRad = 0.048f,
        adsSpreadRad = 0.026f,
        adsFovDeg = 56f,
        recoilPitchDeg = 3.1f,
        recoilYawDeg = 1.2f,
        maxRange = 34f,
        statDamage = 0.92f,
        statRange = 0.36f,
        statFireRate = 0.52f,
        statMobility = 0.88f,
        statControl = 0.78f
    )
}

enum class WeaponSkin(
    val weapon: WeaponType,
    val skinName: String,
    val subtitle: String,
    val baseRgb: Triple<Float, Float, Float>,
    val accentRgb: Triple<Float, Float, Float>,
    val trimRgb: Triple<Float, Float, Float>,
    val glowRgb: Triple<Float, Float, Float>,
    val uiAccent: Color
) {
    SNIPER_LOTUS_FLAMES(
        weapon = WeaponType.SNIPER,
        skinName = "Lotus Flames",
        subtitle = "Mythic Pearl, Crimson & Gold",
        baseRgb = Triple(0.84f, 0.80f, 0.82f),
        accentRgb = Triple(0.88f, 0.14f, 0.20f),
        trimRgb = Triple(0.96f, 0.78f, 0.24f),
        glowRgb = Triple(1.0f, 0.46f, 0.12f),
        uiAccent = CrimsonFire
    ),
    SNIPER_ABYSSAL_FROST(
        weapon = WeaponType.SNIPER,
        skinName = "Abyssal Frost",
        subtitle = "Cryo Titanium & Cyan",
        baseRgb = Triple(0.14f, 0.19f, 0.26f),
        accentRgb = Triple(0.08f, 0.62f, 0.92f),
        trimRgb = Triple(0.76f, 0.88f, 0.98f),
        glowRgb = Triple(0.15f, 0.92f, 1.0f),
        uiAccent = VanguardBlue
    ),
    SNIPER_PHANTOM_GOLD(
        weapon = WeaponType.SNIPER,
        skinName = "Royal Obsidian",
        subtitle = "24K Gold & Carbon",
        baseRgb = Triple(0.10f, 0.10f, 0.12f),
        accentRgb = Triple(0.94f, 0.74f, 0.18f),
        trimRgb = Triple(0.98f, 0.85f, 0.36f),
        glowRgb = Triple(1.0f, 0.24f, 0.22f),
        uiAccent = MythicGold
    ),
    SHOTGUN_GLORIOUS_BLAZE(
        weapon = WeaponType.SHOTGUN,
        skinName = "Glorious Blaze",
        subtitle = "Mecha Olive, Slate & Blaze",
        baseRgb = Triple(0.36f, 0.40f, 0.29f),
        accentRgb = Triple(0.17f, 0.21f, 0.30f),
        trimRgb = Triple(0.92f, 0.17f, 0.15f),
        glowRgb = Triple(1.0f, 0.56f, 0.12f),
        uiAccent = EmberOrange
    ),
    SHOTGUN_CRIMSON_DEVIL(
        weapon = WeaponType.SHOTGUN,
        skinName = "Crimson Devil",
        subtitle = "Mythic Red & Gold",
        baseRgb = Triple(0.12f, 0.13f, 0.16f),
        accentRgb = Triple(0.92f, 0.15f, 0.18f),
        trimRgb = Triple(0.94f, 0.74f, 0.22f),
        glowRgb = Triple(1.0f, 0.46f, 0.12f),
        uiAccent = CrimsonFire
    ),
    SHOTGUN_HELLFIRE_GOLD(
        weapon = WeaponType.SHOTGUN,
        skinName = "Hellfire Gold",
        subtitle = "Molten Gold & Ember",
        baseRgb = Triple(0.24f, 0.18f, 0.10f),
        accentRgb = Triple(0.96f, 0.74f, 0.20f),
        trimRgb = Triple(0.98f, 0.42f, 0.12f),
        glowRgb = Triple(1.0f, 0.58f, 0.14f),
        uiAccent = MythicGold
    ),
    SHOTGUN_TOXIC_VENOM(
        weapon = WeaponType.SHOTGUN,
        skinName = "Toxic Venom",
        subtitle = "Biohazard Neon Core",
        baseRgb = Triple(0.10f, 0.13f, 0.12f),
        accentRgb = Triple(0.14f, 0.86f, 0.38f),
        trimRgb = Triple(0.55f, 0.96f, 0.22f),
        glowRgb = Triple(0.24f, 1.0f, 0.42f),
        uiAccent = TacticalGreen
    );

    companion object {
        fun forWeapon(weapon: WeaponType): List<WeaponSkin> = entries.filter { it.weapon == weapon }
        fun defaultFor(weapon: WeaponType): WeaponSkin =
            if (weapon == WeaponType.SNIPER) SNIPER_LOTUS_FLAMES else SHOTGUN_GLORIOUS_BLAZE
    }
}

enum class BotDifficulty(
    val label: String,
    val subtitle: String,
    val reactionDelaySec: Float,
    val aimJitterRad: Float,
    val fireRateScale: Float,
    val strafeChance: Float,
    val slideChance: Float,
    val jumpShotChance: Float,
    val headshotChance: Float,
    val moveSpeedScale: Float,
    val accent: Color
) {
    EASY(
        label = "Easy",
        subtitle = "Slow reaction, relaxed patrols",
        reactionDelaySec = 0.85f,
        aimJitterRad = 0.14f,
        fireRateScale = 0.62f,
        strafeChance = 0.25f,
        slideChance = 0.05f,
        jumpShotChance = 0.02f,
        headshotChance = 0.05f,
        moveSpeedScale = 0.78f,
        accent = TacticalGreen
    ),
    NORMAL(
        label = "Normal",
        subtitle = "Balanced tactical bots",
        reactionDelaySec = 0.52f,
        aimJitterRad = 0.09f,
        fireRateScale = 0.78f,
        strafeChance = 0.45f,
        slideChance = 0.16f,
        jumpShotChance = 0.08f,
        headshotChance = 0.12f,
        moveSpeedScale = 0.88f,
        accent = VanguardBlue
    ),
    HARD(
        label = "Hard",
        subtitle = "Fast peeks, active flanking",
        reactionDelaySec = 0.32f,
        aimJitterRad = 0.052f,
        fireRateScale = 0.92f,
        strafeChance = 0.68f,
        slideChance = 0.35f,
        jumpShotChance = 0.22f,
        headshotChance = 0.22f,
        moveSpeedScale = 0.96f,
        accent = MythicGold
    ),
    EXTREME(
        label = "Extreme",
        subtitle = "Aggressive slide-peeks & flicks",
        reactionDelaySec = 0.18f,
        aimJitterRad = 0.028f,
        fireRateScale = 1.0f,
        strafeChance = 0.85f,
        slideChance = 0.58f,
        jumpShotChance = 0.40f,
        headshotChance = 0.36f,
        moveSpeedScale = 1.03f,
        accent = EmberOrange
    ),
    IMPOSSIBLE(
        label = "Impossible",
        subtitle = "Lethal pro reflexes & headshots",
        reactionDelaySec = 0.08f,
        aimJitterRad = 0.011f,
        fireRateScale = 1.06f,
        strafeChance = 0.95f,
        slideChance = 0.78f,
        jumpShotChance = 0.62f,
        headshotChance = 0.56f,
        moveSpeedScale = 1.08f,
        accent = CrimsonFire
    )
}

enum class Team(val label: String, val accent: Color) {
    BLUE("VANGUARD", VanguardBlue),
    RED("PHANTOM", PhantomRed)
}

enum class Stance(val eyeHeight: Float, val hitboxHeight: Float) {
    STANDING(1.68f, 1.82f),
    CROUCHING(1.06f, 1.24f),
    SLIDING(0.76f, 0.96f),
    AIRBORNE(1.68f, 1.82f)
}

enum class GraphicsQuality(
    val label: String,
    val renderScale: Float,
    val maxParticles: Int,
    val fogEnabled: Boolean,
    val dynamicLights: Boolean,
    val tracersEnabled: Boolean
) {
    LOW("Low", 0.68f, 18, false, false, true),
    MEDIUM("Medium", 0.82f, 36, true, true, true),
    HIGH("High", 0.94f, 64, true, true, true),
    ULTRA("Ultra", 1.0f, 96, true, true, true)
}

enum class CameraPerspective(val label: String) {
    FIRST_PERSON("1ST PERSON"),
    THIRD_PERSON("3RD PERSON")
}

enum class GameMapId(
    val displayName: String,
    val subtitle: String,
    val modeTag: String,
    val arenaHalf: Float,
    val skyRgb: Triple<Float, Float, Float>,
    val accent: Color
) {
    SANITARIUM(
        displayName = "SANITARIUM",
        subtitle = "2-Floor Asylum • Atrium & Courtyard",
        modeTag = "TACTICAL MIXED",
        arenaHalf = 31.5f,
        skyRgb = Triple(0.46f, 0.54f, 0.64f),
        accent = VanguardBlue
    ),
    SHIPMENT(
        displayName = "SHIPMENT 1944",
        subtitle = "Dockyard Cargo Containers • Rapid CQB",
        modeTag = "FAST CLOSE-RANGE",
        arenaHalf = 22.5f,
        skyRgb = Triple(0.54f, 0.63f, 0.72f),
        accent = EmberOrange
    ),
    NUKETOWN(
        displayName = "NUKETOWN",
        subtitle = "Twin Desert Houses • Balconies & Bus",
        modeTag = "CLASSIC 5V5",
        arenaHalf = 29.5f,
        skyRgb = Triple(0.46f, 0.68f, 0.90f),
        accent = MythicGold
    ),
    FIRING_RANGE(
        displayName = "FIRING RANGE",
        subtitle = "Watchtower • Shoot-House & Bunkers",
        modeTag = "SNIPER & BREACH",
        arenaHalf = 31.5f,
        skyRgb = Triple(0.68f, 0.58f, 0.46f),
        accent = TacticalGreen
    ),
    CROSSFIRE(
        displayName = "CROSSFIRE",
        subtitle = "War-Torn Street • Sniper Alley & Shops",
        modeTag = "URBAN WARZONE",
        arenaHalf = 33.5f,
        skyRgb = Triple(0.58f, 0.53f, 0.46f),
        accent = CrimsonFire
    )
}

enum class OperatorSkin(
    val opName: String,
    val title: String,
    val armorRgb: Triple<Float, Float, Float>,
    val accentRgb: Triple<Float, Float, Float>,
    val glowRgb: Triple<Float, Float, Float>,
    val helmetStyle: Int, // 0=Tactical/NVG, 1=Valkyrie Winged Visor, 2=Crown/Horns, 3=Cyber Fin
    val uiAccent: Color
) {
    GHOST_ETERNAL(
        opName = "GHOST",
        title = "Eternal Flame",
        armorRgb = Triple(0.11f, 0.14f, 0.22f),
        accentRgb = Triple(0.12f, 0.64f, 0.96f),
        glowRgb = Triple(0.24f, 0.88f, 1.0f),
        helmetStyle = 0,
        uiAccent = VanguardBlue
    ),
    SIREN_VALKYRIE(
        opName = "SIREN",
        title = "Crimson Valkyrie",
        armorRgb = Triple(0.64f, 0.09f, 0.13f),
        accentRgb = Triple(0.90f, 0.78f, 0.58f),
        glowRgb = Triple(1.0f, 0.22f, 0.30f),
        helmetStyle = 1,
        uiAccent = CrimsonFire
    ),
    LAZARUS_INFERNO(
        opName = "LAZARUS",
        title = "Mythic Inferno",
        armorRgb = Triple(0.14f, 0.09f, 0.10f),
        accentRgb = Triple(0.88f, 0.22f, 0.10f),
        glowRgb = Triple(1.0f, 0.44f, 0.12f),
        helmetStyle = 2,
        uiAccent = EmberOrange
    ),
    SPECTRE_CYBER(
        opName = "SPECTRE",
        title = "Cyber Violet",
        armorRgb = Triple(0.16f, 0.12f, 0.24f),
        accentRgb = Triple(0.62f, 0.26f, 0.95f),
        glowRgb = Triple(0.76f, 0.38f, 1.0f),
        helmetStyle = 3,
        uiAccent = Color(0xFFA855F7)
    ),
    TEMPLAR_KNIGHT(
        opName = "TEMPLAR",
        title = "Shadow Knight",
        armorRgb = Triple(0.09f, 0.09f, 0.11f),
        accentRgb = Triple(0.94f, 0.76f, 0.24f),
        glowRgb = Triple(1.0f, 0.82f, 0.30f),
        helmetStyle = 2,
        uiAccent = MythicGold
    ),
    RONIN_JADE(
        opName = "RONIN",
        title = "Jade Phantom",
        armorRgb = Triple(0.08f, 0.22f, 0.18f),
        accentRgb = Triple(0.18f, 0.84f, 0.56f),
        glowRgb = Triple(0.24f, 0.98f, 0.74f),
        helmetStyle = 2,
        uiAccent = TacticalGreen
    ),
    SPEC_OPS_VANGUARD(
        opName = "SPEC OPS-1",
        title = "Urban Vanguard",
        armorRgb = Triple(0.24f, 0.25f, 0.22f),
        accentRgb = Triple(0.38f, 0.42f, 0.36f),
        glowRgb = Triple(0.22f, 0.86f, 0.96f),
        helmetStyle = 0,
        uiAccent = Color(0xFF94A3B8)
    )
}

enum class GyroMode(val label: String) {
    OFF("Off"),
    ADS_ONLY("ADS Only"),
    ALWAYS_ON("Always On")
}

enum class HudButtonId(
    val label: String,
    val defaultX: Float,
    val defaultY: Float,
    val defaultScale: Float,
    val defaultAlpha: Float
) {
    JOYSTICK("Joystick", 0.14f, 0.73f, 1.0f, 0.85f),
    FIRE("Fire", 0.85f, 0.69f, 1.05f, 0.90f),
    ADS("Scope / ADS", 0.74f, 0.52f, 0.95f, 0.85f),
    SLIDE("Slide", 0.74f, 0.79f, 0.95f, 0.85f),
    JUMP("Jump", 0.90f, 0.45f, 0.92f, 0.85f),
    CROUCH("Crouch", 0.62f, 0.83f, 0.88f, 0.82f),
    RELOAD("Reload", 0.84f, 0.28f, 0.85f, 0.82f),
    SWAP("Weapon Swap", 0.50f, 0.87f, 0.95f, 0.88f),
    PERSPECTIVE("1P / 3P", 0.22f, 0.22f, 0.85f, 0.85f)
}

data class HudButtonConfig(
    val xFraction: Float,
    val yFraction: Float,
    val scale: Float = 1f,
    val alpha: Float = 0.85f
)

fun defaultHudLayout(): Map<HudButtonId, HudButtonConfig> =
    HudButtonId.entries.associateWith {
        HudButtonConfig(it.defaultX, it.defaultY, it.defaultScale, it.defaultAlpha)
    }

data class GameSettings(
    val playerName: String = "GHOST-01",
    val lookSensitivity: Float = 1.0f,
    val adsSensitivity: Float = 0.75f,
    val sniperScopeSensitivity: Float = 0.52f,
    val gyroMode: GyroMode = GyroMode.ADS_ONLY,
    val gyroSensitivity: Float = 1.15f,
    val invertGyroY: Boolean = false,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val targetFps: Int = 60,
    val fovDegrees: Float = 82f,
    val viewmodelFovDegrees: Float = 74f,
    val cameraPerspective: CameraPerspective = CameraPerspective.FIRST_PERSON,
    val tppDistance: Float = 2.95f,
    val tppShoulderOffset: Float = 0.56f,
    val tppHeightOffset: Float = 0.26f,
    val aimAssistEnabled: Boolean = true,
    val showFps: Boolean = true,
    val dynamicShadows: Boolean = true,
    val muzzleParticles: Boolean = true,
    val masterVolume: Float = 0.85f,
    val sfxVolume: Float = 0.90f,
    val hitmarkerSound: Boolean = true,
    val autoSprint: Boolean = true,
    val leftFireEnabled: Boolean = false,
    val sniperSkin: WeaponSkin = WeaponSkin.SNIPER_LOTUS_FLAMES,
    val shotgunSkin: WeaponSkin = WeaponSkin.SHOTGUN_GLORIOUS_BLAZE,
    val operatorSkin: OperatorSkin = OperatorSkin.GHOST_ETERNAL,
    val selectedMap: GameMapId = GameMapId.CROSSFIRE,
    val hudLayout: Map<HudButtonId, HudButtonConfig> = defaultHudLayout()
) {
    fun skinFor(weapon: WeaponType): WeaponSkin =
        if (weapon == WeaponType.SNIPER) sniperSkin else shotgunSkin
}

data class Vec3(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun length(): Float = kotlin.math.sqrt(x * x + y * y + z * z)
    fun lengthSq(): Float = x * x + y * y + z * z
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 0f, 1f)
    }
}

data class CombatantSnapshot(
    val id: Int,
    val name: String,
    val team: Team,
    val isBot: Boolean,
    val isLocalPlayer: Boolean,
    val x: Float,
    val y: Float,
    val z: Float,
    val yawDeg: Float,
    val pitchDeg: Float,
    val stance: Stance,
    val weapon: WeaponType,
    val hp: Int,
    val maxHp: Int,
    val alive: Boolean,
    val kills: Int,
    val deaths: Int,
    val assists: Int,
    val headshots: Int,
    val walkPhase: Float,
    val muzzleFlashTimer: Float,
    val isAds: Boolean,
    val operatorSkin: OperatorSkin = OperatorSkin.SPEC_OPS_VANGUARD
)

data class TracerSnapshot(
    val start: Vec3,
    val end: Vec3,
    val isSniper: Boolean,
    val life: Float,
    val maxLife: Float
)

data class ParticleSnapshot(
    val pos: Vec3,
    val vel: Vec3,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    val size: Float,
    val life: Float,
    val maxLife: Float
)

data class KillEffectSnapshot(
    val pos: Vec3,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    val life: Float,
    val maxLife: Float
)

data class KillFeedEntry(
    val id: Long,
    val killerName: String,
    val killerTeam: Team,
    val victimName: String,
    val victimTeam: Team,
    val weapon: WeaponType,
    val isHeadshot: Boolean,
    val timestampMs: Long
)

data class HudState(
    val hp: Int = 100,
    val maxHp: Int = 100,
    val weapon: WeaponType = WeaponType.SNIPER,
    val ammoInMag: Int = 5,
    val reserveAmmo: Int = 30,
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val isAds: Boolean = false,
    val adsBlend: Float = 0f,
    val stance: Stance = Stance.STANDING,
    val isSliding: Boolean = false,
    val isAlive: Boolean = true,
    val respawnSeconds: Float = 0f,
    val hitmarkerAlpha: Float = 0f,
    val hitmarkerIsHeadshot: Boolean = false,
    val lastHitDamage: Int = 0,
    val damageFlashAlpha: Float = 0f,
    val crosshairSpread: Float = 1f,
    val enemyUnderCrosshair: Boolean = false,
    val blueScore: Int = 0,
    val redScore: Int = 0,
    val scoreLimit: Int = 40,
    val timeRemainingSec: Int = 300,
    val matchEnded: Boolean = false,
    val winningTeam: Team? = null,
    val killStreak: Int = 0,
    val killBannerText: String? = null,
    val killBannerAlpha: Float = 0f,
    val isInspecting: Boolean = false,
    val cameraPerspective: CameraPerspective = CameraPerspective.FIRST_PERSON,
    val mapId: GameMapId = GameMapId.CROSSFIRE,
    val killFeed: List<KillFeedEntry> = emptyList(),
    val scoreboard: List<CombatantSnapshot> = emptyList(),
    val minimapEntities: List<CombatantSnapshot> = emptyList(),
    val localX: Float = 0f,
    val localZ: Float = 0f,
    val localYawDeg: Float = 0f,
    val pingMs: Int = 0,
    val activeBotDifficulty: BotDifficulty = BotDifficulty.NORMAL,
    val isMultiplayer: Boolean = false,
    val statusBanner: String? = null
)

enum class MatchMode {
    OFFLINE_BOTS,
    HOTSPOT_HOST,
    HOTSPOT_CLIENT
}

data class DiscoveredRoom(
    val hostIp: String,
    val roomName: String,
    val hostName: String,
    val playerCount: Int,
    val difficulty: BotDifficulty,
    val lastSeenMs: Long
)

data class LobbySlot(
    val slotIndex: Int,
    val team: Team,
    val occupantName: String,
    val isHuman: Boolean,
    val isHost: Boolean,
    val weapon: WeaponType,
    val clientId: Int = -1
)
