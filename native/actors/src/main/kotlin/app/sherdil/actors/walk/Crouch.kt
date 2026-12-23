package app.sherdil.actors.walk

import app.sherdil.rules.Body
import app.sherdil.rules.CROUCH_TICKS
import app.sherdil.rules.Gait
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** The stride of a man who is down by [at]. The walker takes his height and his lean from it in every tick, just as they are. */
internal fun strideAt(at: Double, gait: Gait) = strideOf(Stance.STAND, gait).toward(strideOf(Stance.CROUCH, gait), min(at, 1.0))

/** How far a man who is down by [at] bows forward, in radians. */
internal fun bowAt(at: Double) = 0.78 * min(at, 1.0)

/** How far his hips stay behind his feet then, in metres. An ankle bends only so far, so a deep bend needs it. */
internal fun backAt(at: Double) = 0.17 * min(at, 1.0)

/** How far he is down: 0 standing, 1 crouched and 2 tucked behind cover. He is down on the tick on which the stance changes, and turns back from anywhere without a jerk. */
internal class Lowering {
    var at = 0.0
        private set
    private var speed = 0.0
    private var goal = -1.0
    private var ticksLeft = 1.0

    /** Call once in every tick. The first call finds him in his stance. */
    fun observe(body: Body) {
        if (goal < 0) {
            goal = body.stance.depth
            at = goal
        }
        val change = (body as? Soldier)?.change
        val wanted = (change?.to ?: body.stance).depth
        // A foe changes at once, and one who thinks better of it goes back the way he came.
        if (wanted != goal) ticksLeft = max(3.0, abs(wanted - at) * CROUCH_TICKS)
        goal = wanted
        if (change != null) ticksLeft = change.ticksLeft + 1.0
        val share = 1 / max(1.0, ticksLeft)
        val way = goal - at
        at = bend(at, goal, speed / share, 0.0, share)
        speed = 6 * share * share * (1 - share) * way + (1 - share) * (1 - 3 * share) * speed
        ticksLeft -= 1
    }

    private val Stance.depth get() = if (this == Stance.STAND) 0.0 else 1.0
}
