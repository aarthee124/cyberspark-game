package com.example.game.gl

import com.example.game.model.VictimGender
import com.example.game.model.WingdingEnv

/**
 * Builds distinct 3D world terrain chunks, waterfalls, storm clouds, wind-bending tree meshes,
 * the accident road clearing (with male or female injured traveler), and the City Hospital + Ambulance scene.
 */
object WingdingSceneryBuilder {
  const val CHUNK_LENGTH = 40f

  fun buildEnvChunk(env: WingdingEnv, variant: Int): GlMesh {
    val mb = MeshBuilder()
    when (env) {
      WingdingEnv.PEACEFUL_NATURE -> buildPeacefulNatureChunk(mb, variant)
      WingdingEnv.HEAVY_RAIN -> buildHeavyRainChunk(mb, variant)
      WingdingEnv.WIND_STORM -> buildWindStormChunk(mb, variant)
      WingdingEnv.ACCIDENT_VALLEY -> buildAccidentApproachChunk(mb)
      WingdingEnv.HOSPITAL_ZONE -> buildHospitalApproachChunk(mb)
    }
    return mb.build()
  }

  private fun buildPeacefulNatureChunk(mb: MeshBuilder, variant: Int) {
    val lushGrass = Rgb.hex(0x4ADE80)
    val meadow = Rgb.hex(0x22C55E)
    val riverBlue = Rgb.hex(0x0EA5E9)
    val foam = Rgb.hex(0xE0F2FE)
    val mountainGreen = Rgb.hex(0x15803D)
    val mountainRock = Rgb.hex(0x64748B)
    val cliff = Rgb.hex(0x475569)

    // Valley grass floor & winding river down the center-left
    mb.addBox(0f, -0.25f, 0f, 56f, 0.5f, CHUNK_LENGTH, lushGrass)
    mb.addBox(-4.5f, 0.01f, 0f, 6.2f, 0.06f, CHUNK_LENGTH, riverBlue)
    mb.addBox(-7.7f, 0.02f, 0f, 0.7f, 0.08f, CHUNK_LENGTH, meadow)
    mb.addBox(-1.3f, 0.02f, 0f, 0.7f, 0.08f, CHUNK_LENGTH, meadow)

    // Scenic valley trail on the right
    mb.addBox(5.5f, 0.02f, 0f, 4.2f, 0.05f, CHUNK_LENGTH, Rgb.hex(0xD6C3A5))

    // Green mountain peaks framing both sides
    mb.addCone(-21f, 7.5f, -8f, 10.5f, 16f, mountainGreen, segments = 8)
    mb.addCone(-19f, 6.0f, 11f, 9.2f, 13f, meadow, segments = 8)
    mb.addCone(21f, 8.2f, -4f, 11.0f, 17f, mountainGreen, segments = 8)
    mb.addCone(20f, 5.8f, 13f, 8.8f, 12f, mountainRock, segments = 8)

    // Sparkling 3D Waterfall pouring off the mountain into the river!
    val wfSide = if (variant % 2 == 0) -1f else 1f
    val cliffX = wfSide * 14.5f
    mb.addBox(cliffX, 5.0f, 0f, 5.0f, 10.0f, 8.5f, cliff)
    mb.addBox(cliffX - wfSide * 2.55f, 5.0f, 0f, 0.35f, 9.8f, 3.2f, riverBlue)
    mb.addBox(cliffX - wfSide * 2.68f, 4.6f, 0f, 0.25f, 9.2f, 2.0f, foam)
    // Foamy plunge pool & stream connecting into the river
    mb.addEllipsoid(cliffX - wfSide * 3.8f, 0.08f, 0f, 2.4f, 0.28f, 2.6f, foam, stacks = 5, slices = 8)
    mb.addBox(wfSide * 3.5f, 0.015f, 0f, 11f, 0.04f, 2.4f, riverBlue)
  }

  private fun buildHeavyRainChunk(mb: MeshBuilder, variant: Int) {
    val wetGrass = Rgb.hex(0x1E4631)
    val darkRoad = Rgb.hex(0x1E293B)
    val lanePaint = Rgb.hex(0x94A3B8)
    val ridgeDark = Rgb.hex(0x273549)
    val slatePeak = Rgb.hex(0x334155)
    val puddle = Rgb.hex(0x38BDF8)

    mb.addBox(0f, -0.25f, 0f, 56f, 0.5f, CHUNK_LENGTH, wetGrass)
    mb.addBox(0f, 0.02f, 0f, 9.2f, 0.06f, CHUNK_LENGTH, darkRoad)
    for (zOff in -15..15 step 10) {
      mb.addBox(0f, 0.06f, zOff.toFloat(), 0.28f, 0.02f, 4.5f, lanePaint)
    }
    // Rainwater roadside puddles reflecting storm light
    mb.addEllipsoid(-2.6f, 0.04f, -6f + variant * 4f, 1.4f, 0.03f, 2.3f, puddle, stacks = 4, slices = 8)
    mb.addEllipsoid(2.9f, 0.04f, 9f - variant * 3f, 1.2f, 0.03f, 2.0f, puddle, stacks = 4, slices = 8)

    // Steep rain-drenched slate ridges
    mb.addCone(-20f, 7.2f, -6f, 10f, 15f, ridgeDark, segments = 8)
    mb.addCone(21f, 7.8f, 6f, 10.5f, 16f, slatePeak, segments = 8)
  }

  private fun buildWindStormChunk(mb: MeshBuilder, variant: Int) {
    val stormEarth = Rgb.hex(0x2D3B2B)
    val canyonRoad = Rgb.hex(0x334155)
    val crag = Rgb.hex(0x1F2937)
    val rockAccent = Rgb.hex(0x475569)

    mb.addBox(0f, -0.25f, 0f, 56f, 0.5f, CHUNK_LENGTH, stormEarth)
    mb.addBox(0f, 0.02f, 0f, 8.6f, 0.06f, CHUNK_LENGTH, canyonRoad)
    mb.addBox(-4.5f, 0.04f, 0f, 0.5f, 0.08f, CHUNK_LENGTH, Rgb.hex(0x78350F))
    mb.addBox(4.5f, 0.04f, 0f, 0.5f, 0.08f, CHUNK_LENGTH, Rgb.hex(0x78350F))

    // Dramatic windswept canyon crags
    val shift = if (variant % 2 == 0) 2f else -2f
    mb.addCone(-19f + shift, 8.5f, -5f, 9.5f, 18f, crag, segments = 7)
    mb.addCone(19f - shift, 8.0f, 8f, 9.2f, 17f, rockAccent, segments = 7)
  }

  private fun buildAccidentApproachChunk(mb: MeshBuilder) {
    val meadow = Rgb.hex(0x2D5A3C)
    val road = Rgb.hex(0x334155)
    val stripe = Rgb.hex(0xFACC15)

    mb.addBox(0f, -0.25f, 0f, 56f, 0.5f, CHUNK_LENGTH, meadow)
    mb.addBox(0f, 0.02f, 0f, 9.5f, 0.06f, CHUNK_LENGTH, road)
    for (zOff in -14..14 step 8) {
      mb.addBox(0f, 0.06f, zOff.toFloat(), 0.25f, 0.02f, 3.8f, stripe)
    }
    mb.addCone(-20f, 6.2f, 0f, 9.5f, 13f, Rgb.hex(0x1E4631), segments = 8)
    mb.addCone(20f, 6.2f, 0f, 9.5f, 13f, Rgb.hex(0x1E4631), segments = 8)
  }

  private fun buildHospitalApproachChunk(mb: MeshBuilder) {
    val lawn = Rgb.hex(0x34D399)
    val avenue = Rgb.hex(0x475569)
    val sidewalk = Rgb.hex(0xCBD5E1)

    mb.addBox(0f, -0.25f, 0f, 60f, 0.5f, CHUNK_LENGTH, lawn)
    mb.addBox(0f, 0.02f, 0f, 11.0f, 0.06f, CHUNK_LENGTH, avenue)
    mb.addBox(-6.8f, 0.08f, 0f, 2.6f, 0.14f, CHUNK_LENGTH, sidewalk)
    mb.addBox(6.8f, 0.08f, 0f, 2.6f, 0.14f, CHUNK_LENGTH, sidewalk)
  }

  /**
   * Builds a local-origin tree mesh (base at y = 0) so WorldShaderProgram's uWindBend
   * bends its trunk & canopy smoothly with height during WIND_STORM!
   */
  fun buildPineTreeMesh(canopyHex: Int): GlMesh {
    val mb = MeshBuilder()
    val trunk = Rgb.hex(0x5C3A21)
    val foliage = Rgb.hex(canopyHex)
    val foliageLight = foliage.shade(1.12f)
    mb.addCylinder(0f, 1.4f, 0f, 0.24f, 0.14f, 2.8f, trunk, segments = 8)
    mb.addCone(0f, 3.3f, 0f, 1.45f, 2.5f, foliage, segments = 9)
    mb.addCone(0f, 4.7f, 0f, 1.10f, 2.1f, foliageLight, segments = 9)
    mb.addCone(0f, 5.9f, 0f, 0.72f, 1.6f, foliage, segments = 8)
    return mb.build()
  }

  fun buildLeafDebrisMesh(): GlMesh {
    val mb = MeshBuilder()
    mb.addEllipsoid(0f, 0f, 0f, 0.20f, 0.025f, 0.11f, Rgb.hex(0xD97706), stacks = 4, slices = 6, rotZDeg = 18f)
    mb.addEllipsoid(0.35f, 0.14f, -0.2f, 0.16f, 0.02f, 0.09f, Rgb.hex(0x65A30D), stacks = 4, slices = 6, rotXDeg = 22f)
    mb.addEllipsoid(-0.30f, -0.10f, 0.25f, 0.18f, 0.02f, 0.10f, Rgb.hex(0xB45309), stacks = 4, slices = 6, rotYDeg = 35f)
    return mb.build()
  }

  fun buildBirdBodyMesh(): GlMesh {
    val mb = MeshBuilder()
    val body = Rgb.hex(0xF8FAFC)
    val beak = Rgb.hex(0xF59E0B)
    mb.addEllipsoid(0f, 0f, 0f, 0.11f, 0.10f, 0.30f, body, stacks = 6, slices = 8)
    mb.addCone(0f, 0.01f, -0.34f, 0.045f, 0.14f, beak, segments = 6, rotXDeg = -90f)
    return mb.build()
  }

  fun buildBirdWingMesh(side: Float): GlMesh {
    val mb = MeshBuilder()
    mb.addEllipsoid(side * 0.26f, 0f, -0.02f, 0.28f, 0.02f, 0.13f, Rgb.hex(0xE2E8F0), stacks = 4, slices = 6)
    return mb.build()
  }

  fun buildAccidentSitePropsMesh(): GlMesh {
    val mb = MeshBuilder()
    val bikeRed = Rgb.hex(0xDC2626)
    val tire = Rgb.hex(0x111827)
    val coneOrange = Rgb.hex(0xF97316)
    val coneWhite = Rgb.hex(0xF8FAFC)

    // Tipped scooter/motorbike on road edge (x = -1.6f)
    mb.addBox(-1.6f, 0.28f, 0.8f, 1.35f, 0.26f, 0.45f, bikeRed, rzDeg = 22f, ryDeg = 28f)
    mb.addCylinder(-2.2f, 0.24f, 1.0f, 0.26f, 0.26f, 0.14f, tire, segments = 10, rxDeg = 72f)
    mb.addCylinder(-1.0f, 0.22f, 0.6f, 0.26f, 0.26f, 0.14f, tire, segments = 10, rxDeg = 72f)

    // Hazard cones nearby
    for (cx in floatArrayOf(-3.1f, 2.8f)) {
      mb.addCone(cx, 0.35f, 2.4f, 0.24f, 0.68f, coneOrange, segments = 8)
      mb.addBox(cx, 0.36f, 2.4f, 0.26f, 0.12f, 0.26f, coneWhite)
    }
    return mb.build()
  }

  fun buildInjuredVictimMesh(gender: VictimGender): GlMesh {
    val mb = MeshBuilder()
    val skin = Rgb.hex(0xE8B496)
    val jacket = if (gender == VictimGender.FEMALE) Rgb.hex(0xEC4899) else Rgb.hex(0x0284C7)
    val pants = Rgb.hex(0x1E293B)
    val hair = if (gender == VictimGender.FEMALE) Rgb.hex(0x452719) else Rgb.hex(0x1C1917)
    val bandage = Rgb.hex(0xF8FAFC)

    // Seated / resting injured posture on the road clearing (center at 0, 0, 0)
    mb.addEllipsoid(0f, 0.20f, 0f, 0.18f, 0.14f, 0.16f, pants, stacks = 6, slices = 10)
    // Outstretched injured legs (+Z forward) with white bandage on knee
    mb.addCylinder(-0.10f, 0.14f, 0.38f, 0.075f, 0.065f, 0.72f, pants, segments = 8, rxDeg = 85f)
    mb.addCylinder(0.10f, 0.14f, 0.38f, 0.075f, 0.065f, 0.72f, pants, segments = 8, rxDeg = 85f)
    mb.addCylinder(0.10f, 0.16f, 0.42f, 0.082f, 0.082f, 0.18f, bandage, segments = 8, rxDeg = 85f)

    // Slightly slumped torso
    mb.addCylinder(0f, 0.48f, -0.08f, 0.14f, 0.16f, 0.50f, jacket, segments = 10, rxDeg = -18f)
    // Arm cradling knee
    mb.addCylinder(-0.20f, 0.42f, 0.10f, 0.045f, 0.05f, 0.44f, jacket, segments = 8, rxDeg = 42f)
    mb.addCylinder(0.20f, 0.42f, 0.10f, 0.045f, 0.05f, 0.44f, jacket, segments = 8, rxDeg = 42f)

    // Head & hair
    mb.addSphere(0f, 0.84f, -0.14f, 0.14f, skin, stacks = 8, slices = 10)
    mb.addSphere(0f, 0.89f, -0.16f, 0.15f, hair, stacks = 8, slices = 10)
    if (gender == VictimGender.FEMALE) {
      mb.addEllipsoid(-0.11f, 0.76f, -0.18f, 0.065f, 0.18f, 0.07f, hair, stacks = 5, slices = 8)
      mb.addEllipsoid(0.11f, 0.76f, -0.18f, 0.065f, 0.18f, 0.07f, hair, stacks = 5, slices = 8)
    }
    return mb.build()
  }

  fun buildHospitalBuildingMesh(): GlMesh {
    val mb = MeshBuilder()
    val wall = Rgb.hex(0xF8FAFC)
    val accent = Rgb.hex(0x0EA5E9)
    val glass = Rgb.hex(0x38BDF8)
    val red = Rgb.hex(0xEF4444)
    val roof = Rgb.hex(0xCBD5E1)

    // Main 3-story hospital building
    mb.addBox(0f, 5.0f, -14f, 22f, 10f, 10f, wall)
    mb.addBox(0f, 10.2f, -14f, 23f, 0.6f, 11f, roof)
    mb.addBox(0f, 1.8f, -8.5f, 8.5f, 3.6f, 3.0f, accent)
    // Entrance canopy & glowing glass doors
    mb.addBox(0f, 3.7f, -6.0f, 9.5f, 0.45f, 4.5f, wall)
    mb.addBox(0f, 1.6f, -7.0f, 4.6f, 3.0f, 0.25f, glass)

    // Windows grid across 2nd and 3rd floors
    for (floorY in floatArrayOf(5.4f, 8.0f)) {
      for (wx in -8..8 step 4) {
        if (wx == 0) continue
        mb.addBox(wx.toFloat(), floorY, -8.95f, 2.2f, 1.5f, 0.15f, glass)
      }
    }

    // Prominent Red Medical Cross badge on hospital front tower
    mb.addBox(0f, 7.6f, -8.85f, 3.2f, 3.2f, 0.35f, wall)
    mb.addBox(0f, 7.6f, -8.62f, 2.1f, 0.65f, 0.16f, red)
    mb.addBox(0f, 7.6f, -8.62f, 0.65f, 2.1f, 0.16f, red)
    return mb.build()
  }

  fun buildAmbulanceBodyMesh(): GlMesh {
    val mb = MeshBuilder()
    val body = Rgb.hex(0xFFFFFF)
    val stripe = Rgb.hex(0xEF4444)
    val glass = Rgb.hex(0x1E293B)
    val wheel = Rgb.hex(0x0F172A)

    mb.addBox(0f, 1.15f, 0f, 2.2f, 1.7f, 4.6f, body)
    mb.addBox(0f, 0.90f, 2.5f, 2.1f, 1.15f, 1.4f, body)
    mb.addBox(0f, 1.42f, 2.4f, 1.95f, 0.65f, 1.2f, glass)
    mb.addBox(0f, 0.95f, 0f, 2.26f, 0.25f, 4.65f, stripe)
    // Medical cross on sides
    mb.addBox(-1.13f, 1.45f, -0.5f, 0.04f, 0.65f, 0.22f, stripe)
    mb.addBox(-1.13f, 1.45f, -0.5f, 0.04f, 0.22f, 0.65f, stripe)
    mb.addBox(1.13f, 1.45f, -0.5f, 0.04f, 0.65f, 0.22f, stripe)
    mb.addBox(1.13f, 1.45f, -0.5f, 0.04f, 0.22f, 0.65f, stripe)
    // Wheels
    for (wx in floatArrayOf(-1.05f, 1.05f)) {
      for (wz in floatArrayOf(-1.4f, 2.1f)) {
        mb.addCylinder(wx, 0.38f, wz, 0.38f, 0.38f, 0.28f, wheel, segments = 10, rzDeg = 90f)
      }
    }
    return mb.build()
  }

  fun buildBeaconMesh(hex: Int): GlMesh {
    val mb = MeshBuilder()
    mb.addSphere(0f, 0f, 0f, 0.28f, Rgb.hex(hex), stacks = 6, slices = 8)
    return mb.build()
  }

  fun buildMedicalStaffAndStretcherMesh(victimGender: VictimGender): GlMesh {
    val mb = MeshBuilder()
    val scrubs = Rgb.hex(0x0D9488)
    val coat = Rgb.hex(0xF8FAFC)
    val skin = Rgb.hex(0xE8B496)
    val metal = Rgb.hex(0x94A3B8)
    val victimTop = if (victimGender == VictimGender.FEMALE) Rgb.hex(0xEC4899) else Rgb.hex(0x0284C7)

    // Stretcher bed + patient being assisted into the hospital
    mb.addBox(0f, 0.62f, 0f, 0.85f, 0.14f, 2.0f, coat)
    mb.addBox(-0.36f, 0.32f, -0.75f, 0.08f, 0.60f, 0.08f, metal)
    mb.addBox(0.36f, 0.32f, -0.75f, 0.08f, 0.60f, 0.08f, metal)
    mb.addBox(-0.36f, 0.32f, 0.75f, 0.08f, 0.60f, 0.08f, metal)
    mb.addBox(0.36f, 0.32f, 0.75f, 0.08f, 0.60f, 0.08f, metal)
    mb.addCylinder(0f, 0.80f, 0.1f, 0.18f, 0.18f, 1.1f, victimTop, segments = 8, rxDeg = 90f)
    mb.addSphere(0f, 0.85f, 0.75f, 0.13f, skin, stacks = 6, slices = 8)

    // Two emergency staff members (doctor + paramedic) beside the stretcher
    for ((sx, topCol) in listOf(-0.95f to coat, 0.95f to scrubs)) {
      mb.addCylinder(sx - 0.09f, 0.42f, 0f, 0.06f, 0.065f, 0.84f, scrubs, segments = 8)
      mb.addCylinder(sx + 0.09f, 0.42f, 0f, 0.06f, 0.065f, 0.84f, scrubs, segments = 8)
      mb.addCylinder(sx, 1.08f, 0f, 0.14f, 0.16f, 0.52f, topCol, segments = 10)
      mb.addCylinder(sx - 0.22f, 1.08f, 0.12f, 0.045f, 0.05f, 0.44f, topCol, segments = 8, rxDeg = -32f)
      mb.addCylinder(sx + 0.22f, 1.08f, 0.12f, 0.045f, 0.05f, 0.44f, topCol, segments = 8, rxDeg = -32f)
      mb.addSphere(sx, 1.50f, 0f, 0.14f, skin, stacks = 8, slices = 10)
      mb.addSphere(sx, 1.55f, -0.02f, 0.148f, Rgb.hex(0x1E293B), stacks = 6, slices = 8)
    }
    return mb.build()
  }
}
