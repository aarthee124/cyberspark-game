package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.gl.RescueRushGLSurfaceView
import com.example.game.model.FlightDirection
import com.example.game.model.GamePhase

@Composable
fun RescueRushScreen(viewModel: RescueRushViewModel) {
  val hud by viewModel.hudState.collectAsStateWithLifecycle()
  val lifecycleOwner = LocalLifecycleOwner.current
  val focusRequester = remember { FocusRequester() }

  LaunchedEffect(hud.phase) {
    if (hud.phase == GamePhase.FLYING) {
      focusRequester.requestFocus()
    }
  }

  BackHandler(enabled = hud.phase != GamePhase.START_SCREEN) {
    when (hud.phase) {
      GamePhase.CHARACTER_SELECT -> viewModel.returnHome()
      GamePhase.FLYING -> viewModel.pauseGame()
      GamePhase.PAUSED -> viewModel.resumeGame()
      GamePhase.GAME_COMPLETED,
      GamePhase.GAME_OVER -> viewModel.returnHome()
      else -> {}
    }
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .focusRequester(focusRequester)
        .focusable()
        .onKeyEvent { event ->
          if (hud.phase != GamePhase.FLYING) return@onKeyEvent false
          val dir =
            when (event.key) {
              Key.DirectionUp -> FlightDirection.UP
              Key.DirectionDown -> FlightDirection.DOWN
              Key.DirectionLeft -> FlightDirection.LEFT
              Key.DirectionRight -> FlightDirection.RIGHT
              else -> null
            } ?: return@onKeyEvent false

          when (event.type) {
            KeyEventType.KeyDown -> {
              viewModel.setDirectionHeld(dir, true)
              true
            }
            KeyEventType.KeyUp -> {
              viewModel.setDirectionHeld(dir, false)
              true
            }
            else -> false
          }
        }
  ) {
    var glViewRef: RescueRushGLSurfaceView? = remember { null }
    AndroidView(
      factory = { ctx ->
        RescueRushGLSurfaceView(ctx, viewModel.engine).also { glViewRef = it }
      },
      modifier = Modifier.fillMaxSize(),
    )

    DisposableEffect(lifecycleOwner) {
      val observer = LifecycleEventObserver { _, event ->
        when (event) {
          Lifecycle.Event.ON_RESUME -> glViewRef?.onResume()
          Lifecycle.Event.ON_PAUSE -> {
            glViewRef?.onPause()
            viewModel.pauseGame()
          }
          else -> {}
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Active Flight, Accident Rescue & Hospital Approach HUD
    AnimatedVisibility(
      visible =
        hud.phase == GamePhase.FLYING ||
          hud.phase == GamePhase.PAUSED ||
          hud.phase == GamePhase.ACCIDENT_RESCUE ||
          hud.phase == GamePhase.HOSPITAL_APPROACH,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      WingdingGameplayHud(
        hud = hud,
        onDirectionHeld = { dir, held -> viewModel.setDirectionHeld(dir, held) },
        onApplyFirstAidClick = { viewModel.applyFirstAidKit() },
        onPauseClick = { viewModel.pauseGame() },
        onToggleMute = { viewModel.toggleMute() },
      )
    }

    // Start Screen
    AnimatedVisibility(
      visible = hud.phase == GamePhase.START_SCREEN,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      StartScreenOverlay(
        hud = hud,
        onChooseHeroClick = { viewModel.openCharacterSelect() },
        onQuickPlayClick = { viewModel.startFlight() },
        onToggleMute = { viewModel.toggleMute() },
      )
    }

    // Character, Outfit & Injured Traveler Customization
    AnimatedVisibility(
      visible = hud.phase == GamePhase.CHARACTER_SELECT,
      enter = fadeIn() + scaleIn(initialScale = 0.96f),
      exit = fadeOut(),
    ) {
      CharacterSelectOverlay(
        hud = hud,
        onSelectHero = { viewModel.selectHeroGender(it) },
        onSelectOutfit = { viewModel.selectOutfitTheme(it) },
        onSelectVictimGender = { viewModel.selectVictimGender(it) },
        onStartFlight = { viewModel.startFlight() },
        onBackClick = { viewModel.returnHome() },
      )
    }

    // Pause Overlay
    AnimatedVisibility(
      visible = hud.phase == GamePhase.PAUSED,
      enter = fadeIn() + scaleIn(initialScale = 0.95f),
      exit = fadeOut(),
    ) {
      PauseOverlay(
        hud = hud,
        onResumeClick = { viewModel.resumeGame() },
        onRestartClick = { viewModel.startFlight() },
        onHomeClick = { viewModel.returnHome() },
      )
    }

    // Game Over Overlay
    AnimatedVisibility(
      visible = hud.phase == GamePhase.GAME_OVER,
      enter = fadeIn() + scaleIn(initialScale = 0.95f),
      exit = fadeOut(),
    ) {
      GameOverOverlay(
        hud = hud,
        onRestartClick = { viewModel.startFlight() },
        onHomeClick = { viewModel.returnHome() },
      )
    }

    // Hospital Completion Overlay
    AnimatedVisibility(
      visible = hud.phase == GamePhase.GAME_COMPLETED,
      enter = fadeIn() + scaleIn(initialScale = 0.94f),
      exit = fadeOut(),
    ) {
      GameCompletedOverlay(
        hud = hud,
        onRestartClick = { viewModel.startFlight() },
        onHomeClick = { viewModel.returnHome() },
      )
    }
  }
}
