package app.sherdil.watch

import app.sherdil.actors.hold.Recent
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.UpperPose
import app.sherdil.actors.hold.hips
import app.sherdil.actors.hold.hold
import app.sherdil.actors.hold.pouch
import app.sherdil.actors.hold.tools.blockGun
import app.sherdil.actors.hold.upperPose
import app.sherdil.actors.hold.with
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

private val SKIN = setOf(Surface.SKIN, Surface.GLASS)
private val OURS by lazy { SOLDIER.map { it.dyed() } }
private val INTRUDER by lazy { listOf(BODY.dyed { surface, c -> if (surface in SKIN) c else Vec3(2.2 * c.x, c.y, 0.7 * c.z) }) }

/** A dead man still stands as the code leaves him. Grey tells the judge that he is out of the fight. */
private val DEAD by lazy { listOf(BODY.dyed { _, c -> Vec3(1.0, 1.0, 1.0) * (0.15 + (c.x + c.y + c.z) / 3) }) }

private val FLAME = block(Vec3(0.0, 0.0, -0.14), Vec3(0.09, 0.09, 0.28), Vec3(9.0, 6.0, 2.0))

/**
 * One man as an app would show him: it feeds the walk and the hold with the finished ticks and draws what they answer.
 * Nothing here improves a pose. What they cannot show yet stays as it is.
 */
class Man(val id: Long) {
    private val walker = Walker(id)
    private val recent = Recent(id)

    fun observe(world: World) {
        walker.observe(world)
        recent.observe(world)
    }

    /** What his arms do, by N020. It knows only the soldier. */
    fun upper(soldier: Soldier) = upperPose(soldier, recent.sinceShot, recent.sinceHurt)

    /** Where his gun points, clockwise from north in degrees. */
    fun heading(body: Body) = if (body is Soldier) recent.aim()!!.heading else Math.toDegrees(body.heading)

    fun items(body: Body): List<Item> {
        val moment = walker.sample(1.0)
        val clothes = if (body is Soldier) OURS else if (body.hp > 0) INTRUDER else DEAD
        val weapon = weaponOf(body) ?: return clothes.posed(moment.pose, moment.placement)
        val placement = moment.placement
        val held = hold(
            weapon, moment.pose, if (body.stance == Stance.STAND) 0.0 else 1.0,
            pitch = if (body is Soldier) recent.aim()!!.pitch else 0.0,
            bearing = Math.IEEEremainder(heading(body) - Math.toDegrees(placement.heading) - moment.pose.hips, 360.0),
            raised = raised(body), dip = if (body is Soldier) recent.dip() else 0.0,
        )
        val hands = if (body is Soldier) recent.hands(held.pouch) else null
        val man = if (hands == null) held else held.with(weapon, hands)
        val gun = placement.frame * man.gun
        val muzzle = SOCKETS.getValue(weapon).muzzle
        val flash = if (recent.flashes.isEmpty()) emptyList() else listOf(FLAME.at(gun.copy(at = gun * muzzle)))
        return clothes.posed(man.pose, placement) + blockGun(weapon, gun, hands) + flash
    }

    /** From 0 with the barrel down to 1 with his eye on the sights. */
    private fun raised(body: Body) = when (body) {
        is Foe -> if (body.aims) 1.0 else 0.0
        is Soldier -> when (upper(body)) {
            UpperPose.IDLE, UpperPose.ROLLING, UpperPose.CLIMBING, UpperPose.DOWN -> 0.0
            UpperPose.SETTLING -> 1 - body.aim.settle / ceil(body.gun!!.weapon.settle / DT)
            else -> 1.0
        }
    }
}

/** The rules clear the mark of a man who dies only in the next tick. */
val Foe.aims get() = aiming && hp > 0

/** What he has in his hands, or null for a man without a weapon. */
private fun weaponOf(body: Body): Weapon? = when (body) {
    is Soldier -> body.gun?.weapon
    is Foe -> body.kind.weapon.takeIf { !body.surrendered }
}
