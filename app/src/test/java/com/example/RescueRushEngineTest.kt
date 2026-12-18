package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.audio.RescueAudioEngine
import com.example.game.engine.WingdingEngine
import com.example.game.model.FlightDirection
import com.example.game.model.GamePhase
import com.example.game.model.HeroGender
import com.example.game.model.OutfitTheme
import com.example.game.model.RescueSequenceStep
import com.example.game.model.VictimGender
import com.example.game.model.WingdingEnv
import com.example.game.model.WingdingHudState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RescueRushEngineTest {

  private fun createEngine(): Triple<WingdingEngine, () -> WingdingHudState, RescueAudioEngine> {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = context.getSharedPreferences("test_wingding_prefs", Context.MODE_PRIVATE)
    prefs.edit().clear().apply()
    val audio = RescueAudioEngine().apply { isMuted = true }
    var latest = WingdingHudState()
    val engine = WingdingEngine(prefs, audio) { latest = it }
    latest = engine.getInitialHudState()
    return Triple(engine, { latest }, audio)
  }

  @Test
  fun `character customization and four directional controls steer flight`() {
    val (engine, hud, audio) = createEngine()
    engine.openCharacterSelect()
    assertEquals(GamePhase.CHARACTER_SELECT, hud().phase)

    engine.selectHeroGender(HeroGender.BOY)
    engine.selectOutfitTheme(OutfitTheme.CRIMSON_HERO)
    engine.selectVictimGender(VictimGender.MALE)
    engine.startFlight()

    assertEquals(GamePhase.FLYING, hud().phase)
    assertEquals(HeroGender.BOY, hud().heroGender)
    assertEquals(OutfitTheme.CRIMSON_HERO, hud().outfitTheme)
    assertEquals(VictimGender.MALE, hud().victimGender)
    assertEquals(WingdingEnv.PEACEFUL_NATURE, hud().environment)

    val startSnap = engine.stepAndSnapshot(0.05f)
    engine.setDirectionHeld(FlightDirection.UP, true)
    engine.setDirectionHeld(FlightDirection.LEFT, true)
    var movedSnap = startSnap
    repeat(15) { movedSnap = engine.stepAndSnapshot(0.05f) }
    engine.setDirectionHeld(FlightDirection.UP, false)
    engine.setDirectionHeld(FlightDirection.LEFT, false)

    assertTrue("Up arrow should climb", movedSnap.playerY > startSnap.playerY + 0.5f)
    assertTrue("Left arrow should steer left", movedSnap.playerX < startSnap.playerX - 0.5f)
    assertTrue("Player should fly forward", movedSnap.playerZ < -10f)

    engine.setDirectionHeld(FlightDirection.DOWN, true)
    engine.setDirectionHeld(FlightDirection.RIGHT, true)
    var downRightSnap = movedSnap
    repeat(20) { downRightSnap = engine.stepAndSnapshot(0.05f) }
    engine.setDirectionHeld(FlightDirection.DOWN, false)
    engine.setDirectionHeld(FlightDirection.RIGHT, false)

    assertTrue("Down arrow should descend", downRightSnap.playerY < movedSnap.playerY)
    assertTrue("Right arrow should steer right", downRightSnap.playerX > movedSnap.playerX)
    audio.release()
  }

  @Test
  fun `collects first aid kit in backpack and completes full 3 environment journey to hospital`() {
    val (engine, hud, audio) = createEngine()
    engine.selectHeroGender(HeroGender.GIRL)
    engine.selectVictimGender(VictimGender.FEMALE)
    engine.startFlight()

    var sawPeaceful = false
    var sawRain = false
    var sawWindStorm = false
    var sawAccidentRescue = false
    var sawWingFold = false
    var sawHospitalApproach = false

    // Steer gently toward the first First-Aid Kit at (-2.4, 4.8, -95) and Energy Orbs along the way
    for (step in 1..1500) {
      val s = engine.stepAndSnapshot(0.05f)
      val h = hud()

      if (h.phase == GamePhase.FLYING) {
        when (h.environment) {
          WingdingEnv.PEACEFUL_NATURE -> sawPeaceful = true
          WingdingEnv.HEAVY_RAIN -> sawRain = true
          WingdingEnv.WIND_STORM -> sawWindStorm = true
          else -> {}
        }
        // Gentle autopilot toward first kit, then keep centered above obstacles
        if (s.playerZ > -100f && s.firstAidKitsInBag == 0) {
          engine.setDirectionHeld(FlightDirection.LEFT, s.playerX > -2.2f)
          engine.setDirectionHeld(FlightDirection.RIGHT, s.playerX < -2.6f)
          engine.setDirectionHeld(FlightDirection.UP, s.playerY < 4.7f)
          engine.setDirectionHeld(FlightDirection.DOWN, s.playerY > 5.1f)
        } else {
          engine.setDirectionHeld(FlightDirection.LEFT, s.playerX > 0.3f)
          engine.setDirectionHeld(FlightDirection.RIGHT, s.playerX < -0.3f)
          engine.setDirectionHeld(FlightDirection.UP, s.playerY < 8.0f)
          engine.setDirectionHeld(FlightDirection.DOWN, s.playerY > 8.6f)
        }
      } else if (h.phase == GamePhase.ACCIDENT_RESCUE) {
        engine.setDirectionHeld(FlightDirection.LEFT, false)
        engine.setDirectionHeld(FlightDirection.RIGHT, false)
        engine.setDirectionHeld(FlightDirection.UP, false)
        engine.setDirectionHeld(FlightDirection.DOWN, false)
        sawAccidentRescue = true
        if (h.rescueStep == RescueSequenceStep.LANDING_FOLD_WINGS && s.wingFoldAmount > 0.5f) {
          sawWingFold = true
        }
        if (h.awaitFirstAidConfirm) {
          engine.applyFirstAidKit()
        }
      } else if (h.phase == GamePhase.HOSPITAL_APPROACH) {
        sawHospitalApproach = true
      } else if (h.phase == GamePhase.GAME_COMPLETED) {
        break
      }
    }

    assertTrue("Must experience Peaceful Nature", sawPeaceful)
    assertTrue("Must experience Heavy Rain", sawRain)
    assertTrue("Must experience Strong Wind & Storm", sawWindStorm)
    assertTrue("Must reach Accident Rescue sequence", sawAccidentRescue)
    assertTrue("Wings must gradually fold on landing", sawWingFold)
    assertTrue("Must fly to City Hospital finale", sawHospitalApproach)
    assertEquals(GamePhase.GAME_COMPLETED, hud().phase)
    assertTrue("Score should reflect journey and rescue", hud().currentScore > 500)
    audio.release()
  }

  @Test
  fun `pause resume and obstacle collision damage work properly`() {
    val (engine, hud, audio) = createEngine()
    engine.startFlight()
    assertEquals(GamePhase.FLYING, hud().phase)

    engine.pauseGame()
    assertEquals(GamePhase.PAUSED, hud().phase)
    val pausedSnap = engine.stepAndSnapshot(0.05f)
    val zPaused = pausedSnap.playerZ
    val pausedSnap2 = engine.stepAndSnapshot(0.05f)
    assertEquals("Player must not advance while paused", zPaused, pausedSnap2.playerZ, 0.001f)

    engine.resumeGame()
    assertEquals(GamePhase.FLYING, hud().phase)

    // Steer into first Mountain Spire at (-4.2, y<=4.5, -130) to verify collision health loss
    for (i in 1..250) {
      val s = engine.stepAndSnapshot(0.05f)
      engine.setDirectionHeld(FlightDirection.LEFT, s.playerX > -4.0f)
      engine.setDirectionHeld(FlightDirection.RIGHT, s.playerX < -4.4f)
      engine.setDirectionHeld(FlightDirection.DOWN, s.playerY > 3.2f)
      engine.setDirectionHeld(FlightDirection.UP, false)
      if (hud().health < 100) break
    }
    assertTrue("Obstacle collision must reduce health", hud().health < 100)
    audio.release()
  }
}
