package app.sherdil.actors.foe

import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.walk.Walker
import app.sherdil.rules.Weapon
import app.sherdil.rules.World

/** A weapon and where it is in the world, in his hands or on the ground. */
class Carried(val weapon: Weapon, val frame: Frame)

/** One drawable moment of a foe. */
class FoeMoment(val pose: Pose, val placement: Placement, val gun: Carried?)

/** Draws one foe from what the finished ticks of the world show. It only reads the world. */
class FoeBody(val id: Long, seed: Long = 0) {
    private val walker = Walker(id, seed)
    private val living = Living(id)
    private var known = false

    /**
     * Call once after every finished tick. The same tick again changes nothing. What he is doing comes from the enemies' minds.
     * Without it he only shows what the rules know, and his gun points level where he faces.
     */
    fun observe(world: World, doing: Doing? = null) {
        val foe = world.foe(id) ?: return
        known = true
        walker.observe(world)
        living.observe(world, foe, doing)
    }

    /** A share of the way from the tick before to the last one. Null for a foe who was never in the world. */
    fun sample(fraction: Double): FoeMoment? = if (known) living.sample(fraction, walker.sample(fraction)) else null
}
