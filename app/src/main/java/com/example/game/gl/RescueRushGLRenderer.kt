package com.example.game.gl

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.engine.WingdingEngine
import com.example.game.model.GamePhase
import com.example.game.model.HeroGender
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class RescueRushGLRenderer(
  private val engine: WingdingEngine,
) : GLSurfaceView.Renderer {
  private lateinit var worldShader: WorldShaderProgram
  private lateinit var skyShader: SkyShaderProgram
  private lateinit var rainShader: RainShaderProgram
  private lateinit var rainRenderer: RainRenderer
  private lateinit var wingRenderer: EagleWingRenderer
  private lateinit var girlRenderer: GirlCharacterRenderer
  private lateinit var boyRenderer: BoyCharacterRenderer
  private lateinit var worldRenderer: WorldRenderer

  private val projMatrix = FloatArray(16)
  private val viewMatrix = FloatArray(16)
  private val vpMatrix = FloatArray(16)

  private val skyTopTmp = FloatArray(3)
  private val skyHorTmp = FloatArray(3)
  private val sunColorTmp = FloatArray(3)

  private var lastFrameNano = 0L

  override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
    GLES20.glClearColor(0.56f, 0.80f, 0.96f, 1.0f)
    GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    GLES20.glEnable(GLES20.GL_CULL_FACE)
    GLES20.glCullFace(GLES20.GL_BACK)
    GLES20.glEnable(GLES20.GL_BLEND)
    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

    worldShader = WorldShaderProgram()
    skyShader = SkyShaderProgram()
    rainShader = RainShaderProgram()
    rainRenderer = RainRenderer()
    wingRenderer = EagleWingRenderer()
    girlRenderer = GirlCharacterRenderer(wingRenderer)
    boyRenderer = BoyCharacterRenderer(wingRenderer)
    worldRenderer = WorldRenderer()

    lastFrameNano = System.nanoTime()
  }

  override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
    val safeHeight = height.coerceAtLeast(1)
    GLES20.glViewport(0, 0, width, safeHeight)
    val aspect = width.toFloat() / safeHeight.toFloat()
    val fov = if (aspect > 0.8f) 48f else 56f
    Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.25f, 240f)
  }

  override fun onDrawFrame(gl: GL10?) {
    val now = System.nanoTime()
    val dt = ((now - lastFrameNano) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
    lastFrameNano = now

    val snapshot = engine.stepAndSnapshot(dt)

    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

    computeAtmosphere(
      peaceful = snapshot.peacefulBlend,
      rain = snapshot.rainIntensity,
      wind = snapshot.windStrength,
      lightning = snapshot.lightningFlash,
    )

    // 1. Sky backdrop
    worldRenderer.drawSky(skyShader, skyTopTmp, skyHorTmp)

    // 2. Smooth 3rd-person camera pose
    val camPose = snapshot.computeCameraPose()
    val camX = camPose[0]
    val camY = camPose[1]
    val camZ = camPose[2]
    Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, camPose[3], camPose[4], camPose[5], 0f, 1f, 0f)
    Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

    // 3. World shader uniforms
    val stormFogPull = snapshot.stormBlend * 34f
    GLES20.glUseProgram(worldShader.programId)
    GLES20.glUniform3f(worldShader.uLightDirLoc, 0.45f, 0.80f, 0.35f)
    GLES20.glUniform3f(worldShader.uSunColorLoc, sunColorTmp[0], sunColorTmp[1], sunColorTmp[2])
    GLES20.glUniform3f(worldShader.uCameraPosLoc, camX, camY, camZ)
    GLES20.glUniform3f(worldShader.uFogColorLoc, skyHorTmp[0], skyHorTmp[1], skyHorTmp[2])
    GLES20.glUniform1f(worldShader.uFogNearLoc, 76f - stormFogPull)
    GLES20.glUniform1f(worldShader.uFogFarLoc, 175f - stormFogPull)
    GLES20.glUniform1f(worldShader.uWorldBendXLoc, 0f)
    GLES20.glUniform1f(worldShader.uPlayerZLoc, snapshot.playerZ)
    GLES20.glUniform1f(worldShader.uWetnessLoc, snapshot.wetness)
    GLES20.glUniform1f(worldShader.uTimeSecLoc, snapshot.timeSec)
    GLES20.glUniform1f(worldShader.uWindBendLoc, 0f)
    GLES20.glUniform1f(worldShader.uLightningLoc, snapshot.lightningFlash)

    // 4. Draw 3D World, Waterfalls, Birds, Wind-Bending Trees, Victim, Hospital & Collectibles
    worldRenderer.drawWorld(
      shader = worldShader,
      vpMatrix = vpMatrix,
      playerZ = snapshot.playerZ,
      timeSec = snapshot.timeSec,
      windStrength = snapshot.windStrength,
      victimGender = snapshot.victimGender,
      victimAssisted = snapshot.victimAssisted,
      collectibles = snapshot.collectibles,
      obstacles = snapshot.obstacles,
    )

    // 5. Draw Selected 3D Character (Girl or Boy) with Eagle Wings & Backpack Kits
    val isIdleHover = snapshot.phase == GamePhase.START_SCREEN || snapshot.phase == GamePhase.CHARACTER_SELECT
    when (snapshot.heroGender) {
      HeroGender.GIRL ->
        girlRenderer.draw(
          shader = worldShader,
          vpMatrix = vpMatrix,
          outfit = snapshot.outfitTheme,
          worldX = snapshot.playerX,
          worldY = snapshot.playerY,
          worldZ = snapshot.playerZ,
          wingPhase = snapshot.wingPhase,
          wingFoldAmount = snapshot.wingFoldAmount,
          walkPhase = snapshot.walkPhase,
          timeSec = snapshot.timeSec,
          flightSpeed = snapshot.flightSpeed,
          turnBankDeg = snapshot.turnBankDeg,
          turbulence = snapshot.turbulence,
          firstAidKitsInBag = snapshot.firstAidKitsInBag,
          facingAngleDeg = snapshot.facingAngleDeg,
          isLandedWalking = snapshot.isLandedWalking,
          rescueStep = snapshot.rescueStep,
          isIdleHover = isIdleHover,
        )
      HeroGender.BOY ->
        boyRenderer.draw(
          shader = worldShader,
          vpMatrix = vpMatrix,
          outfit = snapshot.outfitTheme,
          worldX = snapshot.playerX,
          worldY = snapshot.playerY,
          worldZ = snapshot.playerZ,
          wingPhase = snapshot.wingPhase,
          wingFoldAmount = snapshot.wingFoldAmount,
          walkPhase = snapshot.walkPhase,
          timeSec = snapshot.timeSec,
          flightSpeed = snapshot.flightSpeed,
          turnBankDeg = snapshot.turnBankDeg,
          turbulence = snapshot.turbulence,
          firstAidKitsInBag = snapshot.firstAidKitsInBag,
          facingAngleDeg = snapshot.facingAngleDeg,
          isLandedWalking = snapshot.isLandedWalking,
          rescueStep = snapshot.rescueStep,
          isIdleHover = isIdleHover,
        )
    }

    // 6. Heavy Rain particles with crosswind slant
    if (snapshot.rainIntensity > 0.02f) {
      rainRenderer.draw(
        shader = rainShader,
        vpMatrix = vpMatrix,
        playerX = snapshot.playerX,
        playerZ = snapshot.playerZ,
        timeSec = snapshot.timeSec,
        intensity = snapshot.rainIntensity,
        windSlant = snapshot.windStrength * 1.1f,
      )
    }
  }

  private fun computeAtmosphere(
    peaceful: Float,
    rain: Float,
    wind: Float,
    lightning: Float,
  ) {
    // Base peaceful sunlit alpine sky
    val pTopR = 0.22f
    val pTopG = 0.62f
    val pTopB = 0.94f
    val pHorR = 0.78f
    val pHorG = 0.94f
    val pHorB = 0.92f
    val pSunR = 1.00f
    val pSunG = 0.97f
    val pSunB = 0.88f

    // Stormy overcast sky (blended by rain + wind storm)
    val stormMix = (1f - peaceful * 0.85f).coerceIn(0f, 1f)
    val darkFactor = (rain * 0.65f + wind * 0.85f).coerceIn(0f, 1f) * stormMix

    var topR = lerp(pTopR, 0.14f, darkFactor)
    var topG = lerp(pTopG, 0.20f, darkFactor)
    var topB = lerp(pTopB, 0.30f, darkFactor)

    var horR = lerp(pHorR, 0.34f, darkFactor)
    var horG = lerp(pHorG, 0.42f, darkFactor)
    var horB = lerp(pHorB, 0.52f, darkFactor)

    // Brief lightning flash brightens the sky & clouds realistically
    if (lightning > 0.01f) {
      topR = lerp(topR, 0.88f, lightning * 0.75f)
      topG = lerp(topG, 0.93f, lightning * 0.75f)
      topB = lerp(topB, 1.00f, lightning * 0.75f)
      horR = lerp(horR, 0.92f, lightning * 0.65f)
      horG = lerp(horG, 0.96f, lightning * 0.65f)
      horB = lerp(horB, 1.00f, lightning * 0.65f)
    }

    skyTopTmp[0] = topR
    skyTopTmp[1] = topG
    skyTopTmp[2] = topB

    skyHorTmp[0] = horR
    skyHorTmp[1] = horG
    skyHorTmp[2] = horB

    sunColorTmp[0] = lerp(pSunR, 0.68f, darkFactor)
    sunColorTmp[1] = lerp(pSunG, 0.74f, darkFactor)
    sunColorTmp[2] = lerp(pSunB, 0.84f, darkFactor)
  }

  private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
