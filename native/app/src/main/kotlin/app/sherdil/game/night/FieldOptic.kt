package app.sherdil.game.night

import app.sherdil.rules.*
import kotlin.math.*

/** Focal length in the same short-side units as the field controls. */
internal fun Sight.assistedPower(metres: Double, projectedHeight: Double): Double {
    if (metres <= 40.0 || metres > limit || projectedHeight <= .0) return 1.0
    val ceiling = when (this) {
        Sight.IRON, Sight.REDDOT -> 1.5
        Sight.X2 -> 3.0
        Sight.X4, Sight.X8 -> 6.0
    }
    return (28.0 / projectedHeight).coerceIn(1.0, ceiling)
}

/** Render-only shoulder transition. Never request a target or move the player's aim.
 * When sight is lost, ease back from the last visible sample without reading his new position. */
internal class FieldOptic {
    private var source: World? = null
    private var tick = 0L
    private var phase = 0
    private var requested = 1.0
    private var elevation = .0
    private var sight: Sight? = null
    private var suppressed: Long? = null
    val blend: Double get() {
        val u = phase / 9.0
        return u * u * (3 - 2 * u)
    }
    val gain get() = 1.0 + blend * (requested - 1.0)
    val tilt get() = elevation

    fun interrupt() {
        suppressed = source?.soldier?.aim?.target
    }

    fun select() { suppressed = null }

    fun observe(world: World, right: Double, north: Double, reach: Double, shoulder: Double,
                units: Double, screenWidth: Double, turning: Boolean) {
        if (source !== world || tick > world.tick) {
            source = world
            tick = world.tick
            phase = 0
            suppressed = null
            return
        }
        if (tick == world.tick) return
        val dt = min(9L, world.tick - tick).toInt()
        tick = world.tick
        val held = world.soldier.gun?.weapon?.sight
        if (held != sight) {
            phase = 0
            sight = held
        }
        val id = world.soldier.aim.target
        if (id != suppressed) suppressed = null
        val found = !turning && id != null && id != suppressed && id in world.visible &&
            world.status == Status.PLAYING && focus(world, id, right, north, reach, shoulder, units, screenWidth)
        phase = (phase + if (found) dt else -dt).coerceIn(0, 9)
    }

    private fun focus(world: World, id: Long, right: Double, north: Double, reach: Double,
                      shoulder: Double, units: Double, screenWidth: Double): Boolean {
        val man = world.soldier
        val fitted = sight ?: return false
        val foe = world.foe(id) ?: return false
        if (!foe.hostile) return false
        val dx = foe.pos.x - man.pos.x
        val dz = foe.pos.y - man.pos.y
        val along = dx * right - dz * north
        if (along <= .0) return false
        val depth = reach + along
        val power = fitted.assistedPower(hypot(dx, dz), 1.8 * units / depth)
        if (power <= 1.0) return false
        // Don't zoom a peripheral mark out of the frame or turn toward a hidden foe.
        val cross = dx * north + dz * right - shoulderSide(reach)
        if (abs(cross) * units * power > depth * screenWidth * .36 || !canSee(world, man, foe)) return false
        elevation = atan2(snowHeight(foe.pos.y) + foe.raised + .90 - shoulder, depth)
        requested = power
        return true
    }

    fun shoulderSide(reach: Double) = .082 * reach
}
