package app.sherdil.game.night

import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.NightView
import app.sherdil.firstnight.Step
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.World
import kotlin.math.atan2
import kotlin.math.hypot

/** A single look at the authored saddle, never at a hidden enemy. The
 * mission owns the clock, even on a skipped frame or a cancelled look. */
internal class FlareLook {
    private var source: World? = null
    private var epoch = Long.MIN_VALUE
    private var touch = Long.MIN_VALUE
    private var startYaw = .0
    private var startPitch = .0
    private var arc = .0
    private var room = .0
    private var previous = 0L
    private var focus = .0
    val gain get() = 1.0 + .46 * focus
    private var active = false
    var yaw = .0
        private set
    var pitch = .0
        private set

    fun interrupt() {
        touch = source?.tick ?: Long.MIN_VALUE
        active = false
    }

    fun advance(world: World, view: NightView?, hit: Long, owned: Boolean, heading: Double, tilt: Double): Boolean {
        if (source !== world) {
            source = world
            epoch = Long.MIN_VALUE
            touch = Long.MIN_VALUE
            active = false
            previous = world.tick
            focus = .0
        }
        // On a touch or impact stop steering immediately. Ease the lens out
        // independently, without restoring the old bearing over a player's hand.
        val elapsed = (world.tick - previous).coerceAtLeast(0L)
        previous = world.tick
        if (focus > .0) focus = maxOf(.0, focus - elapsed / 12.0)
        if (view == null || view.flareTicks <= 0 || view.step !is Step.Defend) {
            active = false
            return false
        }
        val second = TICKS_PER_SECOND
        val age = 20 * second - view.flareTicks
        val launch = world.tick - age
        if (launch != epoch) {
            epoch = launch
            active = false
            // A restored view in the middle of a fight must never replay the reveal.
            if (age !in 0 until second || launch < 0 || touch >= launch - 1) return false
            val defence = view.step as Step.Defend
            val saddle = defence.probes.firstOrNull { group -> group.men.any { it.id == ChowkiId.SCOUT } }
                ?.wait ?: return false
            val foot = world.soldier.pos
            // Close to the flare, keep the wider composition. This depends on
            // the fixed launch point, never on which guards have become visible.
            val distance = hypot(defence.flare.x - foot.x, defence.flare.y - foot.y)
            room = ((distance - 26.0) / 13.0).coerceIn(.0, 1.0)
            val bearing = Math.toDegrees(atan2(saddle.x - foot.x, foot.y - saddle.y))
            arc = Math.IEEEremainder(bearing - heading, 360.0)
            startYaw = heading
            startPitch = tilt
            active = true
        }
        if (owned || hit >= launch || world.status != Status.PLAYING) active = false
        if (!active) return false
        // Let the flare rise for one second. Hold the saddle for half a
        // second at the apex. A quarter ramp limits even a half turn to 4°/tick.
        val t = minOf((age - second) / (2.0 * second), (6 * second - age) / (2.5 * second)).coerceIn(.0, 1.0)
        val progress = when {
            t < .25 -> 8 * t * t / 3
            t > .75 -> 1 - 8 * (1 - t) * (1 - t) / 3
            else -> (t - .125) / .75
        }
        yaw = (startYaw + arc * progress).mod(360.0)
        val zoom = minOf((age - second) / (2.0 * second), (6 * second - age) / 42.0).coerceIn(.0, 1.0)
        focus = zoom * zoom * (3 - 2 * zoom) * room
        pitch = startPitch + (-9.0 - startPitch) * progress + 5.0 * focus
        if (age >= 6 * second) active = false
        return true
    }
}
