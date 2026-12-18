package com.example.game.gl

import android.opengl.GLES20
import android.opengl.Matrix
import com.example.game.model.SkyCollectible
import com.example.game.model.SkyCollectibleType
import com.example.game.model.SkyObstacle
import com.example.game.model.SkyObstacleType
import com.example.game.model.VictimGender
import com.example.game.model.WingdingEnv
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders WINGDING's seamless 3D flight world:
 * - Sky gradient + 3 smoothly placed environments (Peaceful Nature, Heavy Rain, Wind Storm)
 * - Animated soaring birds, wind-bending storm trees, whirling leaves & storm debris
 * - Accident clearing with Male or Female injured traveler
 * - City Hospital with flashing red/blue Ambulance lights and Emergency Medical Staff
 * - First-Aid Kit & Flying Energy collectibles and natural storm obstacles
 */
class WorldRenderer {
  companion object {
    const val ACCIDENT_Z = -850f
    const val HOSPITAL_Z = -1000f
  }

  private val skyQuadBuffer: FloatBuffer
  private val envChunks: Map<WingdingEnv, Array<GlMesh>>

  private val peacefulTreeMesh: GlMesh = WingdingSceneryBuilder.buildPineTreeMesh(0x16A34A)
  private val rainTreeMesh: GlMesh = WingdingSceneryBuilder.buildPineTreeMesh(0x14532D)
  private val stormTreeMesh: GlMesh = WingdingSceneryBuilder.buildPineTreeMesh(0x365314)
  private val leafDebrisMesh: GlMesh = WingdingSceneryBuilder.buildLeafDebrisMesh()

  private val birdBodyMesh: GlMesh = WingdingSceneryBuilder.buildBirdBodyMesh()
  private val birdLeftWingMesh: GlMesh = WingdingSceneryBuilder.buildBirdWingMesh(-1f)
  private val birdRightWingMesh: GlMesh = WingdingSceneryBuilder.buildBirdWingMesh(1f)

  private val whiteCloudMesh: GlMesh = buildCloudMesh(0xFFFDF8)
  private val stormCloudMesh: GlMesh = buildCloudMesh(0x334155)
  private val spireMesh: GlMesh = buildMountainSpireMesh()
  private val debrisLogMesh: GlMesh = buildWindDebrisLogMesh()

  private val firstAidMesh: GlMesh = buildFirstAidMesh()
  private val energyOrbMesh: GlMesh = buildEnergyOrbMesh()

  private val accidentPropsMesh: GlMesh = WingdingSceneryBuilder.buildAccidentSitePropsMesh()
  private val femaleVictimMesh: GlMesh = WingdingSceneryBuilder.buildInjuredVictimMesh(VictimGender.FEMALE)
  private val maleVictimMesh: GlMesh = WingdingSceneryBuilder.buildInjuredVictimMesh(VictimGender.MALE)

  private val hospitalMesh: GlMesh = WingdingSceneryBuilder.buildHospitalBuildingMesh()
  private val ambulanceMesh: GlMesh = WingdingSceneryBuilder.buildAmbulanceBodyMesh()
  private val redBeaconOnMesh: GlMesh = WingdingSceneryBuilder.buildBeaconMesh(0xFF1744)
  private val blueBeaconOnMesh: GlMesh = WingdingSceneryBuilder.buildBeaconMesh(0x00B0FF)
  private val beaconDimMesh: GlMesh = WingdingSceneryBuilder.buildBeaconMesh(0x475569)
  private val femaleStaffSceneMesh: GlMesh = WingdingSceneryBuilder.buildMedicalStaffAndStretcherMesh(VictimGender.FEMALE)
  private val maleStaffSceneMesh: GlMesh = WingdingSceneryBuilder.buildMedicalStaffAndStretcherMesh(VictimGender.MALE)

  private val matModel = FloatArray(16)
  private val matSub = FloatArray(16)

  init {
    val quadCoords = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
    skyQuadBuffer =
      ByteBuffer.allocateDirect(quadCoords.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
          put(quadCoords)
          position(0)
        }

    envChunks =
      WingdingEnv.entries.associateWith { env ->
        Array(2) { variant -> WingdingSceneryBuilder.buildEnvChunk(env, variant) }
      }
  }

  fun drawSky(
    skyShader: SkyShaderProgram,
    topColor: FloatArray,
    horizonColor: FloatArray,
  ) {
    GLES20.glDisable(GLES20.GL_DEPTH_TEST)
    GLES20.glDepthMask(false)
    GLES20.glUseProgram(skyShader.programId)

    GLES20.glUniform3f(skyShader.uTopColorLoc, topColor[0], topColor[1], topColor[2])
    GLES20.glUniform3f(skyShader.uHorizonColorLoc, horizonColor[0], horizonColor[1], horizonColor[2])

    GLES20.glEnableVertexAttribArray(skyShader.aPositionLoc)
    GLES20.glVertexAttribPointer(skyShader.aPositionLoc, 2, GLES20.GL_FLOAT, false, 0, skyQuadBuffer)
    GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    GLES20.glDisableVertexAttribArray(skyShader.aPositionLoc)

    GLES20.glDepthMask(true)
    GLES20.glEnable(GLES20.GL_DEPTH_TEST)
  }

  fun drawWorld(
    shader: WorldShaderProgram,
    vpMatrix: FloatArray,
    playerZ: Float,
    timeSec: Float,
    windStrength: Float,
    victimGender: VictimGender,
    victimAssisted: Boolean,
    collectibles: List<SkyCollectible>,
    obstacles: List<SkyObstacle>,
  ) {
    val chunkLen = WingdingSceneryBuilder.CHUNK_LENGTH
    val minIdx = ((-playerZ - 45f) / chunkLen).toInt().coerceAtLeast(-1)
    val maxIdx = ((-playerZ + 175f) / chunkLen).toInt().coerceAtMost(27)

    // 1. Draw visible world terrain chunks + trees + ambient sky elements
    for (idx in minIdx..maxIdx) {
      val cz = -idx * chunkLen
      val env = envForZ(cz)
      val chunks = envChunks[env] ?: continue

      GLES20.glUniform1f(shader.uWindBendLoc, 0f)
      Matrix.setIdentityM(matModel, 0)
      Matrix.translateM(matModel, 0, 0f, 0f, cz)
      chunks[kotlin.math.abs(idx) % 2].draw(shader, vpMatrix, matModel)

      // Ambient clouds
      val cloudMesh = if (env == WingdingEnv.PEACEFUL_NATURE || env == WingdingEnv.HOSPITAL_ZONE) whiteCloudMesh else stormCloudMesh
      val cloudX = (if (idx % 2 == 0) -12f else 12f) + sin(timeSec * 0.35f + idx) * 2.2f
      Matrix.setIdentityM(matModel, 0)
      Matrix.translateM(matModel, 0, cloudX, 17f + (idx % 3) * 1.8f, cz - 10f)
      cloudMesh.draw(shader, vpMatrix, matModel)

      // Trees along the valley banks — trees bend smoothly with uWindBend in Heavy Rain & Wind Storm!
      val treeMesh =
        when (env) {
          WingdingEnv.PEACEFUL_NATURE, WingdingEnv.HOSPITAL_ZONE -> peacefulTreeMesh
          WingdingEnv.HEAVY_RAIN -> rainTreeMesh
          WingdingEnv.WIND_STORM, WingdingEnv.ACCIDENT_VALLEY -> stormTreeMesh
        }
      val treeWindBend =
        when (env) {
          WingdingEnv.WIND_STORM -> (0.75f + windStrength * 0.95f)
          WingdingEnv.HEAVY_RAIN -> 0.30f
          else -> 0.06f
        }
      GLES20.glUniform1f(shader.uWindBendLoc, treeWindBend)

      for (tSide in floatArrayOf(-11.5f, 11.5f)) {
        for (tz in floatArrayOf(-12f, 8f)) {
          Matrix.setIdentityM(matModel, 0)
          Matrix.translateM(matModel, 0, tSide + ((idx % 3) - 1) * 1.4f, 0f, cz + tz)
          val treeScale = 0.85f + ((idx + tz.toInt()) and 1) * 0.25f
          Matrix.scaleM(matModel, 0, treeScale, treeScale, treeScale)
          treeMesh.draw(shader, vpMatrix, matModel)
        }
      }
      GLES20.glUniform1f(shader.uWindBendLoc, 0f)
    }

    // 2. Birds flying naturally in Peaceful Nature (z in 20..-320)
    if (playerZ > -360f) {
      drawAmbientBirds(shader, vpMatrix, playerZ, timeSec)
    }

    // 3. Flying leaves & storm debris during Heavy Rain / Strong Wind & Storm
    if (windStrength > 0.15f) {
      drawWindLeavesAndDebris(shader, vpMatrix, playerZ, timeSec, windStrength)
    }

    // 4. Accident Site at ACCIDENT_Z (-850f)
    if (playerZ < -680f && playerZ > -960f) {
      Matrix.setIdentityM(matModel, 0)
      Matrix.translateM(matModel, 0, 0f, 0f, ACCIDENT_Z)
      accidentPropsMesh.draw(shader, vpMatrix, matModel)

      if (!victimAssisted) {
        Matrix.setIdentityM(matModel, 0)
        Matrix.translateM(matModel, 0, 0f, 0f, ACCIDENT_Z)
        (if (victimGender == VictimGender.FEMALE) femaleVictimMesh else maleVictimMesh)
          .draw(shader, vpMatrix, matModel)
      }
    }

    // 5. Final Destination: 3D Hospital + Flashing Ambulance + Medical Staff at HOSPITAL_Z (-1000f)
    if (playerZ < -820f) {
      drawHospitalFinale(shader, vpMatrix, timeSec, victimGender, victimAssisted)
    }

    // 6. Sky Obstacles
    for (obs in obstacles) {
      if (obs.z > playerZ + 22f || obs.z < playerZ - 140f) continue
      Matrix.setIdentityM(matModel, 0)
      when (obs.type) {
        SkyObstacleType.DARK_STORM_CLOUD -> {
          Matrix.translateM(matModel, 0, obs.x, obs.y, obs.z)
          Matrix.scaleM(matModel, 0, 0.85f, 0.90f, 0.85f)
          stormCloudMesh.draw(shader, vpMatrix, matModel)
        }
        SkyObstacleType.MOUNTAIN_SPIRE -> {
          Matrix.translateM(matModel, 0, obs.x, 0f, obs.z)
          Matrix.scaleM(matModel, 0, obs.radiusX / 1.8f, obs.y.coerceAtLeast(3.5f) / 6.0f, obs.radiusX / 1.8f)
          spireMesh.draw(shader, vpMatrix, matModel)
        }
        SkyObstacleType.WIND_DEBRIS_LOG -> {
          Matrix.translateM(matModel, 0, obs.x, obs.y, obs.z)
          Matrix.rotateM(matModel, 0, (timeSec * 130f + obs.id * 40f) % 360f, 0f, 0f, 1f)
          debrisLogMesh.draw(shader, vpMatrix, matModel)
        }
      }
    }

    // 7. Collectibles (First-Aid Kits & Flying Energy Orbs)
    val spinDeg = (timeSec * 135f) % 360f
    for (item in collectibles) {
      if (item.collected) continue
      if (item.z > playerZ + 18f || item.z < playerZ - 135f) continue
      val bob = sin(timeSec * 3.8f + item.id) * 0.16f
      Matrix.setIdentityM(matModel, 0)
      Matrix.translateM(matModel, 0, item.x, item.y + bob, item.z)
      Matrix.rotateM(matModel, 0, spinDeg, 0f, 1f, 0f)
      when (item.type) {
        SkyCollectibleType.FIRST_AID_KIT -> firstAidMesh.draw(shader, vpMatrix, matModel)
        SkyCollectibleType.ENERGY_ORB -> energyOrbMesh.draw(shader, vpMatrix, matModel)
      }
    }
  }

  private fun envForZ(z: Float): WingdingEnv =
    when {
      z > -280f -> WingdingEnv.PEACEFUL_NATURE
      z > -560f -> WingdingEnv.HEAVY_RAIN
      z > -805f -> WingdingEnv.WIND_STORM
      z > -900f -> WingdingEnv.ACCIDENT_VALLEY
      else -> WingdingEnv.HOSPITAL_ZONE
    }

  private fun drawAmbientBirds(
    shader: WorldShaderProgram,
    vpMatrix: FloatArray,
    playerZ: Float,
    timeSec: Float,
  ) {
    for (i in 0 until 8) {
      val flockZ = -35f - i * 34f
      if (flockZ > playerZ + 20f || flockZ < playerZ - 130f) continue
      val orbitX = sin(timeSec * 0.6f + i * 1.4f) * 9.5f
      val birdY = 7.2f + (i % 3) * 1.8f + cos(timeSec * 1.5f + i) * 0.5f
      val flap = sin(timeSec * 10f + i * 1.7f) * 32f

      Matrix.setIdentityM(matModel, 0)
      Matrix.translateM(matModel, 0, orbitX, birdY, flockZ)
      Matrix.rotateM(matModel, 0, cos(timeSec * 0.6f + i) * 24f, 0f, 1f, 0f)
      birdBodyMesh.draw(shader, vpMatrix, matModel)

      System.arraycopy(matModel, 0, matSub, 0, 16)
      Matrix.rotateM(matSub, 0, flap, 0f, 0f, 1f)
      birdLeftWingMesh.draw(shader, vpMatrix, matSub)

      System.arraycopy(matModel, 0, matSub, 0, 16)
      Matrix.rotateM(matSub, 0, -flap, 0f, 0f, 1f)
      birdRightWingMesh.draw(shader, vpMatrix, matSub)
    }
  }

  private fun drawWindLeavesAndDebris(
    shader: WorldShaderProgram,
    vpMatrix: FloatArray,
    playerZ: Float,
    timeSec: Float,
    windStrength: Float,
  ) {
    val count = (14 * windStrength).toInt().coerceIn(4, 16)
    for (i in 0 until count) {
      val cycle = (timeSec * (1.8f + windStrength) + i * 0.43f) % 1f
      val lx = 12f - cycle * 24f
      val ly = 2.2f + ((i * 17) % 8) * 0.9f + sin(timeSec * 5f + i) * 0.7f
      val lz = playerZ - 6f - ((i * 11) % 36)
      Matrix.setIdentityM(matModel, 0)
      Matrix.translateM(matModel, 0, lx, ly, lz)
      Matrix.rotateM(matModel, 0, (timeSec * 240f + i * 50f) % 360f, 0.3f, 1f, 0.5f)
      leafDebrisMesh.draw(shader, vpMatrix, matModel)
    }
  }

  private fun drawHospitalFinale(
    shader: WorldShaderProgram,
    vpMatrix: FloatArray,
    timeSec: Float,
    victimGender: VictimGender,
    victimAssisted: Boolean,
  ) {
    // 3D Hospital main campus at HOSPITAL_Z
    Matrix.setIdentityM(matModel, 0)
    Matrix.translateM(matModel, 0, 0f, 0f, HOSPITAL_Z)
    hospitalMesh.draw(shader, vpMatrix, matModel)

    // Parked Ambulance with flashing red & blue beacon lights
    val ambX = 5.4f
    val ambZ = HOSPITAL_Z + 5.5f
    Matrix.setIdentityM(matModel, 0)
    Matrix.translateM(matModel, 0, ambX, 0f, ambZ)
    Matrix.rotateM(matModel, 0, -24f, 0f, 1f, 0f)
    ambulanceMesh.draw(shader, vpMatrix, matModel)

    val redFlash = ((timeSec * 5.2f).toInt() % 2 == 0)
    System.arraycopy(matModel, 0, matSub, 0, 16)
    Matrix.translateM(matSub, 0, -0.45f, 2.18f, 2.1f)
    (if (redFlash) redBeaconOnMesh else beaconDimMesh).draw(shader, vpMatrix, matSub)

    System.arraycopy(matModel, 0, matSub, 0, 16)
    Matrix.translateM(matSub, 0, 0.45f, 2.18f, 2.1f)
    (if (!redFlash) blueBeaconOnMesh else beaconDimMesh).draw(shader, vpMatrix, matSub)

    // Emergency staff visibly assisting the injured traveler on a stretcher in front of Hospital entrance
    if (victimAssisted || true) {
      Matrix.setIdentityM(matModel, 0)
      Matrix.translateM(matModel, 0, -1.8f, 0f, HOSPITAL_Z + 7.2f)
      (if (victimGender == VictimGender.FEMALE) femaleStaffSceneMesh else maleStaffSceneMesh)
        .draw(shader, vpMatrix, matModel)
    }
  }

  private fun buildCloudMesh(hex: Int): GlMesh {
    val mb = MeshBuilder()
    val c = Rgb.hex(hex)
    mb.addEllipsoid(0f, 0f, 0f, 2.8f, 0.95f, 1.55f, c, stacks = 6, slices = 10)
    mb.addEllipsoid(-1.5f, -0.1f, 0.25f, 1.75f, 0.75f, 1.2f, c, stacks = 6, slices = 8)
    mb.addEllipsoid(1.6f, -0.1f, -0.2f, 1.85f, 0.80f, 1.2f, c, stacks = 6, slices = 8)
    return mb.build()
  }

  private fun buildMountainSpireMesh(): GlMesh {
    val mb = MeshBuilder()
    mb.addCone(0f, 3.0f, 0f, 1.8f, 6.0f, Rgb.hex(0x475569), segments = 7)
    mb.addCone(0f, 5.4f, 0f, 0.75f, 1.8f, Rgb.hex(0xE2E8F0), segments = 7)
    return mb.build()
  }

  private fun buildWindDebrisLogMesh(): GlMesh {
    val mb = MeshBuilder()
    mb.addCylinder(0f, 0f, 0f, 0.26f, 0.22f, 2.8f, Rgb.hex(0x5C3A21), segments = 8, rzDeg = 90f)
    mb.addSphere(-0.9f, 0.28f, 0.1f, 0.34f, Rgb.hex(0x3F6212), stacks = 5, slices = 6)
    mb.addSphere(0.8f, -0.22f, -0.1f, 0.30f, Rgb.hex(0x4D7C0F), stacks = 5, slices = 6)
    return mb.build()
  }

  private fun buildFirstAidMesh(): GlMesh {
    val mb = MeshBuilder()
    val white = Rgb.hex(0xFFFFFF)
    val red = Rgb.hex(0xEF4444)
    mb.addBox(0f, 0f, 0f, 0.78f, 0.60f, 0.36f, white)
    mb.addBox(0f, 0.35f, 0f, 0.28f, 0.10f, 0.10f, red)
    mb.addBox(0f, 0f, 0.20f, 0.34f, 0.11f, 0.04f, red)
    mb.addBox(0f, 0f, 0.20f, 0.11f, 0.34f, 0.04f, red)
    mb.addBox(0f, 0f, -0.20f, 0.34f, 0.11f, 0.04f, red)
    mb.addBox(0f, 0f, -0.20f, 0.11f, 0.34f, 0.04f, red)
    return mb.build()
  }

  private fun buildEnergyOrbMesh(): GlMesh {
    val mb = MeshBuilder()
    val gold = Rgb.hex(0xFACC15)
    val cyan = Rgb.hex(0x38BDF8)
    mb.addSphere(0f, 0f, 0f, 0.34f, gold, stacks = 8, slices = 10)
    mb.addBox(-0.42f, 0.12f, 0f, 0.48f, 0.16f, 0.08f, cyan, rzDeg = 22f)
    mb.addBox(0.42f, 0.12f, 0f, 0.48f, 0.16f, 0.08f, cyan, rzDeg = -22f)
    return mb.build()
  }
}
