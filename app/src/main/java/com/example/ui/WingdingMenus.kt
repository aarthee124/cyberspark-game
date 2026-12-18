package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.HeroGender
import com.example.game.model.OutfitTheme
import com.example.game.model.VictimGender
import com.example.game.model.WingdingHudState
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.CoinGold
import com.example.ui.theme.RescueRed
import com.example.ui.theme.SkyBright
import com.example.ui.theme.SkyCobalt
import com.example.ui.theme.SurfaceCardDark
import com.example.ui.theme.TextMutedLight
import com.example.ui.theme.TextOnDark
import com.example.ui.theme.VillageEmerald

@Composable
fun StartScreenOverlay(
  hud: WingdingHudState,
  onChooseHeroClick: () -> Unit,
  onQuickPlayClick: () -> Unit,
  onToggleMute: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(
              Color(0x990B1325),
              Color(0x110B1325),
              Color(0xCC0B1325),
            )
          )
        )
        .safeDrawingPadding()
        .padding(horizontal = 20.dp, vertical = 16.dp)
  ) {
    // Top Brand Header & Sound Toggle
    Row(
      modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = SurfaceCardDark,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, SkyBright.copy(alpha = 0.4f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Rounded.Stars, contentDescription = null, tint = CoinGold, modifier = Modifier.size(18.dp))
          Text(
            text = "Best Score: ${hud.bestScore}",
            style = MaterialTheme.typography.labelLarge,
            color = TextOnDark,
          )
        }
      }

      Surface(
        color = SurfaceCardDark,
        shape = CircleShape,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
      ) {
        IconButton(
          onClick = onToggleMute,
          modifier = Modifier.testTag("start_mute_button"),
        ) {
          Icon(
            imageVector = if (hud.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = stringResource(R.string.cd_sound),
            tint = TextOnDark,
          )
        }
      }
    }

    // Center-Top Title Banner leaving 3D winged character visible below
    Column(
      modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(top = 60.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = stringResource(R.string.game_title),
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.ExtraBold,
        color = TextOnDark,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = stringResource(R.string.game_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = SkyBright,
        textAlign = TextAlign.Center,
      )
    }

    // Bottom Call-to-Action Card
    Card(
      modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 520.dp).fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = SurfaceCardDark),
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Hero: ${hud.heroGender.displayName} • ${hud.outfitTheme.title}",
          style = MaterialTheme.typography.labelLarge,
          color = TextMutedLight,
        )

        Button(
          onClick = onChooseHeroClick,
          modifier = Modifier.fillMaxWidth().height(54.dp).testTag("select_hero_button"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = SkyCobalt),
        ) {
          Icon(Icons.Rounded.Person, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_select_hero), fontWeight = FontWeight.Bold)
        }

        Button(
          onClick = onQuickPlayClick,
          modifier = Modifier.fillMaxWidth().height(54.dp).testTag("start_play_button"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = VillageEmerald),
        ) {
          Icon(Icons.Rounded.FlightTakeoff, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_start_flight), fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun CharacterSelectOverlay(
  hud: WingdingHudState,
  onSelectHero: (HeroGender) -> Unit,
  onSelectOutfit: (OutfitTheme) -> Unit,
  onSelectVictimGender: (VictimGender) -> Unit,
  onStartFlight: () -> Unit,
  onBackClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(
              Color(0x550B1325),
              Color(0x110B1325),
              Color(0xEE0B1325),
            )
          )
        )
        .safeDrawingPadding()
        .padding(16.dp)
  ) {
    // Top Back + Title
    Row(
      modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(color = SurfaceCardDark, shape = CircleShape) {
        IconButton(onClick = onBackClick, modifier = Modifier.testTag("back_home_button")) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextOnDark)
        }
      }
      Text(
        text = "Customize Your Winged Hero",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = TextOnDark,
      )
    }

    // Bottom Customization Sheet (keeps 3D preview visible above)
    Card(
      modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 580.dp).fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = SurfaceCardDark),
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, SkyBright.copy(alpha = 0.25f)),
    ) {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Character (Girl / Boy)", style = MaterialTheme.typography.labelLarge, color = SkyBright)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          HeroGender.entries.forEach { gender ->
            val selected = hud.heroGender == gender
            Surface(
              modifier =
                Modifier.weight(1f)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onSelectHero(gender) }
                  .testTag(if (gender == HeroGender.GIRL) "hero_girl_card" else "hero_boy_card"),
              color = if (selected) SkyCobalt.copy(alpha = 0.45f) else Color(0xFF1E293B),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.5.dp, if (selected) SkyBright else Color.White.copy(alpha = 0.14f)),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "${gender.name} • ${gender.displayName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextOnDark,
                  )
                  if (selected) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SkyBright, modifier = Modifier.size(18.dp))
                  }
                }
                Text(gender.subtitle, style = MaterialTheme.typography.bodySmall, color = TextMutedLight)
              }
            }
          }
        }

        Text("Flight Outfit", style = MaterialTheme.typography.labelLarge, color = SkyBright)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutfitTheme.entries.forEach { theme ->
            val selected = hud.outfitTheme == theme
            Surface(
              modifier =
                Modifier.weight(1f)
                  .height(52.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onSelectOutfit(theme) }
                  .testTag("outfit_${theme.name.lowercase()}"),
              color = if (selected) Color(theme.primaryHex).copy(alpha = 0.35f) else Color(0xFF1E293B),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(2.dp, if (selected) Color.White else Color.White.copy(alpha = 0.15f)),
            ) {
              Column(
                modifier = Modifier.fillMaxSize().padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Box(
                  modifier =
                    Modifier.size(18.dp)
                      .clip(CircleShape)
                      .background(Color(theme.primaryHex))
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = theme.title.substringBefore(" "),
                  style = MaterialTheme.typography.labelSmall,
                  color = TextOnDark,
                )
              }
            }
          }
        }

        Text("Injured Traveler to Rescue", style = MaterialTheme.typography.labelLarge, color = SkyBright)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          VictimGender.entries.forEach { vg ->
            val selected = hud.victimGender == vg
            OutlinedButton(
              onClick = { onSelectVictimGender(vg) },
              modifier =
                Modifier.weight(1f)
                  .height(48.dp)
                  .testTag("victim_${vg.name.lowercase()}"),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.5.dp, if (selected) CoinGold else Color.White.copy(alpha = 0.25f)),
              colors =
                ButtonDefaults.outlinedButtonColors(
                  containerColor = if (selected) CoinGold.copy(alpha = 0.22f) else Color.Transparent,
                  contentColor = TextOnDark,
                ),
            ) {
              Text(vg.displayName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
          }
        }

        Button(
          onClick = onStartFlight,
          modifier = Modifier.fillMaxWidth().height(54.dp).testTag("take_flight_button"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = VillageEmerald),
        ) {
          Icon(Icons.Rounded.FlightTakeoff, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_start_flight), fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun PauseOverlay(
  hud: WingdingHudState,
  onResumeClick: () -> Unit,
  onRestartClick: () -> Unit,
  onHomeClick: () -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize().background(Color(0x99080E1A)).safeDrawingPadding().padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = SurfaceCardDark),
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, SkyBright.copy(alpha = 0.3f)),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = stringResource(R.string.label_paused),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = TextOnDark,
        )
        Text(
          text = "${hud.environment.title} • Score: ${hud.currentScore}",
          style = MaterialTheme.typography.bodyMedium,
          color = TextMutedLight,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Button(
          onClick = onResumeClick,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resume_button"),
          colors = ButtonDefaults.buttonColors(containerColor = VillageEmerald),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_resume), fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = onRestartClick,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_restart_button"),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = TextOnDark),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_restart))
        }
        OutlinedButton(
          onClick = onHomeClick,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_home_button"),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = TextOnDark),
        ) {
          Icon(Icons.Rounded.Home, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_home))
        }
      }
    }
  }
}

@Composable
fun GameOverOverlay(
  hud: WingdingHudState,
  onRestartClick: () -> Unit,
  onHomeClick: () -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize().background(Color(0xAA0A0F1E)).safeDrawingPadding().padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = SurfaceCardDark),
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.5.dp, RescueRed.copy(alpha = 0.65f)),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = stringResource(R.string.label_game_over),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = RescueRed,
        )
        Text(
          text = hud.failureReason.ifEmpty { "Storm forces overwhelmed your flight." },
          style = MaterialTheme.typography.bodyMedium,
          color = TextMutedLight,
          textAlign = TextAlign.Center,
        )
        Text(
          text = "Score: ${hud.currentScore} • Best: ${hud.bestScore}",
          style = MaterialTheme.typography.titleMedium,
          color = CoinGold,
          fontWeight = FontWeight.Bold,
        )
        Button(
          onClick = onRestartClick,
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("gameover_restart_button"),
          colors = ButtonDefaults.buttonColors(containerColor = SkyCobalt),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_restart), fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = onHomeClick,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("gameover_home_button"),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = TextOnDark),
        ) {
          Icon(Icons.Rounded.Home, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_home))
        }
      }
    }
  }
}

@Composable
fun GameCompletedOverlay(
  hud: WingdingHudState,
  onRestartClick: () -> Unit,
  onHomeClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color(0x990A1324))
        .safeDrawingPadding()
        .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = SurfaceCardDark),
      shape = RoundedCornerShape(26.dp),
      border = BorderStroke(1.5.dp, VillageEmerald.copy(alpha = 0.7f)),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(color = VillageEmerald.copy(alpha = 0.2f), shape = CircleShape) {
          Icon(
            Icons.Rounded.LocalHospital,
            contentDescription = null,
            tint = VillageEmerald,
            modifier = Modifier.padding(14.dp).size(36.dp),
          )
        }
        Text(
          text = stringResource(R.string.label_mission_complete),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.ExtraBold,
          color = TextOnDark,
          textAlign = TextAlign.Center,
        )
        Text(
          text = "Emergency medical teams & ambulance crew are caring for the ${hud.victimGender.displayName.lowercase()}.",
          style = MaterialTheme.typography.bodyMedium,
          color = TextMutedLight,
          textAlign = TextAlign.Center,
        )

        Surface(
          color = AsphaltDark.copy(alpha = 0.7f),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.4f)),
        ) {
          Text(
            text = "\"${stringResource(R.string.ending_quote)}\"",
            style = MaterialTheme.typography.titleMedium,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.SemiBold,
            color = CoinGold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          StatMini("Score", "${hud.currentScore}", Icons.Rounded.Stars, CoinGold)
          StatMini("Energy", "${hud.energyPointsCollected}", Icons.Rounded.Bolt, SkyBright)
          StatMini("Health", "${hud.health}%", Icons.Rounded.MedicalServices, VillageEmerald)
        }

        Spacer(modifier = Modifier.height(4.dp))
        Button(
          onClick = onRestartClick,
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("completed_restart_button"),
          colors = ButtonDefaults.buttonColors(containerColor = VillageEmerald),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_restart), fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = onHomeClick,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("completed_home_button"),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = TextOnDark),
        ) {
          Icon(Icons.Rounded.Home, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_home))
        }
      }
    }
  }
}

@Composable
private fun StatMini(
  label: String,
  value: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  tint: Color,
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextOnDark)
    Text(label, style = MaterialTheme.typography.labelSmall, color = TextMutedLight)
  }
}
