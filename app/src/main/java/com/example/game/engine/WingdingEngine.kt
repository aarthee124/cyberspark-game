package com.example.game.engine

import android.content.SharedPreferences
import com.example.game.audio.RescueAudioEngine
import com.example.game.gl.WorldRenderer
import com.example.game.model.FlightDirection
import com.example.game.model.GamePhase
import com.example.game.model.HeroGender
import com.example.game.model.OutfitTheme
import com.example.game.model.RescueSequenceStep
import com.example.game.model.SkyCollectible
import com.example.game.model.SkyCollectibleType
import com.example.game.model.SkyObstacle
import com.example.game.model.SkyObstacleType
import com.example.game.model.VictimGender
import com.example.game.model.WingdingEnv
import com.example.game.model.WingdingHudState
import java.util.EnumSet
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Core game simulation engine for WINGDING (~40 seconds playable adventure):
 * - Character selection (Girl/Boy + Outfit) & Victim gender choice
 * - Strict 4-direction flight controls (Up/Down/Left/Right via Keyboard & On-screen Buttons)
 * - Smooth transition across Peaceful Nature, Heavy Rain, Strong Wind & Storm
 * - Wind resistance, energy management, obstacle collisions, First-Aid Kit bag storage
 * - Accident rescue (descent, landing, gradual wing folding, approach, First-Aid, re-takeoff)
 * - Hospital arrival with ambulance siren & emergency staff
 */
class WingdingEngine(
  private val prefs: SharedPreferences?,
  private val audioEngine: RescueAudioEngine,
  private val onHudUpdated: (WingdingHudState) -> Unit,
) {
  companion object {
    private const val KEY_BEST_SCORE = "wingding_best_score"
    private const val MIN_X = -7.6f
    private const val MAX_X = 7.6f
    private const val MIN_Y = 1.4f
    private const val MAX_Y = 10.5f
    private const val ACCIDENT_TRIGGER_Z = -828f
    private const val HOSPITAL_LANDING_Z = -986f
    private const val TOTAL_DURATION_SEC = 40f
  }

  class RenderSnapshot(
    val phase: GamePhase,
    val heroGender: HeroGender,
    val outfitTheme: OutfitTheme,
    val victimGender: VictimGender,
    val playerX: Float,
    val playerY: Float,
    val playerZ: Float,
    val wingPhase: Float,
    val wingFoldAmount: Float,
    val walkPhase: Float,
    val timeSec: Float,
    val flightSpeed: Float,
    val turnBankDeg: Float,
    val turbulence: Float,
    val rainIntensity: Float,
    val windStrength: Float,
    val wetness: Float,
    val lightningFlash: Float,
    val peacefulBlend: Float,
    val stormBlend: Float,
    val firstAidKitsInBag: Int,
    val victimAssisted: Boolean,
    val rescueStep: RescueSequenceStep?,
    val isLandedWalking: Boolean,
    val facingAngleDeg: Float,
    val collectibles: List<SkyCollectible>,
    val obstacles: List<SkyObstacle>,
  ) {
    fun computeCameraPose(): FloatArray {
      return when (phase) {
        GamePhase.START_SCREEN,
        GamePhase.CHARACTER_SELECT -> {
          val orbit = timeSec * 0.42f
          val camX = playerX + sin(orbit) * 2.5f
          val camZ = playerZ - 3.9f
          val camY = playerY + 1.55f
          floatArrayOf(camX, camY, camZ, playerX, playerY + 0.95f, playerZ)
        }
        GamePhase.ACCIDENT_RESCUE -> {
          val camX = playerX + 2.8f
          val camY = playerY + 2.2f
          val camZ = playerZ + 5.6f
          floatArrayOf(camX, camY, camZ, 0f, 0.85f, WorldRenderer.ACCIDENT_Z)
        }
        GamePhase.HOSPITAL_APPROACH,
        GamePhase.GAME_COMPLETED -> {
          val camX = playerX * 0.4f + 2.6f
          val camY = playerY + 2.9f
          val camZ = playerZ + 9.2f
          floatArrayOf(camX, camY, camZ, 0.8f, 2.2f, WorldRenderer.HOSPITAL_Z + 4f)
        }
        else -> {
          val shakeX = sin(timeSec * 19f) * turbulence * 0.08f
          val shakeY = cos(timeSec * 16f) * turbulence * 0.06f
          val camX = playerX * 0.68f + shakeX
          val camY = (playerY + 2.15f).coerceAtLeast(2.6f) + shakeY
          val camZ = playerZ + 7.2f
          floatArrayOf(camX, camY, camZ, playerX * 0.85f, playerY + 0.75f, playerZ - 14f)
        }
      }
    }
  }

  private val lock = Any()

  private var phase: GamePhase = GamePhase.START_SCREEN
  private var heroGender: HeroGender = HeroGender.GIRL
  private var outfitTheme: OutfitTheme = OutfitTheme.SKY_ADVENTURER
  private var victimGender: VictimGender = VictimGender.FEMALE
  private var isMuted: Boolean = false
  private var bestScore: Int = prefs?.getInt(KEY_BEST_SCORE, 0) ?: 0

  private var playerX = 0f
  private var playerY = 4.6f
  private var playerZ = 0f
  private var velX = 0f
  private var velY = 0f
  private var flightSpeed = 24.5f
  private var turnBankDeg = 0f

  private var wingPhase = 0f
  private var lastFlapIndex = 0
  private var wingFoldAmount = 0f
  private var walkPhase = 0f
  private var lastFootstepIndex = 0
  private var facingAngleDeg = 180f

  private var timeSec = 0f
  private var elapsedSec = 0f
  private var hudEmitTimer = 0f

  private var health = 100
  private var energyFloat = 100f
  private var firstAidKitsInBag = 0
  private var energyPointsCollected = 0
  private var currentScore = 0
  private var invulnTimer = 0f

  private var rainIntensity = 0f
  private var windStrength = 0f
  private var windResistanceX = 0f
  private var wetness = 0f
  private var turbulence = 0f
  private var lightningFlash = 0f
  private var nextLightningTimer = 2.6f
  private var statusAlert = ""
  private var statusAlertTimer = 0f
  private var failureReason = ""

  private var rescueStep = RescueSequenceStep.SPOTTING_VICTIM
  private var rescueStepTimer = 0f
  private var awaitFirstAidConfirm = false
  private var victimAssisted = false

  private val heldDirections: EnumSet<FlightDirection> = EnumSet.noneOf(FlightDirection::class.java)
  private val collectibles = ArrayList<SkyCollectible>(32)
  private val obstacles = ArrayList<SkyObstacle>(32)

  init {
    resetCourseData()
    audioEngine.startAmbientLoop()
  }

  fun getInitialHudState(): WingdingHudState = synchronized(lock) { buildHudLocked() }

  fun openCharacterSelect() {
    synchronized(lock) {
      phase = GamePhase.CHARACTER_SELECT
      playerX = 0f
      playerY = 1.6f
      playerZ = 0f
      wingFoldAmount = 0.08f
      facingAngleDeg = 180f
      emitHudLocked()
    }
  }

  fun returnHome() {
    synchronized(lock) {
      phase = GamePhase.START_SCREEN
      heldDirections.clear()
      playerX = 0f
      playerY = 2.2f
      playerZ = 0f
      wingFoldAmount = 0f
      audioEngine.setAmbientLevels(0f, 0f, 0f, 0f)
      emitHudLocked()
    }
  }

  fun selectHeroGender(gender: HeroGender) {
    synchronized(lock) {
      heroGender = gender
      emitHudLocked()
    }
  }

  fun selectOutfitTheme(theme: OutfitTheme) {
    synchronized(lock) {
      outfitTheme = theme
      emitHudLocked()
    }
  }

  fun selectVictimGender(gender: VictimGender) {
    synchronized(lock) {
      victimGender = gender
      emitHudLocked()
    }
  }

  fun startFlight() {
    synchronized(lock) {
      resetCourseData()
      phase = GamePhase.FLYING
      heldDirections.clear()
      playerX = 0f
      playerY = 4.6f
      playerZ = 0f
      velX = 0f
      velY = 0f
      flightSpeed = 24.5f
      turnBankDeg = 0f
      wingPhase = 0f
      wingFoldAmount = 0f
      walkPhase = 0f
      facingAngleDeg = 180f
      elapsedSec = 0f
      health = 100
      energyFloat = 100f
      firstAidKitsInBag = 0
      energyPointsCollected = 0
      currentScore = 0
      invulnTimer = 0f
      rainIntensity = 0f
      windStrength = 0f
      windResistanceX = 0f
      wetness = 0f
      turbulence = 0f
      lightningFlash = 0f
      nextLightningTimer = 3.0f
      statusAlert = "Spread your eagle wings! Collect First-Aid Kits & Energy."
      statusAlertTimer = 3.5f
      failureReason = ""
      rescueStep = RescueSequenceStep.SPOTTING_VICTIM
      rescueStepTimer = 0f
      awaitFirstAidConfirm = false
      victimAssisted = false
      emitHudLocked()
    }
  }

  fun pauseGame() {
    synchronized(lock) {
      if (phase == GamePhase.FLYING) {
        phase = GamePhase.PAUSED
        heldDirections.clear()
        audioEngine.setAmbientLevels(0f, 0f, 0f, 0f)
        emitHudLocked()
      }
    }
  }

  fun resumeGame() {
    synchronized(lock) {
      if (phase == GamePhase.PAUSED) {
        phase = GamePhase.FLYING
        emitHudLocked()
      }
    }
  }

  fun toggleMute() {
    synchronized(lock) {
      isMuted = !isMuted
      audioEngine.isMuted = isMuted
      emitHudLocked()
    }
  }

  fun setDirectionHeld(direction: FlightDirection, isHeld: Boolean) {
    synchronized(lock) {
      if (isHeld) heldDirections.add(direction) else heldDirections.remove(direction)
    }
  }

  fun applyFirstAidKit() {
    synchronized(lock) {
      if (phase == GamePhase.ACCIDENT_RESCUE &&
        (rescueStep == RescueSequenceStep.APPROACHING_VICTIM || rescueStep == RescueSequenceStep.APPLYING_FIRST_AID)
      ) {
        if (firstAidKitsInBag > 0) {
          firstAidKitsInBag--
          currentScore += 300
        } else {
          currentScore += 150
        }
        awaitFirstAidConfirm = false
        rescueStep = RescueSequenceStep.APPLYING_FIRST_AID
        rescueStepTimer = 0f
        victimAssisted = true
        audioEngine.playFirstAid()
        statusAlert = "First-Aid applied! Preparing for emergency hospital flight."
        statusAlertTimer = 2.6f
        emitHudLocked()
      }
    }
  }

  fun stepAndSnapshot(dtRaw: Float): RenderSnapshot {
    val dt = dtRaw.coerceIn(0.001f, 0.05f)
    synchronized(lock) {
      timeSec += dt
      when (phase) {
        GamePhase.START_SCREEN,
        GamePhase.CHARACTER_SELECT -> {
          wingPhase += dt * 3.8f
          audioEngine.setAmbientLevels(0f, 0f, 0f, 0f)
        }
        GamePhase.FLYING -> stepFlyingLocked(dt)
        GamePhase.ACCIDENT_RESCUE -> stepAccidentRescueLocked(dt)
        GamePhase.HOSPITAL_APPROACH -> stepHospitalApproachLocked(dt)
        GamePhase.PAUSED,
        GamePhase.GAME_COMPLETED,
        GamePhase.GAME_OVER -> {
          wingPhase += dt * 1.8f
          if (phase == GamePhase.GAME_COMPLETED) {
            audioEngine.setAmbientLevels(0f, 0f, 0f, 0.22f)
          } else {
            audioEngine.setAmbientLevels(0f, 0f, 0f, 0f)
          }
        }
      }

      hudEmitTimer += dt
      if (hudEmitTimer >= 0.05f) {
        hudEmitTimer = 0f
        emitHudLocked()
      }

      val env = currentEnvLocked()
      val peacefulBlend =
        when (env) {
          WingdingEnv.PEACEFUL_NATURE -> 1f
          WingdingEnv.HEAVY_RAIN -> (1f - ((-playerZ - 260f) / 70f)).coerceIn(0f, 1f)
          WingdingEnv.HOSPITAL_ZONE -> 0.85f
          else -> 0f
        }
      val stormBlend = max(rainIntensity * 0.7f, windStrength)

      return RenderSnapshot(
        phase = phase,
        heroGender = heroGender,
        outfitTheme = outfitTheme,
        victimGender = victimGender,
        playerX = playerX,
        playerY = playerY,
        playerZ = playerZ,
        wingPhase = wingPhase,
        wingFoldAmount = wingFoldAmount,
        walkPhase = walkPhase,
        timeSec = timeSec,
        flightSpeed = flightSpeed,
        turnBankDeg = turnBankDeg,
        turbulence = turbulence,
        rainIntensity = rainIntensity,
        windStrength = windStrength,
        wetness = wetness,
        lightningFlash = lightningFlash,
        peacefulBlend = peacefulBlend,
        stormBlend = stormBlend,
        firstAidKitsInBag = firstAidKitsInBag,
        victimAssisted = victimAssisted,
        rescueStep = if (phase == GamePhase.ACCIDENT_RESCUE) rescueStep else null,
        isLandedWalking = phase == GamePhase.ACCIDENT_RESCUE && rescueStep == RescueSequenceStep.APPROACHING_VICTIM,
        facingAngleDeg = facingAngleDeg,
        collectibles = collectibles.toList(),
        obstacles = obstacles.toList(),
      )
    }
  }

  private fun stepFlyingLocked(dt: Float) {
    elapsedSec += dt
    invulnTimer = max(0f, invulnTimer - dt)
    if (statusAlertTimer > 0f) {
      statusAlertTimer = max(0f, statusAlertTimer - dt)
      if (statusAlertTimer == 0f) statusAlert = ""
    }

    val env = currentEnvLocked()

    // Smooth atmospheric interpolation across the 3 main environments
    val targetRain =
      when {
        playerZ > -250f -> 0f
        playerZ > -320f -> ((-playerZ - 250f) / 70f)
        playerZ > -545f -> 1f
        playerZ > -620f -> 1f - ((-playerZ - 545f) / 75f) * 0.6f
        else -> 0.25f
      }.coerceIn(0f, 1f)

    val targetWind =
      when {
        playerZ > -265f -> 0.08f
        playerZ > -530f -> 0.42f
        playerZ > -590f -> 0.42f + ((-playerZ - 530f) / 60f) * 0.58f
        playerZ > -795f -> 1.0f
        else -> 0.25f
      }.coerceIn(0f, 1f)

    rainIntensity += (targetRain - rainIntensity) * min(1f, dt * 2.2f)
    windStrength += (targetWind - windStrength) * min(1f, dt * 2.2f)
    wetness += (rainIntensity - wetness) * min(1f, dt * 1.4f)
    turbulence = windStrength * 0.95f

    // Lightning flashes & thunder during Heavy Rain and Wind Storm
    if (rainIntensity > 0.35f || windStrength > 0.65f) {
      nextLightningTimer -= dt
      if (nextLightningTimer <= 0f) {
        lightningFlash = 1.0f
        nextLightningTimer = 3.2f + (sin(timeSec * 3.1f) + 1f) * 1.5f
        audioEngine.playThunder()
      }
    }
    lightningFlash = max(0f, lightningFlash - dt * 3.4f)

    // Varying flight speed + headwind drag + altitude glide boost
    val baseSpeed =
      when (env) {
        WingdingEnv.PEACEFUL_NATURE -> 25.0f
        WingdingEnv.HEAVY_RAIN -> 24.0f
        WingdingEnv.WIND_STORM -> 22.8f + sin(timeSec * 2.2f) * 2.4f
        else -> 21.0f
      }
    val energyScale = if (energyFloat > 8f) 1f else 0.72f
    val targetSpeed = baseSpeed * energyScale
    flightSpeed += (targetSpeed - flightSpeed) * min(1f, dt * 3f)

    // 4-direction flight steering (NO swipes, NO tap-to-move)
    var inputX = 0f
    var inputY = 0f
    if (FlightDirection.LEFT in heldDirections) inputX -= 1f
    if (FlightDirection.RIGHT in heldDirections) inputX += 1f
    if (FlightDirection.UP in heldDirections) inputY += 1f
    if (FlightDirection.DOWN in heldDirections) inputY -= 1f

    // Dynamic crosswind gusts pushing the character during Heavy Rain & Wind Storm
    val gustWave = sin(timeSec * 1.65f) * 0.65f + cos(timeSec * 3.1f) * 0.35f
    windResistanceX = gustWave * windStrength * 5.2f

    val steerAccelX = 36f
    val steerAccelY = 26f
    velX += (inputX * 9.5f + windResistanceX - velX) * min(1f, dt * steerAccelX * 0.2f)
    velY += (inputY * 6.8f - sin(timeSec * 2.4f) * windStrength * 1.3f - velY) * min(1f, dt * steerAccelY * 0.2f)

    playerX = (playerX + velX * dt).coerceIn(MIN_X, MAX_X)
    playerY = (playerY + velY * dt).coerceIn(MIN_Y, MAX_Y)
    playerZ -= flightSpeed * dt

    val targetBank = (-velX * 3.6f).coerceIn(-28f, 28f)
    turnBankDeg += (targetBank - turnBankDeg) * min(1f, dt * 7f)

    // Wing flap cadence speeds up when climbing or fighting strong wind
    val flapFreq = 6.2f + (if (inputY > 0f) 3.0f else 0f) + windStrength * 2.6f
    wingPhase += dt * flapFreq
    val flapIdx = (wingPhase / (2f * Math.PI.toFloat())).toInt()
    if (flapIdx > lastFlapIndex) {
      lastFlapIndex = flapIdx
      audioEngine.playWingFlap()
    }
    wingFoldAmount = max(0f, wingFoldAmount - dt * 2.5f)

    // Energy consumption & gentle gliding recovery
    val drainRate = 2.8f + (if (inputY > 0f) 2.2f else -0.7f) + windStrength * 1.8f
    energyFloat = (energyFloat - drainRate * dt).coerceIn(0f, 100f)
    if (energyFloat <= 12f && statusAlert.isEmpty()) {
      statusAlert = "Low Flying Energy! Collect glowing Energy Orbs."
      statusAlertTimer = 1.6f
    }

    currentScore += (dt * 12f).toInt()

    // Collectibles collision check
    for (item in collectibles) {
      if (item.collected) continue
      val dx = abs(item.x - playerX)
      val dy = abs(item.y - playerY)
      val dz = abs(item.z - playerZ)
      if (dx < 1.35f && dy < 1.35f && dz < 1.75f) {
        item.collected = true
        when (item.type) {
          SkyCollectibleType.FIRST_AID_KIT -> {
            firstAidKitsInBag++
            health = (health + 15).coerceAtMost(100)
            currentScore += 150
            audioEngine.playFirstAid()
            statusAlert = "First-Aid Kit stored in bag! ($firstAidKitsInBag)"
            statusAlertTimer = 2.2f
          }
          SkyCollectibleType.ENERGY_ORB -> {
            energyPointsCollected++
            energyFloat = (energyFloat + 28f).coerceAtMost(100f)
            currentScore += 75
            audioEngine.playEnergyPickup()
          }
        }
      }
    }

    // Obstacles collision check
    if (invulnTimer <= 0f) {
      for (obs in obstacles) {
        if (obs.hit) continue
        val dx = abs(obs.x - playerX)
        val dz = abs(obs.z - playerZ)
        val hitY =
          if (obs.type == SkyObstacleType.MOUNTAIN_SPIRE) {
            playerY < obs.y + 0.4f
          } else {
            abs(obs.y - playerY) < obs.radiusY + 0.55f
          }
        if (dx < obs.radiusX + 0.55f && hitY && dz < 1.6f) {
          obs.hit = true
          invulnTimer = 1.0f
          val dmg =
            when (obs.type) {
              SkyObstacleType.DARK_STORM_CLOUD -> 18
              SkyObstacleType.MOUNTAIN_SPIRE -> 28
              SkyObstacleType.WIND_DEBRIS_LOG -> 24
            }
          health = (health - dmg).coerceAtLeast(0)
          audioEngine.playImpact()
          statusAlert =
            when (obs.type) {
              SkyObstacleType.DARK_STORM_CLOUD -> "Turbulent storm cloud! -$dmg Health"
              SkyObstacleType.MOUNTAIN_SPIRE -> "Mountain peak impact! -$dmg Health"
              SkyObstacleType.WIND_DEBRIS_LOG -> "Storm debris hit! -$dmg Health"
            }
          statusAlertTimer = 2.0f
          if (health <= 0) {
            phase = GamePhase.GAME_OVER
            failureReason = "Your wings took too much storm damage before reaching the clearing."
            heldDirections.clear()
            audioEngine.setAmbientLevels(0f, 0f, 0f, 0f)
            emitHudLocked()
            return
          }
          break
        }
      }
    }

    // Ambient soundscape mix
    val birdVol = if (env == WingdingEnv.PEACEFUL_NATURE) 0.75f else 0f
    audioEngine.setAmbientLevels(birdVol, windStrength * 0.85f, rainIntensity * 0.85f, 0f)

    // Transition into Accident Rescue when reaching the road clearing
    if (playerZ <= ACCIDENT_TRIGGER_Z) {
      phase = GamePhase.ACCIDENT_RESCUE
      heldDirections.clear()
      rescueStep = RescueSequenceStep.SPOTTING_VICTIM
      rescueStepTimer = 0f
      statusAlert = ""
      audioEngine.setAmbientLevels(0f, 0.25f, 0.10f, 0.12f)
      emitHudLocked()
    }
  }

  private fun stepAccidentRescueLocked(dt: Float) {
    rescueStepTimer += dt
    rainIntensity = max(0f, rainIntensity - dt * 1.2f)
    windStrength = max(0f, windStrength - dt * 1.2f)
    turbulence = 0f
    turnBankDeg += (0f - turnBankDeg) * min(1f, dt * 6f)

    when (rescueStep) {
      RescueSequenceStep.SPOTTING_VICTIM -> {
        playerZ -= 8.0f * dt
        playerX += (0f - playerX) * min(1f, dt * 4f)
        wingPhase += dt * 5.2f
        if (rescueStepTimer >= 0.85f) {
          rescueStep = RescueSequenceStep.DESCENDING
          rescueStepTimer = 0f
        }
      }
      RescueSequenceStep.DESCENDING -> {
        val targetZ = WorldRenderer.ACCIDENT_Z + 5.2f
        playerZ += (targetZ - playerZ) * min(1f, dt * 2.5f)
        playerX += (0.8f - playerX) * min(1f, dt * 3f)
        playerY = max(0f, playerY - 3.6f * dt)
        wingPhase += dt * 4.5f
        if (playerY <= 0.08f && rescueStepTimer >= 1.0f) {
          playerY = 0f
          audioEngine.playFootstep()
          rescueStep = RescueSequenceStep.LANDING_FOLD_WINGS
          rescueStepTimer = 0f
        }
      }
      RescueSequenceStep.LANDING_FOLD_WINGS -> {
        playerY = 0f
        wingFoldAmount = min(1f, wingFoldAmount + dt * 1.35f)
        if (wingFoldAmount >= 0.98f && rescueStepTimer >= 0.85f) {
          wingFoldAmount = 1f
          rescueStep = RescueSequenceStep.APPROACHING_VICTIM
          rescueStepTimer = 0f
        }
      }
      RescueSequenceStep.APPROACHING_VICTIM -> {
        val targetZ = WorldRenderer.ACCIDENT_Z + 1.0f
        val targetX = 0.55f
        playerX += (targetX - playerX) * min(1f, dt * 3.5f)
        playerZ += (targetZ - playerZ) * min(1f, dt * 3.2f)
        walkPhase += dt * 9.0f
        val stepIdx = (walkPhase / Math.PI.toFloat()).toInt()
        if (stepIdx > lastFootstepIndex) {
          lastFootstepIndex = stepIdx
          audioEngine.playFootstep()
        }
        awaitFirstAidConfirm = true
        if (rescueStepTimer >= 2.2f) {
          // Smooth auto-apply if user didn't tap button within 2.2s so cutscene never stalls
          applyFirstAidKit()
        }
      }
      RescueSequenceStep.APPLYING_FIRST_AID -> {
        awaitFirstAidConfirm = false
        victimAssisted = true
        if (rescueStepTimer >= 1.25f) {
          rescueStep = RescueSequenceStep.TAKING_OFF_AGAIN
          rescueStepTimer = 0f
          audioEngine.playWingFlap()
        }
      }
      RescueSequenceStep.TAKING_OFF_AGAIN -> {
        wingFoldAmount = max(0f, wingFoldAmount - dt * 1.5f)
        wingPhase += dt * 8.5f
        playerY = min(4.2f, playerY + 3.6f * dt)
        playerZ -= 14f * dt
        if (rescueStepTimer >= 1.15f) {
          phase = GamePhase.HOSPITAL_APPROACH
          rescueStepTimer = 0f
          audioEngine.setAmbientLevels(0.25f, 0.1f, 0f, 0.72f)
          emitHudLocked()
        }
      }
    }
  }

  private fun stepHospitalApproachLocked(dt: Float) {
    elapsedSec += dt
    wingFoldAmount = max(0f, wingFoldAmount - dt * 2f)
    wingPhase += dt * 6.5f
    playerX += (0f - playerX) * min(1f, dt * 3f)

    if (playerZ > HOSPITAL_LANDING_Z) {
      playerZ -= 42f * dt
      val targetAlt =
        if (playerZ < HOSPITAL_LANDING_Z + 28f) 0.4f else 4.2f
      playerY += (targetAlt - playerY) * min(1f, dt * 2.4f)
      audioEngine.setAmbientLevels(0.15f, 0.05f, 0f, 0.85f)
    } else {
      playerY = 0f
      wingFoldAmount = 1f
      phase = GamePhase.GAME_COMPLETED
      currentScore += health * 5 + energyFloat.toInt() * 3 + 500
      if (currentScore > bestScore) {
        bestScore = currentScore
        prefs?.edit()?.putInt(KEY_BEST_SCORE, bestScore)?.apply()
      }
      audioEngine.setAmbientLevels(0f, 0f, 0f, 0.25f)
      audioEngine.playMissionComplete()
      emitHudLocked()
    }
  }

  private fun currentEnvLocked(): WingdingEnv =
    when {
      phase == GamePhase.ACCIDENT_RESCUE -> WingdingEnv.ACCIDENT_VALLEY
      phase == GamePhase.HOSPITAL_APPROACH || phase == GamePhase.GAME_COMPLETED -> WingdingEnv.HOSPITAL_ZONE
      playerZ > -280f -> WingdingEnv.PEACEFUL_NATURE
      playerZ > -560f -> WingdingEnv.HEAVY_RAIN
      playerZ > -805f -> WingdingEnv.WIND_STORM
      else -> WingdingEnv.ACCIDENT_VALLEY
    }

  private fun resetCourseData() {
    collectibles.clear()
    obstacles.clear()
    var cId = 1
    var oId = 1

    // 5 First-Aid Kits spread through Peaceful Nature, Heavy Rain & Wind Storm
    val kitCoords =
      listOf(
        Triple(-2.4f, 4.8f, -95f),
        Triple(3.0f, 6.2f, -245f),
        Triple(-3.4f, 5.4f, -395f),
        Triple(2.8f, 6.8f, -545f),
        Triple(0.0f, 5.2f, -715f),
      )
    for ((kx, ky, kz) in kitCoords) {
      collectibles.add(SkyCollectible(cId++, kx, ky, kz, SkyCollectibleType.FIRST_AID_KIT))
    }

    // 14 Energy Orbs along soaring lines
    for (i in 0 until 14) {
      val ez = -48f - i * 54f
      val ex = sin(i * 1.15f) * 4.8f
      val ey = 3.6f + (i % 3) * 1.8f
      collectibles.add(SkyCollectible(cId++, ex, ey, ez, SkyCollectibleType.ENERGY_ORB))
    }

    // Natural obstacles per environment
    // Env 1: Mountain spires to weave around/over
    obstacles.add(SkyObstacle(oId++, -4.2f, 4.5f, -130f, 1.8f, 4.5f, SkyObstacleType.MOUNTAIN_SPIRE))
    obstacles.add(SkyObstacle(oId++, 4.0f, 5.0f, -210f, 1.8f, 5.0f, SkyObstacleType.MOUNTAIN_SPIRE))

    // Env 2: Heavy Rain dark thunderclouds
    obstacles.add(SkyObstacle(oId++, 0.4f, 5.8f, -330f, 2.2f, 1.2f, SkyObstacleType.DARK_STORM_CLOUD))
    obstacles.add(SkyObstacle(oId++, -3.6f, 4.6f, -420f, 2.2f, 1.2f, SkyObstacleType.DARK_STORM_CLOUD))
    obstacles.add(SkyObstacle(oId++, 3.5f, 6.4f, -505f, 2.2f, 1.2f, SkyObstacleType.DARK_STORM_CLOUD))

    // Env 3: Wind Storm flying debris logs & storm spires
    obstacles.add(SkyObstacle(oId++, -1.5f, 5.0f, -605f, 1.9f, 0.95f, SkyObstacleType.WIND_DEBRIS_LOG))
    obstacles.add(SkyObstacle(oId++, 3.2f, 4.2f, -665f, 1.7f, 4.8f, SkyObstacleType.MOUNTAIN_SPIRE))
    obstacles.add(SkyObstacle(oId++, 1.2f, 6.2f, -725f, 2.0f, 0.95f, SkyObstacleType.WIND_DEBRIS_LOG))
    obstacles.add(SkyObstacle(oId++, -2.8f, 4.8f, -778f, 2.1f, 1.1f, SkyObstacleType.DARK_STORM_CLOUD))
  }

  private fun emitHudLocked() {
    onHudUpdated(buildHudLocked())
  }

  private fun buildHudLocked(): WingdingHudState {
    val progress = ((-playerZ) / (-HOSPITAL_LANDING_Z)).coerceIn(0f, 1f)
    val rescueCaption =
      when {
        phase == GamePhase.ACCIDENT_RESCUE ->
          when (rescueStep) {
            RescueSequenceStep.SPOTTING_VICTIM -> "Injured ${victimGender.displayName} spotted ahead!"
            RescueSequenceStep.DESCENDING -> "Descending safely toward the road clearing..."
            RescueSequenceStep.LANDING_FOLD_WINGS -> "Touchdown! Folding eagle wings..."
            RescueSequenceStep.APPROACHING_VICTIM ->
              if (firstAidKitsInBag > 0) "Tap APPLY FIRST-AID KIT from your backpack!"
              else "Approaching injured traveler to provide emergency aid..."
            RescueSequenceStep.APPLYING_FIRST_AID -> "Applying First-Aid & stabilizing the traveler!"
            RescueSequenceStep.TAKING_OFF_AGAIN -> "Taking off for the City Hospital!"
          }
        phase == GamePhase.HOSPITAL_APPROACH -> "Flying toward City Hospital — Ambulance standing by!"
        else -> ""
      }

    return WingdingHudState(
      phase = phase,
      heroGender = heroGender,
      outfitTheme = outfitTheme,
      victimGender = victimGender,
      environment = currentEnvLocked(),
      elapsedSec = elapsedSec,
      totalDurationSec = TOTAL_DURATION_SEC,
      progressFraction = progress,
      health = health,
      maxHealth = 100,
      energy = energyFloat.toInt(),
      maxEnergy = 100,
      firstAidKitsInBag = firstAidKitsInBag,
      energyPointsCollected = energyPointsCollected,
      flightSpeedMps = flightSpeed,
      windResistanceX = windResistanceX,
      altitudeY = playerY,
      rescueStep = rescueStep,
      rescueCaption = rescueCaption,
      awaitFirstAidConfirm = awaitFirstAidConfirm,
      statusAlert = statusAlert,
      failureReason = failureReason,
      bestScore = bestScore,
      currentScore = currentScore,
      isMuted = isMuted,
    )
  }
}
