package app.sherdil.actors.walk

/** Limb lengths in metres for a man of 1.75 m in boots. The rig replaces these stand-in values. */
data class Build(
    val thigh: Double = 0.43,
    val shin: Double = 0.43,
    /** The sole under the ankle, and how far the heel, the ball and the toe are from there. */
    val ankle: Double = 0.09,
    val heel: Double = 0.05,
    val ball: Double = 0.13,
    val toe: Double = 0.20,
    /** Sideways from the middle of the body. */
    val hip: Double = 0.09,
    val shoulder: Double = 0.19,
    val waist: Double = 0.31,
    val chest: Double = 0.22,
    val neck: Double = 0.14,
    val crown: Double = 0.13,
    val upperArm: Double = 0.29,
    val forearm: Double = 0.26,
) {
    /** A leg stops here, so a knee never locks straight. */
    val reach get() = (thigh + shin) * 0.99
}
