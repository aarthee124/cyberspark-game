package com.example.game.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.random.Random

/**
 * GPU-driven VBO 3D rain streak renderer supporting crosswind slant during storm transitions.
 */
class RainRenderer {
  companion object {
    private const val DROP_COUNT = 320
  }

  private val vboId: Int

  init {
    val rng = Random(2026)
    val data = FloatArray(DROP_COUNT * 2 * 4)
    var idx = 0
    for (i in 0 until DROP_COUNT) {
      val x = (rng.nextFloat() - 0.5f) * 24f
      val y = rng.nextFloat() * 16f
      val z = -28f + rng.nextFloat() * 34f
      // Top vertex (w = 0)
      data[idx++] = x
      data[idx++] = y
      data[idx++] = z
      data[idx++] = 0f
      // Bottom vertex (w = 1)
      data[idx++] = x
      data[idx++] = y
      data[idx++] = z
      data[idx++] = 1f
    }

    val buf = IntArray(1)
    GLES20.glGenBuffers(1, buf, 0)
    vboId = buf[0]

    val fb =
      ByteBuffer.allocateDirect(data.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
          put(data)
          position(0)
        }
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.size * 4, fb, GLES20.GL_STATIC_DRAW)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
  }

  fun draw(
    shader: RainShaderProgram,
    vpMatrix: FloatArray,
    playerX: Float,
    playerZ: Float,
    timeSec: Float,
    intensity: Float,
    windSlant: Float,
  ) {
    if (intensity <= 0.02f) return

    GLES20.glUseProgram(shader.programId)
    GLES20.glUniformMatrix4fv(shader.uVpMatrixLoc, 1, false, vpMatrix, 0)
    GLES20.glUniform3f(shader.uOriginLoc, playerX, 0f, playerZ)
    GLES20.glUniform1f(shader.uTimeLoc, timeSec)
    GLES20.glUniform1f(shader.uIntensityLoc, intensity.coerceIn(0f, 1f))
    GLES20.glUniform1f(shader.uWindSlantLoc, windSlant)

    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
    GLES20.glEnableVertexAttribArray(shader.aPositionLoc)
    GLES20.glVertexAttribPointer(shader.aPositionLoc, 4, GLES20.GL_FLOAT, false, 4 * 4, 0)

    GLES20.glDepthMask(false)
    GLES20.glLineWidth(2.2f)
    GLES20.glDrawArrays(GLES20.GL_LINES, 0, DROP_COUNT * 2)
    GLES20.glDepthMask(true)

    GLES20.glDisableVertexAttribArray(shader.aPositionLoc)
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
  }
}
