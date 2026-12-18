package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.example.game.audio.RescueAudioEngine
import com.example.game.engine.WingdingEngine
import com.example.game.model.FlightDirection
import com.example.game.model.HeroGender
import com.example.game.model.OutfitTheme
import com.example.game.model.VictimGender
import com.example.game.model.WingdingHudState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RescueRushViewModel(application: Application) : AndroidViewModel(application) {
  private val prefs =
    application.getSharedPreferences("wingding_adventure_prefs", Context.MODE_PRIVATE)

  private val audioEngine = RescueAudioEngine()

  private val _hudState = MutableStateFlow(WingdingHudState())
  val hudState: StateFlow<WingdingHudState> = _hudState.asStateFlow()

  val engine: WingdingEngine =
    WingdingEngine(prefs, audioEngine) { updated ->
      _hudState.value = updated
    }

  init {
    _hudState.value = engine.getInitialHudState()
  }

  fun openCharacterSelect() = engine.openCharacterSelect()

  fun returnHome() = engine.returnHome()

  fun selectHeroGender(gender: HeroGender) = engine.selectHeroGender(gender)

  fun selectOutfitTheme(theme: OutfitTheme) = engine.selectOutfitTheme(theme)

  fun selectVictimGender(gender: VictimGender) = engine.selectVictimGender(gender)

  fun startFlight() = engine.startFlight()

  fun pauseGame() = engine.pauseGame()

  fun resumeGame() = engine.resumeGame()

  fun toggleMute() = engine.toggleMute()

  fun setDirectionHeld(direction: FlightDirection, isHeld: Boolean) =
    engine.setDirectionHeld(direction, isHeld)

  fun applyFirstAidKit() = engine.applyFirstAidKit()

  override fun onCleared() {
    super.onCleared()
    audioEngine.release()
  }
}
