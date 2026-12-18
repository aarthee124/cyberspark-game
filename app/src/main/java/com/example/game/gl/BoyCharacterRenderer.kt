package com.example.game.gl

import android.opengl.GLES20
import android.opengl.Matrix
import com.example.game.model.OutfitTheme
import com.example.game.model.RescueSequenceStep
import kotlin.math.abs
import kotlin.math.sin

/**
 * Realistic 3D male protagonist ("Kael") with modern funky layered hair & air movement,
 * stylish customizable flight outfit, rescue backpack storing First-Aid Kits, and large eagle wings.
 */
class BoyCharacterRenderer(
  private val wingRenderer: EagleWingRenderer,
) {
  private var cachedOutfit: OutfitTheme? = null

  private lateinit var torsoMesh: GlMesh
  private val headMesh: GlMesh = buildHeadMesh()
  private val funkyHairCrestMesh: GlMesh = buildFunkyHairCrestMesh()
  private lateinit var upperArmMesh: GlMesh
  private lateinit var forearmMesh: GlMesh
  private lateinit var thighMesh: GlMesh
  private lateinit var shinAndBootMesh: GlMesh
  private val shadowMesh: GlMesh = buildShadowMesh()
  private val rescueKitMesh: GlMesh = buildRescueKitMesh()

  private val matPelvis = FloatArray(16)
  private val matTorso = FloatArray(16)
  private val matHead = FloatArray(16)
  private val matHair = FloatArray(16)
  private val matLimb = FloatArray(16)
  private val matSubLimb = FloatArray(16)
  private val matShadow = FloatArray(16)
  private val matProp = FloatArray(16)

  init {
    ensureOutfitMeshes(OutfitTheme.SKY_ADVENTURER)
  }

  private fun ensureOutfitMeshes(outfit: OutfitTheme) {
    if (cachedOutfit == outfit) return
    cachedOutfit = outfit
    torsoMesh = buildTorsoMesh(outfit)
    upperArmMesh = buildUpperArmMesh(outfit)
    forearmMesh = buildForearmMesh(outfit)
    thighMesh = buildThighMesh(outfit)
    shinAndBootMesh = buildShinAndBootMesh(outfit)
  }

  private fun buildTorsoMesh(outfit: OutfitTheme): GlMesh {
    val mb = MeshBuilder()
    val primary = Rgb.hex(outfit.primaryHex)
    val secondary = Rgb.hex(outfit.secondaryHex)
    val pants = Rgb.hex(outfit.pantsHex)
    val skin = Rgb.hex(0xE8B496)
    val packMain = Rgb.hex(0x334155)

    mb.addEllipsoid(0f, 0.03f, 0f, 0.155f, 0.10f, 0.12f, pants, stacks = 8, slices = 14)
    mb.addCylinder(0f, 0.18f, 0f, 0.140f, 0.150f, 0.18f, primary, segments = 14)
    mb.addCylinder(0f, 0.37f, 0f, 0.148f, 0.182f, 0.24f, primary, segments = 14)
    mb.addEllipsoid(0f, 0.49f, 0f, 0.195f, 0.075f, 0.12f, primary, stacks = 8, slices = 14)
    mb.addBox(0f, 0.35f, 0.11f, 0.10f, 0.36f, 0.055f, secondary)
    mb.addCylinder(0f, 0.56f, 0.005f, 0.056f, 0.052f, 0.10f, skin, segments = 12)

    // Rescue Backpack (-Z) carrying First-Aid Kits
    mb.addBox(0f, 0.32f, -0.165f, 0.25f, 0.34f, 0.125f, packMain)
    mb.addBox(0f, 0.25f, -0.23f, 0.20f, 0.15f, 0.05f, Rgb.hex(0x475569))
    mb.addBox(-0.10f, 0.37f, 0.01f, 0.036f, 0.29f, 0.22f, packMain)
    mb.addBox(0.10f, 0.37f, 0.01f, 0.036f, 0.29f, 0.22f, packMain)
    return mb.build()
  }

  private fun buildHeadMesh(): GlMesh {
    val mb = MeshBuilder()
    val skin = Rgb.hex(0xE8B496)
    val hairDark = Rgb.hex(0x1E1B18)
    val eyeWhite = Rgb.hex(0xF8FAFC)
    val eyeIris = Rgb.hex(0x2D1B10)

    mb.addEllipsoid(0f, 0.14f, 0.01f, 0.094f, 0.115f, 0.100f, skin, stacks = 12, slices = 16)
    mb.addEllipsoid(0f, 0.072f, 0.028f, 0.072f, 0.052f, 0.080f, skin, stacks = 8, slices = 12)
    mb.addEllipsoid(-0.037f, 0.142f, 0.092f, 0.017f, 0.012f, 0.010f, eyeWhite, stacks = 6, slices = 8)
    mb.addEllipsoid(0.037f, 0.142f, 0.092f, 0.017f, 0.012f, 0.010f, eyeWhite, stacks = 6, slices = 8)
    mb.addEllipsoid(-0.036f, 0.142f, 0.099f, 0.010f, 0.010f, 0.008f, eyeIris, stacks = 6, slices = 8)
    mb.addEllipsoid(0.036f, 0.142f, 0.099f, 0.010f, 0.010f, 0.008f, eyeIris, stacks = 6, slices = 8)
    mb.addBox(-0.037f, 0.165f, 0.096f, 0.034f, 0.008f, 0.009f, hairDark, rzDeg = 4f)
    mb.addBox(0.037f, 0.165f, 0.096f, 0.034f, 0.008f, 0.009f, hairDark, rzDeg = -4f)
    // Short cropped undercut sides & back
    mb.addEllipsoid(0f, 0.18f, -0.018f, 0.100f, 0.075f, 0.102f, hairDark, stacks = 8, slices = 12)
    return mb.build()
  }

  private fun buildFunkyHairCrestMesh(): GlMesh {
    val mb = MeshBuilder()
    val hairMain = Rgb.hex(0x27201C)
    val hairHighlight = Rgb.hex(0x4E342E)
    // Swept modern funky textured top crest & wind-reactive bangs
    mb.addEllipsoid(0f, 0.03f, 0.02f, 0.085f, 0.055f, 0.115f, hairMain, stacks = 8, slices = 12, rotXDeg = -14f)
    mb.addEllipsoid(-0.045f, 0.04f, 0.04f, 0.050f, 0.042f, 0.095f, hairHighlight, stacks = 6, slices = 8, rotXDeg = -16f, rotZDeg = 18f)
    mb.addEllipsoid(0.045f, 0.04f, 0.04f, 0.050f, 0.042f, 0.095f, hairMain, stacks = 6, slices = 8, rotXDeg = -16f, rotZDeg = -18f)
    mb.addEllipsoid(0f, 0.045f, -0.05f, 0.075f, 0.048f, 0.085f, hairHighlight, stacks = 6, slices = 8, rotXDeg = 18f)
    return mb.build()
  }

  private fun buildUpperArmMesh(outfit: OutfitTheme): GlMesh {
    val mb = MeshBuilder()
    val primary = Rgb.hex(outfit.primaryHex)
    mb.addSphere(0f, 0f, 0f, 0.052f, primary, stacks = 6, slices = 10)
    mb.addCylinder(0f, -0.14f, 0f, 0.042f, 0.050f, 0.28f, primary, segments = 10)
    return mb.build()
  }

  private fun buildForearmMesh(outfit: OutfitTheme): GlMesh {
    val mb = MeshBuilder()
    val cuff = Rgb.hex(outfit.secondaryHex)
    val skin = Rgb.hex(0xE8B496)
    mb.addCylinder(0f, -0.05f, 0f, 0.040f, 0.042f, 0.10f, cuff, segments = 10)
    mb.addCylinder(0f, -0.15f, 0f, 0.032f, 0.038f, 0.13f, skin, segments = 10)
    mb.addEllipsoid(0f, -0.24f, 0.008f, 0.032f, 0.042f, 0.036f, skin, stacks = 6, slices = 8)
    return mb.build()
  }

  private fun buildThighMesh(outfit: OutfitTheme): GlMesh {
    val mb = MeshBuilder()
    val pants = Rgb.hex(outfit.pantsHex)
    mb.addSphere(0f, 0f, 0f, 0.068f, pants, stacks = 6, slices = 10)
    mb.addCylinder(0f, -0.21f, 0f, 0.054f, 0.068f, 0.42f, pants, segments = 12)
    return mb.build()
  }

  private fun buildShinAndBootMesh(outfit: OutfitTheme): GlMesh {
    val mb = MeshBuilder()
    val pants = Rgb.hex(outfit.pantsHex)
    val boot = Rgb.hex(outfit.bootsHex)
    val trim = Rgb.hex(outfit.secondaryHex)
    mb.addSphere(0f, 0f, 0f, 0.054f, pants, stacks = 6, slices = 10)
    mb.addCylinder(0f, -0.17f, 0f, 0.044f, 0.054f, 0.34f, pants, segments = 10)
    mb.addCylinder(0f, -0.36f, 0f, 0.048f, 0.052f, 0.10f, boot, segments = 10)
    mb.addEllipsoid(0f, -0.43f, 0.045f, 0.056f, 0.038f, 0.130f, boot, stacks = 6, slices = 10)
    mb.addBox(0f, -0.455f, 0.048f, 0.108f, 0.022f, 0.245f, trim)
    return mb.build()
  }

  private fun buildShadowMesh(): GlMesh {
    val mb = MeshBuilder()
    mb.addCylinder(0f, 0f, 0f, 0.48f, 0.48f, 0.01f, Rgb.hex(0x09101D), segments = 16)
    return mb.build()
  }

  private fun buildRescueKitMesh(): GlMesh {
    val mb = MeshBuilder()
    mb.addBox(0f, 0f, 0f, 0.24f, 0.18f, 0.12f, Rgb.hex(0xFFFFFF))
    mb.addBox(0f, 0f, 0.065f, 0.11f, 0.035f, 0.015f, Rgb.hex(0xEF4444))
    mb.addBox(0f, 0f, 0.065f, 0.035f, 0.11f, 0.015f, Rgb.hex(0xEF4444))
    return mb.build()
  }

  fun draw(
    shader: WorldShaderProgram,
    vpMatrix: FloatArray,
    outfit: OutfitTheme,
    worldX: Float,
    worldY: Float,
    worldZ: Float,
    wingPhase: Float,
    wingFoldAmount: Float,
    walkPhase: Float,
    timeSec: Float,
    flightSpeed: Float,
    turnBankDeg: Float,
    turbulence: Float,
    firstAidKitsInBag: Int,
    facingAngleDeg: Float = 180f,
    isLandedWalking: Boolean = false,
    rescueStep: RescueSequenceStep? = null,
    isIdleHover: Boolean = false,
  ) {
    ensureOutfitMeshes(outfit)

    val shadowScale = (1.1f - worldY * 0.08f).coerceIn(0.28f, 1.15f)
    Matrix.setIdentityM(matShadow, 0)
    Matrix.translateM(matShadow, 0, worldX, 0.02f, worldZ)
    Matrix.scaleM(matShadow, 0, shadowScale * (1.8f - wingFoldAmount * 0.8f), 1f, shadowScale)
    GLES20.glDepthMask(false)
    shadowMesh.draw(shader, vpMatrix, matShadow, alpha = 0.28f * shadowScale)
    GLES20.glDepthMask(true)

    val hipY: Float
    val torsoLeanX: Float
    val headPitchX: Float
    val leftHipX: Float
    val rightHipX: Float
    val leftKneeX: Float
    val rightKneeX: Float
    val leftArmX: Float
    val rightArmX: Float

    when {
      rescueStep == RescueSequenceStep.APPLYING_FIRST_AID -> {
        hipY = 0.44f
        torsoLeanX = 28f
        headPitchX = 16f
        leftHipX = -75f
        rightHipX = 25f
        leftKneeX = 92f
        rightKneeX = 96f
        leftArmX = -56f
        rightArmX = -56f
      }
      isLandedWalking -> {
        val s = sin(walkPhase)
        hipY = 0.90f + abs(s) * 0.03f
        torsoLeanX = 8f
        headPitchX = 0f
        leftHipX = s * 32f
        rightHipX = -s * 32f
        leftKneeX = if (s > 0f) 14f else 36f
        rightKneeX = if (s < 0f) 14f else 36f
        leftArmX = -s * 28f
        rightArmX = s * 28f
      }
      isIdleHover -> {
        hipY = 0.92f + sin(timeSec * 2.2f) * 0.04f
        torsoLeanX = 10f
        headPitchX = -6f
        leftHipX = 10f
        rightHipX = 18f
        leftKneeX = 20f
        rightKneeX = 32f
        leftArmX = -16f
        rightArmX = -16f
      }
      else -> {
        hipY = 0.90f + sin(wingPhase) * 0.06f
        torsoLeanX = 34f - wingFoldAmount * 22f + turbulence * sin(timeSec * 14f) * 4f
        headPitchX = -26f + wingFoldAmount * 20f
        leftHipX = 18f + sin(wingPhase) * 5f
        rightHipX = 24f - sin(wingPhase) * 5f
        leftKneeX = 24f
        rightKneeX = 36f
        leftArmX = -14f
        rightArmX = -14f
      }
    }

    Matrix.setIdentityM(matPelvis, 0)
    Matrix.translateM(matPelvis, 0, worldX, worldY + hipY, worldZ)
    Matrix.rotateM(matPelvis, 0, facingAngleDeg, 0f, 1f, 0f)
    Matrix.rotateM(matPelvis, 0, turnBankDeg, 0f, 0f, 1f)

    System.arraycopy(matPelvis, 0, matTorso, 0, 16)
    Matrix.rotateM(matTorso, 0, torsoLeanX, 1f, 0f, 0f)
    torsoMesh.draw(shader, vpMatrix, matTorso)

    if (firstAidKitsInBag > 0) {
      wingRenderer.drawBackpackFirstAidKits(shader, vpMatrix, matTorso, firstAidKitsInBag)
    }

    wingRenderer.drawEagleWings(
      shader = shader,
      vpMatrix = vpMatrix,
      torsoMatrix = matTorso,
      wingPhase = wingPhase,
      wingFoldAmount = wingFoldAmount,
      turnBankDeg = turnBankDeg,
      turbulence = turbulence,
      timeSec = timeSec,
    )

    System.arraycopy(matTorso, 0, matHead, 0, 16)
    Matrix.translateM(matHead, 0, 0f, 0.59f, 0f)
    Matrix.rotateM(matHead, 0, headPitchX, 1f, 0f, 0f)
    headMesh.draw(shader, vpMatrix, matHead)

    // Funky top hair crest reacting smoothly to airspeed & gusts
    System.arraycopy(matHead, 0, matHair, 0, 16)
    Matrix.translateM(matHair, 0, 0f, 0.22f, 0.01f)
    val hairTiltBack = (flightSpeed * 0.45f + sin(timeSec * 8f) * (3f + turbulence * 7f)).coerceIn(-4f, 20f)
    Matrix.rotateM(matHair, 0, -hairTiltBack, 1f, 0f, 0f)
    Matrix.rotateM(matHair, 0, -turnBankDeg * 0.3f, 0f, 0f, 1f)
    funkyHairCrestMesh.draw(shader, vpMatrix, matHair)

    drawArm(shader, vpMatrix, -0.205f, 0.47f, leftArmX, -14f)
    drawArm(shader, vpMatrix, 0.205f, 0.47f, rightArmX, 14f)

    if (rescueStep == RescueSequenceStep.APPLYING_FIRST_AID) {
      System.arraycopy(matTorso, 0, matProp, 0, 16)
      Matrix.translateM(matProp, 0, 0f, 0.12f, 0.42f)
      rescueKitMesh.draw(shader, vpMatrix, matProp)
    }

    drawLeg(shader, vpMatrix, -0.095f, 0f, leftHipX, leftKneeX)
    drawLeg(shader, vpMatrix, 0.095f, 0f, rightHipX, rightKneeX)
  }

  private fun drawArm(
    shader: WorldShaderProgram,
    vpMatrix: FloatArray,
    sx: Float,
    sy: Float,
    shoulderX: Float,
    shoulderZ: Float,
  ) {
    System.arraycopy(matTorso, 0, matLimb, 0, 16)
    Matrix.translateM(matLimb, 0, sx, sy, 0f)
    Matrix.rotateM(matLimb, 0, shoulderZ, 0f, 0f, 1f)
    Matrix.rotateM(matLimb, 0, shoulderX, 1f, 0f, 0f)
    upperArmMesh.draw(shader, vpMatrix, matLimb)

    System.arraycopy(matLimb, 0, matSubLimb, 0, 16)
    Matrix.translateM(matSubLimb, 0, 0f, -0.28f, 0f)
    Matrix.rotateM(matSubLimb, 0, -28f, 1f, 0f, 0f)
    forearmMesh.draw(shader, vpMatrix, matSubLimb)
  }

  private fun drawLeg(
    shader: WorldShaderProgram,
    vpMatrix: FloatArray,
    hx: Float,
    hy: Float,
    hipX: Float,
    kneeX: Float,
  ) {
    System.arraycopy(matPelvis, 0, matLimb, 0, 16)
    Matrix.translateM(matLimb, 0, hx, hy, 0f)
    Matrix.rotateM(matLimb, 0, hipX, 1f, 0f, 0f)
    thighMesh.draw(shader, vpMatrix, matLimb)

    System.arraycopy(matLimb, 0, matSubLimb, 0, 16)
    Matrix.translateM(matSubLimb, 0, 0f, -0.42f, 0f)
    Matrix.rotateM(matSubLimb, 0, kneeX, 1f, 0f, 0f)
    shinAndBootMesh.draw(shader, vpMatrix, matSubLimb)
  }
}
