package com.example.game.model

enum class GamePhase {
  START_SCREEN,
  CHARACTER_SELECT,
  FLYING,
  PAUSED,
  ACCIDENT_RESCUE,
  HOSPITAL_APPROACH,
  GAME_COMPLETED,
  GAME_OVER,
}

enum class HeroGender(val displayName: String, val subtitle: String) {
  GIRL("Skyra", "Long flowing hair • Agile eagle wings"),
  BOY("Kael", "Modern styled hair • Bold eagle wings"),
}

enum class VictimGender(val displayName: String) {
  FEMALE("Female Traveler"),
  MALE("Male Traveler"),
}

enum class OutfitTheme(
  val title: String,
  val primaryHex: Int,
  val secondaryHex: Int,
  val pantsHex: Int,
  val bootsHex: Int,
) {
  SKY_ADVENTURER("Sky Adventurer", 0xFF0EA5E9.toInt(), 0xFFF8FAFC.toInt(), 0xFF1E3A5F.toInt(), 0xFF334155.toInt()),
  CRIMSON_HERO("Crimson Hero", 0xFFE11D48.toInt(), 0xFFFDE68A.toInt(), 0xFF1E293B.toInt(), 0xFF451A03.toInt()),
  EMERALD_RANGER("Emerald Ranger", 0xFF059669.toInt(), 0xFFD9F99D.toInt(), 0xFF3F2E21.toInt(), 0xFF292524.toInt()),
  MIDNIGHT_GOLD("Midnight Gold", 0xFF1E1B4B.toInt(), 0xFFFBBF24.toInt(), 0xFF0F172A.toInt(), 0xFF1E293B.toInt()),
}

enum class WingdingEnv(
  val index: Int,
  val title: String,
  val subtitle: String,
) {
  PEACEFUL_NATURE(0, "Peaceful Nature", "Green mountains, waterfalls & gentle skies"),
  HEAVY_RAIN(1, "Heavy Rain", "Dark storm clouds, rainfall & lightning"),
  WIND_STORM(2, "Strong Wind & Storm", "Fierce gusts, bending trees & flying debris"),
  ACCIDENT_VALLEY(3, "Road Clearing", "Injured traveler ahead — prepare to land"),
  HOSPITAL_ZONE(4, "City Hospital", "Emergency teams & ambulance waiting"),
}

enum class FlightDirection {
  UP,
  DOWN,
  LEFT,
  RIGHT,
}

enum class RescueSequenceStep {
  SPOTTING_VICTIM,
  DESCENDING,
  LANDING_FOLD_WINGS,
  APPROACHING_VICTIM,
  APPLYING_FIRST_AID,
  TAKING_OFF_AGAIN,
}

enum class SkyCollectibleType {
  FIRST_AID_KIT,
  ENERGY_ORB,
}

data class SkyCollectible(
  val id: Int,
  val x: Float,
  val y: Float,
  val z: Float,
  val type: SkyCollectibleType,
  var collected: Boolean = false,
)

enum class SkyObstacleType {
  DARK_STORM_CLOUD,
  MOUNTAIN_SPIRE,
  WIND_DEBRIS_LOG,
}

data class SkyObstacle(
  val id: Int,
  val x: Float,
  val y: Float,
  val z: Float,
  val radiusX: Float,
  val radiusY: Float,
  val type: SkyObstacleType,
  var hit: Boolean = false,
)

data class WingdingHudState(
  val phase: GamePhase = GamePhase.START_SCREEN,
  val heroGender: HeroGender = HeroGender.GIRL,
  val outfitTheme: OutfitTheme = OutfitTheme.SKY_ADVENTURER,
  val victimGender: VictimGender = VictimGender.FEMALE,
  val environment: WingdingEnv = WingdingEnv.PEACEFUL_NATURE,
  val elapsedSec: Float = 0f,
  val totalDurationSec: Float = 40f,
  val progressFraction: Float = 0f,
  val health: Int = 100,
  val maxHealth: Int = 100,
  val energy: Int = 100,
  val maxEnergy: Int = 100,
  val firstAidKitsInBag: Int = 0,
  val energyPointsCollected: Int = 0,
  val flightSpeedMps: Float = 22f,
  val windResistanceX: Float = 0f,
  val altitudeY: Float = 4.5f,
  val rescueStep: RescueSequenceStep = RescueSequenceStep.SPOTTING_VICTIM,
  val rescueCaption: String = "",
  val awaitFirstAidConfirm: Boolean = false,
  val statusAlert: String = "",
  val failureReason: String = "",
  val bestScore: Int = 0,
  val currentScore: Int = 0,
  val isMuted: Boolean = false,
)
