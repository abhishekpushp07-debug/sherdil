package app.sherdil.rules

/** Health, sight in metres and the full width of the view in degrees. From design2/enemies.json. */
enum class FoeKind(val id: String, val hp: Double, val sight: Double, val cone: Double) {
    PEHREDAR("pehredar", 80.0, 35.0, 100.0),
    BANDOOKCHI("bandookchi", 100.0, 45.0, 110.0),
    DHAAVA("dhaava", 90.0, 40.0, 120.0),
    GOLABAAZ("golabaaz", 100.0, 45.0, 110.0),
    MACHINEGUN("machinegun", 130.0, 60.0, 70.0),
    NISHANCHI("nishanchi", 80.0, 220.0, 40.0),
    DHAALWALA("dhaalwala", 120.0, 40.0, 100.0),
    RADIOWALA("radiowala", 90.0, 45.0, 110.0),
    TOPWALA("topwala", 90.0, 50.0, 120.0),
    DRONEWALA("dronewala", 80.0, 45.0, 110.0),
    SARDAR("sardar", 110.0, 50.0, 120.0),
    BHAARI("bhaari", 420.0, 45.0, 100.0),
}

/** Metres from the ground to the top. */
enum class CoverHeight(val metres: Double) { LOW(1.0), HIGH(2.2), WALL(3.0) }

/** A round passes when its class is at least this number. Nothing passes class 9. */
enum class CoverMaterial(val stops: Int) {
    WOOD(1), TIN(1), SANDBAG(9), STONE(9), ICE(1), EARTH(9), THINWALL(2), STEEL(3)
}

/** Zero health means the piece cannot be broken. From design2/cover.json. */
enum class CoverKind(val id: String, val height: CoverHeight, val material: CoverMaterial, val hp: Double) {
    SANDBAG_WALL("sandbag_wall", CoverHeight.LOW, CoverMaterial.SANDBAG, 0.0),
    STONE_WALL_LOW("stone_wall_low", CoverHeight.LOW, CoverMaterial.STONE, 0.0),
    STONE_WALL_HIGH("stone_wall_high", CoverHeight.HIGH, CoverMaterial.STONE, 0.0),
    BOULDER("boulder", CoverHeight.HIGH, CoverMaterial.STONE, 0.0),
    ROCK("rock", CoverHeight.LOW, CoverMaterial.STONE, 0.0),
    LOG_PILE("log_pile", CoverHeight.LOW, CoverMaterial.WOOD, 200.0),
    CRATE("crate", CoverHeight.LOW, CoverMaterial.WOOD, 120.0),
    FENCE("fence", CoverHeight.LOW, CoverMaterial.WOOD, 80.0),
    TIN_SHEET("tin_sheet", CoverHeight.HIGH, CoverMaterial.TIN, 100.0),
    HUT_WALL("hut_wall", CoverHeight.WALL, CoverMaterial.THINWALL, 250.0),
    BRICK_WALL("brick_wall", CoverHeight.WALL, CoverMaterial.STONE, 0.0),
    TREE("tree", CoverHeight.HIGH, CoverMaterial.WOOD, 0.0),
    WRECK("wreck", CoverHeight.HIGH, CoverMaterial.STEEL, 0.0),
    ICE_BLOCK("ice_block", CoverHeight.LOW, CoverMaterial.ICE, 150.0),
    BERM("berm", CoverHeight.LOW, CoverMaterial.EARTH, 0.0),
}

/**
 * What a stance changes. Speed is in metres per second, noise and eyes in metres.
 * Sight scales the range at which others see him, and notice scales the time they need.
 */
enum class StanceRow(val speed: Double, val noise: Double, val eyes: Double, val sight: Double, val accuracy: Double, val notice: Double) {
    STAND(Player.RUN, Steps.RUN_NOISE, 1.6, 1.0, 1.0, 1.0),
    CROUCH(Player.CROUCH, 2.5, 1.0, 0.75, 1.15, 2.0),
    PRONE(Player.PRONE, 1.0, 0.3, 0.5, 1.3, 4.0),
}

val Stance.row: StanceRow get() = StanceRow.entries[ordinal]

/** Footsteps. Each noise carries this many metres on bare ground, once every so many metres walked. */
object Steps {
    const val WALK_NOISE = 6.0
    const val RUN_NOISE = 14.0
    const val SPRINT_NOISE = 20.0

    fun noise(stance: Stance, gait: Gait) = if (stance != Stance.STAND) stance.row.noise else when (gait) {
        Gait.STILL -> 0.0
        Gait.WALK -> WALK_NOISE
        Gait.RUN -> RUN_NOISE
        Gait.SPRINT -> SPRINT_NOISE
    }

    fun length(stance: Stance, gait: Gait) = when (stance) {
        Stance.CROUCH -> 0.6
        Stance.PRONE -> 0.4
        Stance.STAND -> when (gait) {
            Gait.STILL, Gait.WALK -> 0.75
            Gait.RUN -> 1.2
            Gait.SPRINT -> 1.6
        }
    }
}

/** How much louder a footstep is on each surface. */
val Surface.loudness get() = when (this) {
    Surface.GROUND -> 1.0
    Surface.SNOW -> 1.2
    Surface.WOOD -> 1.5
    Surface.GRASS -> 0.8
}
