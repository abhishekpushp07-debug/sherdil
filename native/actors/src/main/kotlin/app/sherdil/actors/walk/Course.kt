package app.sherdil.actors.walk

import app.sherdil.rules.Body
import app.sherdil.rules.DT
import app.sherdil.rules.Gait
import app.sherdil.rules.Player
import app.sherdil.rules.Stance
import app.sherdil.rules.Steps
import app.sherdil.rules.Vec2
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min

/** Below this many metres per second he shuffles, because a full stride would leave a foot in the air for seconds. */
private const val SHUFFLE = 0.4

/** The soldier runs at 4.2 m/s and the slowest running foe at 3.4. The fastest walking foe goes at 2.8. */
private const val RUN_FROM = 3.1

/** Where the body goes and where it faces, read from its places and its heading. */
internal class Course(body: Body, place: Vec2 = body.pos, facing: Double = body.heading) {
    var root = place
        private set

    /** The ground covered in the last tick, and its direction the last time he really went somewhere. */
    var moved = Vec2(0.0, 0.0)
        private set
    var travel = forward(body.heading)
        private set
    var gait = Gait.STILL
        private set
    var backwards = false
        private set
    var aim = body.heading
        private set

    /** The turn from the aim to the way the legs work. Backing off, they work the other way round. */
    var twist = 0.0
        private set

    /** The stride of this gait, and the one he has while he changes into it. */
    /** How far he is down. */
    val low = Lowering().also { it.observe(body) }
    /** His stride standing, crouched and tucked. A change of gait comes on slowly in each. */
    private val kinds = Array(3) { strideAt(it.toDouble(), Gait.STILL) }
    var goal = strideAt(low.at, Gait.STILL)
        private set
    var stride = goal
        private set
    var stepMetres = Steps.length(Stance.STAND, Gait.STILL)
        private set
    val steps get() = if (gait == Gait.STILL) 0.0 else moved.length / stepMetres

    /** The way the hips face. The boots lead them. */
    val hips = Spring(facing, 13.0)

    /** 1 while he turns about to the right, -1 to the left. */
    private var about = 0.0

    /** How far the hips still have to turn. */
    val toTurn get() = turn(hips.at, aim + 0.62 * twist).let { if (it * about < 0 && abs(it) > ABOUT) it + about * 2 * PI else it }

    /** Takes in one tick. Answers whether he has just set off. */
    fun follow(body: Body): Boolean {
        moved = body.pos - root
        root = body.pos
        val metres = moved.length
        val was = gait
        // A little slack, so that a speed on the border does not flicker.
        fun atLeast(limit: Double, from: Gait) = metres / DT >= if (was >= from) limit * 0.93 else limit * 1.07
        gait = when {
            !atLeast(SHUFFLE, Gait.WALK) -> Gait.STILL
            atLeast((Player.RUN + Player.SPRINT) / 2, Gait.SPRINT) -> Gait.SPRINT
            atLeast(RUN_FROM, Gait.RUN) -> Gait.RUN
            else -> Gait.WALK
        }
        if (gait != Gait.STILL) travel = moved * (1 / metres)
        low.observe(body)
        val standing = Steps.length(Stance.STAND, gait)
        stepMetres = standing + (Steps.length(Stance.CROUCH, gait) - standing) * min(low.at, 1.0)
        goal = strideAt(low.at, gait)
        for (k in kinds.indices) kinds[k] = kinds[k].toward(strideAt(k.toDouble(), gait), 0.3)
        // His height follows the lowering with nothing in between, or he would be down too late.
        stride = if (low.at <= 1) kinds[0].toward(kinds[1], low.at) else kinds[1].toward(kinds[2], low.at - 1)

        aim = body.heading
        val off = turn(aim, headingOf(travel))
        backwards = gait != Gait.STILL && abs(off) > if (backwards) 1.6 else 1.85
        twist = if (gait == Gait.STILL) 0.0 else if (backwards) turn(PI, off) else off
        return was == Gait.STILL && gait != Gait.STILL
    }

    /** How far the hips turn from a boot that carries. */
    val hipTurn get() = HIP_TURN - SQUAT * min(1.0, low.at)

    /** Turns the hips toward the way he goes, as far as the boots let them. */
    fun turnHips(left: Foot, right: Foot) {
        val way = toTurn
        // To face about he turns away from his front foot, because the other way round his legs would cross.
        if (abs(way) < ABOUT) about = 0.0
        else if (about == 0.0) about = if (((left.at - right.at) dot forward(hips.at)) > 0) 1.0 else -1.0
        hips.follow(hips.at + toTurn)
        for (boot in listOf(left, right)) {
            val over = turn(boot.yaw, hips.at)
            if (abs(over) > hipTurn) hips.hold(hips.at - over + over.coerceIn(-hipTurn, hipTurn))
        }
    }
}

/** From here on he turns about, and keeps to one side while he does. */
private const val ABOUT = 2.2

/** The hips of a standing man turn this far from each boot, and in a squat by [SQUAT] less. */
private const val HIP_TURN = 0.85
private const val SQUAT = 0.45
