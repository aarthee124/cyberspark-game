package com.example.game.gl

import android.opengl.GLES20

class WorldShaderProgram {
  val programId: Int

  val uMvpMatrixLoc: Int
  val uModelMatrixLoc: Int
  val uLightDirLoc: Int
  val uSunColorLoc: Int
  val uCameraPosLoc: Int
  val uFogColorLoc: Int
  val uFogNearLoc: Int
  val uFogFarLoc: Int
  val uAlphaLoc: Int
  val uWorldBendXLoc: Int
  val uPlayerZLoc: Int
  val uWetnessLoc: Int
  val uTimeSecLoc: Int
  val uWindBendLoc: Int
  val uLightningLoc: Int

  val aPositionLoc: Int
  val aNormalLoc: Int
  val aColorLoc: Int

  init {
    val vertexShader =
      """
      uniform mat4 uVPMatrix;
      uniform mat4 uModelMatrix;
      uniform float uWorldBendX;
      uniform float uPlayerZ;
      uniform float uTimeSec;
      uniform float uWindBend;

      attribute vec3 aPosition;
      attribute vec3 aNormal;
      attribute vec3 aColor;

      varying vec3 vWorldPos;
      varying vec3 vWorldNormal;
      varying vec3 vColor;

      void main() {
        vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
        float ahead = max(0.0, (uPlayerZ - worldPos.z) - 8.0);
        worldPos.x += uWorldBendX * ahead * ahead * 0.0012;

        // Realistic tree/foliage swaying under strong wind storm (only when uWindBend > 0)
        if (uWindBend > 0.001) {
          float h = max(0.0, aPosition.y);
          float swayWave = 0.65 + 0.35 * sin(uTimeSec * 4.4 + worldPos.z * 0.18 + worldPos.x * 0.25);
          worldPos.x += uWindBend * h * h * 0.065 * swayWave;
          worldPos.y -= abs(uWindBend) * h * 0.025;
        }

        vWorldPos = worldPos.xyz;
        vWorldNormal = normalize(mat3(uModelMatrix) * aNormal);
        vColor = aColor;
        gl_Position = uVPMatrix * worldPos;
      }
      """
        .trimIndent()

    val fragmentShader =
      """
      precision mediump float;

      uniform vec3 uLightDir;
      uniform vec3 uSunColor;
      uniform vec3 uCameraPos;
      uniform vec3 uFogColor;
      uniform float uFogNear;
      uniform float uFogFar;
      uniform float uAlpha;
      uniform float uWetness;
      uniform float uTimeSec;
      uniform float uLightning;

      varying vec3 vWorldPos;
      varying vec3 vWorldNormal;
      varying vec3 vColor;

      void main() {
        vec3 N = normalize(vWorldNormal);
        vec3 L = normalize(uLightDir);
        vec3 V = normalize(uCameraPos - vWorldPos);

        float ndotl = dot(N, L);
        float diffuse = clamp(ndotl * 0.72 + 0.28, 0.0, 1.0);

        float hemiFactor = N.y * 0.5 + 0.5;
        vec3 ambient = mix(vec3(0.36, 0.39, 0.40), vec3(0.70, 0.80, 0.94), hemiFactor);

        vec3 H = normalize(L + V);
        float groundMask = smoothstep(0.75, 0.98, N.y) * (1.0 - smoothstep(0.15, 0.55, abs(vWorldPos.y)));
        float puddlePattern = 0.5 + 0.5 * sin(vWorldPos.z * 0.38 + sin(vWorldPos.x * 0.85) * 1.4);
        float wetHere = uWetness * groundMask * (0.45 + 0.55 * puddlePattern);

        vec3 baseColor = mix(vColor, vColor * 0.58, wetHere * 0.72);
        float shininess = mix(28.0, 76.0, wetHere);
        float specStrength = mix(0.18, 0.82, wetHere);
        float spec = pow(max(dot(N, H), 0.0), shininess) * specStrength;
        float rim = pow(1.0 - max(dot(N, V), 0.0), 3.2) * 0.14;

        float fresnel = pow(1.0 - max(dot(N, V), 0.0), 2.4) * wetHere * 0.46;
        vec3 wetSkyReflect = uFogColor * fresnel;

        vec3 lightningBoost = vec3(0.85, 0.92, 1.0) * uLightning * 0.65;
        vec3 litColor = baseColor * (ambient * 0.56 + uSunColor * diffuse * 0.74 + lightningBoost)
                      + uSunColor * (spec + rim)
                      + wetSkyReflect;

        float dist = length(uCameraPos - vWorldPos);
        float fogFactor = clamp((dist - uFogNear) / (uFogFar - uFogNear), 0.0, 1.0);
        vec3 finalColor = mix(litColor, uFogColor, fogFactor);

        gl_FragColor = vec4(finalColor, uAlpha);
      }
      """
        .trimIndent()

    programId = linkProgram(vertexShader, fragmentShader)
    uMvpMatrixLoc = GLES20.glGetUniformLocation(programId, "uVPMatrix")
    uModelMatrixLoc = GLES20.glGetUniformLocation(programId, "uModelMatrix")
    uLightDirLoc = GLES20.glGetUniformLocation(programId, "uLightDir")
    uSunColorLoc = GLES20.glGetUniformLocation(programId, "uSunColor")
    uCameraPosLoc = GLES20.glGetUniformLocation(programId, "uCameraPos")
    uFogColorLoc = GLES20.glGetUniformLocation(programId, "uFogColor")
    uFogNearLoc = GLES20.glGetUniformLocation(programId, "uFogNear")
    uFogFarLoc = GLES20.glGetUniformLocation(programId, "uFogFar")
    uAlphaLoc = GLES20.glGetUniformLocation(programId, "uAlpha")
    uWorldBendXLoc = GLES20.glGetUniformLocation(programId, "uWorldBendX")
    uPlayerZLoc = GLES20.glGetUniformLocation(programId, "uPlayerZ")
    uWetnessLoc = GLES20.glGetUniformLocation(programId, "uWetness")
    uTimeSecLoc = GLES20.glGetUniformLocation(programId, "uTimeSec")
    uWindBendLoc = GLES20.glGetUniformLocation(programId, "uWindBend")
    uLightningLoc = GLES20.glGetUniformLocation(programId, "uLightning")

    aPositionLoc = GLES20.glGetAttribLocation(programId, "aPosition")
    aNormalLoc = GLES20.glGetAttribLocation(programId, "aNormal")
    aColorLoc = GLES20.glGetAttribLocation(programId, "aColor")
  }
}

class SkyShaderProgram {
  val programId: Int
  val aPositionLoc: Int
  val uTopColorLoc: Int
  val uHorizonColorLoc: Int

  init {
    val vertexShader =
      """
      attribute vec2 aPosition;
      varying float vHeight;
      void main() {
        vHeight = clamp(aPosition.y * 0.5 + 0.5, 0.0, 1.0);
        gl_Position = vec4(aPosition, 0.999, 1.0);
      }
      """
        .trimIndent()

    val fragmentShader =
      """
      precision mediump float;
      uniform vec3 uTopColor;
      uniform vec3 uHorizonColor;
      varying float vHeight;
      void main() {
        float t = smoothstep(0.12, 0.96, vHeight);
        vec3 col = mix(uHorizonColor, uTopColor, t);
        gl_FragColor = vec4(col, 1.0);
      }
      """
        .trimIndent()

    programId = linkProgram(vertexShader, fragmentShader)
    aPositionLoc = GLES20.glGetAttribLocation(programId, "aPosition")
    uTopColorLoc = GLES20.glGetUniformLocation(programId, "uTopColor")
    uHorizonColorLoc = GLES20.glGetUniformLocation(programId, "uHorizonColor")
  }
}

class RainShaderProgram {
  val programId: Int
  val uVpMatrixLoc: Int
  val uOriginLoc: Int
  val uTimeLoc: Int
  val uIntensityLoc: Int
  val uWindSlantLoc: Int
  val aPositionLoc: Int

  init {
    val vertexShader =
      """
      uniform mat4 uVPMatrix;
      uniform vec3 uOrigin;
      uniform float uTime;
      uniform float uWindSlant;

      attribute vec4 aPosition; // xyz base + w (0 for top of streak, 1 for bottom)

      void main() {
        float fallSpeed = 26.0;
        float boxH = 16.0;
        float yBase = mod(aPosition.y - uTime * fallSpeed, boxH);
        float slantOffset = uWindSlant * 0.95 - 0.14;
        vec3 pos = vec3(
          uOrigin.x + aPosition.x + aPosition.w * slantOffset,
          yBase - aPosition.w * 0.85,
          uOrigin.z + aPosition.z
        );
        gl_Position = uVPMatrix * vec4(pos, 1.0);
      }
      """
        .trimIndent()

    val fragmentShader =
      """
      precision mediump float;
      uniform float uIntensity;
      void main() {
        gl_FragColor = vec4(0.82, 0.92, 1.0, 0.56 * uIntensity);
      }
      """
        .trimIndent()

    programId = linkProgram(vertexShader, fragmentShader)
    uVpMatrixLoc = GLES20.glGetUniformLocation(programId, "uVPMatrix")
    uOriginLoc = GLES20.glGetUniformLocation(programId, "uOrigin")
    uTimeLoc = GLES20.glGetUniformLocation(programId, "uTime")
    uIntensityLoc = GLES20.glGetUniformLocation(programId, "uIntensity")
    uWindSlantLoc = GLES20.glGetUniformLocation(programId, "uWindSlant")
    aPositionLoc = GLES20.glGetAttribLocation(programId, "aPosition")
  }
}

private fun compileShader(type: Int, code: String): Int {
  val shader = GLES20.glCreateShader(type)
  GLES20.glShaderSource(shader, code)
  GLES20.glCompileShader(shader)
  val status = IntArray(1)
  GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
  if (status[0] == 0) {
    val log = GLES20.glGetShaderInfoLog(shader)
    GLES20.glDeleteShader(shader)
    throw RuntimeException("Shader compile error: $log")
  }
  return shader
}

private fun linkProgram(vertexCode: String, fragmentCode: String): Int {
  val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexCode)
  val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentCode)
  val program = GLES20.glCreateProgram()
  GLES20.glAttachShader(program, vs)
  GLES20.glAttachShader(program, fs)
  GLES20.glLinkProgram(program)
  val status = IntArray(1)
  GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0)
  if (status[0] == 0) {
    val log = GLES20.glGetProgramInfoLog(program)
    GLES20.glDeleteProgram(program)
    throw RuntimeException("Program link error: $log")
  }
  GLES20.glDeleteShader(vs)
  GLES20.glDeleteShader(fs)
  return program
}
