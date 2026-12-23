package app.sherdil.actors.foe

import app.sherdil.actors.hold.hips
import app.sherdil.actors.hold.hold
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.walk.Walker
import app.sherdil.rules.Foe
import app.sherdil.rules.Stance
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import kotlin.math.atan2

/** A weapon and where it is in the world, in his hands or on the ground. */
class Carried(val weapon: Weapon, val frame: Frame)

/** One drawable moment of a foe. */
class FoeMoment(val pose: Pose, val placement: Placement, val gun: Carried?)

/** Draws one foe from what the finished ticks of the world show. It only reads the world. */
class FoeBody(val id: Long, seed: Long = 0) {
    private val walker = Walker(id, seed)
    private var man: Foe? = null
    private var pitch = 0.0

    /** Call once after every finished tick. The same tick again changes nothing. */
    fun observe(world: World) {
        val foe = world.foe(id) ?: return
        man = foe
        walker.observe(world)
        val up = world.terrain.height(world.soldier.pos) + world.soldier.eyes - world.terrain.height(foe.pos) - foe.eyes
        pitch = Math.toDegrees(atan2(up, distance(foe.pos, world.soldier.pos)))
    }

    /** A share of the way from the tick before to the last one. Null for a foe who was never in the world. */
    fun sample(fraction: Double): FoeMoment? {
        val foe = man ?: return null
        val moment = walker.sample(fraction)
        if (foe.surrendered) return FoeMoment(moment.pose, moment.placement, null)
        val weapon = foe.kind.weapon
        val held = hold(
            weapon, moment.pose, if (foe.stance == Stance.STAND) 0.0 else 1.0, if (foe.aiming) pitch else 0.0,
            bearing = Math.toDegrees(Math.IEEEremainder(foe.heading - moment.placement.heading, 2 * Math.PI)) - moment.pose.hips,
            raised = if (foe.aiming) 1.0 else 0.0,
        )
        return FoeMoment(held.pose, moment.placement, Carried(weapon, moment.placement.frame * held.gun))
    }
}
