package com.example.game.gl

import android.opengl.GLES20
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Rgb(val r: Float, val g: Float, val b: Float) {
  fun shade(factor: Float): Rgb =
    Rgb(
      (r * factor).coerceIn(0f, 1f),
      (g * factor).coerceIn(0f, 1f),
      (b * factor).coerceIn(0f, 1f),
    )

  companion object {
    fun hex(rgb: Int): Rgb {
      val r = ((rgb shr 16) and 0xFF) / 255f
      val g = ((rgb shr 8) and 0xFF) / 255f
      val b = (rgb and 0xFF) / 255f
      return Rgb(r, g, b)
    }
  }
}

class GlMesh(vertices: FloatArray, indices: ShortArray) {
  private val vboId: Int
  private val iboId: Int
  private val indexCount: Int = indices.size

  init {
    val buffers = IntArray(2)
    GLES20.glGenBuffers(2, buffers, 0)
    vboId = buffers[0]
    iboId = buffers[1]

    val vBuf =
      ByteBuffer.allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
          put(vertices)
          position(0)
        }
    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
    GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertices.size * 4, vBuf, GLES20.GL_STATIC_DRAW)

    val iBuf =
      ByteBuffer.allocateDirect(indices.size * 2)
        .order(ByteOrder.nativeOrder())
        .asShortBuffer()
        .apply {
          put(indices)
          position(0)
        }
    GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
    GLES20.glBufferData(
      GLES20.GL_ELEMENT_ARRAY_BUFFER,
      indices.size * 2,
      iBuf,
      GLES20.GL_STATIC_DRAW,
    )

    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
  }

  fun draw(
    shader: WorldShaderProgram,
    mvpMatrix: FloatArray,
    modelMatrix: FloatArray,
    alpha: Float = 1f,
  ) {
    if (indexCount == 0) return

    GLES20.glUniformMatrix4fv(shader.uMvpMatrixLoc, 1, false, mvpMatrix, 0)
    GLES20.glUniformMatrix4fv(shader.uModelMatrixLoc, 1, false, modelMatrix, 0)
    GLES20.glUniform1f(shader.uAlphaLoc, alpha)

    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
    GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)

    val stride = 9 * 4
    GLES20.glEnableVertexAttribArray(shader.aPositionLoc)
    GLES20.glVertexAttribPointer(shader.aPositionLoc, 3, GLES20.GL_FLOAT, false, stride, 0)

    GLES20.glEnableVertexAttribArray(shader.aNormalLoc)
    GLES20.glVertexAttribPointer(shader.aNormalLoc, 3, GLES20.GL_FLOAT, false, stride, 3 * 4)

    GLES20.glEnableVertexAttribArray(shader.aColorLoc)
    GLES20.glVertexAttribPointer(shader.aColorLoc, 3, GLES20.GL_FLOAT, false, stride, 6 * 4)

    GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)

    GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
  }
}

class MeshBuilder {
  private val floats = ArrayList<Float>(4096)
  private val indices = ArrayList<Short>(2048)
  private var vertexCount = 0

  private val tmpMat = FloatArray(16)
  private val tmpPos = FloatArray(4)
  private val tmpNorm = FloatArray(4)

  fun build(): GlMesh = GlMesh(floats.toFloatArray(), indices.toShortArray())

  private fun emitVertex(
    x: Float,
    y: Float,
    z: Float,
    nx: Float,
    ny: Float,
    nz: Float,
    color: Rgb,
    mat: FloatArray?,
  ): Short {
    val idx = vertexCount.toShort()
    vertexCount++
    if (mat == null) {
      floats.add(x)
      floats.add(y)
      floats.add(z)
      floats.add(nx)
      floats.add(ny)
      floats.add(nz)
    } else {
      tmpPos[0] = x
      tmpPos[1] = y
      tmpPos[2] = z
      tmpPos[3] = 1f
      Matrix.multiplyMV(tmpPos, 0, mat, 0, tmpPos, 0)

      tmpNorm[0] = nx
      tmpNorm[1] = ny
      tmpNorm[2] = nz
      tmpNorm[3] = 0f
      Matrix.multiplyMV(tmpNorm, 0, mat, 0, tmpNorm, 0)
      val len =
        sqrt(tmpNorm[0] * tmpNorm[0] + tmpNorm[1] * tmpNorm[1] + tmpNorm[2] * tmpNorm[2])
          .coerceAtLeast(1e-5f)

      floats.add(tmpPos[0])
      floats.add(tmpPos[1])
      floats.add(tmpPos[2])
      floats.add(tmpNorm[0] / len)
      floats.add(tmpNorm[1] / len)
      floats.add(tmpNorm[2] / len)
    }
    floats.add(color.r)
    floats.add(color.g)
    floats.add(color.b)
    return idx
  }

  private fun addQuad(i0: Short, i1: Short, i2: Short, i3: Short) {
    indices.add(i0)
    indices.add(i1)
    indices.add(i2)
    indices.add(i0)
    indices.add(i2)
    indices.add(i3)
  }

  private fun buildTransform(
    cx: Float,
    cy: Float,
    cz: Float,
    rxDeg: Float,
    ryDeg: Float,
    rzDeg: Float,
  ): FloatArray? {
    if (rxDeg == 0f && ryDeg == 0f && rzDeg == 0f && cx == 0f && cy == 0f && cz == 0f) return null
    Matrix.setIdentityM(tmpMat, 0)
    Matrix.translateM(tmpMat, 0, cx, cy, cz)
    if (ryDeg != 0f) Matrix.rotateM(tmpMat, 0, ryDeg, 0f, 1f, 0f)
    if (rxDeg != 0f) Matrix.rotateM(tmpMat, 0, rxDeg, 1f, 0f, 0f)
    if (rzDeg != 0f) Matrix.rotateM(tmpMat, 0, rzDeg, 0f, 0f, 1f)
    return tmpMat
  }

  fun addBox(
    cx: Float,
    cy: Float,
    cz: Float,
    sx: Float,
    sy: Float,
    sz: Float,
    color: Rgb,
    rxDeg: Float = 0f,
    ryDeg: Float = 0f,
    rzDeg: Float = 0f,
  ) {
    val mat = buildTransform(cx, cy, cz, rxDeg, ryDeg, rzDeg)
    val hx = sx * 0.5f
    val hy = sy * 0.5f
    val hz = sz * 0.5f

    // Front (+Z)
    addQuad(
      emitVertex(-hx, -hy, hz, 0f, 0f, 1f, color, mat),
      emitVertex(hx, -hy, hz, 0f, 0f, 1f, color, mat),
      emitVertex(hx, hy, hz, 0f, 0f, 1f, color, mat),
      emitVertex(-hx, hy, hz, 0f, 0f, 1f, color, mat),
    )
    // Back (-Z)
    addQuad(
      emitVertex(hx, -hy, -hz, 0f, 0f, -1f, color, mat),
      emitVertex(-hx, -hy, -hz, 0f, 0f, -1f, color, mat),
      emitVertex(-hx, hy, -hz, 0f, 0f, -1f, color, mat),
      emitVertex(hx, hy, -hz, 0f, 0f, -1f, color, mat),
    )
    // Right (+X)
    addQuad(
      emitVertex(hx, -hy, hz, 1f, 0f, 0f, color, mat),
      emitVertex(hx, -hy, -hz, 1f, 0f, 0f, color, mat),
      emitVertex(hx, hy, -hz, 1f, 0f, 0f, color, mat),
      emitVertex(hx, hy, hz, 1f, 0f, 0f, color, mat),
    )
    // Left (-X)
    addQuad(
      emitVertex(-hx, -hy, -hz, -1f, 0f, 0f, color, mat),
      emitVertex(-hx, -hy, hz, -1f, 0f, 0f, color, mat),
      emitVertex(-hx, hy, hz, -1f, 0f, 0f, color, mat),
      emitVertex(-hx, hy, -hz, -1f, 0f, 0f, color, mat),
    )
    // Top (+Y)
    val topCol = color.shade(1.06f)
    addQuad(
      emitVertex(-hx, hy, hz, 0f, 1f, 0f, topCol, mat),
      emitVertex(hx, hy, hz, 0f, 1f, 0f, topCol, mat),
      emitVertex(hx, hy, -hz, 0f, 1f, 0f, topCol, mat),
      emitVertex(-hx, hy, -hz, 0f, 1f, 0f, topCol, mat),
    )
    // Bottom (-Y)
    val botCol = color.shade(0.84f)
    addQuad(
      emitVertex(-hx, -hy, -hz, 0f, -1f, 0f, botCol, mat),
      emitVertex(hx, -hy, -hz, 0f, -1f, 0f, botCol, mat),
      emitVertex(hx, -hy, hz, 0f, -1f, 0f, botCol, mat),
      emitVertex(-hx, -hy, hz, 0f, -1f, 0f, botCol, mat),
    )
  }

  fun addEllipsoid(
    cx: Float,
    cy: Float,
    cz: Float,
    rx: Float,
    ry: Float,
    rz: Float,
    color: Rgb,
    stacks: Int = 10,
    slices: Int = 14,
    rotXDeg: Float = 0f,
    rotYDeg: Float = 0f,
    rotZDeg: Float = 0f,
  ) {
    val mat = buildTransform(cx, cy, cz, rotXDeg, rotYDeg, rotZDeg)
    val ringVerts = ArrayList<Short>((stacks + 1) * (slices + 1))

    for (i in 0..stacks) {
      val phi = PI.toFloat() * i / stacks
      val sinPhi = sin(phi)
      val cosPhi = cos(phi)
      for (j in 0..slices) {
        val theta = (2.0 * PI).toFloat() * j / slices
        val sinT = sin(theta)
        val cosT = cos(theta)
        val nx = sinPhi * sinT
        val ny = cosPhi
        val nz = sinPhi * cosT

        val px = rx * nx
        val py = ry * ny
        val pz = rz * nz

        // Correct ellipsoid normal is proportional to (nx/rx, ny/ry, nz/rz)
        val enx = nx / rx.coerceAtLeast(1e-4f)
        val eny = ny / ry.coerceAtLeast(1e-4f)
        val enz = nz / rz.coerceAtLeast(1e-4f)
        val len = sqrt(enx * enx + eny * eny + enz * enz).coerceAtLeast(1e-5f)

        ringVerts.add(emitVertex(px, py, pz, enx / len, eny / len, enz / len, color, mat))
      }
    }

    val stride = slices + 1
    for (i in 0 until stacks) {
      for (j in 0 until slices) {
        val v00 = ringVerts[i * stride + j]
        val v10 = ringVerts[(i + 1) * stride + j]
        val v11 = ringVerts[(i + 1) * stride + (j + 1)]
        val v01 = ringVerts[i * stride + (j + 1)]
        if (i != 0) {
          indices.add(v00)
          indices.add(v10)
          indices.add(v11)
        }
        if (i != stacks - 1) {
          indices.add(v00)
          indices.add(v11)
          indices.add(v01)
        }
      }
    }
  }

  fun addCylinder(
    cx: Float,
    cy: Float,
    cz: Float,
    rBottom: Float,
    rTop: Float,
    height: Float,
    color: Rgb,
    segments: Int = 12,
    rxDeg: Float = 0f,
    ryDeg: Float = 0f,
    rzDeg: Float = 0f,
  ) {
    val mat = buildTransform(cx, cy, cz, rxDeg, ryDeg, rzDeg)
    val hy = height * 0.5f
    val slope = (rBottom - rTop) / height.coerceAtLeast(1e-4f)

    val botRing = ShortArray(segments + 1)
    val topRing = ShortArray(segments + 1)
    for (j in 0..segments) {
      val theta = (2.0 * PI).toFloat() * j / segments
      val sx = sin(theta)
      val czCos = cos(theta)
      val len = sqrt(sx * sx + slope * slope + czCos * czCos).coerceAtLeast(1e-5f)
      val nx = sx / len
      val ny = slope / len
      val nz = czCos / len
      botRing[j] = emitVertex(rBottom * sx, -hy, rBottom * czCos, nx, ny, nz, color, mat)
      topRing[j] = emitVertex(rTop * sx, hy, rTop * czCos, nx, ny, nz, color, mat)
    }

    for (j in 0 until segments) {
      addQuad(botRing[j], botRing[j + 1], topRing[j + 1], topRing[j])
    }

    if (rTop > 0.001f) {
      val centerTop = emitVertex(0f, hy, 0f, 0f, 1f, 0f, color.shade(1.05f), mat)
      val capRing = ShortArray(segments + 1)
      for (j in 0..segments) {
        val theta = (2.0 * PI).toFloat() * j / segments
        capRing[j] =
          emitVertex(
            rTop * sin(theta),
            hy,
            rTop * cos(theta),
            0f,
            1f,
            0f,
            color.shade(1.05f),
            mat,
          )
      }
      for (j in 0 until segments) {
        indices.add(centerTop)
        indices.add(capRing[j])
        indices.add(capRing[j + 1])
      }
    }

    if (rBottom > 0.001f) {
      val centerBot = emitVertex(0f, -hy, 0f, 0f, -1f, 0f, color.shade(0.85f), mat)
      val capRing = ShortArray(segments + 1)
      for (j in 0..segments) {
        val theta = (2.0 * PI).toFloat() * j / segments
        capRing[j] =
          emitVertex(
            rBottom * sin(theta),
            -hy,
            rBottom * cos(theta),
            0f,
            -1f,
            0f,
            color.shade(0.85f),
            mat,
          )
      }
      for (j in 0 until segments) {
        indices.add(centerBot)
        indices.add(capRing[j + 1])
        indices.add(capRing[j])
      }
    }
  }

  /** Pitched gable roof prism running along Z (ridge along Z) or X (ridge along X). */
  fun addGableRoof(
    cx: Float,
    cy: Float,
    cz: Float,
    width: Float,
    height: Float,
    depth: Float,
    color: Rgb,
    gableWallColor: Rgb,
    ryDeg: Float = 0f,
  ) {
    val mat = buildTransform(cx, cy, cz, 0f, ryDeg, 0f)
    val hx = width * 0.5f
    val hz = depth * 0.5f
    val yBot = 0f
    val yTop = height

    // Right slope normal
    val rLen = sqrt(height * height + hx * hx).coerceAtLeast(1e-5f)
    val rNx = height / rLen
    val rNy = hx / rLen

    // Right roof slope (+X)
    addQuad(
      emitVertex(hx, yBot, hz, rNx, rNy, 0f, color, mat),
      emitVertex(hx, yBot, -hz, rNx, rNy, 0f, color, mat),
      emitVertex(0f, yTop, -hz, rNx, rNy, 0f, color, mat),
      emitVertex(0f, yTop, hz, rNx, rNy, 0f, color, mat),
    )

    // Left roof slope (-X)
    val leftCol = color.shade(0.92f)
    addQuad(
      emitVertex(-hx, yBot, -hz, -rNx, rNy, 0f, leftCol, mat),
      emitVertex(-hx, yBot, hz, -rNx, rNy, 0f, leftCol, mat),
      emitVertex(0f, yTop, hz, -rNx, rNy, 0f, leftCol, mat),
      emitVertex(0f, yTop, -hz, -rNx, rNy, 0f, leftCol, mat),
    )

    // Front gable triangle (+Z)
    indices.add(emitVertex(-hx, yBot, hz, 0f, 0f, 1f, gableWallColor, mat))
    indices.add(emitVertex(hx, yBot, hz, 0f, 0f, 1f, gableWallColor, mat))
    indices.add(emitVertex(0f, yTop, hz, 0f, 0f, 1f, gableWallColor, mat))

    // Back gable triangle (-Z)
    indices.add(emitVertex(hx, yBot, -hz, 0f, 0f, -1f, gableWallColor, mat))
    indices.add(emitVertex(-hx, yBot, -hz, 0f, 0f, -1f, gableWallColor, mat))
    indices.add(emitVertex(0f, yTop, -hz, 0f, 0f, -1f, gableWallColor, mat))
  }

  fun addSphere(
    cx: Float,
    cy: Float,
    cz: Float,
    radius: Float,
    color: Rgb,
    stacks: Int = 8,
    slices: Int = 12,
  ) {
    addEllipsoid(cx, cy, cz, radius, radius, radius, color, stacks = stacks, slices = slices)
  }

  fun addCone(
    cx: Float,
    cy: Float,
    cz: Float,
    radius: Float,
    height: Float,
    color: Rgb,
    segments: Int = 10,
    rotXDeg: Float = 0f,
    rotYDeg: Float = 0f,
    rotZDeg: Float = 0f,
  ) {
    addCylinder(
      cx = cx,
      cy = cy,
      cz = cz,
      rBottom = radius,
      rTop = 0f,
      height = height,
      color = color,
      segments = segments,
      rxDeg = rotXDeg,
      ryDeg = rotYDeg,
      rzDeg = rotZDeg,
    )
  }
}
