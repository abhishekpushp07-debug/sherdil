package app.sherdil.watch

import app.sherdil.actors.cues.Cues
import app.sherdil.actors.foe.Deed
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
import app.sherdil.rules.FoeKind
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

    /** Null for the soldier. */
    private var kind: FoeKind? = null

    /** A man who was tied has left the world and stays where he is. One who got away is gone. */
    private var here = true

    /** The feet of the soldier that met the ground in the last tick. */
    val landed get() = walker.contacts

    fun observe(world: World, cues: Cues) {
        recent.observe(world)
        world.foe(id)?.let { kind = it.kind }
        here = kind == null || world.foe(id) != null || cues[id]?.deed == Deed.TIED
        if (id == world.soldier.id) walker.observe(world, recent) else foe.observe(world, cues[id])
    }

    /** Where his gun points, clockwise from north in degrees. */
    fun heading(body: Body) = if (body is Soldier) recent.aim()!!.heading else Math.toDegrees(body.heading)

    fun items(world: World): List<Item> {
        if (!here) return emptyList()
        val kind = kind ?: return soldier(world)
        val moment = foe.sample(1.0)!!
        val gun = moment.gun
        // A shield does not fall with him yet, so a dead man has none.
        val shielded = gun?.frame?.takeIf { world.foe(id)?.let { it.hp > 0 } == true }
        return foeItems(kind, moment.pose, moment.placement, shielded) + gun?.let { armed(it.weapon, it.frame, null) }.orEmpty()
    }

    fun place(world: World) = if (kind == null) world.place(world.soldier.pos) else foe.sample(1.0)!!.placement.feet

    private fun soldier(world: World): List<Item> {
        val body = world.soldier
        val (pose, placement) = walker.sample(1.0).let { it.pose to it.placement }
        val weapon = body.gun?.weapon ?: return SOLDIER.posed(pose, placement)
        val aim = recent.aim()!!
        val held = hold(
            weapon, pose, if (body.stance == Stance.STAND) 0.0 else 1.0, aim.pitch,
            bearing = Math.IEEEremainder(aim.heading - Math.toDegrees(placement.heading) - pose.hips, 360.0),
            raised = recent.raised(), dip = recent.dip(), kick = recent.kick(), front = recent.front(world, placement),
        )
        val hands = recent.hands(held.pouch)
        val man = if (hands == null) held else held.with(weapon, hands)
        return SOLDIER.posed(man.pose, placement) + armed(weapon, placement.frame * man.gun, hands)
    }

    /** The flash belongs to the shot, so it shows even when the gun is already on its way down. */
    private fun armed(weapon: Weapon, gun: Frame, hands: Handling?): List<Item> {
        val muzzle = gun * SOCKETS.getValue(weapon).muzzle
        val flame = if (recent.flashes.isNotEmpty()) FLAMES[recent.sinceShot!!.toInt()].at(gun.copy(at = muzzle)) else null
        return heldGun(weapon, gun, hands) + listOfNotNull(flame)
    }
}

/** The rules clear the mark of a man who dies only in the next tick. */
val Foe.aims get() = aiming && hp > 0
