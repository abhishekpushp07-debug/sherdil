package app.sherdil.game.night

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.turnY
import app.sherdil.rules.Weapon

/** A landing in the guard's local horizontal plane. */
internal data class DropTarget(val offset: Vec3, val yaw: Double)

/** Select once on release. The normal trajectory, gravity, roll and floor solver stay shared. */
internal class GuardWeaponDrop(
    private val start: Frame,
    private val weapon: Weapon,
    private val place: Placement,
    private val side: Double,
    walls: List<FallWall>,
) {
    private val target = select(walls)
    fun sample(tick: Int) = droppedWeapon(start, weapon, place, tick, side, target)

    private fun select(walls: List<FallWall>): DropTarget? {
        if (walls.isEmpty()) return null
        val gun = SOCKETS.getValue(weapon)
        val back = gun.butt ?: Vec3.ZERO
        val radius = if (weapon == Weapon.PISTOL) .052 else .105
        fun point(p: Vec3) = p.copy(y = p.y - snowHeight(p.z))
        // Sweep all three probes and check the whole length between them. The origin
        // can land clear even though a barrel or stock crossed the edge of a wall.
        fun clear(aim: DropTarget?): Boolean {
            var butt = point(start * back)
            var grip = point(start.at)
            var muzzle = point(start * gun.muzzle)
            for (tick in 2..28 step 2) {
                val frame = droppedWeapon(start, weapon, place, tick, side, aim)
                val b = point(frame * back)
                val g = point(frame.at)
                val m = point(frame * gun.muzzle)
                for (wall in walls) {
                    if (wall.crosses(muzzle, m, .035) || wall.crosses(grip, g, radius) ||
                        wall.crosses(butt, b, .063) || wall.crosses(b, g, .063) ||
                        wall.crosses(g, m, radius)) return false
                }
                if (grip == g && butt == b && muzzle == m) break
                butt = b
                grip = g
                muzzle = m
            }
            return true
        }
        if (clear(null)) return null
        val sign = if (side < .0) -1.0 else 1.0
        val other = DropTarget(Vec3(-sign * .57, .0, -.27), sign * 23.0)
        if (clear(other)) return other

        // A lane or corner can block either side. Keep the prop centred closer
        // to the feet, with its long axis parallel to the available opening.
        val middle = .5 * (back.z + gun.muzzle.z)
        fun compact(yaw: Double) = DropTarget(turnY(yaw) * Vec3(.0, .0, -middle), yaw)
        val straight = compact(.0)
        if (clear(straight)) return straight
        for (angle in listOf(sign * 90.0, -sign * 90.0, 180.0)) {
            val option = compact(angle)
            if (clear(option)) return option
        }
        return straight
    }
}
