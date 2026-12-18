package com.example.game.gl

import android.opengl.Matrix
import kotlin.math.cos
import kotlin.math.sin

/**
 * Large, anatomically inspired 3D Eagle Wings with 2-segment shoulder/wrist articulation,
 * layered scapular & covert feathers, 9 slotted primary flight feathers per wing,
 * smooth takeoff spread, S-wave flapping, turn banking, storm flutter, and natural landing fold.
 * Also renders collected First-Aid Kits visibly carried in the character's backpack.
 */
class EagleWingRenderer {
  private val leftInnerMesh: GlMesh = buildInnerWingMesh(side = -1f)
  private val rightInnerMesh: GlMesh = buildInnerWingMesh(side = 1f)
  private val leftOuterMesh: GlMesh = buildOuterWingMesh(side = -1f)
  private val rightOuterMesh: GlMesh = buildOuterWingMesh(side = 1f)
  private val miniFirstAidMesh: GlMesh = buildMiniFirstAidMesh()

  private val matInner = FloatArray(16)
  private val matOuter = FloatArray(16)
  private val matKit = FloatArray(16)

  private fun buildInnerWingMesh(side: Float): GlMesh {
    val mb = MeshBuilder()
    val boneMantle = Rgb.hex(0x4E342E)
    val upperCovert = Rgb.hex(0x6D4C41)
    val midCovert = Rgb.hex(0x8D6E63)
    val buffEdge = Rgb.hex(0xC7A98B)
    val secondaryFeather = Rgb.hex(0x3E2723)

    // Muscular leading shoulder-to-wrist wing ridge (length ~0.88m along side * X)
    mb.addEllipsoid(side * 0.44f, 0.03f, 0.02f, 0.46f, 0.048f, 0.085f, boneMantle, stacks = 7, slices = 10, rotZDeg = side * 4f)
    mb.addEllipsoid(side * 0.38f, 0.048f, -0.04f, 0.36f, 0.036f, 0.11f, midCovert, stacks = 6, slices = 8)

    // 7 Layered Secondary Coverts (upper rows overlapping cleanly)
    for (i in 0 until 7) {
      val t = i / 6f
      val fx = side * (0.12f + t * 0.72f)
      val fLen = 0.46f + t * 0.18f
      mb.addEllipsoid(
        cx = fx,
        cy = 0.032f,
        cz = -fLen * 0.36f,
        rx = 0.095f,
        ry = 0.018f,
        rz = fLen * 0.45f,
        color = if (i % 2 == 0) upperCovert else midCovert,
        stacks = 5,
        slices = 8,
        rotYDeg = side * (6f + t * 8f),
        rotZDeg = side * 3f,
      )
    }

    // 8 Broad Secondary Flight Feathers extending back cleanly
    for (i in 0 until 8) {
      val t = i / 7f
      val fx = side * (0.09f + t * 0.76f)
      val fLen = 0.64f + t * 0.22f
      mb.addEllipsoid(
        cx = fx,
        cy = 0.005f,
        cz = -0.10f - fLen * 0.48f,
        rx = 0.072f,
        ry = 0.012f,
        rz = fLen * 0.50f,
        color = secondaryFeather,
        stacks = 5,
        slices = 8,
        rotYDeg = side * (8f + t * 9f),
      )
      // Subtle light-buff feather tip accent
      mb.addEllipsoid(
        cx = fx + side * 0.02f,
        cy = 0.002f,
        cz = -0.10f - fLen * 0.90f,
        rx = 0.052f,
        ry = 0.009f,
        rz = 0.07f,
        color = buffEdge,
        stacks = 4,
        slices = 6,
      )
    }

    return mb.build()
  }

  private fun buildOuterWingMesh(side: Float): GlMesh {
    val mb = MeshBuilder()
    val wristRidge = Rgb.hex(0x5D4037)
    val alula = Rgb.hex(0xA1887F)
    val primaryBase = Rgb.hex(0x4E342E)
    val primaryTip = Rgb.hex(0x1F1613)
    val shaft = Rgb.hex(0xD7CCC8)

    // Wrist carpal ridge & alula thumb-feather cluster
    mb.addEllipsoid(side * 0.24f, 0.01f, 0.01f, 0.28f, 0.032f, 0.065f, wristRidge, stacks = 6, slices = 8)
    mb.addEllipsoid(side * 0.14f, 0.032f, 0.04f, 0.14f, 0.014f, 0.05f, alula, stacks = 4, slices = 6, rotYDeg = side * -12f)

    // 9 Distinct Slotted Primary Flight Feathers fanning outward & upward at wingtips!
    for (i in 0 until 9) {
      val t = i / 8f
      val fanAngleY = side * (16f + t * 44f)
      val tipCurlZ = side * (t * t * 14f)
      val fLen = 0.72f + (1f - kotlin.math.abs(t - 0.55f)) * 0.42f
      val fx = side * (0.08f + t * 0.72f)
      val fy = t * 0.045f
      val fz = -0.08f - (1f - t) * 0.22f

      // Inner primary vane
      mb.addEllipsoid(
        cx = fx,
        cy = fy,
        cz = fz - fLen * 0.28f,
        rx = 0.056f,
        ry = 0.010f,
        rz = fLen * 0.36f,
        color = primaryBase,
        stacks = 4,
        slices = 8,
        rotYDeg = fanAngleY,
        rotZDeg = tipCurlZ,
      )
      // Tapered slotted outer feather tip
      mb.addEllipsoid(
        cx = fx + side * sin(Math.toRadians(kotlin.math.abs(fanAngleY.toDouble())).toFloat()) * fLen * 0.36f,
        cy = fy + t * 0.035f,
        cz = fz - fLen * 0.68f,
        rx = 0.034f,
        ry = 0.007f,
        rz = fLen * 0.24f,
        color = primaryTip,
        stacks = 4,
        slices = 6,
        rotYDeg = fanAngleY,
        rotZDeg = tipCurlZ,
      )
      // Central feather rachis shaft
      mb.addBox(
        cx = fx,
        cy = fy + 0.008f,
        cz = fz - fLen * 0.36f,
        sx = 0.012f,
        sy = 0.008f,
        sz = fLen * 0.72f,
        color = shaft,
        ryDeg = fanAngleY,
      )
    }

    return mb.build()
  }

  private fun buildMiniFirstAidMesh(): GlMesh {
    val mb = MeshBuilder()
    val white = Rgb.hex(0xFFFFFF)
    val red = Rgb.hex(0xEF4444)
    mb.addBox(0f, 0f, 0f, 0.16f, 0.16f, 0.08f, white)
    mb.addBox(0f, 0f, -0.043f, 0.09f, 0.028f, 0.016f, red)
    mb.addBox(0f, 0f, -0.043f, 0.028f, 0.09f, 0.016f, red)
    return mb.build()
  }

  fun drawEagleWings(
    shader: WorldShaderProgram,
    vpMatrix: FloatArray,
    torsoMatrix: FloatArray,
    wingPhase: Float,
    wingFoldAmount: Float,
    turnBankDeg: Float,
    turbulence: Float,
    timeSec: Float,
  ) {
    val fold = wingFoldAmount.coerceIn(0f, 1f)
    val spread = 1f - fold

    val flapSin = sin(wingPhase)
    val flapLagSin = sin(wingPhase - 0.65f)
    val stormQuiver = turbulence * sin(timeSec * 23f) * 5.5f

    // Shoulder rotation: sweeps backward & folds down along the back on landing
    val innerRollDeg = (flapSin * 30f + 10f + stormQuiver) * spread - fold * 48f
    val innerSweepYDeg = 14f + fold * 58f + (cos(wingPhase) * 6f * spread)
    val innerPitchXDeg = (-8f + flapSin * 7f) * spread + fold * 16f

    // Outer wrist joint articulation: fluid lag during flight, tucks neatly back when folded
    val outerWristRollDeg = (flapLagSin * 26f - 6f) * spread + fold * 22f
    val outerWristSweepYDeg = (-flapLagSin * 10f) * spread + fold * 98f

    for (sideSign in intArrayOf(-1, 1)) {
      val s = sideSign.toFloat()
      val bankOffset = s * turnBankDeg * 0.35f * spread

      System.arraycopy(torsoMatrix, 0, matInner, 0, 16)
      Matrix.translateM(matInner, 0, s * 0.11f, 0.42f, -0.14f)
      Matrix.rotateM(matInner, 0, -s * innerSweepYDeg, 0f, 1f, 0f)
      Matrix.rotateM(matInner, 0, innerPitchXDeg, 1f, 0f, 0f)
      Matrix.rotateM(matInner, 0, s * (innerRollDeg + bankOffset), 0f, 0f, 1f)
      val scaleSpread = 0.78f + 0.22f * spread
      Matrix.scaleM(matInner, 0, scaleSpread, 1f, scaleSpread)
      (if (sideSign < 0) leftInnerMesh else rightInnerMesh).draw(shader, vpMatrix, matInner)

      // Outer primary wing attached at wrist (s * 0.84, 0.02, -0.04)
      System.arraycopy(matInner, 0, matOuter, 0, 16)
      Matrix.translateM(matOuter, 0, s * 0.84f, 0.02f, -0.04f)
      Matrix.rotateM(matOuter, 0, -s * outerWristSweepYDeg, 0f, 1f, 0f)
      Matrix.rotateM(matOuter, 0, s * outerWristRollDeg, 0f, 0f, 1f)
      (if (sideSign < 0) leftOuterMesh else rightOuterMesh).draw(shader, vpMatrix, matOuter)
    }
  }

  fun drawBackpackFirstAidKits(
    shader: WorldShaderProgram,
    vpMatrix: FloatArray,
    torsoMatrix: FloatArray,
    kitCount: Int,
  ) {
    val visible = kitCount.coerceIn(0, 3)
    for (i in 0 until visible) {
      System.arraycopy(torsoMatrix, 0, matKit, 0, 16)
      val offsetX = (i - (visible - 1) * 0.5f) * 0.09f
      val offsetY = 0.40f + (i % 2) * 0.025f
      Matrix.translateM(matKit, 0, offsetX, offsetY, -0.24f)
      Matrix.rotateM(matKit, 0, (i - 1) * 7f, 0f, 0f, 1f)
      miniFirstAidMesh.draw(shader, vpMatrix, matKit)
    }
  }
}
