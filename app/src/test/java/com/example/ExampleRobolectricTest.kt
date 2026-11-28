package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.TacticalAudioEngine
import com.example.engine.GameEngine
import com.example.map.SanitariumMap
import com.example.model.BotDifficulty
import com.example.model.Stance
import com.example.model.Team
import com.example.model.Vec3
import com.example.model.WeaponType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name is Call of Fire`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Call of Fire", appName)
    }

    @Test
    fun `sanitarium map ramps and raycast work`() {
        val wallHit = SanitariumMap.raycast(Vec3(0f, 1.5f, 0f), Vec3(0f, 0f, -1f), 50f)
        assertNotNull(wallHit)
        val rampY = SanitariumMap.supportFloorAt(-17f, -2.25f, 2.0f)
        assertTrue(rampY > 0.5f && rampY < 3.4f)
    }

    @Test
    fun `offline 5v5 spawns 10 combatants and handles slide jump crouch and weapon swap`() {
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

        // Slide while moving forward
        engine.setJoystick(0f, 1f)
        engine.requestSlide()
        engine.step(0.033f)
        assertTrue(engine.captureHudState().isSliding)

        // Jump cancels slide into airborne
        engine.requestJump()
        engine.step(0.08f)
        assertEquals(Stance.AIRBORNE, engine.captureHudState().stance)
    }
}
