package app.sherdil.game.night

import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.firstnight.DoorOpened
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.World
import kotlin.math.*

/** Presentation of the existing one-way door interaction. The simulation
 * owns passage, noise, breakage and checkpoints. Only the timber leaf moves. */
internal class ArmouryLeaf {
    private var opened = -1L
    private var side = 1.0
    private var ticks = 0
    var radians = 0.0
        private set

    fun open(world: World, event: DoorOpened) {
        if (event.door != ARMOURY_DOOR) return
        opened = world.tick
        side = if (world.soldier.pos.y < MID) 1.0 else -1.0
        ticks = if (event.kicked) 12 else 23
    }

    fun restore(world: World) {
        if (world.tick < opened || world.cover.any { it.id == ARMOURY_DOOR }) opened = -1L
        radians = 0.0
        advance(world)
    }

    fun advance(world: World) {
        if (opened < 0L || abs(radians) == PI) return
        val t = ((world.tick - opened + 1).toDouble() / ticks).coerceIn(0.0, 1.0)
        // A strong initial impulse decays as the door folds back against the wall.
        val arc = PI * (1 - (1 - t) * (1 - t))
        var angle = max(abs(radians), arc)
        // A sprint near the hinge can overtake a quiet push. Clear the body
        // cylinder by advancing the panel until its normal is tangent to it.
        if (angle < PI / 2) {
            val delta = PIVOT_X - world.soldier.pos.x
            val travel = side * (world.soldier.pos.y - MID) - OFFSET
            val radius = hypot(delta, travel)
            if (delta > 0 && radius > CLEARANCE && radius < 2.2) {
                val tangent = atan2(travel, delta) + asin(CLEARANCE / radius)
                angle = max(angle, tangent.coerceAtMost(PI / 2))
            }
        }
        radians = side * angle
    }

    fun shown(lens: ChaseCamera, world: World): Boolean = when {
        // A removed cover without a DoorOpened event is destroyed, never resurrected.
        opened < 0L -> lens.showPiece(ARMOURY_DOOR, world)
        abs(radians) < PI / 2 -> true
        else -> lens.showPiece(EAST_JAMB, world)
    }

    /** Column-major rotation around the offset pintle. Reuse the same buffer on Android. */
    fun writeMatrix(m: FloatArray) {
        val c = cos(radians)
        val s = sin(radians)
        val z = MID + side * OFFSET
        m.fill(0f)
        m[0] = c.toFloat()
        m[2] = -s.toFloat()
        m[5] = 1f
        m[8] = s.toFloat()
        m[10] = c.toFloat()
        m[12] = (PIVOT_X * (1 - c) - z * s).toFloat()
        m[14] = (z * (1 - c) + PIVOT_X * s).toFloat()
        m[15] = 1f
    }

    private companion object {
        const val MID = 92.15
        const val EAST_JAMB = 235L
        const val PIVOT_X = 55.27
        const val OFFSET = .10
        const val CLEARANCE = BODY_RADIUS + OFFSET + .065
    }
}
