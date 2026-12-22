package app.sherdil.actors.walk

import kotlin.math.sqrt

/** Metres in the scene's axes: x points east, y up and z south. */
data class P3(val x: Double, val y: Double, val z: Double) {
    operator fun plus(o: P3) = P3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: P3) = P3(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Double) = P3(x * k, y * k, z * k)
    val length get() = sqrt(x * x + y * y + z * z)
}

enum class Joint {
    PELVIS, CHEST, NECK, HEAD, CROWN, FACE,
    LEFT_HIP, LEFT_KNEE, LEFT_ANKLE, LEFT_HEEL, LEFT_BALL, LEFT_TOE,
    RIGHT_HIP, RIGHT_KNEE, RIGHT_ANKLE, RIGHT_HEEL, RIGHT_BALL, RIGHT_TOE,
    LEFT_SHOULDER, LEFT_ELBOW, LEFT_WRIST,
    RIGHT_SHOULDER, RIGHT_ELBOW, RIGHT_WRIST,
}

/** One drawable moment: where every joint is, and which joints carry weight and so must not slide. */
data class Figure(val joints: Map<Joint, P3>, val loaded: Set<Joint>) {
    operator fun get(joint: Joint) = joints.getValue(joint)
}
