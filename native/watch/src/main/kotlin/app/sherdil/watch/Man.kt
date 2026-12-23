package app.sherdil.watch

import app.sherdil.actors.cues.Cues
import app.sherdil.actors.foe.FoeBody
import app.sherdil.actors.hold.Handling
import app.sherdil.actors.hold.Recent
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.hips
import app.sherdil.actors.hold.hold
import app.sherdil.actors.hold.pouch
import app.sherdil.actors.hold.tools.heldGun
import app.sherdil.actors.hold.with
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.SOLDIER
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.actors.rig.tools.foeItems
import app.sherdil.actors.rig.tools.posed
import app.sherdil.actors.walk.Walker
import app.sherdil.rules.Body
import app.sherdil.rules.Foe
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Weapon
import app.sherdil.rules.World

/** The flash of a shot, and what is left of it a tick later. */
private val FLAMES = listOf(0.28, 0.12).map { block(Vec3(0.0, 0.0, -it / 2), Vec3(it / 3, it / 3, it), Vec3(9.0, 6.0, 2.0)) }

/**
 * One man as an app would show him: it feeds the bodies of native/actors with the finished ticks and draws what they answer.
 * [items] is the only place where a pose is decided, and nothing here improves it. What they cannot show yet stays as it is.
 */
class Man(val id: Long) {
    private val foe = FoeBody(id)
    private val walker = Walker(id)
    private val recent = Recent(id)

    /** The feet of the soldier that met the ground in the last tick. */
    val landed get() = walker.contacts

    fun observe(world: World, cues: Cues) {
        recent.observe(world)
        if (id == world.soldier.id) walker.observe(world) else foe.observe(world, cues[id])
    }

    /** Where his gun points, clockwise from north in degrees. */
    fun heading(body: Body) = if (body is Soldier) recent.aim()!!.heading else Math.toDegrees(body.heading)

    fun items(body: Body): List<Item> = when (body) {
        is Foe -> foe.sample(1.0)!!.let { moment ->
            // A shield does not fall with him yet, so a dead man has none.
            val gun = moment.gun
            foeItems(body.kind, moment.pose, moment.placement, gun?.frame?.takeIf { body.hp > 0 }) + gun?.let { armed(it.weapon, it.frame, null, up = true) }.orEmpty()
        }
        is Soldier -> soldier(body)
    }

    private fun soldier(body: Soldier): List<Item> {
        val (pose, placement) = walker.sample(1.0).let { it.pose to it.placement }
        val weapon = body.gun?.weapon ?: return SOLDIER.posed(pose, placement)
        val aim = recent.aim()!!
        val raised = recent.raised()
        val held = hold(
            weapon, pose, if (body.stance == Stance.STAND) 0.0 else 1.0, aim.pitch,
            bearing = Math.IEEEremainder(aim.heading - Math.toDegrees(placement.heading) - pose.hips, 360.0),
            raised = raised, dip = recent.dip(), kick = recent.kick(),
        )
        val hands = recent.hands(held.pouch)
        val man = if (hands == null) held else held.with(weapon, hands)
        return SOLDIER.posed(man.pose, placement) + armed(weapon, placement.frame * man.gun, hands, up = raised > 0.9)
    }

    /** A flash outlasts the shot, and by then the soldier may have lowered his gun or begun a new aim. It shows only while the gun is [up]. */
    private fun armed(weapon: Weapon, gun: Frame, hands: Handling?, up: Boolean): List<Item> {
        val muzzle = gun * SOCKETS.getValue(weapon).muzzle
        val flame = if (up && recent.flashes.isNotEmpty()) FLAMES[recent.sinceShot!!.toInt()].at(gun.copy(at = muzzle)) else null
        return heldGun(weapon, gun, hands) + listOfNotNull(flame)
    }
}

/** The rules clear the mark of a man who dies only in the next tick. */
val Foe.aims get() = aiming && hp > 0
