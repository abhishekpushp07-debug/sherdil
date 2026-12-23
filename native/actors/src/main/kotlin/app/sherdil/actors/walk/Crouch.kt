package app.sherdil.actors.walk

import app.sherdil.rules.Body
import app.sherdil.rules.CROUCH_TICKS
import app.sherdil.rules.DUCK_TICKS
import app.sherdil.rules.Gait
import app.sherdil.rules.Guard
import app.sherdil.rules.PEEK_TICKS
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.forward
import app.sherdil.rules.guard
import app.sherdil.rules.minus
import kotlin.math.max
import kotlin.math.min

/** Behind low cover even his helmet stays under the edge until this height, and comes over it on the tick that shows him. */
internal const val HIDDEN = 1.85
private const val UP_AND_OVER = -0.36
private const val GATHERS = 0.02

/** Beside high cover nobody sees him over the edge, so he may rise earlier on his way out. */
private const val BRINK = 1.45
private const val OVER_THE_EDGE = -0.35

/** Once he is up he keeps his knees bent and leans to the edge, ready to drop again. */
private const val PEEKS_AT = 0.3

/**
 * How low a man holds himself while he is on his feet: 0 stands, 1 crouches and 2 tucks in behind cover.
 * It ends a change on the very tick the rules end it, and turns back without a jump when the change is taken back.
 */
internal class Lowering {
    var at = 0.0
        private set
    private var speed = 0.0
    private var known = false
    private var place = Vec2(0.0, 0.0)

    /** Where he is on his way to, how many ticks that still takes and how many it has taken. */
    private var goal = 0.0
    private var left = 0
    private var spent = 0

    /** Call once for every finished tick. */
    fun observe(body: Body) {
        if (!known) return restart(body)
        val soldier = body as? Soldier
        val change = soldier?.change
        val shelter = soldier?.shelter
        val rest = restOf(body)
        val was = at
        // Who backs away from the wall needs his legs, so he gets up sooner.
        val leaves = shelter != null && ((body.pos - place) dot forward(shelter.heading)) < -0.01
        place = body.pos
        when {
            // He ducks, and is down on the tick that protects him.
            shelter != null && shelter.guard == Guard.PEEKING && shelter.ticks > 0 -> move(2.0, DUCK_TICKS - shelter.ticks + 1)
            shelter != null && shelter.guard == Guard.DUCKED && shelter.ticks > 0 -> if (shelter.side == 0 && !leaves) loads(shelter.ticks) else move(BRINK, PEEK_TICKS - shelter.ticks, OVER_THE_EDGE)
            change != null -> move(low(change.to), change.ticksLeft + 1)
            rest == goal -> move(rest, left)
            // The rules changed him at once, or he takes a change back. Going back takes three ticks longer than he has come, because he has to stop first.
            shelter != null -> move(rest, DUCK_TICKS)
            else -> move(rest, if (spent == 0) CROUCH_TICKS else min(spent + 3, CROUCH_TICKS))
        }
        // He cannot fold up further than that, and while he is protected he does not come over the edge any more.
        if (at > 2) stop(2.0)
        if (shelter != null && shelter.guard == Guard.DUCKED && was >= BRINK && at < BRINK) stop(BRINK)
    }

    /** He is somewhere new, so nothing leads up to how he stands. */
    fun restart(body: Body) = rest(body, restOf(body))

    /** Somebody else has moved him and leaves him simply in his stance, or tucked in if the rules protect him already. */
    fun leftAt(body: Body) = rest(body, if ((body as? Soldier)?.guard == Guard.DUCKED) 2.0 else low(body.stance))

    private fun rest(body: Body, there: Double) {
        known = true
        place = body.pos
        at = there
        goal = at
        speed = 0.0
        left = 0
        spent = 0
    }

    /** Before he comes up over the edge he gathers himself under it, so that he answers the button at once. */
    private fun loads(ticks: Int) {
        move(HIDDEN, PEEK_TICKS - ticks, UP_AND_OVER)
        val most = 2 - GATHERS * ticks
        if (at > most) {
            at = most
            speed = -GATHERS
        }
    }

    private fun stop(place: Double) {
        at = place
        speed = 0.0
    }

    private fun restOf(body: Body) = when ((body as? Soldier)?.guard) {
        Guard.DUCKED -> 2.0
        Guard.PEEKING -> PEEKS_AT
        else -> low(body.stance)
    }

    private fun low(stance: Stance) = if (stance == Stance.STAND) 0.0 else 1.0

    /** One tick of the smooth way that arrives after so many ticks with the speed asked for. */
    private fun move(to: Double, ticks: Int, arriving: Double = 0.0) {
        spent = if (ticks <= 1) 0 else if (to == goal) spent + 1 else 1
        goal = to
        left = max(0, ticks - 1)
        if (left == 0) {
            at = to
            speed = arriving
            return
        }
        val n = ticks.toDouble()
        val way = to - at
        val bend = (3 * way / n - 2 * speed - arriving) / n
        val twist = (speed + arriving - 2 * way / n) / (n * n)
        at += speed + bend + twist
        speed += 2 * bend + 3 * twist
    }
}

private val CROUCHED = stride(1.12, 0.0, 0.15, 0.56, 0.000, 0.56, 0.000, 0.05, 0.00, -0.30, 0.0, 0.20, 0.90)
private val CROUCHING = stride(1.20, 0.27, 0.12, 0.595, 0.008, 0.60, 0.030, 0.07, 0.15, -0.90, 0.05, 0.35, 0.90)
private val TUCKED = CROUCHED.copy(hips = 0.365, width = 0.16)
private val TUCKING = CROUCHING.copy(hips = 0.47, width = 0.14)

/** The stride of a gait for a man who holds himself this low. */
internal fun strideAt(at: Double, gait: Gait): Stride {
    val still = gait == Gait.STILL
    val low = if (still) CROUCHED else CROUCHING
    return if (at <= 1) strideOf(Stance.STAND, gait).toward(low, at) else low.toward(if (still) TUCKED else TUCKING, at - 1)
}

/** How far he bends forward over his thighs, in radians, and how far his hips go back behind his heels, in metres. */
internal fun bowAt(at: Double) = if (at <= 1) 0.78 * at else 0.78 + 0.32 * (at - 1)
internal fun backAt(at: Double) = if (at <= 1) 0.17 * at else 0.17 + 0.05 * (at - 1)
