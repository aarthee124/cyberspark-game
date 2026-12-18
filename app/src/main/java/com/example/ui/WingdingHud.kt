package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.FlightDirection
import com.example.game.model.GamePhase
import com.example.game.model.WingdingHudState
import com.example.ui.theme.CoinGold
import com.example.ui.theme.RescueRed
import com.example.ui.theme.SkyBright
import com.example.ui.theme.SurfaceCardDark
import com.example.ui.theme.TextMutedLight
import com.example.ui.theme.TextOnDark
import com.example.ui.theme.VillageEmerald
import kotlin.math.abs

@Composable
fun WingdingGameplayHud(
  hud: WingdingHudState,
  onDirectionHeld: (FlightDirection, Boolean) -> Unit,
  onApplyFirstAidClick: () -> Unit,
  onPauseClick: () -> Unit,
  onToggleMute: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .safeDrawingPadding()
        .padding(horizontal = 14.dp, vertical = 12.dp)
  ) {
    // Top Status & Progress Cluster
    Column(
      modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        // Health, Energy & Backpack First-Aid Kits
        Surface(
          color = SurfaceCardDark,
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
          modifier = Modifier.widthIn(max = 260.dp),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            StatusGaugeRow(
              icon = Icons.Rounded.Favorite,
              tint = RescueRed,
              value = hud.health,
              maxValue = hud.maxHealth,
              label = "HP ${hud.health}%",
            )
            StatusGaugeRow(
              icon = Icons.Rounded.Bolt,
              tint = CoinGold,
              value = hud.energy,
              maxValue = hud.maxEnergy,
              label = "EN ${hud.energy}%",
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                Icons.Rounded.MedicalServices,
                contentDescription = stringResource(R.string.cd_first_aid),
                tint = VillageEmerald,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Bag Kits: ${hud.firstAidKitsInBag}  •  Score: ${hud.currentScore}",
                style = MaterialTheme.typography.labelMedium,
                color = TextOnDark,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        // Mute & Pause Buttons (>= 48.dp touch targets)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Surface(
            color = SurfaceCardDark,
            shape = CircleShape,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
          ) {
            IconButton(onClick = onToggleMute, modifier = Modifier.testTag("hud_mute_button")) {
              Icon(
                imageVector =
                  if (hud.isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                  else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = stringResource(R.string.cd_sound),
                tint = TextOnDark,
              )
            }
          }
          Surface(
            color = SurfaceCardDark,
            shape = CircleShape,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
          ) {
            IconButton(onClick = onPauseClick, modifier = Modifier.testTag("pause_button")) {
              Icon(
                imageVector = Icons.Rounded.Pause,
                contentDescription = stringResource(R.string.cd_pause),
                tint = TextOnDark,
              )
            }
          }
        }
      }

      // Environment Banner + Destination Progress Bar
      Surface(
        color = SurfaceCardDark,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SkyBright.copy(alpha = 0.3f)),
        modifier = Modifier.widthIn(max = 460.dp).align(Alignment.CenterHorizontally).fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = hud.environment.title,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = SkyBright,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Rounded.Air, contentDescription = null, tint = TextMutedLight, modifier = Modifier.size(14.dp))
              Text(
                text = "${hud.flightSpeedMps.toInt()} m/s" +
                  if (abs(hud.windResistanceX) > 0.8f) " • Crosswind" else "",
                style = MaterialTheme.typography.labelSmall,
                color = TextMutedLight,
              )
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          LinearProgressIndicator(
            progress = { hud.progressFraction },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
            color = VillageEmerald,
            trackColor = Color.White.copy(alpha = 0.16f),
          )
        }
      }

      // Dynamic Flight Alert Toast
      if (hud.statusAlert.isNotEmpty() && hud.phase == GamePhase.FLYING) {
        Surface(
          color = Color(0xD91E293B),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.55f)),
          modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
          Text(
            text = hud.statusAlert,
            style = MaterialTheme.typography.labelLarge,
            color = CoinGold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
          )
        }
      }
    }

    // Accident Rescue Caption + Interactive First-Aid Kit Action
    if (hud.phase == GamePhase.ACCIDENT_RESCUE || hud.phase == GamePhase.HOSPITAL_APPROACH) {
      Column(
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp).widthIn(max = 420.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (hud.rescueCaption.isNotEmpty()) {
          Surface(
            color = SurfaceCardDark,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, SkyBright.copy(alpha = 0.45f)),
          ) {
            Text(
              text = hud.rescueCaption,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = TextOnDark,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            )
          }
        }
        if (hud.awaitFirstAidConfirm) {
          Button(
            onClick = onApplyFirstAidClick,
            modifier = Modifier.fillMaxWidth().height(56.dp).testTag("apply_first_aid_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RescueRed),
          ) {
            Icon(Icons.Rounded.MedicalServices, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "${stringResource(R.string.action_use_kit)} (${hud.firstAidKitsInBag})",
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    // Strict 4 On-Screen Directional Arrow Buttons (NO swipe or tap-to-move)
    if (hud.phase == GamePhase.FLYING) {
      Row(
        modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        // Left & Right Steering Arrows
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          DirectionalArrowButton(
            direction = FlightDirection.LEFT,
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDesc = stringResource(R.string.cd_left),
            tag = "dir_left_button",
            onDirectionHeld = onDirectionHeld,
          )
          DirectionalArrowButton(
            direction = FlightDirection.RIGHT,
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDesc = stringResource(R.string.cd_right),
            tag = "dir_right_button",
            onDirectionHeld = onDirectionHeld,
          )
        }

        // Up & Down Altitude Arrows
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          DirectionalArrowButton(
            direction = FlightDirection.UP,
            icon = Icons.Rounded.KeyboardArrowUp,
            contentDesc = stringResource(R.string.cd_up),
            tag = "dir_up_button",
            onDirectionHeld = onDirectionHeld,
          )
          DirectionalArrowButton(
            direction = FlightDirection.DOWN,
            icon = Icons.Rounded.KeyboardArrowDown,
            contentDesc = stringResource(R.string.cd_down),
            tag = "dir_down_button",
            onDirectionHeld = onDirectionHeld,
          )
        }
      }
    }
  }
}

@Composable
private fun StatusGaugeRow(
  icon: ImageVector,
  tint: Color,
  value: Int,
  maxValue: Int,
  label: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
    LinearProgressIndicator(
      progress = { (value.toFloat() / maxValue.coerceAtLeast(1)).coerceIn(0f, 1f) },
      modifier = Modifier.width(105.dp).height(7.dp).clip(RoundedCornerShape(4.dp)),
      color = tint,
      trackColor = Color.White.copy(alpha = 0.16f),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = TextOnDark,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun DirectionalArrowButton(
  direction: FlightDirection,
  icon: ImageVector,
  contentDesc: String,
  tag: String,
  onDirectionHeld: (FlightDirection, Boolean) -> Unit,
) {
  var pressed by remember { mutableStateOf(false) }

  DisposableEffect(Unit) {
    onDispose { onDirectionHeld(direction, false) }
  }

  Surface(
    color = if (pressed) SkyBright.copy(alpha = 0.55f) else SurfaceCardDark,
    shape = CircleShape,
    border = BorderStroke(1.5.dp, if (pressed) Color.White else SkyBright.copy(alpha = 0.55f)),
    modifier =
      Modifier.size(64.dp)
        .testTag(tag)
        .semantics {
          contentDescription = contentDesc
          role = Role.Button
        }
        .pointerInput(direction) {
          awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            pressed = true
            onDirectionHeld(direction, true)
            waitForUpOrCancellation()
            pressed = false
            onDirectionHeld(direction, false)
          }
        },
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDesc,
        tint = TextOnDark,
        modifier = Modifier.size(34.dp),
      )
    }
  }
}
