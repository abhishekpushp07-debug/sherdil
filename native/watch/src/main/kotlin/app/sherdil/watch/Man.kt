package app.sherdil.watch

import app.sherdil.actors.cues.Cues
import app.sherdil.actors.foe.FoeBody
import app.sherdil.actors.hold.Handling
import app.sherdil.actors.hold.Recent
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.UpperPose
import app.sherdil.actors.hold.hips
import app.sherdil.actors.hold.hold
import app.sherdil.actors.hold.pouch
import app.sherdil.actors.hold.tools.blockGun
import app.sherdil.actors.hold.upperPose
import app.sherdil.actors.hold.with
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.tools.BODY
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.Mesh
import app.sherdil.actors.rig.tools.SOLDIER
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.axis
import app.sherdil.actors.rig.tools.block
import app.sherdil.actors.rig.tools.posed
import app.sherdil.actors.walk.Walker
import app.sherdil.rules.Body
import app.sherdil.rules.DT
import app.sherdil.rules.Foe
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import kotlin.math.ceil

/** The same man with every colour changed. The print of the cloth goes into the colours, because the canvas knows only those. */
private fun Mesh.dyed(dye: (Surface, Vec3) -> Vec3 = { _, colour -> colour }): Mesh {
    val dyed = colours.copyOf()
    for ((surface, corners) in parts) for (i in corners.distinct()) {
        val print = surface.colour(uvs[i * 2].toDouble(), uvs[i * 2 + 1].toDouble())
        val c = dye(surface, Vec3(colours[i * 3] * print.x, colours[i * 3 + 1] * print.y, colours[i * 3 + 2] * print.z))
        for (axis in 0..2) dyed[i * 3 + axis] = c.axis(axis).toFloat()
    }
    return Mesh(places, normals, uvs, dyed, joints, weights, parts)
}

private val OURS by lazy { SOLDIER.map { it.dyed() } }

/** A dull charcoal that is no nation's and no faith's. Only the printed cloth is dyed, so hands, hair and boots keep their colours. */
private val INTRUDER by lazy { listOf(BODY.dyed { surface, c -> if (surface == Surface.CAMOUFLAGE) Vec3(1.15, 1.0, 0.95) * (0.5 * grey(c) + 0.02) else c }) }

/** Pale from head to foot, so that nobody takes a dead man for one who fights, even while he still stands. */
private val DEAD by lazy { listOf(BODY.dyed { _, c -> Vec3(1.0, 1.0, 1.0) * (0.15 + grey(c)) }) }

private fun grey(c: Vec3) = (c.x + c.y + c.z) / 3

private val FLAME = block(Vec3(0.0, 0.0, -0.14), Vec3(0.09, 0.09, 0.28), Vec3(9.0, 6.0, 2.0))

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
            val clothes = if (body.hp > 0) INTRUDER else DEAD
            clothes.posed(moment.pose, moment.placement) + moment.gun?.let { armed(it.weapon, it.frame, null, up = true) }.orEmpty()
        }
        is Soldier -> soldier(body)
    }

    private fun soldier(body: Soldier): List<Item> {
        val (pose, placement) = walker.sample(1.0).let { it.pose to it.placement }
        val weapon = body.gun?.weapon ?: return OURS.posed(pose, placement)
        val aim = recent.aim()!!
        val raised = raised(body, weapon)
        val held = hold(
            weapon, pose, if (body.stance == Stance.STAND) 0.0 else 1.0, aim.pitch,
            bearing = Math.IEEEremainder(aim.heading - Math.toDegrees(placement.heading) - pose.hips, 360.0),
            raised = raised, dip = recent.dip(),
        )
        val hands = recent.hands(held.pouch)
        val man = if (hands == null) held else held.with(weapon, hands)
        return OURS.posed(man.pose, placement) + armed(weapon, placement.frame * man.gun, hands, up = raised > 0.9)
    }

    /** From 0 with the barrel down to 1 with his eye on the sights. */
    private fun raised(body: Soldier, weapon: Weapon) = when (upperPose(body, recent.sinceShot, recent.sinceHurt)) {
        UpperPose.IDLE, UpperPose.ROLLING, UpperPose.CLIMBING, UpperPose.DOWN -> 0.0
        UpperPose.SETTLING -> 1 - body.aim.settle / ceil(weapon.settle / DT)
        else -> 1.0
    }

    /** A flash outlasts the shot, and by then the soldier may have lowered his gun or begun a new aim. It shows only while the gun is [up]. */
    private fun armed(weapon: Weapon, gun: Frame, hands: Handling?, up: Boolean): List<Item> {
        val muzzle = gun * SOCKETS.getValue(weapon).muzzle
        return blockGun(weapon, gun, hands) + if (up && recent.flashes.isNotEmpty()) listOf(FLAME.at(gun.copy(at = muzzle))) else emptyList()
    }
}

/** The rules clear the mark of a man who dies only in the next tick. */
val Foe.aims get() = aiming && hp > 0
