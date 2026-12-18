package com.example.game.gl

import android.content.Context
import android.opengl.GLSurfaceView
import com.example.game.engine.WingdingEngine

class RescueRushGLSurfaceView(
  context: Context,
  engine: WingdingEngine,
) : GLSurfaceView(context) {
  init {
    setEGLContextClientVersion(2)
    setEGLConfigChooser(8, 8, 8, 8, 16, 0)
    preserveEGLContextOnPause = true
    setRenderer(RescueRushGLRenderer(engine))
    renderMode = RENDERMODE_CONTINUOUSLY
  }
}
