package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CrimsonFire
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.MythicGold
import com.example.ui.theme.PhantomRed
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.VanguardBlue

enum class WeaponCategory(
    val label: String,
    val shortCode: String,
    val accent: Color
) {
    AR("Assault Rifles", "AR", VanguardBlue),
    SHOTGUN("Shotguns", "SG", EmberOrange),
    SNIPER("Sniper Rifles", "SR", CrimsonFire),
    LMG("Light Machine Guns", "LMG", MythicGold),
    MARKSMAN("Marksman Rifles", "MR", TacticalGreen),
    MELEE("Melee Blades", "MELEE", Color(0xFF38BDF8))
}

enum class WeaponFinishTier(val label: String) {
    MYTHIC("MYTHIC"),
    GOLD_OBSIDIAN("OBSIDIAN GOLD"),
    STANDARD("TACTICAL")
}

enum class OperatorTier(val label: String) {
    MYTHIC("MYTHIC"),
    TACTICAL("TACTICAL")
}

enum class WeaponModelProfile {
    AR_CARBINE,
    AR_KALASH,
    AR_MODULAR,
    SHOTGUN_PUMP,
    SHOTGUN_LEVER,
    SHOTGUN_DRUM,
    SHOTGUN_DOUBLE,
    SNIPER_BOLT,
    SNIPER_AMR,
    SNIPER_SEMI,
    LMG_SADDLE,
    LMG_SHROUD,
    LMG_BELT,
    MARKSMAN_BOLT,
    MARKSMAN_DMR,
    MELEE_KARAMBIT,
    MELEE_LIGHTSABER
}

enum class WeaponType(
    val shortName: String,
    val mythicName: String,
    val category: WeaponCategory,
    val subtitle: String,
    val isAutomatic: Boolean,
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
    val statControl: Float,
    val baseRgb: Triple<Float, Float, Float>,
    val accentRgb: Triple<Float, Float, Float>,
    val trimRgb: Triple<Float, Float, Float>,
    val glowRgb: Triple<Float, Float, Float>,
    val uiAccent: Color
) {
    // === ASSAULT RIFLES (7) ===
    M4(
        shortName = "M4",
        mythicName = "Void Sovereign",
        category = WeaponCategory.AR,
        subtitle = "Balanced Modular Tactical Carbine",
        isAutomatic = true,
        magSize = 30, reserveAmmo = 150, fireIntervalSec = 0.088f, reloadDurationSec = 1.65f,
        baseDamage = 32, headshotMultiplier = 1.45f, pellets = 1,
        hipSpreadRad = 0.028f, adsSpreadRad = 0.0022f, adsFovDeg = 54f,
        recoilPitchDeg = 0.82f, recoilYawDeg = 0.34f, maxRange = 95f,
        statDamage = 0.62f, statRange = 0.66f, statFireRate = 0.72f, statMobility = 0.78f, statControl = 0.84f,
        baseRgb = Triple(0.14f, 0.16f, 0.22f), accentRgb = Triple(0.10f, 0.66f, 0.96f),
        trimRgb = Triple(0.92f, 0.78f, 0.26f), glowRgb = Triple(0.22f, 0.90f, 1.0f),
        uiAccent = VanguardBlue
    ),
    AK47(
        shortName = "AK-47",
        mythicName = "Radiance",
        category = WeaponCategory.AR,
        subtitle = "High-Caliber Heavy Assault Rifle",
        isAutomatic = true,
        magSize = 30, reserveAmmo = 150, fireIntervalSec = 0.108f, reloadDurationSec = 1.85f,
        baseDamage = 40, headshotMultiplier = 1.55f, pellets = 1,
        hipSpreadRad = 0.034f, adsSpreadRad = 0.0028f, adsFovDeg = 54f,
        recoilPitchDeg = 1.25f, recoilYawDeg = 0.52f, maxRange = 102f,
        statDamage = 0.78f, statRange = 0.74f, statFireRate = 0.58f, statMobility = 0.70f, statControl = 0.64f,
        baseRgb = Triple(0.18f, 0.12f, 0.12f), accentRgb = Triple(0.90f, 0.24f, 0.12f),
        trimRgb = Triple(0.98f, 0.74f, 0.22f), glowRgb = Triple(1.0f, 0.54f, 0.12f),
        uiAccent = EmberOrange
    ),
    AK117(
        shortName = "AK117",
        mythicName = "Grim Ending",
        category = WeaponCategory.AR,
        subtitle = "High-ROF Mythic Demon Carbine",
        isAutomatic = true,
        magSize = 30, reserveAmmo = 150, fireIntervalSec = 0.078f, reloadDurationSec = 1.70f,
        baseDamage = 29, headshotMultiplier = 1.45f, pellets = 1,
        hipSpreadRad = 0.030f, adsSpreadRad = 0.0025f, adsFovDeg = 54f,
        recoilPitchDeg = 0.88f, recoilYawDeg = 0.42f, maxRange = 90f,
        statDamage = 0.58f, statRange = 0.60f, statFireRate = 0.82f, statMobility = 0.80f, statControl = 0.74f,
        baseRgb = Triple(0.14f, 0.10f, 0.16f), accentRgb = Triple(0.84f, 0.12f, 0.24f),
        trimRgb = Triple(0.68f, 0.28f, 0.94f), glowRgb = Triple(1.0f, 0.24f, 0.36f),
        uiAccent = CrimsonFire
    ),
    KILO_141(
        shortName = "Kilo 141",
        mythicName = "Demonsong",
        category = WeaponCategory.AR,
        subtitle = "Precision Zero-Drift Assault Rifle",
        isAutomatic = true,
        magSize = 35, reserveAmmo = 175, fireIntervalSec = 0.088f, reloadDurationSec = 1.75f,
        baseDamage = 34, headshotMultiplier = 1.50f, pellets = 1,
        hipSpreadRad = 0.026f, adsSpreadRad = 0.0018f, adsFovDeg = 52f,
        recoilPitchDeg = 0.78f, recoilYawDeg = 0.26f, maxRange = 104f,
        statDamage = 0.68f, statRange = 0.74f, statFireRate = 0.72f, statMobility = 0.74f, statControl = 0.86f,
        baseRgb = Triple(0.10f, 0.10f, 0.13f), accentRgb = Triple(0.88f, 0.14f, 0.18f),
        trimRgb = Triple(0.92f, 0.82f, 0.72f), glowRgb = Triple(1.0f, 0.18f, 0.26f),
        uiAccent = PhantomRed
    ),
    GRAU_556(
        shortName = "Grau 5.56",
        mythicName = "Phantom Spire",
        category = WeaponCategory.AR,
        subtitle = "Agile Lightweight Stealth Rifle",
        isAutomatic = true,
        magSize = 30, reserveAmmo = 150, fireIntervalSec = 0.082f, reloadDurationSec = 1.55f,
        baseDamage = 31, headshotMultiplier = 1.45f, pellets = 1,
        hipSpreadRad = 0.025f, adsSpreadRad = 0.0019f, adsFovDeg = 54f,
        recoilPitchDeg = 0.74f, recoilYawDeg = 0.28f, maxRange = 96f,
        statDamage = 0.61f, statRange = 0.68f, statFireRate = 0.78f, statMobility = 0.84f, statControl = 0.85f,
        baseRgb = Triple(0.20f, 0.24f, 0.30f), accentRgb = Triple(0.14f, 0.82f, 0.94f),
        trimRgb = Triple(0.86f, 0.92f, 0.98f), glowRgb = Triple(0.26f, 0.96f, 1.0f),
        uiAccent = Color(0xFF22D3EE)
    ),
    M13(
        shortName = "M13",
        mythicName = "Morningstar",
        category = WeaponCategory.AR,
        subtitle = "Hyper-Velocity Tungsten Core Rifle",
        isAutomatic = true,
        magSize = 40, reserveAmmo = 200, fireIntervalSec = 0.068f, reloadDurationSec = 1.72f,
        baseDamage = 28, headshotMultiplier = 1.50f, pellets = 1,
        hipSpreadRad = 0.027f, adsSpreadRad = 0.0020f, adsFovDeg = 53f,
        recoilPitchDeg = 0.72f, recoilYawDeg = 0.30f, maxRange = 94f,
        statDamage = 0.57f, statRange = 0.65f, statFireRate = 0.90f, statMobility = 0.78f, statControl = 0.82f,
        baseRgb = Triple(0.74f, 0.76f, 0.80f), accentRgb = Triple(0.92f, 0.18f, 0.22f),
        trimRgb = Triple(0.18f, 0.20f, 0.24f), glowRgb = Triple(1.0f, 0.34f, 0.22f),
        uiAccent = CrimsonFire
    ),
    KRIG_6(
        shortName = "Krig 6",
        mythicName = "Ice Drake",
        category = WeaponCategory.AR,
        subtitle = "Cryo Dragon Forged Assault Rifle",
        isAutomatic = true,
        magSize = 30, reserveAmmo = 150, fireIntervalSec = 0.092f, reloadDurationSec = 1.68f,
        baseDamage = 35, headshotMultiplier = 1.52f, pellets = 1,
        hipSpreadRad = 0.027f, adsSpreadRad = 0.0017f, adsFovDeg = 52f,
        recoilPitchDeg = 0.80f, recoilYawDeg = 0.25f, maxRange = 102f,
        statDamage = 0.70f, statRange = 0.72f, statFireRate = 0.68f, statMobility = 0.76f, statControl = 0.85f,
        baseRgb = Triple(0.12f, 0.22f, 0.36f), accentRgb = Triple(0.24f, 0.76f, 0.98f),
        trimRgb = Triple(0.84f, 0.94f, 1.0f), glowRgb = Triple(0.32f, 0.92f, 1.0f),
        uiAccent = VanguardBlue
    ),

    // === SHOTGUNS (5) ===
    KRM_262(
        shortName = "KRM-262",
        mythicName = "Glorious Blaze",
        category = WeaponCategory.SHOTGUN,
        subtitle = "Mythic Mecha 12-Gauge Pump Shotgun",
        isAutomatic = false,
        magSize = 8, reserveAmmo = 40, fireIntervalSec = 0.72f, reloadDurationSec = 1.75f,
        baseDamage = 26, headshotMultiplier = 1.65f, pellets = 10,
        hipSpreadRad = 0.048f, adsSpreadRad = 0.026f, adsFovDeg = 56f,
        recoilPitchDeg = 3.1f, recoilYawDeg = 1.2f, maxRange = 34f,
        statDamage = 0.92f, statRange = 0.36f, statFireRate = 0.52f, statMobility = 0.88f, statControl = 0.78f,
        baseRgb = Triple(0.36f, 0.40f, 0.29f), accentRgb = Triple(0.17f, 0.21f, 0.30f),
        trimRgb = Triple(0.92f, 0.17f, 0.15f), glowRgb = Triple(1.0f, 0.56f, 0.12f),
        uiAccent = EmberOrange
    ),
    BY15(
        shortName = "BY15",
        mythicName = "Crimson Hellfire",
        category = WeaponCategory.SHOTGUN,
        subtitle = "Long-Range Tight Choke Pump Shotgun",
        isAutomatic = false,
        magSize = 8, reserveAmmo = 40, fireIntervalSec = 0.76f, reloadDurationSec = 1.80f,
        baseDamage = 28, headshotMultiplier = 1.68f, pellets = 9,
        hipSpreadRad = 0.044f, adsSpreadRad = 0.021f, adsFovDeg = 54f,
        recoilPitchDeg = 3.3f, recoilYawDeg = 1.0f, maxRange = 38f,
        statDamage = 0.94f, statRange = 0.44f, statFireRate = 0.48f, statMobility = 0.86f, statControl = 0.75f,
        baseRgb = Triple(0.13f, 0.13f, 0.16f), accentRgb = Triple(0.88f, 0.14f, 0.18f),
        trimRgb = Triple(0.96f, 0.74f, 0.22f), glowRgb = Triple(1.0f, 0.32f, 0.16f),
        uiAccent = CrimsonFire
    ),
    HS0405(
        shortName = "HS0405",
        mythicName = "Thunderstrike",
        category = WeaponCategory.SHOTGUN,
        subtitle = "Devastating Lever-Action 1-Tap Shotgun",
        isAutomatic = false,
        magSize = 6, reserveAmmo = 36, fireIntervalSec = 0.92f, reloadDurationSec = 1.95f,
        baseDamage = 32, headshotMultiplier = 1.75f, pellets = 10,
        hipSpreadRad = 0.046f, adsSpreadRad = 0.022f, adsFovDeg = 55f,
        recoilPitchDeg = 3.9f, recoilYawDeg = 1.1f, maxRange = 36f,
        statDamage = 0.99f, statRange = 0.40f, statFireRate = 0.36f, statMobility = 0.82f, statControl = 0.68f,
        baseRgb = Triple(0.22f, 0.26f, 0.32f), accentRgb = Triple(0.96f, 0.78f, 0.20f),
        trimRgb = Triple(0.24f, 0.78f, 1.0f), glowRgb = Triple(1.0f, 0.86f, 0.28f),
        uiAccent = MythicGold
    ),
    JAK12(
        shortName = "JAK-12",
        mythicName = "Molten Shredder",
        category = WeaponCategory.SHOTGUN,
        subtitle = "Full-Auto Drum-Fed CQB Shotgun",
        isAutomatic = true,
        magSize = 12, reserveAmmo = 60, fireIntervalSec = 0.21f, reloadDurationSec = 2.05f,
        baseDamage = 15, headshotMultiplier = 1.45f, pellets = 8,
        hipSpreadRad = 0.064f, adsSpreadRad = 0.040f, adsFovDeg = 58f,
        recoilPitchDeg = 1.9f, recoilYawDeg = 0.9f, maxRange = 26f,
        statDamage = 0.82f, statRange = 0.26f, statFireRate = 0.84f, statMobility = 0.76f, statControl = 0.66f,
        baseRgb = Triple(0.16f, 0.14f, 0.14f), accentRgb = Triple(0.94f, 0.38f, 0.10f),
        trimRgb = Triple(0.98f, 0.76f, 0.22f), glowRgb = Triple(1.0f, 0.44f, 0.10f),
        uiAccent = EmberOrange
    ),
    R9_0(
        shortName = "R9-0",
        mythicName = "Twin Serpent",
        category = WeaponCategory.SHOTGUN,
        subtitle = "Double-Barrel Rapid Follow-Up Shotgun",
        isAutomatic = false,
        magSize = 10, reserveAmmo = 50, fireIntervalSec = 0.42f, reloadDurationSec = 1.90f,
        baseDamage = 21, headshotMultiplier = 1.55f, pellets = 9,
        hipSpreadRad = 0.052f, adsSpreadRad = 0.030f, adsFovDeg = 56f,
        recoilPitchDeg = 2.5f, recoilYawDeg = 1.0f, maxRange = 32f,
        statDamage = 0.88f, statRange = 0.34f, statFireRate = 0.66f, statMobility = 0.84f, statControl = 0.74f,
        baseRgb = Triple(0.10f, 0.22f, 0.18f), accentRgb = Triple(0.18f, 0.86f, 0.54f),
        trimRgb = Triple(0.88f, 0.78f, 0.28f), glowRgb = Triple(0.24f, 1.0f, 0.62f),
        uiAccent = TacticalGreen
    ),

    // === SNIPER RIFLES (6) ===
    DL_Q33(
        shortName = "DL Q33",
        mythicName = "Lotus Flames",
        category = WeaponCategory.SNIPER,
        subtitle = "Mythic .50 Bolt-Action Sniper Rifle",
        isAutomatic = false,
        magSize = 5, reserveAmmo = 30, fireIntervalSec = 1.05f, reloadDurationSec = 2.0f,
        baseDamage = 120, headshotMultiplier = 2.4f, pellets = 1,
        hipSpreadRad = 0.020f, adsSpreadRad = 0.0004f, adsFovDeg = 22f,
        recoilPitchDeg = 4.2f, recoilYawDeg = 0.8f, maxRange = 140f,
        statDamage = 0.96f, statRange = 0.98f, statFireRate = 0.34f, statMobility = 0.56f, statControl = 0.62f,
        baseRgb = Triple(0.84f, 0.80f, 0.82f), accentRgb = Triple(0.88f, 0.14f, 0.20f),
        trimRgb = Triple(0.96f, 0.78f, 0.24f), glowRgb = Triple(1.0f, 0.46f, 0.12f),
        uiAccent = CrimsonFire
    ),
    LOCUS(
        shortName = "Locus",
        mythicName = "Electron Nova",
        category = WeaponCategory.SNIPER,
        subtitle = "Fast-ADS Quickscope Bolt Sniper",
        isAutomatic = false,
        magSize = 6, reserveAmmo = 36, fireIntervalSec = 0.92f, reloadDurationSec = 1.85f,
        baseDamage = 112, headshotMultiplier = 2.4f, pellets = 1,
        hipSpreadRad = 0.018f, adsSpreadRad = 0.0004f, adsFovDeg = 24f,
        recoilPitchDeg = 3.8f, recoilYawDeg = 0.7f, maxRange = 135f,
        statDamage = 0.92f, statRange = 0.94f, statFireRate = 0.42f, statMobility = 0.68f, statControl = 0.66f,
        baseRgb = Triple(0.14f, 0.20f, 0.30f), accentRgb = Triple(0.10f, 0.68f, 0.98f),
        trimRgb = Triple(0.82f, 0.92f, 1.0f), glowRgb = Triple(0.20f, 0.94f, 1.0f),
        uiAccent = VanguardBlue
    ),
    HDR(
        shortName = "HDR",
        mythicName = "Orbital Rail",
        category = WeaponCategory.SNIPER,
        subtitle = "Zero-Drop Heavy Anti-Materiel Sniper",
        isAutomatic = false,
        magSize = 5, reserveAmmo = 25, fireIntervalSec = 1.24f, reloadDurationSec = 2.25f,
        baseDamage = 135, headshotMultiplier = 2.6f, pellets = 1,
        hipSpreadRad = 0.024f, adsSpreadRad = 0.0002f, adsFovDeg = 18f,
        recoilPitchDeg = 4.6f, recoilYawDeg = 0.6f, maxRange = 160f,
        statDamage = 0.99f, statRange = 1.00f, statFireRate = 0.26f, statMobility = 0.44f, statControl = 0.68f,
        baseRgb = Triple(0.14f, 0.15f, 0.18f), accentRgb = Triple(0.94f, 0.68f, 0.16f),
        trimRgb = Triple(0.98f, 0.84f, 0.34f), glowRgb = Triple(1.0f, 0.72f, 0.18f),
        uiAccent = MythicGold
    ),
    LW3_TUNDRA(
        shortName = "LW3-Tundra",
        mythicName = "Cryo Monarch",
        category = WeaponCategory.SNIPER,
        subtitle = "High-Velocity Fluted Bolt Sniper",
        isAutomatic = false,
        magSize = 6, reserveAmmo = 30, fireIntervalSec = 0.98f, reloadDurationSec = 1.92f,
        baseDamage = 118, headshotMultiplier = 2.5f, pellets = 1,
        hipSpreadRad = 0.019f, adsSpreadRad = 0.0003f, adsFovDeg = 22f,
        recoilPitchDeg = 3.9f, recoilYawDeg = 0.7f, maxRange = 142f,
        statDamage = 0.95f, statRange = 0.96f, statFireRate = 0.38f, statMobility = 0.64f, statControl = 0.68f,
        baseRgb = Triple(0.20f, 0.28f, 0.38f), accentRgb = Triple(0.28f, 0.82f, 0.98f),
        trimRgb = Triple(0.90f, 0.96f, 1.0f), glowRgb = Triple(0.42f, 0.95f, 1.0f),
        uiAccent = Color(0xFF38BDF8)
    ),
    ZRG_20MM(
        shortName = "ZRG 20mm",
        mythicName = "Titan Breaker",
        category = WeaponCategory.SNIPER,
        subtitle = "20mm Anti-Armor Cannon Sniper",
        isAutomatic = false,
        magSize = 4, reserveAmmo = 24, fireIntervalSec = 1.32f, reloadDurationSec = 2.35f,
        baseDamage = 145, headshotMultiplier = 2.6f, pellets = 1,
        hipSpreadRad = 0.025f, adsSpreadRad = 0.0003f, adsFovDeg = 20f,
        recoilPitchDeg = 5.0f, recoilYawDeg = 0.9f, maxRange = 155f,
        statDamage = 1.00f, statRange = 0.99f, statFireRate = 0.24f, statMobility = 0.42f, statControl = 0.56f,
        baseRgb = Triple(0.16f, 0.16f, 0.19f), accentRgb = Triple(0.86f, 0.16f, 0.18f),
        trimRgb = Triple(0.96f, 0.72f, 0.22f), glowRgb = Triple(1.0f, 0.26f, 0.18f),
        uiAccent = PhantomRed
    ),
    ARCTIC_50(
        shortName = "Arctic .50",
        mythicName = "Foxfire",
        category = WeaponCategory.SNIPER,
        subtitle = "Semi-Automatic .50 Cal Precision Sniper",
        isAutomatic = false,
        magSize = 7, reserveAmmo = 35, fireIntervalSec = 0.52f, reloadDurationSec = 2.10f,
        baseDamage = 96, headshotMultiplier = 2.2f, pellets = 1,
        hipSpreadRad = 0.024f, adsSpreadRad = 0.0006f, adsFovDeg = 24f,
        recoilPitchDeg = 3.4f, recoilYawDeg = 0.9f, maxRange = 132f,
        statDamage = 0.88f, statRange = 0.92f, statFireRate = 0.56f, statMobility = 0.58f, statControl = 0.60f,
        baseRgb = Triple(0.88f, 0.86f, 0.82f), accentRgb = Triple(0.94f, 0.42f, 0.12f),
        trimRgb = Triple(0.98f, 0.80f, 0.28f), glowRgb = Triple(1.0f, 0.58f, 0.16f),
        uiAccent = EmberOrange
    ),

    // === LIGHT MACHINE GUNS (6) ===
    HOLGER_26(
        shortName = "Holger 26",
        mythicName = "Dark Frontier",
        category = WeaponCategory.LMG,
        subtitle = "Double-Drum Tactical Mythic LMG",
        isAutomatic = true,
        magSize = 80, reserveAmmo = 240, fireIntervalSec = 0.086f, reloadDurationSec = 2.45f,
        baseDamage = 33, headshotMultiplier = 1.45f, pellets = 1,
        hipSpreadRad = 0.036f, adsSpreadRad = 0.0026f, adsFovDeg = 52f,
        recoilPitchDeg = 0.82f, recoilYawDeg = 0.34f, maxRange = 105f,
        statDamage = 0.66f, statRange = 0.78f, statFireRate = 0.74f, statMobility = 0.58f, statControl = 0.76f,
        baseRgb = Triple(0.11f, 0.11f, 0.14f), accentRgb = Triple(0.82f, 0.14f, 0.18f),
        trimRgb = Triple(0.74f, 0.62f, 0.34f), glowRgb = Triple(1.0f, 0.24f, 0.24f),
        uiAccent = CrimsonFire
    ),
    CHOPPER(
        shortName = "Chopper",
        mythicName = "Chainsaw Blaze",
        category = WeaponCategory.LMG,
        subtitle = "Heavy Suppressor Hip-Fire Beast LMG",
        isAutomatic = true,
        magSize = 100, reserveAmmo = 300, fireIntervalSec = 0.076f, reloadDurationSec = 2.60f,
        baseDamage = 30, headshotMultiplier = 1.40f, pellets = 1,
        hipSpreadRad = 0.022f, adsSpreadRad = 0.0032f, adsFovDeg = 58f,
        recoilPitchDeg = 0.78f, recoilYawDeg = 0.38f, maxRange = 94f,
        statDamage = 0.62f, statRange = 0.70f, statFireRate = 0.82f, statMobility = 0.52f, statControl = 0.74f,
        baseRgb = Triple(0.18f, 0.16f, 0.14f), accentRgb = Triple(0.95f, 0.44f, 0.10f),
        trimRgb = Triple(0.98f, 0.80f, 0.24f), glowRgb = Triple(1.0f, 0.58f, 0.14f),
        uiAccent = EmberOrange
    ),
    RPD(
        shortName = "RPD",
        mythicName = "Cooling Orbit",
        category = WeaponCategory.LMG,
        subtitle = "Belt-Fed Infinite Cooling Barrel LMG",
        isAutomatic = true,
        magSize = 100, reserveAmmo = 300, fireIntervalSec = 0.092f, reloadDurationSec = 2.55f,
        baseDamage = 34, headshotMultiplier = 1.48f, pellets = 1,
        hipSpreadRad = 0.038f, adsSpreadRad = 0.0024f, adsFovDeg = 52f,
        recoilPitchDeg = 0.76f, recoilYawDeg = 0.30f, maxRange = 108f,
        statDamage = 0.68f, statRange = 0.80f, statFireRate = 0.68f, statMobility = 0.50f, statControl = 0.82f,
        baseRgb = Triple(0.16f, 0.20f, 0.28f), accentRgb = Triple(0.14f, 0.76f, 0.96f),
        trimRgb = Triple(0.84f, 0.92f, 0.98f), glowRgb = Triple(0.24f, 0.96f, 1.0f),
        uiAccent = VanguardBlue
    ),
    MG42(
        shortName = "MG42",
        mythicName = "The Campaign",
        category = WeaponCategory.LMG,
        subtitle = "Ultra-High RPM Mythic Buzzsaw LMG",
        isAutomatic = true,
        magSize = 125, reserveAmmo = 375, fireIntervalSec = 0.056f, reloadDurationSec = 2.75f,
        baseDamage = 25, headshotMultiplier = 1.42f, pellets = 1,
        hipSpreadRad = 0.035f, adsSpreadRad = 0.0026f, adsFovDeg = 53f,
        recoilPitchDeg = 0.58f, recoilYawDeg = 0.28f, maxRange = 98f,
        statDamage = 0.56f, statRange = 0.74f, statFireRate = 0.98f, statMobility = 0.48f, statControl = 0.78f,
        baseRgb = Triple(0.22f, 0.16f, 0.12f), accentRgb = Triple(0.86f, 0.16f, 0.16f),
        trimRgb = Triple(0.94f, 0.74f, 0.30f), glowRgb = Triple(1.0f, 0.40f, 0.18f),
        uiAccent = MythicGold
    ),
    PKM(
        shortName = "PKM",
        mythicName = "Borne Titan",
        category = WeaponCategory.LMG,
        subtitle = "Heavy Armor-Piercing Belt LMG",
        isAutomatic = true,
        magSize = 100, reserveAmmo = 300, fireIntervalSec = 0.104f, reloadDurationSec = 2.70f,
        baseDamage = 40, headshotMultiplier = 1.55f, pellets = 1,
        hipSpreadRad = 0.042f, adsSpreadRad = 0.0022f, adsFovDeg = 50f,
        recoilPitchDeg = 1.02f, recoilYawDeg = 0.35f, maxRange = 112f,
        statDamage = 0.80f, statRange = 0.84f, statFireRate = 0.60f, statMobility = 0.44f, statControl = 0.72f,
        baseRgb = Triple(0.18f, 0.16f, 0.14f), accentRgb = Triple(0.94f, 0.74f, 0.22f),
        trimRgb = Triple(0.98f, 0.88f, 0.44f), glowRgb = Triple(1.0f, 0.78f, 0.22f),
        uiAccent = MythicGold
    ),
    UL736(
        shortName = "UL736",
        mythicName = "Depth Charge",
        category = WeaponCategory.LMG,
        subtitle = "Laser-Accurate Precision Squad LMG",
        isAutomatic = true,
        magSize = 60, reserveAmmo = 180, fireIntervalSec = 0.094f, reloadDurationSec = 2.25f,
        baseDamage = 35, headshotMultiplier = 1.50f, pellets = 1,
        hipSpreadRad = 0.032f, adsSpreadRad = 0.0018f, adsFovDeg = 50f,
        recoilPitchDeg = 0.72f, recoilYawDeg = 0.24f, maxRange = 108f,
        statDamage = 0.70f, statRange = 0.82f, statFireRate = 0.66f, statMobility = 0.60f, statControl = 0.86f,
        baseRgb = Triple(0.10f, 0.18f, 0.24f), accentRgb = Triple(0.14f, 0.80f, 0.74f),
        trimRgb = Triple(0.76f, 0.94f, 0.96f), glowRgb = Triple(0.24f, 0.96f, 0.86f),
        uiAccent = Color(0xFF2DD4BF)
    ),

    // === MARKSMAN RIFLES (6) ===
    KILO_BOLT(
        shortName = "Kilo Bolt",
        mythicName = "Railgun Vanguard",
        category = WeaponCategory.MARKSMAN,
        subtitle = "Agile Iron-Sight Bolt Marksman Rifle",
        isAutomatic = false,
        magSize = 5, reserveAmmo = 35, fireIntervalSec = 0.82f, reloadDurationSec = 1.70f,
        baseDamage = 98, headshotMultiplier = 2.2f, pellets = 1,
        hipSpreadRad = 0.022f, adsSpreadRad = 0.0006f, adsFovDeg = 42f,
        recoilPitchDeg = 3.2f, recoilYawDeg = 0.6f, maxRange = 124f,
        statDamage = 0.90f, statRange = 0.88f, statFireRate = 0.44f, statMobility = 0.76f, statControl = 0.72f,
        baseRgb = Triple(0.16f, 0.20f, 0.26f), accentRgb = Triple(0.12f, 0.72f, 0.98f),
        trimRgb = Triple(0.88f, 0.94f, 1.0f), glowRgb = Triple(0.28f, 0.94f, 1.0f),
        uiAccent = VanguardBlue
    ),
    SKS(
        shortName = "SKS",
        mythicName = "Luminary",
        category = WeaponCategory.MARKSMAN,
        subtitle = "High-Damage Semi-Auto Precision Carbine",
        isAutomatic = false,
        magSize = 20, reserveAmmo = 100, fireIntervalSec = 0.19f, reloadDurationSec = 1.75f,
        baseDamage = 58, headshotMultiplier = 2.0f, pellets = 1,
        hipSpreadRad = 0.026f, adsSpreadRad = 0.0008f, adsFovDeg = 44f,
        recoilPitchDeg = 1.65f, recoilYawDeg = 0.45f, maxRange = 118f,
        statDamage = 0.82f, statRange = 0.86f, statFireRate = 0.64f, statMobility = 0.74f, statControl = 0.78f,
        baseRgb = Triple(0.84f, 0.82f, 0.88f), accentRgb = Triple(0.62f, 0.24f, 0.94f),
        trimRgb = Triple(0.96f, 0.80f, 0.30f), glowRgb = Triple(0.76f, 0.38f, 1.0f),
        uiAccent = Color(0xFFA855F7)
    ),
    SPR_208(
        shortName = "SP-R 208",
        mythicName = "Counter Spy",
        category = WeaponCategory.MARKSMAN,
        subtitle = "Rapid Quickscope Tactical Marksman",
        isAutomatic = false,
        magSize = 5, reserveAmmo = 35, fireIntervalSec = 0.84f, reloadDurationSec = 1.68f,
        baseDamage = 104, headshotMultiplier = 2.3f, pellets = 1,
        hipSpreadRad = 0.020f, adsSpreadRad = 0.0005f, adsFovDeg = 40f,
        recoilPitchDeg = 3.1f, recoilYawDeg = 0.55f, maxRange = 128f,
        statDamage = 0.92f, statRange = 0.90f, statFireRate = 0.46f, statMobility = 0.78f, statControl = 0.76f,
        baseRgb = Triple(0.20f, 0.26f, 0.22f), accentRgb = Triple(0.18f, 0.84f, 0.48f),
        trimRgb = Triple(0.84f, 0.90f, 0.84f), glowRgb = Triple(0.28f, 1.0f, 0.60f),
        uiAccent = TacticalGreen
    ),
    MK2(
        shortName = "MK2",
        mythicName = "Solar Helix",
        category = WeaponCategory.MARKSMAN,
        subtitle = "Fast Lever-Action Precision Rifle",
        isAutomatic = false,
        magSize = 6, reserveAmmo = 42, fireIntervalSec = 0.72f, reloadDurationSec = 1.65f,
        baseDamage = 94, headshotMultiplier = 2.2f, pellets = 1,
        hipSpreadRad = 0.019f, adsSpreadRad = 0.0006f, adsFovDeg = 44f,
        recoilPitchDeg = 2.7f, recoilYawDeg = 0.5f, maxRange = 118f,
        statDamage = 0.88f, statRange = 0.84f, statFireRate = 0.52f, statMobility = 0.82f, statControl = 0.78f,
        baseRgb = Triple(0.24f, 0.14f, 0.14f), accentRgb = Triple(0.92f, 0.18f, 0.20f),
        trimRgb = Triple(0.98f, 0.80f, 0.26f), glowRgb = Triple(1.0f, 0.46f, 0.14f),
        uiAccent = CrimsonFire
    ),
    TYPE_63(
        shortName = "Type 63",
        mythicName = "Jade Dragon",
        category = WeaponCategory.MARKSMAN,
        subtitle = "High-Speed Semi-Auto Tactical Marksman",
        isAutomatic = false,
        magSize = 20, reserveAmmo = 100, fireIntervalSec = 0.18f, reloadDurationSec = 1.72f,
        baseDamage = 55, headshotMultiplier = 2.0f, pellets = 1,
        hipSpreadRad = 0.024f, adsSpreadRad = 0.0008f, adsFovDeg = 44f,
        recoilPitchDeg = 1.50f, recoilYawDeg = 0.38f, maxRange = 116f,
        statDamage = 0.80f, statRange = 0.84f, statFireRate = 0.68f, statMobility = 0.76f, statControl = 0.82f,
        baseRgb = Triple(0.09f, 0.22f, 0.18f), accentRgb = Triple(0.16f, 0.88f, 0.56f),
        trimRgb = Triple(0.94f, 0.78f, 0.24f), glowRgb = Triple(0.28f, 1.0f, 0.72f),
        uiAccent = TacticalGreen
    ),
    M1_GARAND(
        shortName = "M1 Garand",
        mythicName = "Eternal Valor",
        category = WeaponCategory.MARKSMAN,
        subtitle = "Iconic Semi-Auto Heavy Marksman Rifle",
        isAutomatic = false,
        magSize = 8, reserveAmmo = 64, fireIntervalSec = 0.22f, reloadDurationSec = 1.55f,
        baseDamage = 66, headshotMultiplier = 2.1f, pellets = 1,
        hipSpreadRad = 0.025f, adsSpreadRad = 0.0007f, adsFovDeg = 42f,
        recoilPitchDeg = 1.85f, recoilYawDeg = 0.42f, maxRange = 122f,
        statDamage = 0.85f, statRange = 0.88f, statFireRate = 0.60f, statMobility = 0.74f, statControl = 0.76f,
        baseRgb = Triple(0.38f, 0.24f, 0.14f), accentRgb = Triple(0.94f, 0.76f, 0.22f),
        trimRgb = Triple(0.98f, 0.88f, 0.44f), glowRgb = Triple(1.0f, 0.72f, 0.20f),
        uiAccent = MythicGold
    ),

    // === MELEE BLADES (2) ===
    KARAMBIT(
        shortName = "Karambit",
        mythicName = "Crimson Claw",
        category = WeaponCategory.MELEE,
        subtitle = "Curved Talon Tactical Melee Knife",
        isAutomatic = false,
        magSize = 1, reserveAmmo = 0, fireIntervalSec = 0.42f, reloadDurationSec = 0f,
        baseDamage = 88, headshotMultiplier = 1.75f, pellets = 1,
        hipSpreadRad = 0f, adsSpreadRad = 0f, adsFovDeg = 74f,
        recoilPitchDeg = 0f, recoilYawDeg = 0f, maxRange = 3.2f,
        statDamage = 0.90f, statRange = 0.14f, statFireRate = 0.86f, statMobility = 0.99f, statControl = 0.96f,
        baseRgb = Triple(0.11f, 0.12f, 0.15f), accentRgb = Triple(0.88f, 0.14f, 0.22f),
        trimRgb = Triple(0.96f, 0.78f, 0.26f), glowRgb = Triple(1.0f, 0.26f, 0.34f),
        uiAccent = CrimsonFire
    ),
    STAR_SABER(
        shortName = "Star Saber",
        mythicName = "Kyber Nova",
        category = WeaponCategory.MELEE,
        subtitle = "Plasma Energy Lightsaber Sword",
        isAutomatic = false,
        magSize = 1, reserveAmmo = 0, fireIntervalSec = 0.48f, reloadDurationSec = 0f,
        baseDamage = 115, headshotMultiplier = 1.65f, pellets = 1,
        hipSpreadRad = 0f, adsSpreadRad = 0f, adsFovDeg = 74f,
        recoilPitchDeg = 0f, recoilYawDeg = 0f, maxRange = 3.8f,
        statDamage = 0.98f, statRange = 0.22f, statFireRate = 0.80f, statMobility = 0.96f, statControl = 0.94f,
        baseRgb = Triple(0.24f, 0.26f, 0.30f), accentRgb = Triple(0.14f, 0.72f, 1.0f),
        trimRgb = Triple(0.96f, 0.80f, 0.30f), glowRgb = Triple(0.22f, 0.90f, 1.0f),
        uiAccent = Color(0xFF38BDF8)
    );

    val displayName: String get() = "$shortName $mythicName"
    val code: String get() = category.shortCode
    val isMelee: Boolean get() = category == WeaponCategory.MELEE
    val modelProfile: WeaponModelProfile
        get() = when (this) {
            M4, GRAU_556, M13 -> WeaponModelProfile.AR_CARBINE
            AK47, AK117 -> WeaponModelProfile.AR_KALASH
            KILO_141, KRIG_6 -> WeaponModelProfile.AR_MODULAR
            KRM_262, BY15 -> WeaponModelProfile.SHOTGUN_PUMP
            HS0405 -> WeaponModelProfile.SHOTGUN_LEVER
            JAK12 -> WeaponModelProfile.SHOTGUN_DRUM
            R9_0 -> WeaponModelProfile.SHOTGUN_DOUBLE
            DL_Q33, LOCUS, LW3_TUNDRA -> WeaponModelProfile.SNIPER_BOLT
            HDR, ZRG_20MM -> WeaponModelProfile.SNIPER_AMR
            ARCTIC_50 -> WeaponModelProfile.SNIPER_SEMI
            HOLGER_26, UL736 -> WeaponModelProfile.LMG_SADDLE
            MG42, CHOPPER -> WeaponModelProfile.LMG_SHROUD
            RPD, PKM -> WeaponModelProfile.LMG_BELT
            KILO_BOLT, SPR_208, MK2 -> WeaponModelProfile.MARKSMAN_BOLT
            SKS, TYPE_63, M1_GARAND -> WeaponModelProfile.MARKSMAN_DMR
            KARAMBIT -> WeaponModelProfile.MELEE_KARAMBIT
            STAR_SABER -> WeaponModelProfile.MELEE_LIGHTSABER
        }

    companion object {
        val SNIPER: WeaponType get() = DL_Q33
        val SHOTGUN: WeaponType get() = KRM_262

        fun byCategory(category: WeaponCategory): List<WeaponType> =
            entries.filter { it.category == category }
    }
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
        weapon = WeaponType.DL_Q33,
        skinName = "Lotus Flames",
        subtitle = "Mythic Pearl, Crimson & Gold",
        baseRgb = Triple(0.84f, 0.80f, 0.82f),
        accentRgb = Triple(0.88f, 0.14f, 0.20f),
        trimRgb = Triple(0.96f, 0.78f, 0.24f),
        glowRgb = Triple(1.0f, 0.46f, 0.12f),
        uiAccent = CrimsonFire
    ),
    SNIPER_ABYSSAL_FROST(
        weapon = WeaponType.DL_Q33,
        skinName = "Abyssal Frost",
        subtitle = "Cryo Titanium & Cyan",
        baseRgb = Triple(0.14f, 0.19f, 0.26f),
        accentRgb = Triple(0.08f, 0.62f, 0.92f),
        trimRgb = Triple(0.76f, 0.88f, 0.98f),
        glowRgb = Triple(0.15f, 0.92f, 1.0f),
        uiAccent = VanguardBlue
    ),
    SNIPER_PHANTOM_GOLD(
        weapon = WeaponType.DL_Q33,
        skinName = "Royal Obsidian",
        subtitle = "24K Gold & Carbon",
        baseRgb = Triple(0.10f, 0.10f, 0.12f),
        accentRgb = Triple(0.94f, 0.74f, 0.18f),
        trimRgb = Triple(0.98f, 0.85f, 0.36f),
        glowRgb = Triple(1.0f, 0.24f, 0.22f),
        uiAccent = MythicGold
    ),
    SHOTGUN_GLORIOUS_BLAZE(
        weapon = WeaponType.KRM_262,
        skinName = "Glorious Blaze",
        subtitle = "Mecha Olive, Slate & Blaze",
        baseRgb = Triple(0.36f, 0.40f, 0.29f),
        accentRgb = Triple(0.17f, 0.21f, 0.30f),
        trimRgb = Triple(0.92f, 0.17f, 0.15f),
        glowRgb = Triple(1.0f, 0.56f, 0.12f),
        uiAccent = EmberOrange
    ),
    SHOTGUN_CRIMSON_DEVIL(
        weapon = WeaponType.KRM_262,
        skinName = "Crimson Devil",
        subtitle = "Mythic Red & Gold",
        baseRgb = Triple(0.12f, 0.13f, 0.16f),
        accentRgb = Triple(0.92f, 0.15f, 0.18f),
        trimRgb = Triple(0.94f, 0.74f, 0.22f),
        glowRgb = Triple(1.0f, 0.46f, 0.12f),
        uiAccent = CrimsonFire
    ),
    SHOTGUN_HELLFIRE_GOLD(
        weapon = WeaponType.KRM_262,
        skinName = "Hellfire Gold",
        subtitle = "Molten Gold & Ember",
        baseRgb = Triple(0.24f, 0.18f, 0.10f),
        accentRgb = Triple(0.96f, 0.74f, 0.20f),
        trimRgb = Triple(0.98f, 0.42f, 0.12f),
        glowRgb = Triple(1.0f, 0.58f, 0.14f),
        uiAccent = MythicGold
    ),
    SHOTGUN_TOXIC_VENOM(
        weapon = WeaponType.KRM_262,
        skinName = "Toxic Venom",
        subtitle = "Biohazard Neon Core",
        baseRgb = Triple(0.10f, 0.13f, 0.12f),
        accentRgb = Triple(0.14f, 0.86f, 0.38f),
        trimRgb = Triple(0.55f, 0.96f, 0.22f),
        glowRgb = Triple(0.24f, 1.0f, 0.42f),
        uiAccent = TacticalGreen
    ),
    KARAMBIT_CRIMSON_CLAW(
        weapon = WeaponType.KARAMBIT,
        skinName = "Crimson Claw",
        subtitle = "Obsidian Carbon & Ruby Edge",
        baseRgb = Triple(0.11f, 0.12f, 0.15f),
        accentRgb = Triple(0.88f, 0.14f, 0.22f),
        trimRgb = Triple(0.96f, 0.78f, 0.26f),
        glowRgb = Triple(1.0f, 0.26f, 0.34f),
        uiAccent = CrimsonFire
    ),
    KARAMBIT_TITANIUM_FADE(
        weapon = WeaponType.KARAMBIT,
        skinName = "Titanium Fade",
        subtitle = "Anodized Gold & Prism Steel",
        baseRgb = Triple(0.22f, 0.24f, 0.28f),
        accentRgb = Triple(0.95f, 0.68f, 0.18f),
        trimRgb = Triple(0.98f, 0.88f, 0.40f),
        glowRgb = Triple(1.0f, 0.74f, 0.22f),
        uiAccent = MythicGold
    ),
    SABER_KYBER_CYAN(
        weapon = WeaponType.STAR_SABER,
        skinName = "Kyber Cyan",
        subtitle = "Jedi Guardian Plasma Core",
        baseRgb = Triple(0.24f, 0.26f, 0.30f),
        accentRgb = Triple(0.14f, 0.72f, 1.0f),
        trimRgb = Triple(0.96f, 0.80f, 0.30f),
        glowRgb = Triple(0.22f, 0.90f, 1.0f),
        uiAccent = Color(0xFF38BDF8)
    ),
    SABER_SITH_CRIMSON(
        weapon = WeaponType.STAR_SABER,
        skinName = "Sith Crimson",
        subtitle = "Overcharged Dark Kyber Blade",
        baseRgb = Triple(0.10f, 0.10f, 0.12f),
        accentRgb = Triple(0.94f, 0.12f, 0.16f),
        trimRgb = Triple(0.76f, 0.78f, 0.84f),
        glowRgb = Triple(1.0f, 0.18f, 0.22f),
        uiAccent = CrimsonFire
    ),
    SABER_AMETHYST_NOVA(
        weapon = WeaponType.STAR_SABER,
        skinName = "Amethyst Nova",
        subtitle = "Master Violet Plasma Edge",
        baseRgb = Triple(0.16f, 0.14f, 0.20f),
        accentRgb = Triple(0.68f, 0.26f, 0.98f),
        trimRgb = Triple(0.96f, 0.78f, 0.24f),
        glowRgb = Triple(0.78f, 0.36f, 1.0f),
        uiAccent = Color(0xFFA855F7)
    );

    companion object {
        fun forWeapon(weapon: WeaponType): List<WeaponSkin> = entries.filter { it.weapon == weapon }
        fun defaultFor(weapon: WeaponType): WeaponSkin = when (weapon) {
            WeaponType.KRM_262 -> SHOTGUN_GLORIOUS_BLAZE
            WeaponType.KARAMBIT -> KARAMBIT_CRIMSON_CLAW
            WeaponType.STAR_SABER -> SABER_KYBER_CYAN
            else -> if (weapon.category == WeaponCategory.SHOTGUN) SHOTGUN_GLORIOUS_BLAZE else SNIPER_LOTUS_FLAMES
        }
    }
}

data class ResolvedWeaponAppearance(
    val weapon: WeaponType,
    val tier: WeaponFinishTier,
    val skinName: String,
    val baseRgb: Triple<Float, Float, Float>,
    val accentRgb: Triple<Float, Float, Float>,
    val trimRgb: Triple<Float, Float, Float>,
    val glowRgb: Triple<Float, Float, Float>,
    val uiAccent: Color,
    val hasMythicCore: Boolean
)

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
    val roleTag: String,
    val armorRgb: Triple<Float, Float, Float>,
    val accentRgb: Triple<Float, Float, Float>,
    val glowRgb: Triple<Float, Float, Float>,
    val helmetStyle: Int, // 0=Tactical/NVG, 1=Valkyrie Winged Visor, 2=Crown/Horns, 3=Cyber Fin, 4=Hooded Cape
    val portraitKind: Int, // 0=Ghost, 1=Siren, 2=Lazarus, 3=Spectre
    val uiAccent: Color
) {
    GHOST_ETERNAL(
        opName = "GHOST", title = "Mythic: Eternal Siege", roleTag = "TASK FORCE 141",
        armorRgb = Triple(0.11f, 0.14f, 0.22f), accentRgb = Triple(0.12f, 0.64f, 0.96f),
        glowRgb = Triple(0.24f, 0.88f, 1.0f), helmetStyle = 0, portraitKind = 0, uiAccent = VanguardBlue
    ),
    SIREN_VALKYRIE(
        opName = "SIREN", title = "Mythic: Siren Song", roleTag = "VALKYRIE UNIT",
        armorRgb = Triple(0.64f, 0.09f, 0.13f), accentRgb = Triple(0.90f, 0.78f, 0.58f),
        glowRgb = Triple(1.0f, 0.22f, 0.30f), helmetStyle = 1, portraitKind = 1, uiAccent = CrimsonFire
    ),
    TEMPLAR_KNIGHT(
        opName = "TEMPLAR", title = "Mythic: Couteau's Oath", roleTag = "SHADOW KNIGHT",
        armorRgb = Triple(0.09f, 0.09f, 0.11f), accentRgb = Triple(0.94f, 0.76f, 0.24f),
        glowRgb = Triple(1.0f, 0.82f, 0.30f), helmetStyle = 2, portraitKind = 2, uiAccent = MythicGold
    ),
    SPECTRE_CYBER(
        opName = "SPECTRE", title = "Mythic: T-3 Cyber", roleTag = "CYBER ASSASSIN",
        armorRgb = Triple(0.16f, 0.12f, 0.24f), accentRgb = Triple(0.62f, 0.26f, 0.95f),
        glowRgb = Triple(0.76f, 0.38f, 1.0f), helmetStyle = 3, portraitKind = 3, uiAccent = Color(0xFFA855F7)
    ),
    LAZARUS_INFERNO(
        opName = "LAZARUS", title = "Mythic: Inferno Reborn", roleTag = "PYRO COMMAND",
        armorRgb = Triple(0.14f, 0.09f, 0.10f), accentRgb = Triple(0.88f, 0.22f, 0.10f),
        glowRgb = Triple(1.0f, 0.44f, 0.12f), helmetStyle = 2, portraitKind = 2, uiAccent = EmberOrange
    ),
    RONIN_JADE(
        opName = "RONIN", title = "Mythic: Jade Phantom", roleTag = "ONMYOJI GUARD",
        armorRgb = Triple(0.08f, 0.22f, 0.18f), accentRgb = Triple(0.18f, 0.84f, 0.56f),
        glowRgb = Triple(0.24f, 0.98f, 0.74f), helmetStyle = 2, portraitKind = 3, uiAccent = TacticalGreen
    ),
    SPEC_OPS_VANGUARD(
        opName = "SPEC OPS 1", title = "Mythic: Vanguard Zero", roleTag = "MERCENARY CORPS",
        armorRgb = Triple(0.24f, 0.25f, 0.22f), accentRgb = Triple(0.38f, 0.42f, 0.36f),
        glowRgb = Triple(0.22f, 0.86f, 0.96f), helmetStyle = 0, portraitKind = 0, uiAccent = Color(0xFF94A3B8)
    ),
    NIKTO_DARK_SIDE(
        opName = "NIKTO", title = "Mythic: Dark Side", roleTag = "CHIMERA SPEC-OPS",
        armorRgb = Triple(0.09f, 0.09f, 0.11f), accentRgb = Triple(0.86f, 0.12f, 0.16f),
        glowRgb = Triple(1.0f, 0.18f, 0.24f), helmetStyle = 4, portraitKind = 2, uiAccent = CrimsonFire
    ),
    MACE_FINAL_GUARD(
        opName = "MACE", title = "Mythic: Final Guard", roleTag = "JACKALS ELITE",
        armorRgb = Triple(0.12f, 0.11f, 0.10f), accentRgb = Triple(0.96f, 0.78f, 0.24f),
        glowRgb = Triple(1.0f, 0.72f, 0.18f), helmetStyle = 2, portraitKind = 2, uiAccent = MythicGold
    ),
    SOPHIA_ERRANT(
        opName = "SOPHIA", title = "Mythic: Errant Knight", roleTag = "FIVE KNIGHTS",
        armorRgb = Triple(0.24f, 0.10f, 0.14f), accentRgb = Triple(0.92f, 0.28f, 0.44f),
        glowRgb = Triple(1.0f, 0.36f, 0.56f), helmetStyle = 1, portraitKind = 1, uiAccent = Color(0xFFF43F5E)
    ),
    PRICE_BRAVO_SIX(
        opName = "CAPT. PRICE", title = "Mythic: Bravo Six Eclipse", roleTag = "SAS COMMAND",
        armorRgb = Triple(0.12f, 0.16f, 0.13f), accentRgb = Triple(0.18f, 0.78f, 0.46f),
        glowRgb = Triple(0.26f, 1.0f, 0.56f), helmetStyle = 0, portraitKind = 0, uiAccent = TacticalGreen
    ),
    SOAP_TAKEDOWN(
        opName = "SOAP", title = "Mythic: Takedown Alpha", roleTag = "TASK FORCE 141",
        armorRgb = Triple(0.16f, 0.20f, 0.28f), accentRgb = Triple(0.22f, 0.70f, 0.98f),
        glowRgb = Triple(0.32f, 0.86f, 1.0f), helmetStyle = 0, portraitKind = 0, uiAccent = VanguardBlue
    ),
    GAZ_PRIME(
        opName = "GAZ", title = "Mythic: Task Force Prime", roleTag = "SAS RECON",
        armorRgb = Triple(0.16f, 0.16f, 0.18f), accentRgb = Triple(0.90f, 0.72f, 0.24f),
        glowRgb = Triple(1.0f, 0.82f, 0.32f), helmetStyle = 0, portraitKind = 0, uiAccent = MythicGold
    ),
    MARA_AWAKENING(
        opName = "MARA", title = "Mythic: Valkyrie Dawn", roleTag = "COALITION FORCE",
        armorRgb = Triple(0.22f, 0.18f, 0.14f), accentRgb = Triple(0.94f, 0.42f, 0.16f),
        glowRgb = Triple(1.0f, 0.58f, 0.20f), helmetStyle = 1, portraitKind = 1, uiAccent = EmberOrange
    ),
    SERAPH_TOMBSTONE(
        opName = "SERAPH", title = "Mythic: Dragon Sovereign", roleTag = "54 IMMORTALS",
        armorRgb = Triple(0.20f, 0.08f, 0.10f), accentRgb = Triple(0.92f, 0.18f, 0.24f),
        glowRgb = Triple(1.0f, 0.68f, 0.18f), helmetStyle = 2, portraitKind = 1, uiAccent = CrimsonFire
    ),
    ARTERY_NOCTURNE(
        opName = "ARTERY", title = "Mythic: Exo Nocturne", roleTag = "ATLAS CORPS",
        armorRgb = Triple(0.12f, 0.09f, 0.12f), accentRgb = Triple(0.84f, 0.12f, 0.26f),
        glowRgb = Triple(1.0f, 0.18f, 0.36f), helmetStyle = 1, portraitKind = 1, uiAccent = PhantomRed
    ),
    ALIAS_DEEP_DIVER(
        opName = "ALIAS", title = "Mythic: Cyber Diver", roleTag = "APEX CYBER",
        armorRgb = Triple(0.12f, 0.22f, 0.28f), accentRgb = Triple(0.14f, 0.88f, 0.94f),
        glowRgb = Triple(0.26f, 0.98f, 1.0f), helmetStyle = 3, portraitKind = 1, uiAccent = Color(0xFF06B6D4)
    ),
    PHANTOM_NULL(
        opName = "PHANTOM", title = "Mythic: Null Horizon", roleTag = "CLOAKED RECON",
        armorRgb = Triple(0.15f, 0.15f, 0.17f), accentRgb = Triple(0.96f, 0.48f, 0.14f),
        glowRgb = Triple(1.0f, 0.56f, 0.16f), helmetStyle = 4, portraitKind = 3, uiAccent = EmberOrange
    ),
    REAPER_ASHURA(
        opName = "REAPER", title = "Mythic: Ashura Mecha", roleTag = "WAR ROBOTICS",
        armorRgb = Triple(0.22f, 0.24f, 0.28f), accentRgb = Triple(0.92f, 0.22f, 0.18f),
        glowRgb = Triple(1.0f, 0.44f, 0.18f), helmetStyle = 3, portraitKind = 2, uiAccent = EmberOrange
    ),
    GUNZO_JESTER(
        opName = "GUNZO", title = "Mythic: Devil Jester", roleTag = "CHAOS DIVISION",
        armorRgb = Triple(0.18f, 0.10f, 0.22f), accentRgb = Triple(0.92f, 0.20f, 0.68f),
        glowRgb = Triple(0.32f, 1.0f, 0.42f), helmetStyle = 2, portraitKind = 3, uiAccent = Color(0xFFEC4899)
    ),
    KRUEGER_ALCHEMIST(
        opName = "KRUEGER", title = "Mythic: Alchemist", roleTag = "ALLEGIANCE",
        armorRgb = Triple(0.18f, 0.17f, 0.13f), accentRgb = Triple(0.86f, 0.64f, 0.18f),
        glowRgb = Triple(1.0f, 0.78f, 0.22f), helmetStyle = 4, portraitKind = 0, uiAccent = MythicGold
    ),
    URBAN_TRACKER_NOVA(
        opName = "URBAN TRACKER", title = "Mythic: Peacetime Nova", roleTag = "STRIKE TEAM",
        armorRgb = Triple(0.76f, 0.78f, 0.84f), accentRgb = Triple(0.14f, 0.58f, 0.96f),
        glowRgb = Triple(0.28f, 0.86f, 1.0f), helmetStyle = 1, portraitKind = 1, uiAccent = VanguardBlue
    ),
    MANTA_RAY_AQUA(
        opName = "MANTA RAY", title = "Mythic: Aqua Sovereign", roleTag = "NAVAL SPEC-OPS",
        armorRgb = Triple(0.10f, 0.20f, 0.34f), accentRgb = Triple(0.20f, 0.74f, 0.96f),
        glowRgb = Triple(0.98f, 0.80f, 0.28f), helmetStyle = 1, portraitKind = 1, uiAccent = Color(0xFF38BDF8)
    ),
    DARK_SHEPHERD_SOUL(
        opName = "DARK SHEPHERD", title = "Mythic: Soul Harvester", roleTag = "REAPER ORDER",
        armorRgb = Triple(0.08f, 0.08f, 0.11f), accentRgb = Triple(0.18f, 0.82f, 0.92f),
        glowRgb = Triple(0.26f, 0.96f, 1.0f), helmetStyle = 4, portraitKind = 2, uiAccent = Color(0xFF22D3EE)
    ),
    AURELIUS_SOVEREIGN(
        opName = "AURELIUS", title = "Mythic: Golden Sovereign", roleTag = "ROYAL VANGUARD",
        armorRgb = Triple(0.10f, 0.14f, 0.28f), accentRgb = Triple(0.95f, 0.77f, 0.24f),
        glowRgb = Triple(0.92f, 0.18f, 0.20f), helmetStyle = 2, portraitKind = 4, uiAccent = MythicGold
    ),
    KESTREL_OFFICER(
        opName = "KESTREL", title = "Mythic: Shadow Officer", roleTag = "BLACK OPS COMMAND",
        armorRgb = Triple(0.09f, 0.10f, 0.13f), accentRgb = Triple(0.68f, 0.20f, 0.24f),
        glowRgb = Triple(0.92f, 0.76f, 0.26f), helmetStyle = 1, portraitKind = 5, uiAccent = CrimsonFire
    )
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
    val primaryWeapon: WeaponType = WeaponType.M4,
    val secondaryWeapon: WeaponType = WeaponType.DL_Q33,
    val weaponFinishTier: WeaponFinishTier = WeaponFinishTier.MYTHIC,
    val operatorTier: OperatorTier = OperatorTier.MYTHIC,
    val sniperSkin: WeaponSkin = WeaponSkin.SNIPER_LOTUS_FLAMES,
    val shotgunSkin: WeaponSkin = WeaponSkin.SHOTGUN_GLORIOUS_BLAZE,
    val karambitSkin: WeaponSkin = WeaponSkin.KARAMBIT_CRIMSON_CLAW,
    val saberSkin: WeaponSkin = WeaponSkin.SABER_KYBER_CYAN,
    val operatorSkin: OperatorSkin = OperatorSkin.GHOST_ETERNAL,
    val selectedMap: GameMapId = GameMapId.CROSSFIRE,
    val hudLayout: Map<HudButtonId, HudButtonConfig> = defaultHudLayout()
) {
    fun skinFor(weapon: WeaponType): WeaponSkin =
        when (weapon) {
            WeaponType.DL_Q33 -> sniperSkin
            WeaponType.KRM_262 -> shotgunSkin
            WeaponType.KARAMBIT -> karambitSkin
            WeaponType.STAR_SABER -> saberSkin
            else -> WeaponSkin.defaultFor(weapon)
        }

    fun resolveWeaponAppearance(weapon: WeaponType): ResolvedWeaponAppearance {
        val customSkin = when (weapon) {
            WeaponType.DL_Q33 -> sniperSkin
            WeaponType.KRM_262 -> shotgunSkin
            WeaponType.KARAMBIT -> karambitSkin
            WeaponType.STAR_SABER -> saberSkin
            else -> null
        }
        return when (weaponFinishTier) {
            WeaponFinishTier.MYTHIC -> {
                if (customSkin != null) {
                    ResolvedWeaponAppearance(
                        weapon = weapon,
                        tier = WeaponFinishTier.MYTHIC,
                        skinName = customSkin.skinName,
                        baseRgb = customSkin.baseRgb,
                        accentRgb = customSkin.accentRgb,
                        trimRgb = customSkin.trimRgb,
                        glowRgb = customSkin.glowRgb,
                        uiAccent = customSkin.uiAccent,
                        hasMythicCore = true
                    )
                } else {
                    ResolvedWeaponAppearance(
                        weapon = weapon,
                        tier = WeaponFinishTier.MYTHIC,
                        skinName = weapon.mythicName,
                        baseRgb = weapon.baseRgb,
                        accentRgb = weapon.accentRgb,
                        trimRgb = weapon.trimRgb,
                        glowRgb = weapon.glowRgb,
                        uiAccent = weapon.uiAccent,
                        hasMythicCore = true
                    )
                }
            }
            WeaponFinishTier.GOLD_OBSIDIAN -> ResolvedWeaponAppearance(
                weapon = weapon,
                tier = WeaponFinishTier.GOLD_OBSIDIAN,
                skinName = "Obsidian Gold",
                baseRgb = Triple(0.11f, 0.11f, 0.13f),
                accentRgb = Triple(0.94f, 0.74f, 0.18f),
                trimRgb = Triple(0.98f, 0.86f, 0.36f),
                glowRgb = Triple(1.0f, 0.80f, 0.22f),
                uiAccent = MythicGold,
                hasMythicCore = false
            )
            WeaponFinishTier.STANDARD -> ResolvedWeaponAppearance(
                weapon = weapon,
                tier = WeaponFinishTier.STANDARD,
                skinName = "Standard Spec",
                baseRgb = Triple(0.20f, 0.22f, 0.24f),
                accentRgb = Triple(0.12f, 0.13f, 0.15f),
                trimRgb = Triple(0.46f, 0.48f, 0.50f),
                glowRgb = Triple(0.40f, 0.82f, 0.96f),
                uiAccent = Color(0xFF94A3B8),
                hasMythicCore = false
            )
        }
    }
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
    val weapon: WeaponType = WeaponType.M4,
    val primaryWeapon: WeaponType = WeaponType.M4,
    val secondaryWeapon: WeaponType = WeaponType.DL_Q33,
    val ammoInMag: Int = 30,
    val reserveAmmo: Int = 150,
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
    val weaponSwapProgress: Float = 0f,
    val meleeSwingProgress: Float = 0f,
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
