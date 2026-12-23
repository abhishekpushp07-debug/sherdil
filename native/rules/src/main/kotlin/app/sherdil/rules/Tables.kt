package app.sherdil.rules

/** The part a foe plays in his squad. */
enum class SquadRole { SENTRY, LINE, FLANK, SUPPORT, OVERWATCH, PUSH, COMMAND, CREW }

/** From design2/enemies.json. Every foe of a kind starts with these numbers. Armour.kt says which vest he wears. */
enum class FoeKind(
    val id: String, val hp: Double,
    val weapon: Weapon,
    /** How well he shoots, from 0 to 1. */
    val skill: Double,
    /** Seconds before he acts on what he notices. */
    val react: Double,
    /** How far he sees in metres, and the full width of his view in degrees. */
    val sight: Double, val cone: Double,
    /** Metres per second. */
    val speed: Double,
    val squad: SquadRole,
) {
    PEHREDAR("pehredar", 80.0, Weapon.PISTOL, 0.45, 1.2, 35.0, 100.0, 3.6, SquadRole.SENTRY),
    BANDOOKCHI("bandookchi", 100.0, Weapon.AK, 0.6, 0.9, 45.0, 110.0, 4.0, SquadRole.LINE),
    DHAAVA("dhaava", 90.0, Weapon.SMG, 0.5, 0.7, 40.0, 120.0, 5.2, SquadRole.FLANK),
    GOLABAAZ("golabaaz", 100.0, Weapon.AK, 0.55, 0.9, 45.0, 110.0, 3.8, SquadRole.SUPPORT),
    MACHINEGUN("machinegun", 130.0, Weapon.LMG, 0.55, 1.0, 60.0, 70.0, 2.6, SquadRole.SUPPORT),
    NISHANCHI("nishanchi", 80.0, Weapon.SNIPER, 0.85, 1.5, 220.0, 40.0, 3.4, SquadRole.OVERWATCH),
    DHAALWALA("dhaalwala", 120.0, Weapon.PISTOL, 0.5, 0.9, 40.0, 100.0, 2.8, SquadRole.PUSH),
    RADIOWALA("radiowala", 90.0, Weapon.SMG, 0.45, 1.0, 45.0, 110.0, 4.0, SquadRole.COMMAND),
    TOPWALA("topwala", 90.0, Weapon.PISTOL, 0.4, 1.2, 50.0, 120.0, 3.4, SquadRole.CREW),
    DRONEWALA("dronewala", 80.0, Weapon.PISTOL, 0.4, 1.2, 45.0, 110.0, 3.6, SquadRole.CREW),
    SARDAR("sardar", 110.0, Weapon.CARBINE, 0.7, 0.7, 50.0, 120.0, 4.0, SquadRole.COMMAND),
    BHAARI("bhaari", 420.0, Weapon.LMG, 0.5, 1.0, 45.0, 100.0, 1.6, SquadRole.PUSH);

    /** The gun he leaves behind. */
    val drops get() = if (this == NISHANCHI) Weapon.DMR else weapon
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

/** Metres that a footstep carries. Walking and the ears of the foes both ask here. */
fun stepRadius(stance: Stance, gait: Gait, surface: Surface) =
    if (gait == Gait.STILL) 0.0 else Steps.noise(stance, gait) * surface.loudness
