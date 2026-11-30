package com.example.engine

import com.example.audio.TacticalAudioEngine
import com.example.map.MapDefinition
import com.example.map.TacticalMaps
import com.example.model.BotDifficulty
import com.example.model.CameraPerspective
import com.example.model.CombatantSnapshot
import com.example.model.GameMapId
import com.example.model.GameSettings
import com.example.model.HudState
import com.example.model.KillEffectSnapshot
import com.example.model.KillFeedEntry
import com.example.model.LobbySlot
import com.example.model.MatchMode
import com.example.model.OperatorSkin
import com.example.model.OperatorTier
import com.example.model.ParticleSnapshot
import com.example.model.ResolvedWeaponAppearance
import com.example.model.Stance
import com.example.model.Team
import com.example.model.TracerSnapshot
import com.example.model.Vec3
import com.example.model.WeaponCategory
import com.example.model.WeaponSkin
import com.example.model.WeaponType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class GameEngine(
    private val audio: TacticalAudioEngine
) {
    data class InputFrame(
        var moveX: Float = 0f,
        var moveY: Float = 0f,
        var yawDeltaDeg: Float = 0f,
        var pitchDeltaDeg: Float = 0f,
        var fireHeld: Boolean = false,
        var fireJustPressed: Boolean = false,
        var adsActive: Boolean = false,
        var jumpRequested: Boolean = false,
        var crouchRequested: Boolean = false,
        var slideRequested: Boolean = false,
        var reloadRequested: Boolean = false,
        var swapWeaponRequested: Boolean = false
    )

    internal class Combatant(
        val id: Int,
        var name: String,
        var team: Team,
        var isBot: Boolean,
        var isLocalPlayer: Boolean,
        var clientId: Int = -1
    ) {
        var x = 0f
        var y = 0.05f
        var z = 0f
        var vx = 0f
        var vy = 0f
        var vz = 0f
        var yawDeg = 0f
        var pitchDeg = 0f
        var stance = Stance.STANDING
        var eyeHeight = Stance.STANDING.eyeHeight
        var cameraRollDeg = 0f

        var primaryWeapon = WeaponType.SNIPER
        var secondaryWeapon = WeaponType.SHOTGUN
        var activeWeapon = WeaponType.SNIPER
        var ammoInMag = activeWeapon.magSize
        var reserveAmmo = activeWeapon.reserveAmmo
        var primaryAmmoInMag = primaryWeapon.magSize
        var primaryReserveAmmo = primaryWeapon.reserveAmmo
        var secondaryAmmoInMag = secondaryWeapon.magSize
        var secondaryReserveAmmo = secondaryWeapon.reserveAmmo

        var hp = 100
        val maxHp = 100
        var alive = true
        var respawnTimer = 0f
        var spawnProtection = 0f
        var timeSinceDamaged = 10f

        var fireCooldown = 0f
        var reloadTimer = 0f
        var isReloading = false
        var adsBlend = 0f
        var isAds = false
        var slideTimer = 0f
        var slideDirX = 0f
        var slideDirZ = 0f
        var crouchToggled = false
        var recoilPitchOffset = 0f
        var recoilYawOffset = 0f
        var walkPhase = 0f
        var footstepAccum = 0f
        var muzzleFlashTimer = 0f
        var viewmodelKick = 0f
        var swapAnimTimer = 0f
        var meleeSwingTimer = 0f

        var kills = 0
        var deaths = 0
        var assists = 0
        var headshots = 0
        var killStreak = 0
        var lastAttackerId = -1
        var operatorSkin: OperatorSkin = OperatorSkin.SPEC_OPS_VANGUARD

        // AI state
        var targetWaypoint = 0
        var aiReactionTimer = 0f
        var aiStrafeDir = 1f
        var aiStrafeTimer = 0f
        var aiSightTargetId = -1
    }

    private val lock = Any()
    private val rng = Random(System.currentTimeMillis())

    private val combatants = ArrayList<Combatant>(10)
    private val tracers = ArrayList<TracerSnapshot>(32)
    private val particles = ArrayList<ParticleSnapshot>(96)
    private val killEffects = ArrayList<KillEffectSnapshot>(16)
    private val killFeed = ArrayList<KillFeedEntry>(6)
    private var nextKillFeedId = 1L

    private var localPlayerId = 0
    private var matchMode = MatchMode.OFFLINE_BOTS
    private var activeMap: MapDefinition = TacticalMaps.get(GameMapId.CROSSFIRE)
    private var botDifficulty = BotDifficulty.NORMAL
    private var scoreLimit = 40
    private var matchTimeRemaining = 300f
    private var blueScore = 0
    private var redScore = 0
    private var matchEnded = false
    private var winningTeam: Team? = null

    private var hitmarkerTimer = 0f
    private var hitmarkerHeadshot = false
    private var lastHitDamage = 0
    private var damageFlashTimer = 0f
    private var inspectTimer = 0f
    private var killBannerText: String? = null
    private var killBannerTimer = 0f
    private var enemyUnderCrosshair = false
    private var breathPhase = 0f

    @Volatile
    var settings: GameSettings = GameSettings()

    @Volatile
    var currentPingMs: Int = 0

    // Network callback hooks for Hotspot MP
    var onLocalShotEvent: ((WeaponType, Vec3, Vec3) -> Unit)? = null
    var onRemoteKillEvent: ((KillFeedEntry) -> Unit)? = null

    private val input = InputFrame()

    init {
        startOfflineMatch(
            difficulty = BotDifficulty.NORMAL,
            playerWeapon = settings.primaryWeapon,
            playerTeam = Team.BLUE,
            targetScore = 40,
            mapId = settings.selectedMap,
            secondaryWeapon = settings.secondaryWeapon
        )
    }

    fun startOfflineMatch(
        difficulty: BotDifficulty,
        playerWeapon: WeaponType,
        playerTeam: Team,
        targetScore: Int = 40,
        mapId: GameMapId = settings.selectedMap,
        secondaryWeapon: WeaponType = settings.secondaryWeapon
    ) {
        synchronized(lock) {
            matchMode = MatchMode.OFFLINE_BOTS
            activeMap = TacticalMaps.get(mapId)
            botDifficulty = difficulty
            scoreLimit = targetScore
            resetWorldState()

            val blueNames = listOf("VANGUARD-1", "SOAP-02", "PRICE-03", "GAZ-04", "TEMPLAR-05")
            val blueOps = listOf(
                OperatorSkin.GHOST_ETERNAL,
                OperatorSkin.SOAP_TAKEDOWN,
                OperatorSkin.PRICE_BRAVO_SIX,
                OperatorSkin.GAZ_PRIME,
                OperatorSkin.TEMPLAR_KNIGHT
            )
            val blueWeapons = listOf(
                WeaponType.M4,
                WeaponType.KILO_141,
                WeaponType.KRM_262,
                WeaponType.HOLGER_26,
                WeaponType.DL_Q33
            )
            val redNames = listOf("PHANTOM-1", "SPECTRE-2", "LAZARUS-3", "NIKTO-4", "SIREN-5")
            val redOps = listOf(
                OperatorSkin.PHANTOM_NULL,
                OperatorSkin.SPECTRE_CYBER,
                OperatorSkin.LAZARUS_INFERNO,
                OperatorSkin.NIKTO_DARK_SIDE,
                OperatorSkin.SIREN_VALKYRIE
            )
            val redWeapons = listOf(
                WeaponType.AK47,
                WeaponType.AK117,
                WeaponType.BY15,
                WeaponType.MG42,
                WeaponType.LOCUS
            )

            var idCounter = 0
            // 5 Blue
            for (i in 0 until 5) {
                val isLocal = (playerTeam == Team.BLUE && i == 0)
                val c = Combatant(
                    id = idCounter++,
                    name = if (isLocal) settings.playerName.ifBlank { "GHOST-01" } else blueNames[i],
                    team = Team.BLUE,
                    isBot = !isLocal,
                    isLocalPlayer = isLocal
                ).apply {
                    operatorSkin = if (isLocal) settings.operatorSkin else blueOps[i]
                }
                val primary = if (isLocal) playerWeapon else blueWeapons[i]
                val sec = if (isLocal) secondaryWeapon else if (primary.category == WeaponCategory.SNIPER) WeaponType.KRM_262 else WeaponType.DL_Q33
                configureCombatantWeapon(c, primary, sec)
                spawnCombatant(c, i)
                combatants.add(c)
                if (isLocal) localPlayerId = c.id
            }
            // 5 Red
            for (i in 0 until 5) {
                val isLocal = (playerTeam == Team.RED && i == 0)
                val c = Combatant(
                    id = idCounter++,
                    name = if (isLocal) settings.playerName.ifBlank { "GHOST-01" } else redNames[i],
                    team = Team.RED,
                    isBot = !isLocal,
                    isLocalPlayer = isLocal
                ).apply {
                    operatorSkin = if (isLocal) settings.operatorSkin else redOps[i]
                }
                val primary = if (isLocal) playerWeapon else redWeapons[i]
                val sec = if (isLocal) secondaryWeapon else if (primary.category == WeaponCategory.SNIPER) WeaponType.BY15 else WeaponType.LOCUS
                configureCombatantWeapon(c, primary, sec)
                spawnCombatant(c, i)
                combatants.add(c)
                if (isLocal) localPlayerId = c.id
            }
        }
    }

    fun startHotspotMatch(
        mode: MatchMode,
        slots: List<LobbySlot>,
        localSlotIndex: Int,
        difficulty: BotDifficulty,
        targetScore: Int = 40,
        mapId: GameMapId = settings.selectedMap
    ) {
        synchronized(lock) {
            matchMode = mode
            activeMap = TacticalMaps.get(mapId)
            botDifficulty = difficulty
            scoreLimit = targetScore
            resetWorldState()

            val blueIdxCounter = intArrayOf(0)
            val redIdxCounter = intArrayOf(0)
            slots.forEachIndexed { idx, slot ->
                val isLocal = idx == localSlotIndex
                val c = Combatant(
                    id = idx,
                    name = slot.occupantName,
                    team = slot.team,
                    isBot = !slot.isHuman,
                    isLocalPlayer = isLocal,
                    clientId = slot.clientId
                ).apply {
                    operatorSkin = if (isLocal) settings.operatorSkin else OperatorSkin.entries[idx.mod(OperatorSkin.entries.size)]
                }
                val sec = if (isLocal) settings.secondaryWeapon else if (slot.weapon.category == WeaponCategory.SNIPER) WeaponType.KRM_262 else WeaponType.DL_Q33
                configureCombatantWeapon(c, slot.weapon, sec)
                val spawnOrdinal = if (slot.team == Team.BLUE) blueIdxCounter[0]++ else redIdxCounter[0]++
                spawnCombatant(c, spawnOrdinal)
                combatants.add(c)
                if (isLocal) localPlayerId = c.id
            }
        }
    }

    private fun resetWorldState() {
        combatants.clear()
        tracers.clear()
        particles.clear()
        killEffects.clear()
        killFeed.clear()
        blueScore = 0
        redScore = 0
        matchTimeRemaining = 300f
        matchEnded = false
        winningTeam = null
        hitmarkerTimer = 0f
        lastHitDamage = 0
        damageFlashTimer = 0f
    }

    private fun configureCombatantWeapon(
        c: Combatant,
        preferredPrimary: WeaponType,
        preferredSecondary: WeaponType = settings.secondaryWeapon
    ) {
        c.primaryWeapon = preferredPrimary
        c.secondaryWeapon = if (preferredSecondary != preferredPrimary) {
            preferredSecondary
        } else if (preferredPrimary.category == WeaponCategory.SNIPER) {
            WeaponType.KRM_262
        } else {
            WeaponType.DL_Q33
        }
        c.primaryAmmoInMag = c.primaryWeapon.magSize
        c.primaryReserveAmmo = c.primaryWeapon.reserveAmmo
        c.secondaryAmmoInMag = c.secondaryWeapon.magSize
        c.secondaryReserveAmmo = c.secondaryWeapon.reserveAmmo
        c.activeWeapon = preferredPrimary
        c.ammoInMag = preferredPrimary.magSize
        c.reserveAmmo = preferredPrimary.reserveAmmo
    }

    private fun spawnCombatant(c: Combatant, ordinal: Int) {
        val spawns = if (c.team == Team.BLUE) activeMap.blueSpawns else activeMap.redSpawns
        val sp = spawns[ordinal.mod(spawns.size)]
        c.x = sp.x + (rng.nextFloat() - 0.5f) * 0.6f
        c.y = sp.y
        c.z = sp.z + (rng.nextFloat() - 0.5f) * 0.6f
        c.vx = 0f
        c.vy = 0f
        c.vz = 0f
        c.yawDeg = if (c.team == Team.BLUE) 0f else 180f
        c.pitchDeg = 0f
        c.hp = c.maxHp
        c.alive = true
        c.spawnProtection = 0.45f
        c.timeSinceDamaged = 10f
        c.stance = Stance.STANDING
        c.eyeHeight = Stance.STANDING.eyeHeight
        c.slideTimer = 0f
        c.crouchToggled = false
        c.isReloading = false
        c.reloadTimer = 0f
        c.swapAnimTimer = 0.28f
        c.meleeSwingTimer = 0f
        c.primaryAmmoInMag = c.primaryWeapon.magSize
        c.primaryReserveAmmo = c.primaryWeapon.reserveAmmo
        c.secondaryAmmoInMag = c.secondaryWeapon.magSize
        c.secondaryReserveAmmo = c.secondaryWeapon.reserveAmmo
        c.ammoInMag = c.activeWeapon.magSize
        c.reserveAmmo = c.activeWeapon.reserveAmmo
        c.targetWaypoint = rng.nextInt(activeMap.waypoints.size)
        c.aiReactionTimer = botDifficulty.reactionDelaySec
    }

    // Input submission from Compose HUD / Touch
    fun setJoystick(x: Float, y: Float) {
        synchronized(lock) {
            input.moveX = x.coerceIn(-1f, 1f)
            input.moveY = y.coerceIn(-1f, 1f)
        }
    }

    fun addLookDelta(yawDeltaDeg: Float, pitchDeltaDeg: Float) {
        synchronized(lock) {
            input.yawDeltaDeg += yawDeltaDeg
            input.pitchDeltaDeg += pitchDeltaDeg
        }
    }

    fun setFireHeld(held: Boolean) {
        synchronized(lock) {
            if (held && !input.fireHeld) input.fireJustPressed = true
            input.fireHeld = held
        }
    }

    fun toggleAds() {
        synchronized(lock) {
            val local = combatants.getOrNull(localPlayerId)
            if (local?.activeWeapon?.isMelee == true) {
                input.adsActive = false
                return
            }
            input.adsActive = !input.adsActive
            audio.playAdsZoom(input.adsActive)
        }
    }

    fun setAds(active: Boolean) {
        synchronized(lock) {
            val local = combatants.getOrNull(localPlayerId)
            if (local?.activeWeapon?.isMelee == true) {
                input.adsActive = false
                return
            }
            if (input.adsActive != active) audio.playAdsZoom(active)
            input.adsActive = active
        }
    }

    fun requestJump() {
        synchronized(lock) { input.jumpRequested = true }
    }

    fun requestCrouchToggle() {
        synchronized(lock) { input.crouchRequested = true }
    }

    fun requestSlide() {
        synchronized(lock) { input.slideRequested = true }
    }

    fun requestReload() {
        synchronized(lock) { input.reloadRequested = true }
    }

    fun requestSwapWeapon() {
        synchronized(lock) { input.swapWeaponRequested = true }
    }

    fun requestInspectWeapon() {
        synchronized(lock) {
            inspectTimer = 2.4f
            val cat = combatants.getOrNull(localPlayerId)?.activeWeapon?.category ?: WeaponCategory.AR
            audio.playInspect(cat)
        }
    }

    fun isLocalAdsActive(): Boolean = synchronized(lock) {
        (combatants.getOrNull(localPlayerId)?.adsBlend ?: 0f) > 0.15f
    }

    internal fun setCombatantPoseForTest(
        id: Int,
        x: Float,
        y: Float,
        z: Float,
        yawDeg: Float,
        pitchDeg: Float,
        clearProtection: Boolean = true
    ) {
        synchronized(lock) {
            combatants.firstOrNull { it.id == id }?.let { c ->
                c.x = x
                c.y = y
                c.z = z
                c.vx = 0f
                c.vy = 0f
                c.vz = 0f
                c.yawDeg = yawDeg
                c.pitchDeg = pitchDeg
                if (clearProtection) c.spawnProtection = 0f
            }
        }
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        synchronized(lock) {
            if (matchEnded) {
                updateEffects(dt)
                return
            }

            matchTimeRemaining = max(0f, matchTimeRemaining - dt)
            if (matchTimeRemaining <= 0f) {
                matchEnded = true
                winningTeam = when {
                    blueScore > redScore -> Team.BLUE
                    redScore > blueScore -> Team.RED
                    else -> null
                }
                return
            }

            breathPhase += dt * 1.9f
            if (hitmarkerTimer > 0f) hitmarkerTimer = max(0f, hitmarkerTimer - dt)
            if (damageFlashTimer > 0f) damageFlashTimer = max(0f, damageFlashTimer - dt)
            if (inspectTimer > 0f) inspectTimer = max(0f, inspectTimer - dt)
            if (killBannerTimer > 0f) {
                killBannerTimer = max(0f, killBannerTimer - dt)
                if (killBannerTimer <= 0f) killBannerText = null
            }

            val local = combatants.getOrNull(localPlayerId)
            if (local != null) {
                if (matchMode == MatchMode.HOTSPOT_CLIENT) {
                    stepLocalPlayerClientOnly(local, dt)
                } else {
                    stepPlayer(local, dt)
                }
            }

            if (matchMode != MatchMode.HOTSPOT_CLIENT) {
                for (c in combatants) {
                    if (c.isBot) {
                        stepBot(c, dt)
                    } else if (!c.isLocalPlayer) {
                        stepRemoteHumanTimers(c, dt)
                    }
                }
            } else {
                for (c in combatants) {
                    if (!c.isLocalPlayer) stepRemoteHumanTimers(c, dt)
                }
            }

            // Update crosshair enemy check
            enemyUnderCrosshair = local?.let { checkEnemyInCrosshair(it) } ?: false

            updateEffects(dt)
        }
    }

    private fun stepRemoteHumanTimers(c: Combatant, dt: Float) {
        if (c.muzzleFlashTimer > 0f) c.muzzleFlashTimer = max(0f, c.muzzleFlashTimer - dt)
        if (c.viewmodelKick > 0f) c.viewmodelKick = max(0f, c.viewmodelKick - dt * 5f)
        if (c.swapAnimTimer > 0f) c.swapAnimTimer = max(0f, c.swapAnimTimer - dt)
        if (c.meleeSwingTimer > 0f) c.meleeSwingTimer = max(0f, c.meleeSwingTimer - dt)
        val speedSq = c.vx * c.vx + c.vz * c.vz
        if (speedSq > 0.25f) c.walkPhase += dt * 9f
    }

    private fun stepLocalPlayerClientOnly(p: Combatant, dt: Float) {
        // Responsive local movement & look while Host authorizes hits & scores
        stepPlayerPhysicsAndWeapons(p, dt, fireAuthoritative = false)
    }

    private fun stepPlayer(p: Combatant, dt: Float) {
        stepPlayerPhysicsAndWeapons(p, dt, fireAuthoritative = true)
    }

    private fun stepPlayerPhysicsAndWeapons(p: Combatant, dt: Float, fireAuthoritative: Boolean) {
        if (!p.alive) {
            p.respawnTimer -= dt
            input.yawDeltaDeg = 0f
            input.pitchDeltaDeg = 0f
            input.fireJustPressed = false
            input.jumpRequested = false
            input.slideRequested = false
            input.crouchRequested = false
            input.reloadRequested = false
            input.swapWeaponRequested = false
            if (p.respawnTimer <= 0f && matchMode != MatchMode.HOTSPOT_CLIENT) {
                spawnCombatant(p, rng.nextInt(5))
            }
            return
        }

        if (p.spawnProtection > 0f) p.spawnProtection = max(0f, p.spawnProtection - dt)
        p.timeSinceDamaged += dt
        if (p.timeSinceDamaged >= 4.2f && p.hp < p.maxHp) {
            p.hp = min(p.maxHp, p.hp + max(1, (22f * dt).toInt()))
        }

        // Apply look + scope sway
        val adsMultiplier = when {
            p.isAds && p.activeWeapon.category == WeaponCategory.SNIPER -> settings.sniperScopeSensitivity
            p.isAds && p.activeWeapon.category == WeaponCategory.MARKSMAN -> settings.adsSensitivity * 0.86f
            p.isAds -> settings.adsSensitivity
            else -> settings.lookSensitivity
        }
        p.yawDeg = (p.yawDeg + input.yawDeltaDeg * adsMultiplier) % 360f
        p.pitchDeg = (p.pitchDeg + input.pitchDeltaDeg * adsMultiplier).coerceIn(-82f, 82f)
        input.yawDeltaDeg = 0f
        input.pitchDeltaDeg = 0f

        // Smooth recoil recovery
        p.recoilPitchOffset *= max(0f, 1f - dt * 9f)
        p.recoilYawOffset *= max(0f, 1f - dt * 9f)

        // Weapon swap
        if (input.swapWeaponRequested) {
            input.swapWeaponRequested = false
            val wasPrimary = p.activeWeapon == p.primaryWeapon
            if (wasPrimary) {
                p.primaryAmmoInMag = p.ammoInMag
                p.primaryReserveAmmo = p.reserveAmmo
            } else {
                p.secondaryAmmoInMag = p.ammoInMag
                p.secondaryReserveAmmo = p.reserveAmmo
            }
            val next = if (wasPrimary) p.secondaryWeapon else p.primaryWeapon
            p.activeWeapon = next
            p.isReloading = false
            p.reloadTimer = 0f
            input.adsActive = false
            inspectTimer = 0f
            if (wasPrimary) {
                p.ammoInMag = p.secondaryAmmoInMag.coerceIn(0, next.magSize)
                p.reserveAmmo = p.secondaryReserveAmmo.coerceAtLeast(0)
            } else {
                p.ammoInMag = p.primaryAmmoInMag.coerceIn(0, next.magSize)
                p.reserveAmmo = p.primaryReserveAmmo.coerceAtLeast(0)
            }
            p.fireCooldown = 0.24f
            p.swapAnimTimer = 0.42f
            p.viewmodelKick = 0.55f
            p.muzzleFlashTimer = if (next == WeaponType.STAR_SABER) 0.14f else 0.08f
            p.cameraRollDeg += if (next == p.primaryWeapon) -4.5f else 4.5f
            spawnSwapBurst(p, next)
            audio.playWeaponSwap(next)
        }

        // Reload
        if (input.reloadRequested) {
            input.reloadRequested = false
            tryStartReload(p)
        }
        if (p.isReloading) {
            p.reloadTimer -= dt
            input.adsActive = false
            if (p.reloadTimer <= 0f) {
                finishReload(p)
            }
        }

        // ADS transition (disabled for melee)
        p.isAds = !p.activeWeapon.isMelee && input.adsActive && !p.isReloading && p.slideTimer <= 0f
        val targetAds = if (p.isAds) 1f else 0f
        p.adsBlend += (targetAds - p.adsBlend) * min(1f, dt * 13f)

        // Crouch & Slide
        if (input.crouchRequested) {
            input.crouchRequested = false
            if (p.slideTimer <= 0f) {
                p.crouchToggled = !p.crouchToggled
            }
        }

        val yawRad = Math.toRadians(p.yawDeg.toDouble()).toFloat()
        val fwdX = sin(yawRad)
        val fwdZ = cos(yawRad)
        val rightX = -cos(yawRad)
        val rightZ = sin(yawRad)

        val moveMag = sqrt(input.moveX * input.moveX + input.moveY * input.moveY).coerceIn(0f, 1f)
        val wishDirX = fwdX * input.moveY + rightX * input.moveX
        val wishDirZ = fwdZ * input.moveY + rightZ * input.moveX
        val wishLen = sqrt(wishDirX * wishDirX + wishDirZ * wishDirZ)
        val normWishX = if (wishLen > 1e-4f) wishDirX / wishLen else fwdX
        val normWishZ = if (wishLen > 1e-4f) wishDirZ / wishLen else fwdZ

        val floorY = activeMap.supportFloorAt(p.x, p.z, p.y)
        val onGround = p.y <= floorY + 0.08f && p.vy <= 0.1f

        if (input.slideRequested) {
            input.slideRequested = false
            if (onGround && p.slideTimer <= 0f && moveMag > 0.25f) {
                p.slideTimer = 0.62f
                p.slideDirX = normWishX
                p.slideDirZ = normWishZ
                p.crouchToggled = false
                input.adsActive = false
                audio.playSlide()
                spawnDustBurst(Vec3(p.x, p.y + 0.1f, p.z))
            } else if (onGround && p.slideTimer <= 0f) {
                p.crouchToggled = !p.crouchToggled
            }
        }

        if (input.jumpRequested) {
            input.jumpRequested = false
            if (onGround) {
                p.vy = 5.75f
                p.slideTimer = 0f
                p.crouchToggled = false
                audio.playJump()
            }
        }

        // Horizontal movement velocity
        if (p.slideTimer > 0f) {
            p.slideTimer = max(0f, p.slideTimer - dt)
            val t = p.slideTimer / 0.62f
            val slideSpeed = 4.2f + 7.2f * t
            p.vx = p.slideDirX * slideSpeed
            p.vz = p.slideDirZ * slideSpeed
        } else {
            val baseSpeed = when (p.activeWeapon.category) {
                WeaponCategory.MELEE -> 7.15f
                WeaponCategory.SHOTGUN -> 6.6f
                WeaponCategory.AR -> 6.2f
                WeaponCategory.MARKSMAN -> 5.9f
                WeaponCategory.SNIPER -> 5.75f
                WeaponCategory.LMG -> 5.35f
            }
            val sprintMult = if (settings.autoSprint && input.moveY > 0.72f && !p.isAds && !p.crouchToggled) 1.24f else 1.0f
            val stanceMult = when {
                p.isAds -> 0.56f
                p.crouchToggled -> 0.60f
                else -> 1.0f
            }
            val targetVx = if (wishLen > 1e-4f) normWishX * baseSpeed * sprintMult * stanceMult * moveMag else 0f
            val targetVz = if (wishLen > 1e-4f) normWishZ * baseSpeed * sprintMult * stanceMult * moveMag else 0f
            val accel = if (onGround) 16f else 6f
            p.vx += (targetVx - p.vx) * min(1f, dt * accel)
            p.vz += (targetVz - p.vz) * min(1f, dt * accel)
        }

        // Gravity & vertical move
        p.vy -= 15.8f * dt
        p.y += p.vy * dt
        val nextFloor = activeMap.supportFloorAt(p.x, p.z, p.y)
        if (p.y <= nextFloor) {
            p.y = nextFloor
            p.vy = 0f
        }

        // Stance & eye height
        p.stance = when {
            p.slideTimer > 0f -> Stance.SLIDING
            (!onGround || p.vy > 0.1f) && p.y > nextFloor + 0.10f -> Stance.AIRBORNE
            p.crouchToggled -> Stance.CROUCHING
            else -> Stance.STANDING
        }
        p.eyeHeight += (p.stance.eyeHeight - p.eyeHeight) * min(1f, dt * 14f)
        val targetRoll = if (p.stance == Stance.SLIDING) -7.5f else 0f
        p.cameraRollDeg += (targetRoll - p.cameraRollDeg) * min(1f, dt * 12f)

        val nextX = p.x + p.vx * dt
        val nextZ = p.z + p.vz * dt
        val (rx, rz) = activeMap.resolveHorizontal(nextX, p.y, nextZ, 0.42f, p.stance.hitboxHeight)
        p.x = rx
        p.z = rz

        // Footstep bob & audio
        val horizSpeed = sqrt(p.vx * p.vx + p.vz * p.vz)
        if (onGround && horizSpeed > 1.2f && p.stance != Stance.SLIDING) {
            p.walkPhase += dt * horizSpeed * 1.45f
            p.footstepAccum += dt * horizSpeed
            if (p.footstepAccum >= 2.35f) {
                p.footstepAccum = 0f
                audio.playFootstep()
            }
        }

        // Weapon timers & firing
        if (p.fireCooldown > 0f) p.fireCooldown = max(0f, p.fireCooldown - dt)
        if (p.muzzleFlashTimer > 0f) p.muzzleFlashTimer = max(0f, p.muzzleFlashTimer - dt)
        if (p.viewmodelKick > 0f) p.viewmodelKick = max(0f, p.viewmodelKick - dt * 4.5f)
        if (p.swapAnimTimer > 0f) p.swapAnimTimer = max(0f, p.swapAnimTimer - dt)
        if (p.meleeSwingTimer > 0f) p.meleeSwingTimer = max(0f, p.meleeSwingTimer - dt)

        val wantsFire = input.fireJustPressed || input.fireHeld
        input.fireJustPressed = false

        if (wantsFire && p.fireCooldown <= 0f && !p.isReloading) {
            if (p.activeWeapon.isMelee || p.ammoInMag > 0) {
                fireWeapon(p, authoritative = fireAuthoritative)
            } else {
                tryStartReload(p)
            }
        }
    }

    private fun tryStartReload(c: Combatant) {
        if (c.activeWeapon.isMelee || c.isReloading) return
        if (c.ammoInMag >= c.activeWeapon.magSize || c.reserveAmmo <= 0) return
        c.isReloading = true
        c.reloadTimer = c.activeWeapon.reloadDurationSec
        if (c.isLocalPlayer) audio.playReload(c.activeWeapon.category)
    }

    private fun finishReload(c: Combatant) {
        c.isReloading = false
        c.reloadTimer = 0f
        val needed = c.activeWeapon.magSize - c.ammoInMag
        val load = min(needed, c.reserveAmmo)
        c.ammoInMag += load
        c.reserveAmmo -= load
    }

    private fun computeDamageFalloff(weapon: WeaponType, dist: Float): Float = when (weapon.category) {
        WeaponCategory.SHOTGUN -> (1f - ((dist - 8f).coerceAtLeast(0f) / 26f) * 0.72f).coerceIn(0.28f, 1f)
        WeaponCategory.AR, WeaponCategory.LMG -> (1f - ((dist - 28f).coerceAtLeast(0f) / 60f) * 0.35f).coerceIn(0.65f, 1f)
        WeaponCategory.SNIPER, WeaponCategory.MARKSMAN, WeaponCategory.MELEE -> 1f
    }

    private fun fireWeapon(shooter: Combatant, authoritative: Boolean) {
        val w = shooter.activeWeapon
        val isSniperCat = w.category == WeaponCategory.SNIPER
        val camDir = directionFromAngles(
            shooter.yawDeg + shooter.recoilYawOffset +
                (if (shooter.isLocalPlayer && shooter.isAds && isSniperCat) sin(breathPhase) * 0.22f else 0f),
            (shooter.pitchDeg + shooter.recoilPitchOffset +
                (if (shooter.isLocalPlayer && shooter.isAds && isSniperCat) cos(breathPhase * 0.7f) * 0.18f else 0f)).coerceIn(-85f, 85f)
        )
        val origin = Vec3(shooter.x, shooter.y + shooter.eyeHeight, shooter.z)

        if (w.isMelee) {
            shooter.meleeSwingTimer = 0.36f
            shooter.fireCooldown = w.fireIntervalSec
            shooter.viewmodelKick = 0.90f
            shooter.muzzleFlashTimer = if (w == WeaponType.STAR_SABER) 0.14f else 0f
            shooter.spawnProtection = 0f

            val useTppCrosshair = shooter.isLocalPlayer && settings.cameraPerspective == CameraPerspective.THIRD_PERSON
            var aimDir = if (useTppCrosshair) {
                val camPos = computeTppCameraPos(shooter, bobY = 0f)
                val wallHit = activeMap.raycast(camPos, camDir, 12f)
                val wallDist = wallHit?.distance ?: 12f
                val enemyHit = raycastCombatants(shooter, camPos, camDir, wallDist)
                val targetPoint = when {
                    enemyHit != null -> camPos + camDir * enemyHit.second
                    wallHit != null -> wallHit.point
                    else -> camPos + camDir * 6f
                }
                val toTarget = targetPoint - origin
                if (toTarget.lengthSq() > 0.25f) toTarget.normalized() else camDir
            } else {
                camDir
            }

            if (shooter.isLocalPlayer) {
                inspectTimer = 0f
                audio.playWeaponShot(w.category, w)
            }
            if (!authoritative) {
                onLocalShotEvent?.invoke(w, origin, aimDir)
                return
            }

            // Diagonal slash arc tracer in front of player
            val yawRad = Math.toRadians(shooter.yawDeg.toDouble()).toFloat()
            val rightVec = Vec3(-cos(yawRad), 0f, sin(yawRad))
            val slashCenter = origin + aimDir * 1.15f + Vec3(0f, -0.14f, 0f)
            spawnTracer(
                slashCenter - rightVec * 0.55f + Vec3(0f, 0.26f, 0f),
                slashCenter + rightVec * 0.55f - Vec3(0f, 0.24f, 0f),
                isSniper = (w == WeaponType.STAR_SABER)
            )

            val wallHit = activeMap.raycast(origin, aimDir, w.maxRange)
            val wallDist = wallHit?.distance ?: w.maxRange
            val meleeHit = raycastCombatants(shooter, origin, aimDir, wallDist)
                ?: findMeleeConeTarget(shooter, origin, aimDir, w.maxRange)

            if (meleeHit != null) {
                val (victim, dist, isHeadshot) = meleeHit
                val endPt = origin + aimDir * dist.coerceAtMost(w.maxRange)
                spawnImpactSparks(endPt, isBlood = true)
                if (w == WeaponType.STAR_SABER) {
                    spawnSwapBurst(shooter, w)
                }
                val dmg = (w.baseDamage * (if (isHeadshot) w.headshotMultiplier else 1f)).toInt()
                if (applyDamage(shooter, victim, dmg, w, isHeadshot) && shooter.isLocalPlayer) {
                    hitmarkerTimer = 0.28f
                    hitmarkerHeadshot = isHeadshot
                    lastHitDamage = dmg
                    audio.playHitmarker(isHeadshot)
                }
            } else if (wallHit != null && wallHit.distance <= w.maxRange) {
                spawnImpactSparks(wallHit.point, isBlood = false)
            }
            return
        }

        shooter.ammoInMag--
        shooter.fireCooldown = w.fireIntervalSec
        shooter.muzzleFlashTimer = 0.085f
        shooter.viewmodelKick = 1.0f
        shooter.spawnProtection = 0f

        val wasScopedBoltSniper = (isSniperCat && w != WeaponType.ARCTIC_50 && shooter.isAds)

        val useTppCrosshair = shooter.isLocalPlayer &&
            settings.cameraPerspective == CameraPerspective.THIRD_PERSON &&
            !(isSniperCat && shooter.adsBlend > 0.72f)

        var aimDir = if (useTppCrosshair) {
            val camPos = computeTppCameraPos(shooter, bobY = 0f)
            val wallHit = activeMap.raycast(camPos, camDir, w.maxRange)
            val wallDist = wallHit?.distance ?: w.maxRange
            val enemyHit = raycastCombatants(shooter, camPos, camDir, wallDist)
            val targetPoint = when {
                enemyHit != null -> camPos + camDir * enemyHit.second
                wallHit != null -> wallHit.point
                else -> camPos + camDir * w.maxRange
            }
            val toTarget = targetPoint - origin
            if (toTarget.lengthSq() > 0.25f) toTarget.normalized() else camDir
        } else {
            camDir
        }

        if (shooter.isLocalPlayer && settings.aimAssistEnabled) {
            val coneCos = when (w.category) {
                WeaponCategory.SNIPER, WeaponCategory.MARKSMAN -> 0.9994f
                WeaponCategory.AR, WeaponCategory.LMG -> 0.9990f
                WeaponCategory.SHOTGUN -> 0.9986f
                WeaponCategory.MELEE -> 0.9960f
            }
            aimDir = applyAimAssist(shooter, origin, aimDir, w.maxRange, coneCos)
        }

        if (shooter.isLocalPlayer) {
            inspectTimer = 0f
            audio.playWeaponShot(w.category, w)
            shooter.recoilPitchOffset += w.recoilPitchDeg
            shooter.recoilYawOffset += (rng.nextFloat() - 0.5f) * w.recoilYawDeg * 2f
            if (wasScopedBoltSniper) {
                input.adsActive = false
            }
        }

        if (!authoritative) {
            onLocalShotEvent?.invoke(w, origin, aimDir)
            if (shooter.ammoInMag == 0 && shooter.reserveAmmo > 0) tryStartReload(shooter)
            return
        }

        val spread = computeSpreadRad(shooter)
        var totalDamage = 0
        var anyHeadshot = false

        val yawRad = Math.toRadians(shooter.yawDeg.toDouble()).toFloat()
        val tracerStart = Vec3(
            shooter.x - cos(yawRad) * 0.14f,
            shooter.y + shooter.eyeHeight - 0.09f,
            shooter.z + sin(yawRad) * 0.14f
        ) + aimDir * 0.55f

        for (pellet in 0 until w.pellets) {
            val dir = perturbDirection(aimDir, spread)
            val wallHit = activeMap.raycast(origin, dir, w.maxRange)
            val wallDist = wallHit?.distance ?: w.maxRange

            val playerHit = raycastCombatants(shooter, origin, dir, wallDist)
            if (playerHit != null) {
                val (victim, dist, isHeadshot) = playerHit
                val endPt = origin + dir * dist
                spawnTracer(tracerStart, endPt, isSniperCat || w.category == WeaponCategory.MARKSMAN)
                spawnImpactSparks(endPt, isBlood = true)

                val falloff = computeDamageFalloff(w, dist)
                val dmg = (w.baseDamage * falloff * (if (isHeadshot) w.headshotMultiplier else 1f)).toInt().coerceAtLeast(6)
                if (applyDamage(shooter, victim, dmg, w, isHeadshot)) {
                    totalDamage += dmg
                    if (isHeadshot) anyHeadshot = true
                }
            } else {
                val endPt = origin + dir * wallDist
                spawnTracer(tracerStart, endPt, isSniperCat || w.category == WeaponCategory.MARKSMAN)
                if (wallHit != null) {
                    spawnImpactSparks(endPt, isBlood = false)
                }
            }
        }

        if (shooter.isLocalPlayer && totalDamage > 0) {
            hitmarkerTimer = 0.28f
            hitmarkerHeadshot = anyHeadshot
            lastHitDamage = totalDamage
            audio.playHitmarker(anyHeadshot)
        }

        if (shooter.ammoInMag == 0 && shooter.reserveAmmo > 0) {
            tryStartReload(shooter)
        }
    }

    private fun findMeleeConeTarget(
        shooter: Combatant,
        origin: Vec3,
        aimDir: Vec3,
        maxRange: Float
    ): Triple<Combatant, Float, Boolean>? {
        var bestDist = maxRange
        var bestTarget: Combatant? = null
        var bestHead = false
        for (target in combatants) {
            if (!target.alive || target.team == shooter.team || target.id == shooter.id) continue
            val chest = Vec3(target.x, target.y + target.stance.hitboxHeight * 0.62f, target.z)
            val diff = chest - origin
            val dist = diff.length()
            if (dist < 0.05f || dist > maxRange) continue
            val toTarget = diff * (1f / dist)
            val dot = toTarget.x * aimDir.x + toTarget.y * aimDir.y + toTarget.z * aimDir.z
            if (dot >= 0.78f && dist < bestDist && activeMap.hasLineOfSight(origin, chest)) {
                bestDist = dist
                bestTarget = target
                bestHead = aimDir.y > 0.22f
            }
        }
        return bestTarget?.let { Triple(it, bestDist, bestHead) }
    }

    private fun applyAimAssist(
        shooter: Combatant,
        origin: Vec3,
        dir: Vec3,
        maxRange: Float,
        minCos: Float
    ): Vec3 {
        var bestScore = minCos
        var bestDir = dir
        for (target in combatants) {
            if (!target.alive || target.team == shooter.team || target.id == shooter.id) continue
            val chest = Vec3(target.x, target.y + target.stance.hitboxHeight * 0.64f, target.z)
            val diff = chest - origin
            val dist = diff.length()
            if (dist < 0.5f || dist > maxRange) continue
            val toTarget = diff * (1f / dist)
            val dot = toTarget.x * dir.x + toTarget.y * dir.y + toTarget.z * dir.z
            if (dot > bestScore && activeMap.hasLineOfSight(origin, chest)) {
                bestScore = dot
                bestDir = toTarget
            }
        }
        return bestDir
    }

    fun applyNetworkShot(shooterId: Int, weapon: WeaponType, origin: Vec3, baseDir: Vec3) {
        synchronized(lock) {
            val shooter = combatants.getOrNull(shooterId) ?: return
            if (!shooter.alive) return
            shooter.muzzleFlashTimer = 0.085f
            shooter.spawnProtection = 0f
            val spread = if (weapon.category == WeaponCategory.SHOTGUN) weapon.adsSpreadRad else weapon.adsSpreadRad.coerceAtLeast(0.002f)
            val isLongBeam = weapon.category == WeaponCategory.SNIPER || weapon.category == WeaponCategory.MARKSMAN
            for (pellet in 0 until weapon.pellets) {
                val dir = perturbDirection(baseDir, spread)
                val wallHit = activeMap.raycast(origin, dir, weapon.maxRange)
                val wallDist = wallHit?.distance ?: weapon.maxRange
                val playerHit = raycastCombatants(shooter, origin, dir, wallDist)
                if (playerHit != null) {
                    val (victim, dist, isHeadshot) = playerHit
                    spawnTracer(origin + dir * 0.6f, origin + dir * dist, isLongBeam)
                    val falloff = computeDamageFalloff(weapon, dist)
                    val dmg = (weapon.baseDamage * falloff * (if (isHeadshot) weapon.headshotMultiplier else 1f)).toInt().coerceAtLeast(6)
                    applyDamage(shooter, victim, dmg, weapon, isHeadshot)
                } else {
                    spawnTracer(origin + dir * 0.6f, origin + dir * wallDist, isLongBeam)
                }
            }
        }
    }

    private fun computeSpreadRad(c: Combatant): Float {
        val w = c.activeWeapon
        val isQuickOrAds = c.isAds || c.adsBlend > 0.38f
        val base = if (isQuickOrAds) w.adsSpreadRad else w.hipSpreadRad
        val movePenalty = if (sqrt(c.vx * c.vx + c.vz * c.vz) > 1.8f && !isQuickOrAds) 1.28f else 1.0f
        val crouchBonus = if (c.stance == Stance.CROUCHING || c.stance == Stance.SLIDING) 0.76f else 1.0f
        return base * movePenalty * crouchBonus
    }

    private fun raycastCombatants(
        shooter: Combatant,
        origin: Vec3,
        dir: Vec3,
        maxDist: Float
    ): Triple<Combatant, Float, Boolean>? {
        var bestDist = maxDist
        var bestTarget: Combatant? = null
        var bestHeadshot = false

        for (target in combatants) {
            if (!target.alive || target.team == shooter.team || target.id == shooter.id) continue

            // Head sphere check
            val headCenter = Vec3(target.x, target.y + target.stance.hitboxHeight - 0.17f, target.z)
            val headDist = intersectRaySphere(origin, dir, headCenter, 0.28f)
            if (headDist != null && headDist < bestDist) {
                bestDist = headDist
                bestTarget = target
                bestHeadshot = true
            }

            // Upper torso / armored shoulders AABB check
            val upperHalfW = 0.46f
            val torsoDist = intersectRayAABB(
                origin,
                dir,
                Vec3(target.x - upperHalfW, target.y + target.stance.hitboxHeight * 0.42f, target.z - upperHalfW),
                Vec3(target.x + upperHalfW, target.y + target.stance.hitboxHeight - 0.20f, target.z + upperHalfW)
            )
            if (torsoDist != null && torsoDist < bestDist) {
                bestDist = torsoDist
                bestTarget = target
                bestHeadshot = false
            }

            // Lower legs AABB check
            val lowerHalfW = 0.34f
            val legsDist = intersectRayAABB(
                origin,
                dir,
                Vec3(target.x - lowerHalfW, target.y, target.z - lowerHalfW),
                Vec3(target.x + lowerHalfW, target.y + target.stance.hitboxHeight * 0.46f, target.z + lowerHalfW)
            )
            if (legsDist != null && legsDist < bestDist) {
                bestDist = legsDist
                bestTarget = target
                bestHeadshot = false
            }
        }

        return bestTarget?.let { Triple(it, bestDist, bestHeadshot) }
    }

    private fun applyDamage(
        attacker: Combatant,
        victim: Combatant,
        damage: Int,
        weapon: WeaponType,
        isHeadshot: Boolean
    ): Boolean {
        if (!victim.alive || victim.spawnProtection > 0f) return false
        if (victim.lastAttackerId != -1 && victim.lastAttackerId != attacker.id) {
            combatants.getOrNull(victim.lastAttackerId)?.let { prev ->
                if (prev.team == attacker.team) prev.assists++
            }
        }
        victim.lastAttackerId = attacker.id
        victim.timeSinceDamaged = 0f
        victim.hp = max(0, victim.hp - damage)
        if (victim.isLocalPlayer) {
            damageFlashTimer = 0.36f
        }

        if (victim.hp <= 0) {
            victim.alive = false
            victim.deaths++
            victim.killStreak = 0
            victim.respawnTimer = 2.8f
            attacker.kills++
            attacker.killStreak++
            if (isHeadshot) attacker.headshots++

            // Mythic Kill Effect pillar tuned to weapon's Mythic palette
            val (kr, kg, kb) = if (attacker.isLocalPlayer) {
                settings.resolveWeaponAppearance(weapon).glowRgb
            } else {
                weapon.glowRgb
            }
            if (killEffects.size >= 14) killEffects.removeAt(0)
            killEffects.add(
                KillEffectSnapshot(
                    pos = Vec3(victim.x, victim.y, victim.z),
                    colorR = kr,
                    colorG = kg,
                    colorB = kb,
                    life = 1.25f,
                    maxLife = 1.25f
                )
            )
            spawnImpactSparks(Vec3(victim.x, victim.y + 0.8f, victim.z), isBlood = false)

            if (attacker.isLocalPlayer) {
                audio.playKillConfirm()
                killBannerText = when {
                    attacker.killStreak >= 5 -> "UNSTOPPABLE! (${attacker.killStreak}x)"
                    attacker.killStreak == 4 -> "MEGA KILL!"
                    attacker.killStreak == 3 -> "TRIPLE KILL!"
                    attacker.killStreak == 2 -> "DOUBLE KILL!"
                    isHeadshot -> "HEADSHOT!"
                    else -> "ELIMINATED"
                }
                killBannerTimer = 1.65f
            }

            if (attacker.team == Team.BLUE) blueScore++ else redScore++

            val entry = KillFeedEntry(
                id = nextKillFeedId++,
                killerName = attacker.name,
                killerTeam = attacker.team,
                victimName = victim.name,
                victimTeam = victim.team,
                weapon = weapon,
                isHeadshot = isHeadshot,
                timestampMs = System.currentTimeMillis()
            )
            killFeed.add(0, entry)
            if (killFeed.size > 5) killFeed.removeAt(killFeed.lastIndex)
            onRemoteKillEvent?.invoke(entry)

            if (blueScore >= scoreLimit || redScore >= scoreLimit) {
                matchEnded = true
                winningTeam = if (blueScore >= scoreLimit) Team.BLUE else Team.RED
            }
        }
        return true
    }

    private fun stepBot(bot: Combatant, dt: Float) {
        if (!bot.alive) {
            bot.respawnTimer -= dt
            if (bot.respawnTimer <= 0f) {
                spawnCombatant(bot, rng.nextInt(5))
            }
            return
        }

        if (bot.spawnProtection > 0f) bot.spawnProtection = max(0f, bot.spawnProtection - dt)
        bot.timeSinceDamaged += dt
        if (bot.timeSinceDamaged >= 4.5f && bot.hp < bot.maxHp) {
            bot.hp = min(bot.maxHp, bot.hp + max(1, (18f * dt).toInt()))
        }

        if (bot.fireCooldown > 0f) bot.fireCooldown = max(0f, bot.fireCooldown - dt)
        if (bot.muzzleFlashTimer > 0f) bot.muzzleFlashTimer = max(0f, bot.muzzleFlashTimer - dt)
        if (bot.isReloading) {
            bot.reloadTimer -= dt
            if (bot.reloadTimer <= 0f) finishReload(bot)
        }

        // Find nearest visible enemy
        val eye = Vec3(bot.x, bot.y + bot.eyeHeight, bot.z)
        var bestEnemy: Combatant? = null
        var bestEnemyDist = Float.MAX_VALUE
        for (other in combatants) {
            if (!other.alive || other.team == bot.team) continue
            val otherEye = Vec3(other.x, other.y + other.eyeHeight * 0.85f, other.z)
            val d = (otherEye - eye).length()
            if (d < bestEnemyDist && activeMap.hasLineOfSight(eye, otherEye)) {
                bestEnemyDist = d
                bestEnemy = other
            }
        }

        val floorY = activeMap.supportFloorAt(bot.x, bot.z, bot.y)
        val onGround = bot.y <= floorY + 0.08f && bot.vy <= 0.1f

        if (bestEnemy != null) {
            if (bot.aiSightTargetId != bestEnemy.id) {
                bot.aiSightTargetId = bestEnemy.id
                bot.aiReactionTimer = botDifficulty.reactionDelaySec
            } else {
                bot.aiReactionTimer = max(0f, bot.aiReactionTimer - dt)
            }

            val dx = bestEnemy.x - bot.x
            val dz = bestEnemy.z - bot.z
            val targetYaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
            val targetY = bestEnemy.y + bestEnemy.eyeHeight * 0.82f
            val horiz = sqrt(dx * dx + dz * dz).coerceAtLeast(0.1f)
            val targetPitch = Math.toDegrees(atan2((targetY - (bot.y + bot.eyeHeight)).toDouble(), horiz.toDouble())).toFloat()

            val turnRate = (180f + (1f - botDifficulty.reactionDelaySec) * 420f) * dt
            bot.yawDeg = approachAngle(bot.yawDeg, targetYaw, turnRate)
            bot.pitchDeg = approachFloat(bot.pitchDeg, targetPitch, turnRate)

            // Strafe, slide, or jump-shot based on difficulty
            bot.aiStrafeTimer -= dt
            if (bot.aiStrafeTimer <= 0f) {
                bot.aiStrafeTimer = 0.7f + rng.nextFloat() * 0.9f
                bot.aiStrafeDir = if (rng.nextFloat() < botDifficulty.strafeChance) {
                    if (rng.nextBoolean()) 1f else -1f
                } else 0f

                if (onGround && bot.slideTimer <= 0f && rng.nextFloat() < botDifficulty.slideChance * 0.45f) {
                    val yawRad = Math.toRadians(bot.yawDeg.toDouble()).toFloat()
                    bot.slideTimer = 0.55f
                    bot.slideDirX = -cos(yawRad) * (if (rng.nextBoolean()) 1f else -1f)
                    bot.slideDirZ = sin(yawRad) * (if (rng.nextBoolean()) 1f else -1f)
                } else if (onGround && rng.nextFloat() < botDifficulty.jumpShotChance * 0.38f) {
                    bot.vy = 5.4f
                }
            }

            // Desired engagement distance by category
            val preferredMin = when (bot.activeWeapon.category) {
                WeaponCategory.MELEE -> 1.8f
                WeaponCategory.SHOTGUN -> 4.5f
                WeaponCategory.AR -> 11f
                WeaponCategory.LMG -> 13f
                WeaponCategory.MARKSMAN -> 15f
                WeaponCategory.SNIPER -> 18f
            }
            val forwardMove = when {
                bestEnemyDist > preferredMin + 4f -> 0.8f
                bestEnemyDist < preferredMin - 2f -> -0.5f
                else -> 0f
            }
            moveBotVector(bot, forwardMove, bot.aiStrafeDir, dt, onGround)

            // Fire if reacted and within weapon envelope
            val effectiveMax = when (bot.activeWeapon.category) {
                WeaponCategory.MELEE -> bot.activeWeapon.maxRange
                WeaponCategory.SHOTGUN -> 22f
                WeaponCategory.AR -> 52f
                WeaponCategory.LMG -> 58f
                WeaponCategory.MARKSMAN -> 68f
                WeaponCategory.SNIPER -> 78f
            }
            if (bot.aiReactionTimer <= 0f && bot.fireCooldown <= 0f && !bot.isReloading && bestEnemyDist <= effectiveMax) {
                if (bot.activeWeapon.isMelee || bot.ammoInMag > 0) {
                    fireBotWeapon(bot, bestEnemy)
                } else {
                    tryStartReload(bot)
                }
            }
        } else {
            bot.aiSightTargetId = -1
            bot.aiReactionTimer = botDifficulty.reactionDelaySec
            val wp = activeMap.waypoints[bot.targetWaypoint.mod(activeMap.waypoints.size)]
            val dx = wp.x - bot.x
            val dz = wp.z - bot.z
            val dist = sqrt(dx * dx + dz * dz)
            if (dist < 1.8f) {
                bot.targetWaypoint = rng.nextInt(activeMap.waypoints.size)
            } else {
                val targetYaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
                bot.yawDeg = approachAngle(bot.yawDeg, targetYaw, 260f * dt)
                bot.pitchDeg = approachFloat(bot.pitchDeg, 0f, 180f * dt)
                moveBotVector(bot, 1.0f, 0f, dt, onGround)
            }
        }

        // Gravity & collision
        bot.vy -= 15.8f * dt
        bot.y += bot.vy * dt
        val nextFloor = activeMap.supportFloorAt(bot.x, bot.z, bot.y)
        if (bot.y <= nextFloor) {
            bot.y = nextFloor
            bot.vy = 0f
        }
        bot.stance = when {
            bot.slideTimer > 0f -> Stance.SLIDING
            (!onGround || bot.vy > 0.1f) && bot.y > nextFloor + 0.25f -> Stance.AIRBORNE
            else -> Stance.STANDING
        }
        bot.eyeHeight += (bot.stance.eyeHeight - bot.eyeHeight) * min(1f, dt * 12f)

        val prevX = bot.x
        val prevZ = bot.z
        val (rx, rz) = activeMap.resolveHorizontal(bot.x + bot.vx * dt, bot.y, bot.z + bot.vz * dt, 0.42f, bot.stance.hitboxHeight)
        bot.x = rx
        bot.z = rz
        if (bestEnemy == null && abs(rx - prevX) + abs(rz - prevZ) < 0.01f) {
            bot.targetWaypoint = rng.nextInt(activeMap.waypoints.size)
        }
        val spd = sqrt(bot.vx * bot.vx + bot.vz * bot.vz)
        if (spd > 0.5f) bot.walkPhase += dt * spd * 1.4f
    }

    private fun moveBotVector(bot: Combatant, forward: Float, strafe: Float, dt: Float, onGround: Boolean) {
        if (bot.slideTimer > 0f) {
            bot.slideTimer = max(0f, bot.slideTimer - dt)
            val spd = 4.0f + 5.8f * (bot.slideTimer / 0.55f)
            bot.vx = bot.slideDirX * spd
            bot.vz = bot.slideDirZ * spd
            return
        }
        val yawRad = Math.toRadians(bot.yawDeg.toDouble()).toFloat()
        val fwdX = sin(yawRad)
        val fwdZ = cos(yawRad)
        val rightX = -cos(yawRad)
        val rightZ = sin(yawRad)
        val baseBotSpeed = when (bot.activeWeapon.category) {
            WeaponCategory.MELEE -> 6.6f
            WeaponCategory.SHOTGUN -> 5.8f
            WeaponCategory.AR -> 5.3f
            WeaponCategory.MARKSMAN -> 5.0f
            WeaponCategory.SNIPER -> 4.8f
            WeaponCategory.LMG -> 4.4f
        }
        val spd = baseBotSpeed * botDifficulty.moveSpeedScale
        val wx = fwdX * forward + rightX * strafe
        val wz = fwdZ * forward + rightZ * strafe
        val len = sqrt(wx * wx + wz * wz).coerceAtLeast(1f)
        val accel = if (onGround) 12f else 4f
        bot.vx += ((wx / len) * spd - bot.vx) * min(1f, dt * accel)
        bot.vz += ((wz / len) * spd - bot.vz) * min(1f, dt * accel)
    }

    private fun fireBotWeapon(bot: Combatant, target: Combatant) {
        val w = bot.activeWeapon
        if (!w.isMelee) bot.ammoInMag--
        val botCadenceScale = if (w.isAutomatic) 1.45f else 1.0f
        bot.fireCooldown = (w.fireIntervalSec * botCadenceScale) / botDifficulty.fireRateScale
        bot.muzzleFlashTimer = if (w.isMelee) 0f else 0.085f
        bot.spawnProtection = 0f

        combatants.getOrNull(localPlayerId)?.let { lp ->
            val dx = bot.x - lp.x
            val dy = bot.y - lp.y
            val dz = bot.z - lp.z
            val dist = sqrt(dx * dx + dy * dy + dz * dz)
            if (dist < 44f) {
                val gain = (1f - dist / 44f) * 0.48f
                audio.playDistantShot(w.category, gain)
            }
        }

        val origin = Vec3(bot.x, bot.y + bot.eyeHeight, bot.z)
        val aimHead = rng.nextFloat() < botDifficulty.headshotChance
        val targetPt = Vec3(
            target.x,
            target.y + if (aimHead) target.stance.hitboxHeight - 0.16f else target.stance.hitboxHeight * 0.58f,
            target.z
        )
        val idealDir = (targetPt - origin).normalized()
        val totalSpread = botDifficulty.aimJitterRad + w.adsSpreadRad.coerceAtLeast(0.0025f)
        val isLongBeam = w.category == WeaponCategory.SNIPER || w.category == WeaponCategory.MARKSMAN || w == WeaponType.STAR_SABER

        for (pellet in 0 until w.pellets) {
            val dir = perturbDirection(idealDir, totalSpread)
            val wallHit = activeMap.raycast(origin, dir, w.maxRange)
            val wallDist = wallHit?.distance ?: w.maxRange
            val playerHit = raycastCombatants(bot, origin, dir, wallDist)
            if (playerHit != null) {
                val (victim, dist, isHead) = playerHit
                val endPt = origin + dir * dist
                spawnTracer(origin + dir * 0.5f, endPt, isLongBeam)
                spawnImpactSparks(endPt, isBlood = true)
                val falloff = computeDamageFalloff(w, dist)
                val autoScale = if (w.isAutomatic) 0.72f else 1.0f
                val dmg = (w.baseDamage * falloff * autoScale * (if (isHead) w.headshotMultiplier else 1f)).toInt().coerceAtLeast(5)
                applyDamage(bot, victim, dmg, w, isHead)
            } else {
                spawnTracer(origin + dir * 0.5f, origin + dir * wallDist, isLongBeam)
            }
        }
        if (!w.isMelee && bot.ammoInMag == 0 && bot.reserveAmmo > 0) tryStartReload(bot)
    }

    private fun checkEnemyInCrosshair(local: Combatant): Boolean {
        if (!local.alive) return false
        val useTpp = settings.cameraPerspective == CameraPerspective.THIRD_PERSON &&
            !(local.activeWeapon.category == WeaponCategory.SNIPER && local.adsBlend > 0.72f)
        val origin = if (useTpp) computeTppCameraPos(local, bobY = 0f) else Vec3(local.x, local.y + local.eyeHeight, local.z)
        val dir = directionFromAngles(local.yawDeg, local.pitchDeg)
        val wallHit = activeMap.raycast(origin, dir, 75f)
        val wallDist = wallHit?.distance ?: 75f
        return raycastCombatants(local, origin, dir, wallDist) != null
    }

    private fun spawnTracer(start: Vec3, end: Vec3, isSniper: Boolean) {
        if (!settings.graphicsQuality.tracersEnabled) return
        if (tracers.size >= 28) tracers.removeAt(0)
        tracers.add(TracerSnapshot(start, end, isSniper, life = 0.16f, maxLife = 0.16f))
    }

    private fun spawnImpactSparks(pos: Vec3, isBlood: Boolean) {
        if (!settings.muzzleParticles) return
        val maxP = settings.graphicsQuality.maxParticles
        val count = if (isBlood) 5 else 4
        for (i in 0 until count) {
            if (particles.size >= maxP) particles.removeAt(0)
            val vx = (rng.nextFloat() - 0.5f) * 4.5f
            val vy = rng.nextFloat() * 3.5f + 0.6f
            val vz = (rng.nextFloat() - 0.5f) * 4.5f
            particles.add(
                ParticleSnapshot(
                    pos = pos,
                    vel = Vec3(vx, vy, vz),
                    colorR = if (isBlood) 0.85f else 1.0f,
                    colorG = if (isBlood) 0.10f else 0.72f,
                    colorB = if (isBlood) 0.10f else 0.25f,
                    size = if (isBlood) 0.11f else 0.08f,
                    life = 0.35f,
                    maxLife = 0.35f
                )
            )
        }
    }

    private fun spawnDustBurst(pos: Vec3) {
        if (!settings.muzzleParticles) return
        val maxP = settings.graphicsQuality.maxParticles
        for (i in 0 until 6) {
            if (particles.size >= maxP) particles.removeAt(0)
            particles.add(
                ParticleSnapshot(
                    pos = pos,
                    vel = Vec3((rng.nextFloat() - 0.5f) * 2.5f, rng.nextFloat() * 1.6f, (rng.nextFloat() - 0.5f) * 2.5f),
                    colorR = 0.72f,
                    colorG = 0.68f,
                    colorB = 0.60f,
                    size = 0.14f,
                    life = 0.42f,
                    maxLife = 0.42f
                )
            )
        }
    }

    private fun spawnSwapBurst(p: Combatant, weapon: WeaponType) {
        if (!settings.muzzleParticles) return
        val maxP = settings.graphicsQuality.maxParticles
        val (gr, gg, gb) = settings.resolveWeaponAppearance(weapon).glowRgb
        val yr = Math.toRadians(p.yawDeg.toDouble()).toFloat()
        val fwd = Vec3(sin(yr), 0f, cos(yr))
        val right = Vec3(-cos(yr), 0f, sin(yr))
        val origin = Vec3(p.x, p.y + p.eyeHeight - 0.24f, p.z) + fwd * 0.65f + right * 0.24f
        val count = if (weapon == WeaponType.STAR_SABER) 10 else 6
        for (i in 0 until count) {
            if (particles.size >= maxP) particles.removeAt(0)
            particles.add(
                ParticleSnapshot(
                    pos = origin + Vec3((rng.nextFloat() - 0.5f) * 0.18f, (rng.nextFloat() - 0.5f) * 0.18f, (rng.nextFloat() - 0.5f) * 0.18f),
                    vel = fwd * (1.2f + rng.nextFloat() * 2.2f) + Vec3((rng.nextFloat() - 0.5f) * 2.0f, rng.nextFloat() * 1.8f + 0.5f, (rng.nextFloat() - 0.5f) * 2.0f),
                    colorR = gr,
                    colorG = gg,
                    colorB = gb,
                    size = if (weapon == WeaponType.STAR_SABER) 0.10f else 0.08f,
                    life = 0.34f,
                    maxLife = 0.34f
                )
            )
        }
    }

    private fun updateEffects(dt: Float) {
        val tIt = tracers.listIterator()
        while (tIt.hasNext()) {
            val t = tIt.next()
            val next = t.life - dt
            if (next <= 0f) tIt.remove()
            else tIt.set(t.copy(life = next))
        }
        val pIt = particles.listIterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            val nl = p.life - dt
            if (nl <= 0f) pIt.remove()
            else {
                pIt.set(
                    p.copy(
                        pos = p.pos + p.vel * dt,
                        vel = Vec3(p.vel.x * 0.94f, p.vel.y - 9.8f * dt, p.vel.z * 0.94f),
                        life = nl
                    )
                )
            }
        }
        val kIt = killEffects.listIterator()
        while (kIt.hasNext()) {
            val k = kIt.next()
            val nl = k.life - dt
            if (nl <= 0f) kIt.remove() else kIt.set(k.copy(life = nl))
        }
    }

    private fun computeTppCameraPos(c: Combatant, bobY: Float): Vec3 {
        val anchor = Vec3(c.x, c.y + c.eyeHeight + bobY * 0.35f + settings.tppHeightOffset, c.z)
        val dir = directionFromAngles(
            c.yawDeg + c.recoilYawOffset,
            (c.pitchDeg + c.recoilPitchOffset).coerceIn(-85f, 85f)
        )
        val yr = Math.toRadians((c.yawDeg + c.recoilYawOffset).toDouble()).toFloat()
        val rightVec = Vec3(-cos(yr), 0f, sin(yr))
        val adsZoomDist = settings.tppDistance * (1f - 0.38f * c.adsBlend)
        val desired = anchor - dir * adsZoomDist + rightVec * settings.tppShoulderOffset
        val delta = desired - anchor
        val dist = delta.length()
        if (dist < 0.05f) return anchor
        val rayDir = delta * (1f / dist)
        val wallHit = activeMap.raycast(anchor, rayDir, dist + 0.18f)
        return if (wallHit != null) {
            anchor + rayDir * max(0.35f, wallHit.distance - 0.22f)
        } else {
            desired
        }
    }

    data class RenderFrame(
        val mapId: GameMapId,
        val cameraPos: Vec3,
        val cameraYawDeg: Float,
        val cameraPitchDeg: Float,
        val cameraRollDeg: Float,
        val fovDeg: Float,
        val cameraPerspective: CameraPerspective,
        val localWeapon: WeaponType,
        val localSkin: WeaponSkin,
        val localAppearance: ResolvedWeaponAppearance,
        val operatorTier: OperatorTier,
        val adsBlend: Float,
        val walkPhase: Float,
        val viewmodelKick: Float,
        val boltPumpProgress: Float,
        val inspectProgress: Float,
        val swapProgress: Float,
        val meleeSwingProgress: Float,
        val muzzleFlashTimer: Float,
        val isReloading: Boolean,
        val isAlive: Boolean,
        val combatants: List<CombatantSnapshot>,
        val tracers: List<TracerSnapshot>,
        val particles: List<ParticleSnapshot>,
        val killEffects: List<KillEffectSnapshot>
    )

    fun captureRenderFrame(): RenderFrame {
        synchronized(lock) {
            val local = combatants.getOrNull(localPlayerId) ?: combatants.firstOrNull()
            if (local == null) {
                return RenderFrame(
                    mapId = activeMap.id,
                    cameraPos = Vec3(0f, 1.7f, 0f),
                    cameraYawDeg = 0f,
                    cameraPitchDeg = 0f,
                    cameraRollDeg = 0f,
                    fovDeg = settings.fovDegrees,
                    cameraPerspective = settings.cameraPerspective,
                    localWeapon = settings.primaryWeapon,
                    localSkin = settings.skinFor(settings.primaryWeapon),
                    localAppearance = settings.resolveWeaponAppearance(settings.primaryWeapon),
                    operatorTier = settings.operatorTier,
                    adsBlend = 0f,
                    walkPhase = 0f,
                    viewmodelKick = 0f,
                    boltPumpProgress = 0f,
                    inspectProgress = 0f,
                    swapProgress = 0f,
                    meleeSwingProgress = 0f,
                    muzzleFlashTimer = 0f,
                    isReloading = false,
                    isAlive = false,
                    combatants = emptyList(),
                    tracers = emptyList(),
                    particles = emptyList(),
                    killEffects = emptyList()
                )
            }
            val isSniperCat = local.activeWeapon.category == WeaponCategory.SNIPER
            val horizSpeed = sqrt(local.vx * local.vx + local.vz * local.vz)
            val speedFovBoost = ((horizSpeed - 5.4f).coerceAtLeast(0f) / 6f) * 4.5f +
                (if (local.stance == Stance.SLIDING) 3.5f else 0f)
            val baseFov = settings.fovDegrees + speedFovBoost * (1f - local.adsBlend)
            val targetFov = local.activeWeapon.adsFovDeg
            val fov = baseFov + (targetFov - baseFov) * local.adsBlend
            val swayYaw = if (local.isAds && isSniperCat) sin(breathPhase) * 0.22f else 0f
            val swayPitch = if (local.isAds && isSniperCat) cos(breathPhase * 0.7f) * 0.18f else 0f
            val bobY = if (local.stance != Stance.SLIDING) sin(local.walkPhase * 2f) * 0.032f * (1f - local.adsBlend * 0.8f) else 0f
            val cycleProg = (local.fireCooldown / local.activeWeapon.fireIntervalSec).coerceIn(0f, 1f)
            val inspProg = if (inspectTimer > 0f && !local.isAds && !local.isReloading) {
                sin((1f - inspectTimer / 2.4f) * PI).toFloat()
            } else 0f
            val swapProg = (local.swapAnimTimer / 0.42f).coerceIn(0f, 1f)
            val swingProg = (local.meleeSwingTimer / 0.36f).coerceIn(0f, 1f)

            val useTpp = settings.cameraPerspective == CameraPerspective.THIRD_PERSON &&
                !(isSniperCat && local.adsBlend > 0.72f)
            val camPos = if (useTpp) {
                computeTppCameraPos(local, bobY)
            } else {
                Vec3(local.x, local.y + local.eyeHeight + bobY, local.z)
            }
            val snaps = combatants.map { c ->
                CombatantSnapshot(
                    id = c.id,
                    name = c.name,
                    team = c.team,
                    isBot = c.isBot,
                    isLocalPlayer = c.isLocalPlayer,
                    x = c.x,
                    y = c.y,
                    z = c.z,
                    yawDeg = c.yawDeg,
                    pitchDeg = c.pitchDeg,
                    stance = c.stance,
                    weapon = c.activeWeapon,
                    hp = c.hp,
                    maxHp = c.maxHp,
                    alive = c.alive,
                    kills = c.kills,
                    deaths = c.deaths,
                    assists = c.assists,
                    headshots = c.headshots,
                    walkPhase = c.walkPhase,
                    muzzleFlashTimer = c.muzzleFlashTimer,
                    isAds = c.isAds,
                    operatorSkin = if (c.isLocalPlayer) settings.operatorSkin else c.operatorSkin
                )
            }
            return RenderFrame(
                mapId = activeMap.id,
                cameraPos = camPos,
                cameraYawDeg = local.yawDeg + local.recoilYawOffset + swayYaw,
                cameraPitchDeg = (local.pitchDeg + local.recoilPitchOffset + swayPitch).coerceIn(-85f, 85f),
                cameraRollDeg = local.cameraRollDeg,
                fovDeg = fov,
                cameraPerspective = settings.cameraPerspective,
                localWeapon = local.activeWeapon,
                localSkin = settings.skinFor(local.activeWeapon),
                localAppearance = settings.resolveWeaponAppearance(local.activeWeapon),
                operatorTier = settings.operatorTier,
                adsBlend = local.adsBlend,
                walkPhase = local.walkPhase,
                viewmodelKick = local.viewmodelKick,
                boltPumpProgress = cycleProg,
                inspectProgress = inspProg,
                swapProgress = swapProg,
                meleeSwingProgress = swingProg,
                muzzleFlashTimer = local.muzzleFlashTimer,
                isReloading = local.isReloading,
                isAlive = local.alive,
                combatants = snaps,
                tracers = tracers.toList(),
                particles = particles.toList(),
                killEffects = killEffects.toList()
            )
        }
    }

    fun captureHudState(): HudState {
        synchronized(lock) {
            val local = combatants.getOrNull(localPlayerId)
            val snaps = combatants.map { c ->
                CombatantSnapshot(
                    id = c.id,
                    name = c.name,
                    team = c.team,
                    isBot = c.isBot,
                    isLocalPlayer = c.isLocalPlayer,
                    x = c.x,
                    y = c.y,
                    z = c.z,
                    yawDeg = c.yawDeg,
                    pitchDeg = c.pitchDeg,
                    stance = c.stance,
                    weapon = c.activeWeapon,
                    hp = c.hp,
                    maxHp = c.maxHp,
                    alive = c.alive,
                    kills = c.kills,
                    deaths = c.deaths,
                    assists = c.assists,
                    headshots = c.headshots,
                    walkPhase = c.walkPhase,
                    muzzleFlashTimer = c.muzzleFlashTimer,
                    isAds = c.isAds,
                    operatorSkin = if (c.isLocalPlayer) settings.operatorSkin else c.operatorSkin
                )
            }
            if (local == null) return HudState()
            val reloadProg = if (local.isReloading) {
                1f - (local.reloadTimer / local.activeWeapon.reloadDurationSec).coerceIn(0f, 1f)
            } else 0f
            val speedNorm = (sqrt(local.vx * local.vx + local.vz * local.vz) / 6.5f).coerceIn(0f, 1f)
            val spreadScale = (1f + speedNorm * 0.85f) * (1f - local.adsBlend * 0.72f) *
                (if (local.stance == Stance.CROUCHING || local.stance == Stance.SLIDING) 0.78f else 1f)

            return HudState(
                hp = local.hp,
                maxHp = local.maxHp,
                weapon = local.activeWeapon,
                primaryWeapon = local.primaryWeapon,
                secondaryWeapon = local.secondaryWeapon,
                ammoInMag = local.ammoInMag,
                reserveAmmo = local.reserveAmmo,
                isReloading = local.isReloading,
                reloadProgress = reloadProg,
                isAds = local.isAds,
                adsBlend = local.adsBlend,
                stance = local.stance,
                isSliding = local.stance == Stance.SLIDING,
                isAlive = local.alive,
                respawnSeconds = local.respawnTimer.coerceAtLeast(0f),
                hitmarkerAlpha = (hitmarkerTimer / 0.28f).coerceIn(0f, 1f),
                hitmarkerIsHeadshot = hitmarkerHeadshot,
                lastHitDamage = lastHitDamage,
                damageFlashAlpha = (damageFlashTimer / 0.36f).coerceIn(0f, 1f),
                crosshairSpread = spreadScale.coerceIn(0.35f, 2.2f),
                enemyUnderCrosshair = enemyUnderCrosshair,
                blueScore = blueScore,
                redScore = redScore,
                scoreLimit = scoreLimit,
                timeRemainingSec = matchTimeRemaining.toInt(),
                matchEnded = matchEnded,
                winningTeam = winningTeam,
                killStreak = local.killStreak,
                killBannerText = killBannerText,
                killBannerAlpha = (killBannerTimer / 1.65f).coerceIn(0f, 1f),
                isInspecting = inspectTimer > 0f,
                weaponSwapProgress = (local.swapAnimTimer / 0.42f).coerceIn(0f, 1f),
                meleeSwingProgress = (local.meleeSwingTimer / 0.36f).coerceIn(0f, 1f),
                cameraPerspective = settings.cameraPerspective,
                mapId = activeMap.id,
                killFeed = killFeed.toList(),
                scoreboard = snaps.sortedByDescending { it.kills * 100 - it.deaths },
                minimapEntities = snaps.filter { it.alive },
                localX = local.x,
                localZ = local.z,
                localYawDeg = local.yawDeg,
                pingMs = currentPingMs,
                activeBotDifficulty = botDifficulty,
                isMultiplayer = matchMode != MatchMode.OFFLINE_BOTS
            )
        }
    }

    // Multiplayer serialization helpers
    fun exportHostSnapshotBytes(): ByteArray {
        synchronized(lock) {
            val sb = StringBuilder(512)
            sb.append("S|").append(blueScore).append('|').append(redScore).append('|')
                .append(matchTimeRemaining.toInt()).append('|').append(if (matchEnded) 1 else 0).append('|')
                .append(winningTeam?.ordinal ?: -1).append('\n')
            for (c in combatants) {
                sb.append(c.id).append(',')
                    .append("%.2f".format(java.util.Locale.US, c.x)).append(',')
                    .append("%.2f".format(java.util.Locale.US, c.y)).append(',')
                    .append("%.2f".format(java.util.Locale.US, c.z)).append(',')
                    .append("%.1f".format(java.util.Locale.US, c.yawDeg)).append(',')
                    .append("%.1f".format(java.util.Locale.US, c.pitchDeg)).append(',')
                    .append(c.stance.ordinal).append(',')
                    .append(c.activeWeapon.ordinal).append(',')
                    .append(c.hp).append(',')
                    .append(if (c.alive) 1 else 0).append(',')
                    .append(c.kills).append(',')
                    .append(c.deaths).append(',')
                    .append(c.headshots).append(',')
                    .append(if (c.muzzleFlashTimer > 0f) 1 else 0)
                    .append('\n')
            }
            return sb.toString().toByteArray(Charsets.UTF_8)
        }
    }

    fun importHostSnapshotBytes(bytes: ByteArray) {
        val text = bytes.toString(Charsets.UTF_8)
        val lines = text.lineSequence().filter { it.isNotBlank() }.toList()
        if (lines.isEmpty()) return
        val header = lines[0].split('|')
        if (header.size < 6 || header[0] != "S") return
        synchronized(lock) {
            blueScore = header[1].toIntOrNull() ?: blueScore
            redScore = header[2].toIntOrNull() ?: redScore
            matchTimeRemaining = (header[3].toIntOrNull() ?: matchTimeRemaining.toInt()).toFloat()
            matchEnded = header[4] == "1"
            val wt = header[5].toIntOrNull() ?: -1
            winningTeam = Team.entries.getOrNull(wt)

            for (i in 1 until lines.size) {
                val p = lines[i].split(',')
                if (p.size < 14) continue
                val id = p[0].toIntOrNull() ?: continue
                val c = combatants.getOrNull(id) ?: continue
                if (!c.isLocalPlayer) {
                    c.x = p[1].toFloatOrNull() ?: c.x
                    c.y = p[2].toFloatOrNull() ?: c.y
                    c.z = p[3].toFloatOrNull() ?: c.z
                    c.yawDeg = p[4].toFloatOrNull() ?: c.yawDeg
                    c.pitchDeg = p[5].toFloatOrNull() ?: c.pitchDeg
                    c.stance = Stance.entries.getOrNull(p[6].toIntOrNull() ?: 0) ?: Stance.STANDING
                    c.activeWeapon = WeaponType.entries.getOrNull(p[7].toIntOrNull() ?: 0) ?: WeaponType.SNIPER
                    if (p[13] == "1") c.muzzleFlashTimer = 0.08f
                } else {
                    val prevHp = c.hp
                    val newHp = p[8].toIntOrNull() ?: c.hp
                    if (newHp < prevHp) damageFlashTimer = 0.35f
                    val wasDead = !c.alive
                    val nowAlive = p[9] == "1"
                    if (wasDead && nowAlive) {
                        c.x = p[1].toFloatOrNull() ?: c.x
                        c.y = p[2].toFloatOrNull() ?: c.y
                        c.z = p[3].toFloatOrNull() ?: c.z
                    }
                }
                c.hp = p[8].toIntOrNull() ?: c.hp
                c.alive = p[9] == "1"
                c.kills = p[10].toIntOrNull() ?: c.kills
                c.deaths = p[11].toIntOrNull() ?: c.deaths
                c.headshots = p[12].toIntOrNull() ?: c.headshots
            }
        }
    }

    fun exportLocalClientPosePacket(): String {
        synchronized(lock) {
            val c = combatants.getOrNull(localPlayerId) ?: return ""
            return "P|$localPlayerId|${"%.2f".format(java.util.Locale.US, c.x)}|" +
                "${"%.2f".format(java.util.Locale.US, c.y)}|" +
                "${"%.2f".format(java.util.Locale.US, c.z)}|" +
                "${"%.1f".format(java.util.Locale.US, c.yawDeg)}|" +
                "${"%.1f".format(java.util.Locale.US, c.pitchDeg)}|" +
                "${c.stance.ordinal}|${c.activeWeapon.ordinal}"
        }
    }

    fun applyRemoteClientPose(parts: List<String>) {
        if (parts.size < 9) return
        val id = parts[1].toIntOrNull() ?: return
        synchronized(lock) {
            val c = combatants.getOrNull(id) ?: return
            if (!c.alive || c.isLocalPlayer || c.isBot) return
            c.x = parts[2].toFloatOrNull() ?: c.x
            c.y = parts[3].toFloatOrNull() ?: c.y
            c.z = parts[4].toFloatOrNull() ?: c.z
            c.yawDeg = parts[5].toFloatOrNull() ?: c.yawDeg
            c.pitchDeg = parts[6].toFloatOrNull() ?: c.pitchDeg
            c.stance = Stance.entries.getOrNull(parts[7].toIntOrNull() ?: 0) ?: Stance.STANDING
            c.activeWeapon = WeaponType.entries.getOrNull(parts[8].toIntOrNull() ?: 0) ?: WeaponType.SNIPER
        }
    }

    fun pushNetworkKillFeed(entry: KillFeedEntry) {
        synchronized(lock) {
            killFeed.add(0, entry)
            if (killFeed.size > 5) killFeed.removeAt(killFeed.lastIndex)
        }
    }

    private fun directionFromAngles(yawDeg: Float, pitchDeg: Float): Vec3 {
        val yr = Math.toRadians(yawDeg.toDouble())
        val pr = Math.toRadians(pitchDeg.toDouble())
        val cp = cos(pr)
        return Vec3(
            (sin(yr) * cp).toFloat(),
            sin(pr).toFloat(),
            (cos(yr) * cp).toFloat()
        ).normalized()
    }

    private fun perturbDirection(dir: Vec3, spreadRad: Float): Vec3 {
        if (spreadRad <= 1e-5f) return dir
        val rx = (rng.nextFloat() - 0.5f) * 2f * spreadRad
        val ry = (rng.nextFloat() - 0.5f) * 2f * spreadRad
        val rz = (rng.nextFloat() - 0.5f) * 2f * spreadRad
        return Vec3(dir.x + rx, dir.y + ry, dir.z + rz).normalized()
    }

    private fun intersectRaySphere(origin: Vec3, dir: Vec3, center: Vec3, radius: Float): Float? {
        val oc = origin - center
        val b = oc.x * dir.x + oc.y * dir.y + oc.z * dir.z
        val c = oc.x * oc.x + oc.y * oc.y + oc.z * oc.z - radius * radius
        val disc = b * b - c
        if (disc < 0f) return null
        val s = sqrt(disc)
        val t1 = -b - s
        if (t1 >= 0f) return t1
        val t2 = -b + s
        return if (t2 >= 0f) t2 else null
    }

    private fun intersectRayAABB(origin: Vec3, dir: Vec3, minB: Vec3, maxB: Vec3): Float? {
        val invX = if (abs(dir.x) > 1e-6f) 1f / dir.x else 1e9f
        val invY = if (abs(dir.y) > 1e-6f) 1f / dir.y else 1e9f
        val invZ = if (abs(dir.z) > 1e-6f) 1f / dir.z else 1e9f
        val t1 = (minB.x - origin.x) * invX
        val t2 = (maxB.x - origin.x) * invX
        val t3 = (minB.y - origin.y) * invY
        val t4 = (maxB.y - origin.y) * invY
        val t5 = (minB.z - origin.z) * invZ
        val t6 = (maxB.z - origin.z) * invZ
        val tmin = max(min(t1, t2), max(min(t3, t4), min(t5, t6)))
        val tmax = min(max(t1, t2), min(max(t3, t4), max(t5, t6)))
        return if (tmax >= max(0f, tmin)) max(0f, tmin) else null
    }

    private fun approachAngle(current: Float, target: Float, maxDelta: Float): Float {
        var diff = ((target - current + 540f) % 360f) - 180f
        if (diff > maxDelta) diff = maxDelta
        if (diff < -maxDelta) diff = -maxDelta
        return current + diff
    }

    private fun approachFloat(current: Float, target: Float, maxDelta: Float): Float {
        val diff = target - current
        return when {
            diff > maxDelta -> current + maxDelta
            diff < -maxDelta -> current - maxDelta
            else -> target
        }
    }
}
