package app.sherdil.game.night

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.rules.DT
import app.sherdil.rules.Weapon
import kotlin.math.abs
import kotlin.math.sqrt

/** Advance the existing rigid palette column from the last held world pose.
 * No pickup or extra renderable. The same tick always gives the same pose. */
internal fun droppedWeapon(start: Frame, weapon: Weapon, place: Placement, ticks: Int, side: Double): Frame =
    droppedWeapon(start, weapon, place, ticks, side, null)

internal fun droppedWeapon(start: Frame, weapon: Weapon, place: Placement, ticks: Int, side: Double,
                           target: DropTarget?): Frame {
    if (ticks <= 0) return start
    val rig = SOCKETS.getValue(weapon)
    val sign = if (side < .0) -1.0 else 1.0
    val edge = sign * (.54 + .14 * abs(side))
    val land = place.frame * (target?.offset ?: Vec3(edge, .0, -.27))
    // Keep the protruding side of the SMG up. Tip the entire prop to the
    // grade under its length, retaining any platform height at the feet.
    val roll = if (weapon == Weapon.SMG) -90.0 else 90.0
    val flat = place.frame.turn * turnY(target?.yaw ?: (-sign * 23.0)) * turnZ(roll)
    val front = (flat * rig.muzzle).z
    val rear = (flat * (rig.butt ?: Vec3.ZERO)).z
    val lo = minOf(front, rear, .0) - .14
    val hi = maxOf(front, rear, .0) + .14
    val slope = (snowHeight(land.z + hi) - snowHeight(land.z + lo)) / (hi - lo)
    fun floorAt(d: Double) = snowHeight(land.z + d) - slope * d
    // At the convex break of the shelf the chord would cut through the snow.
    val crest = (118.5 - land.z).coerceIn(lo, hi)
    val floor = maxOf(floorAt(lo), floorAt(hi), floorAt(crest)) + place.feet.y - snowHeight(place.feet.z)
    val thickness = when (weapon) {
        Weapon.PISTOL -> .015
        Weapon.SNIPER, Weapon.DMR -> .038
        Weapon.INSAS -> .034
        else -> .023
    }
    val rest = Frame(Vec3(land.x, floor + thickness, land.z),
        Quat.arc(Vec3.UP, Vec3(.0, 1.0, -slope).unit()) * flat)
    val gravity = 9.81
    val flight = sqrt(2 * maxOf(.0, start.at.y - rest.at.y) / gravity)
    val time = ticks * DT
    if (time >= flight) {
        val bounce = time - flight
        val duration = minOf(.144, .29 * flight)
        if (bounce >= duration) return rest
        return Frame(rest.at + Vec3.UP * (.5 * gravity * bounce * (duration - bounce)), rest.turn)
    }
    val t = time / flight
    val point = mix(start.at, rest.at, t)
    // Finish the roll just before the first contact so the long end clears the surface.
    return Frame(Vec3(point.x, start.at.y - .5 * gravity * time * time, point.z),
        slerp(start.turn, rest.turn, minOf(1.0, t / .90)))
}
