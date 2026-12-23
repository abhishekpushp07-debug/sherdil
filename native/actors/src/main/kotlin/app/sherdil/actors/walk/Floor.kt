package app.sherdil.actors.walk

import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Body
import app.sherdil.rules.Gait
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/**
 * The state at the end of a finished tick, for whoever moves him in the next one. [hips] is the middle between both hip joints,
 * [heading] the way the hips face, [lean] how far the trunk leans over the map, and [bow]
 * how much of that is the bow of a bent man, as in [bowAt]. The walker plants both boots where they are,
 * so they must be on the ground when it takes him back.
 */
internal class Handover(
    val left: Foot, val right: Foot, val hips: Vec3, val heading: Double, val lean: Vec2, val bow: Double = 0.0,
    /** The whole plan, from anyone who works with plans. Then arms, head and breath go on as they were too. */
    private val whole: Plan? = null,
    /** His own way to set his feet at rest. */
    val feet: Feet = Feet(), drawn: (() -> Moment)? = null,
) {
    /**
     * Exactly how he is drawn at that moment. From the walker it is the last picture of him, so start there.
     * From the floor it is the first picture that the walker will draw, so end there.
     */
    val moment by lazy { drawn?.invoke() ?: solve(plan()) }

    /** The walker starts from this. The arms hang and the head and the chest go with the hips. */
    fun plan(): Plan {
        if (whole != null) return whole
        val at = Vec2(hips.x, hips.z)
        val still = strideOf(Stance.STAND, Gait.STILL)
        return Plan(at, minOf(left.heelY, right.heelY), Vec2(0.0, 0.0), 0.0, hips.y, heading, heading, heading, lean, bow, 0.0, still.arms, still.elbow, left, right)
    }
}

/**
 * Moves him while he is not on his two feet: lying, every change to or from it, and rolling.
 * The walker calls it once in every tick. While it [owns] him the walker takes no steps and shows this instead.
 * After a jump or a restored game the walker makes a new one, and its first call may find him lying already.
 */
internal open class Floor {
    open val owns get() = false

    /** Where the feet landed in the last tick. */
    open val contacts: List<Contact> get() = emptyList()

    /** The state at the end of the last tick that it owned. The walker goes on from here. */
    open val handover: Handover get() = error("It never owns him")

    /** [from] is the state at the end of the tick before, by whoever moved him then. */
    open fun observe(world: World, body: Body, from: Handover) = Unit

    /** From the tick before to the last one. In the first tick that it owns, 0 shows the moment of [Handover.moment]. */
    open fun sample(fraction: Double): Moment = error("It never owns him")
}
