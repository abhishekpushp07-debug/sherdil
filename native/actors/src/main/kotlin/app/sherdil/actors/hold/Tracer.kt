package app.sherdil.actors.hold

import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.World
import app.sherdil.rules.eyes

/** The bright line of a round, in world axes: x east, y up and z south, in metres. */
data class Tracer(val from: Vec3, val to: Vec3)

/**
 * The line of a round for as long as its flash is in view. It starts at the tip of the barrel as it is drawn at this
 * moment, so it stays on the gun when the shot pushes it, and ends where the rules sent the round. [gun] is in world axes.
 */
fun World.tracer(flash: Flash, gun: Frame): Tracer {
    val shot = flash.shot
    val eyes = foe(shot.target)?.eyes ?: soldier.eyes
    return Tracer(gun * SOCKETS.getValue(shot.weapon).muzzle, Vec3(shot.to.x, terrain.height(shot.to) + eyes, shot.to.y))
}
