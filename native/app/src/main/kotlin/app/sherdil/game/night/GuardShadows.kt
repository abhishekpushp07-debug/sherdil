package app.sherdil.game.night

import app.sherdil.rules.Foe

/** The top 128×112 stays identical to the player-only capture. Two 64×56 tiles
 * below it share the same R8 transfer and the same animated joint palettes. */
internal class GuardShadows {
    companion object {
        const val WIDTH = PatrolShadow.WIDTH
        const val HEIGHT = PatrolShadow.HEIGHT + PatrolShadow.HEIGHT / 2
        private const val TOP = WIDTH * PatrolShadow.HEIGHT
        private const val SIDE = WIDTH / 2
    }

    private val player = PatrolShadow()
    private val guard = PatrolShadow(halfSize = true)
    private val pixels = ByteArray(WIDTH * HEIGHT)
    val boots = FloatArray(4)

    fun draw(patrol: PatrolStart): ByteArray {
        val world = patrol.session.world
        val man = world.soldier
        player.draw(world, patrol.pose(man.id)).copyInto(pixels)
        pixels.fill(0, TOP)
        boots.fill(-500f)
        // Same visibility and life checks as the patrol draw. When reinforcements
        // arrive, spend the two tiles on the figures nearest the soldier.
        var first: Foe? = null
        var second: Foe? = null
        var near = Double.POSITIVE_INFINITY
        var next = Double.POSITIVE_INFINITY
        for (id in world.visible) {
            val foe = world.foe(id) ?: continue
            if (foe.hp <= 0 || foe.raised != 0.0) continue
            val dx = foe.pos.x - man.pos.x
            val dz = foe.pos.y - man.pos.y
            val d = dx * dx + dz * dz
            if (d < near) {
                second = first
                next = near
                first = foe
                near = d
            } else if (d < next) {
                second = foe
                next = d
            }
        }
        if (first != null) tile(patrol, first, 0)
        if (second != null) tile(patrol, second, 1)
        // Keep live guards first. Give spare tiles to the most recent landings.
        var slot = if (first == null) 0 else if (second == null) 1 else 2
        for (i in patrol.falls.bodies.lastIndex downTo 0) {
            if (slot == 2) break
            val dead = patrol.falls.bodies[i]
            if (dead.foe.raised == .0) tile(patrol, dead.foe, slot++, dead.rig)
        }
        return pixels
    }

    private fun tile(patrol: PatrolStart, foe: Foe, slot: Int, pose: PatrolPose = patrol.pose(foe.id)) {
        val mask = guard.drawGuard(patrol.session.world, pose, foe)
        boots[2 * slot] = foe.pos.x.toFloat()
        boots[2 * slot + 1] = foe.pos.y.toFloat()
        for (row in 0 until PatrolShadow.HEIGHT / 2) {
            mask.copyInto(pixels, TOP + row * WIDTH + slot * SIDE, row * SIDE, (row + 1) * SIDE)
        }
    }
}
