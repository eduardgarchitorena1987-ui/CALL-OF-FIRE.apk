package com.example

import com.example.audio.TacticalAudioEngine
import com.example.engine.GameEngine
import com.example.map.SanitariumMap
import com.example.model.BotDifficulty
import com.example.model.CameraPerspective
import com.example.model.GameSettings
import com.example.model.Stance
import com.example.model.Team
import com.example.model.Vec3
import com.example.model.WeaponType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun sanitarium_ramps_and_raycast_work() {
        val wallHit = SanitariumMap.raycast(Vec3(0f, 1.5f, 0f), Vec3(0f, 0f, -1f), 50f)
        assertNotNull(wallHit)
        val rampY = SanitariumMap.supportFloorAt(-17f, -2.25f, 2.0f)
        assertTrue(rampY > 0.5f && rampY < 3.4f)
    }

    @Test
    fun offline_5v5_spawns_10_and_supports_weapons_slide_jump_crouch() {
        val engine = GameEngine(TacticalAudioEngine())
        engine.startOfflineMatch(BotDifficulty.IMPOSSIBLE, WeaponType.SNIPER, Team.BLUE, 40)

        val hud0 = engine.captureHudState()
        assertEquals(10, hud0.scoreboard.size)
        assertEquals(5, hud0.scoreboard.count { it.team == Team.BLUE })
        assertEquals(5, hud0.scoreboard.count { it.team == Team.RED })
        assertEquals(WeaponType.SNIPER, hud0.weapon)
        assertEquals(5, hud0.ammoInMag)

        // Fire sniper consumes 1 round
        engine.setFireHeld(true)
        engine.step(0.016f)
        engine.setFireHeld(false)
        assertEquals(4, engine.captureHudState().ammoInMag)

        // Swap to shotgun
        engine.requestSwapWeapon()
        engine.step(0.016f)
        assertEquals(WeaponType.SHOTGUN, engine.captureHudState().weapon)

        // Crouch toggle
        engine.requestCrouchToggle()
        engine.step(0.016f)
        assertEquals(Stance.CROUCHING, engine.captureHudState().stance)

        // Slide while moving forward
        engine.setJoystick(0f, 1f)
        engine.requestSlide()
        engine.step(0.033f)
        assertTrue(engine.captureHudState().isSliding)

        // Jump cancels slide into airborne
        engine.requestJump()
        engine.step(0.04f)
        engine.step(0.04f)
        assertEquals(Stance.AIRBORNE, engine.captureHudState().stance)

        // Inspect weapon triggers active inspection state
        engine.requestInspectWeapon()
        engine.step(0.016f)
        assertTrue(engine.captureHudState().isInspecting)
    }

    @Test
    fun weapon_skins_and_165fps_settings_work() {
        assertEquals(3, com.example.model.WeaponSkin.forWeapon(WeaponType.SNIPER).size)
        assertEquals(4, com.example.model.WeaponSkin.forWeapon(WeaponType.SHOTGUN).size)
        assertEquals(
            com.example.model.WeaponSkin.SHOTGUN_GLORIOUS_BLAZE,
            com.example.model.WeaponSkin.defaultFor(WeaponType.SHOTGUN)
        )

        val settings = GameSettings(
            targetFps = 165,
            viewmodelFovDegrees = 88f,
            sniperSkin = com.example.model.WeaponSkin.SNIPER_ABYSSAL_FROST,
            shotgunSkin = com.example.model.WeaponSkin.SHOTGUN_TOXIC_VENOM
        )
        assertEquals(165, settings.targetFps)
        assertEquals(88f, settings.viewmodelFovDegrees, 0.01f)
        assertEquals(com.example.model.WeaponSkin.SNIPER_ABYSSAL_FROST, settings.skinFor(WeaponType.SNIPER))
        assertEquals(com.example.model.WeaponSkin.SHOTGUN_TOXIC_VENOM, settings.skinFor(WeaponType.SHOTGUN))
    }

    @Test
    fun centered_sniper_and_shotgun_shots_damage_enemies() {
        val engine = GameEngine(TacticalAudioEngine())
        engine.startOfflineMatch(
            difficulty = BotDifficulty.EASY,
            playerWeapon = WeaponType.SNIPER,
            playerTeam = Team.BLUE,
            targetScore = 40,
            mapId = com.example.model.GameMapId.SANITARIUM
        )

        val enemyId = engine.captureHudState().scoreboard.first { it.team == Team.RED }.id
        // Place local player in open courtyard facing +Z, enemy directly in front at 8m
        engine.setCombatantPoseForTest(0, 0f, 0.05f, 4f, yawDeg = 0f, pitchDeg = 0f)
        engine.setCombatantPoseForTest(enemyId, 0f, 0.05f, 12f, yawDeg = 180f, pitchDeg = 0f)
        engine.setAds(true)
        engine.step(0.02f)

        // Fire ADS sniper straight at chest/head
        engine.setFireHeld(true)
        engine.step(0.02f)
        engine.setFireHeld(false)

        val afterSniper = engine.captureHudState()
        assertTrue("Sniper shot should register hitmarker", afterSniper.hitmarkerAlpha > 0f)
        assertTrue("Sniper shot should deal real damage", afterSniper.lastHitDamage >= 100)
        assertTrue("Blue team should score sniper elimination", afterSniper.blueScore >= 1)

        // Swap to Shotgun and test close-range spread damage on another enemy
        val enemy2Id = engine.captureHudState().scoreboard.first { it.team == Team.RED && it.id != enemyId }.id
        engine.requestSwapWeapon()
        engine.setAds(false)
        engine.step(0.02f)
        engine.step(0.28f) // clear swap cooldown

        engine.setCombatantPoseForTest(0, 0f, 0.05f, 4f, yawDeg = 0f, pitchDeg = 0f)
        engine.setCombatantPoseForTest(enemy2Id, 0f, 0.05f, 9f, yawDeg = 180f, pitchDeg = 0f)
        engine.setFireHeld(true)
        engine.step(0.02f)
        engine.setFireHeld(false)

        val afterShotgun = engine.captureHudState()
        assertTrue("Shotgun close shot should register hitmarker", afterShotgun.hitmarkerAlpha > 0f)
        assertTrue("Shotgun pellets should deal damage", afterShotgun.lastHitDamage > 0)
    }

    @Test
    fun third_person_perspective_offsets_camera_behind_and_over_shoulder() {
        val engine = GameEngine(TacticalAudioEngine())
        engine.startOfflineMatch(BotDifficulty.NORMAL, WeaponType.SHOTGUN, Team.BLUE, 40)
        engine.setCombatantPoseForTest(0, 0f, 0.05f, 6f, yawDeg = 0f, pitchDeg = 0f)

        engine.settings = GameSettings(cameraPerspective = CameraPerspective.FIRST_PERSON)
        val fppFrame = engine.captureRenderFrame()

        engine.settings = GameSettings(
            cameraPerspective = CameraPerspective.THIRD_PERSON,
            tppDistance = 3.0f,
            tppShoulderOffset = 0.6f,
            tppHeightOffset = 0.3f
        )
        val tppFrame = engine.captureRenderFrame()

        assertEquals(CameraPerspective.THIRD_PERSON, tppFrame.cameraPerspective)
        // Looking +Z, behind is -Z, right shoulder is -X (since forward=(0,0,1), right=(-1,0,0))
        assertTrue("TPP camera should sit behind player", tppFrame.cameraPos.z < fppFrame.cameraPos.z - 1.5f)
        assertTrue("TPP camera should elevate by tppHeightOffset", tppFrame.cameraPos.y > fppFrame.cameraPos.y + 0.1f)
        assertTrue("TPP camera should shift over right shoulder", tppFrame.cameraPos.x < fppFrame.cameraPos.x - 0.3f)
    }

    @Test
    fun all_five_maps_and_24_mythic_operators_work_in_engine() {
        val maps = com.example.model.GameMapId.entries
        assertEquals(5, maps.size)
        assertEquals(26, com.example.model.OperatorSkin.entries.size)
        assertTrue(com.example.model.OperatorSkin.entries.all { it.title.startsWith("Mythic:") })

        val engine = GameEngine(TacticalAudioEngine())
        engine.settings = GameSettings(
            playerName = "VALKYRIE-99",
            operatorSkin = com.example.model.OperatorSkin.SIREN_VALKYRIE
        )

        for (mapId in maps) {
            val mapDef = com.example.map.TacticalMaps.get(mapId)
            assertTrue("${mapId.name} needs >=5 blue spawns", mapDef.blueSpawns.size >= 5)
            assertTrue("${mapId.name} needs >=5 red spawns", mapDef.redSpawns.size >= 5)
            assertTrue("${mapId.name} needs waypoints", mapDef.waypoints.isNotEmpty())
            (mapDef.blueSpawns + mapDef.redSpawns).forEach { sp ->
                val resolved = mapDef.resolveHorizontal(sp.x, sp.y, sp.z, 0.42f, 1.82f)
                assertTrue(
                    "${mapId.name} spawn ($sp) overlaps cover",
                    kotlin.math.abs(resolved.first - sp.x) < 0.05f && kotlin.math.abs(resolved.second - sp.z) < 0.05f
                )
            }

            engine.startOfflineMatch(
                difficulty = BotDifficulty.NORMAL,
                playerWeapon = WeaponType.M4,
                playerTeam = Team.BLUE,
                targetScore = 40,
                mapId = mapId,
                secondaryWeapon = WeaponType.LOCUS
            )

            val hud = engine.captureHudState()
            val frame = engine.captureRenderFrame()
            assertEquals(mapId, hud.mapId)
            assertEquals(mapId, frame.mapId)
            assertEquals(10, hud.scoreboard.size)

            val localSnap = frame.combatants.first { it.isLocalPlayer }
            assertEquals("VALKYRIE-99", localSnap.name)
            assertEquals(com.example.model.OperatorSkin.SIREN_VALKYRIE, localSnap.operatorSkin)
        }
    }

    @Test
    fun thirty_codm_weapons_mythic_skins_and_auto_fire_work() {
        assertEquals(32, WeaponType.entries.size)
        assertEquals(7, WeaponType.byCategory(com.example.model.WeaponCategory.AR).size)
        assertEquals(5, WeaponType.byCategory(com.example.model.WeaponCategory.SHOTGUN).size)
        assertEquals(6, WeaponType.byCategory(com.example.model.WeaponCategory.SNIPER).size)
        assertEquals(6, WeaponType.byCategory(com.example.model.WeaponCategory.LMG).size)
        assertEquals(6, WeaponType.byCategory(com.example.model.WeaponCategory.MARKSMAN).size)
        assertEquals(2, WeaponType.byCategory(com.example.model.WeaponCategory.MELEE).size)
        assertTrue(WeaponType.entries.all { it.mythicName.isNotBlank() })

        val mythicSettings = GameSettings(
            primaryWeapon = WeaponType.AK117,
            secondaryWeapon = WeaponType.MG42,
            weaponFinishTier = com.example.model.WeaponFinishTier.MYTHIC
        )
        val akApp = mythicSettings.resolveWeaponAppearance(WeaponType.AK117)
        assertEquals("Grim Ending", akApp.skinName)
        assertTrue(akApp.hasMythicCore)

        val engine = GameEngine(TacticalAudioEngine())
        engine.settings = mythicSettings
        engine.startOfflineMatch(
            difficulty = BotDifficulty.NORMAL,
            playerWeapon = WeaponType.AK117,
            playerTeam = Team.BLUE,
            targetScore = 40,
            mapId = com.example.model.GameMapId.CROSSFIRE,
            secondaryWeapon = WeaponType.MG42
        )

        // Hold fire on automatic AR and verify sustained rounds fire cleanly
        engine.setFireHeld(true)
        repeat(15) { engine.step(0.02f) }
        engine.setFireHeld(false)
        val afterBurst = engine.captureHudState()
        assertEquals(WeaponType.AK117, afterBurst.primaryWeapon)
        assertEquals(WeaponType.MG42, afterBurst.secondaryWeapon)
        assertTrue("Automatic AR should fire multiple rounds", afterBurst.ammoInMag <= 27)

        // Swap to custom secondary LMG
        engine.requestSwapWeapon()
        engine.step(0.02f)
        assertEquals(WeaponType.MG42, engine.captureHudState().weapon)
        assertEquals(125, engine.captureHudState().ammoInMag)
    }

    @Test
    fun karambit_and_star_saber_melee_and_swap_effects_work() {
        val karambitSettings = GameSettings(
            primaryWeapon = WeaponType.KARAMBIT,
            secondaryWeapon = WeaponType.STAR_SABER,
            karambitSkin = com.example.model.WeaponSkin.KARAMBIT_TITANIUM_FADE,
            saberSkin = com.example.model.WeaponSkin.SABER_SITH_CRIMSON
        )
        assertEquals("Titanium Fade", karambitSettings.resolveWeaponAppearance(WeaponType.KARAMBIT).skinName)
        assertEquals("Sith Crimson", karambitSettings.resolveWeaponAppearance(WeaponType.STAR_SABER).skinName)
        assertTrue(WeaponType.KARAMBIT.isMelee)
        assertTrue(WeaponType.STAR_SABER.isMelee)

        val engine = GameEngine(TacticalAudioEngine())
        engine.settings = karambitSettings
        engine.startOfflineMatch(
            difficulty = BotDifficulty.EASY,
            playerWeapon = WeaponType.M4,
            playerTeam = Team.BLUE,
            targetScore = 40,
            mapId = com.example.model.GameMapId.SHIPMENT,
            secondaryWeapon = WeaponType.STAR_SABER
        )

        // Spend some primary M4 ammo
        engine.setFireHeld(true)
        repeat(5) { engine.step(0.02f) }
        engine.setFireHeld(false)
        val m4AmmoAfterShot = engine.captureHudState().ammoInMag
        assertTrue("M4 should consume rounds", m4AmmoAfterShot < WeaponType.M4.magSize)

        // Swap to Star Saber -> triggers swap effects and burst particles
        engine.requestSwapWeapon()
        engine.step(0.02f)
        val swapHud = engine.captureHudState()
        val swapFrame = engine.captureRenderFrame()
        assertEquals(WeaponType.STAR_SABER, swapHud.weapon)
        assertTrue("Swap animation progress should activate", swapHud.weaponSwapProgress > 0.5f)
        assertTrue("Swap should spawn particle effects", swapFrame.particles.isNotEmpty())

        // Advance simulated time (each step is clamped to <=0.05s) to clear swap cooldown
        repeat(10) { engine.step(0.03f) }
        val enemyId = engine.captureHudState().scoreboard.first { it.team == Team.RED }.id
        engine.setCombatantPoseForTest(0, 0f, 0.05f, -12f, yawDeg = 0f, pitchDeg = 0f)
        engine.setCombatantPoseForTest(enemyId, 0f, 0.05f, -9.8f, yawDeg = 180f, pitchDeg = 0f)
        engine.setFireHeld(true)
        engine.step(0.02f)
        engine.setFireHeld(false)

        val afterSlash = engine.captureHudState()
        assertTrue("Star Saber slash should animate swing", afterSlash.meleeSwingProgress > 0.3f)
        assertTrue("Star Saber slash should score lethal melee hit", afterSlash.lastHitDamage >= 100)
        assertTrue("Star Saber kill should add team score", afterSlash.blueScore >= 1)

        // Swap back to M4 and verify M4 ammo was preserved cleanly!
        engine.requestSwapWeapon()
        engine.step(0.02f)
        val backToM4 = engine.captureHudState()
        assertEquals(WeaponType.M4, backToM4.weapon)
        assertEquals(m4AmmoAfterShot, backToM4.ammoInMag)

        // Also test Karambit equipped in primary slot
        engine.startOfflineMatch(
            difficulty = BotDifficulty.EASY,
            playerWeapon = WeaponType.KARAMBIT,
            playerTeam = Team.BLUE,
            targetScore = 40,
            mapId = com.example.model.GameMapId.SHIPMENT,
            secondaryWeapon = WeaponType.STAR_SABER
        )
        val karambitEnemyId = engine.captureHudState().scoreboard.first { it.team == Team.RED }.id
        engine.setCombatantPoseForTest(0, 0f, 0.05f, -12f, yawDeg = 0f, pitchDeg = 0f)
        engine.setCombatantPoseForTest(karambitEnemyId, 0f, 0.05f, -10.0f, yawDeg = 180f, pitchDeg = 0f)
        engine.setFireHeld(true)
        engine.step(0.02f)
        engine.setFireHeld(false)
        val afterKarambit = engine.captureHudState()
        assertEquals(WeaponType.KARAMBIT, afterKarambit.weapon)
        assertTrue("Karambit slash should animate swing", afterKarambit.meleeSwingProgress > 0.3f)
        assertTrue("Karambit should deal melee damage", afterKarambit.lastHitDamage >= 80)
    }

    @Test
    fun full_gameplay_loop_runs_cleanly_across_all_maps() {
        val engine = GameEngine(TacticalAudioEngine())
        for (mapId in com.example.model.GameMapId.entries) {
            engine.settings = GameSettings(
                cameraPerspective = if (mapId.ordinal % 2 == 0) CameraPerspective.FIRST_PERSON else CameraPerspective.THIRD_PERSON,
                selectedMap = mapId
            )
            engine.startOfflineMatch(
                difficulty = BotDifficulty.HARD,
                playerWeapon = WeaponType.SNIPER,
                playerTeam = Team.BLUE,
                targetScore = 40,
                mapId = mapId
            )
            for (tick in 0 until 240) {
                engine.setJoystick(if (tick % 60 < 30) 0.3f else -0.3f, 1f)
                engine.addLookDelta(0.5f, if (tick % 40 < 20) 0.1f else -0.1f)
                engine.setAds(tick % 50 in 10..25)
                engine.setFireHeld(tick % 25 == 12)
                if (tick == 70) engine.requestSlide()
                if (tick == 110) engine.requestReload()
                if (tick == 150) engine.requestSwapWeapon()
                if (tick == 190) engine.requestJump()
                engine.step(0.016f)
                val hud = engine.captureHudState()
                val frame = engine.captureRenderFrame()
                assertEquals(10, hud.scoreboard.size)
                assertEquals(10, frame.combatants.size)
            }
        }
    }
}
