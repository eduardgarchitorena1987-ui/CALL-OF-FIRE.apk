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
        engine.startOfflineMatch(BotDifficulty.EASY, WeaponType.SNIPER, Team.BLUE, 40)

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
}
