package app.sherdil.game.campaign

/** Coordinates in metres. Looking up the valley is north (+y), right is east (+x).
 * All interactive objects must be within x -18..18. Start near (0,0), advance to +y.
 * A fresh instance restarts the operation. Never consult wall time. */
internal interface Chapter {
    val step: Int // 0..4
    val objective: String // specific near-term instruction, <= 38 chars
    val status: String // chapter counters, <= 30 chars
    val cue: String // concise transient danger/radio feedback or empty
    val action: String // context button label, <= 10 chars
    val hp: Int // 0..100
    val risk: Float // 0..1 telegraph before hit
    val x: Double
    val y: Double
    val goalX: Double
    val goalY: Double
    val result: Result
    val stars: Int // earned optional goals, 0..3
    val roundsFired: Int get() = 0 // cumulative reports from the player's weapon this attempt
    fun tick(input: Orders) // one 30 Hz tick. Chapter owns movement, bounds, damage.
    fun companions(out: SceneSink) {} // Only the travelling actors, in stable formation order.
    fun scene(out: SceneSink) // no hero or goal (rendered automatically)
}

internal enum class Result { LIVE, LOST, WON }
internal data class Orders(
    val east: Double = 0.0, val north: Double = 0.0, // normalized stick, <=1
    val act: Boolean = false, val low: Boolean = false, // held actions
    val aimX: Double? = null, val aimY: Double? = null, // most recent tap on ground, metres
    val escort: Boolean = false, // hold for a view of the travelling group
)

internal enum class Feature {
    HOUSE, SCHOOL, TRUCK, TREE, ROCK, WALL, BRIDGE, CACHE, LOOT, NEST, GLINT,
    GUARD, SNIPER, FAMILY, FAMILY_B, FAMILY_C, FAMILY_D, FAMILY_E, FAMILY_F,
    MULE, GUN, FIRING_GUN, SIGNAL, BLAST, DANGER, SAFE, TRACK, THROWN, LANDING,
}

internal fun interface SceneSink {
    /** Use scale 1 for normal-size objects. DANGER/SAFE/TRACK use scale as radius in metres. */
    fun put(kind: Feature, x: Double, y: Double, scale: Double)

    /** Map and HUD consumers need just the ground projection. */
    fun elevated(kind: Feature, x: Double, y: Double, scale: Double, lift: Double, roll: Double) =
        put(kind, x, y, scale)
}

internal fun SceneSink.put(kind: Feature, x: Double, y: Double) = put(kind, x, y, 1.0)
