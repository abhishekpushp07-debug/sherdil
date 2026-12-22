package app.sherdil.actors.walk

import app.sherdil.actors.walk.Joint.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

/** The worst value found, with the frame and the joint to look at. */
data class Worst(val value: Double, val frame: Int, val joint: Joint) {
    override fun toString() = "%.2f at frame %d, %s".format(value, frame, joint)
}

/** Shares of all frames in which each foot, both feet or neither foot carries weight. */
data class Support(val left: Double, val right: Double, val both: Double, val neither: Double)

infix fun P3.dot(o: P3) = x * o.x + y * o.y + z * o.z
infix fun P3.cross(o: P3) = P3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
fun P3.unit() = this * (1 / length)

/** The part of this that is square to a direction of length 1. */
private fun P3.squareTo(way: P3) = this - way * (this dot way)

/** Which way the hips face, level or not. */
fun Figure.front() = ((this[CHEST] - this[PELVIS]) cross (this[RIGHT_HIP] - this[LEFT_HIP])).unit()

private val LEFT_FOOT = listOf(LEFT_HEEL, LEFT_BALL, LEFT_TOE)
private val RIGHT_FOOT = listOf(RIGHT_HEEL, RIGHT_BALL, RIGHT_TOE)
private val LEFT_LEG = listOf(LEFT_HIP, LEFT_KNEE, LEFT_ANKLE, LEFT_HEEL, LEFT_TOE)
private val RIGHT_LEG = listOf(RIGHT_HIP, RIGHT_KNEE, RIGHT_ANKLE, RIGHT_HEEL, RIGHT_TOE)

/** Pairs of joints whose distance never changes. */
val BONES = listOf(
    PELVIS to CHEST, CHEST to NECK, NECK to HEAD, HEAD to CROWN, LEFT_HIP to RIGHT_HIP,
    PELVIS to LEFT_HIP, LEFT_HIP to LEFT_KNEE, LEFT_KNEE to LEFT_ANKLE,
    LEFT_ANKLE to LEFT_HEEL, LEFT_ANKLE to LEFT_BALL, LEFT_HEEL to LEFT_BALL, LEFT_BALL to LEFT_TOE,
    PELVIS to RIGHT_HIP, RIGHT_HIP to RIGHT_KNEE, RIGHT_KNEE to RIGHT_ANKLE,
    RIGHT_ANKLE to RIGHT_HEEL, RIGHT_ANKLE to RIGHT_BALL, RIGHT_HEEL to RIGHT_BALL, RIGHT_BALL to RIGHT_TOE,
    CHEST to LEFT_SHOULDER, LEFT_SHOULDER to LEFT_ELBOW, LEFT_ELBOW to LEFT_WRIST,
    CHEST to RIGHT_SHOULDER, RIGHT_SHOULDER to RIGHT_ELBOW, RIGHT_ELBOW to RIGHT_WRIST,
)

/**
 * Measures a take of figures [dt] seconds apart over a ground given as height at x and z.
 * Lengths are in millimetres, angles in degrees, speeds in metres per second.
 * A change between two frames is reported at the later one.
 */
class Measure(private val take: List<Figure>, private val dt: Double, private val ground: (Double, Double) -> Double = { _, _ -> 0.0 }) {
    init {
        require(take.size >= 3) { "A take needs three frames to show an acceleration" }
        // A broken number would win no comparison and so would pass every check.
        for ((f, figure) in take.withIndex()) for (joint in Joint.entries) {
            require(figure[joint].length.isFinite()) { "$joint is nowhere at frame $f" }
        }
    }

    /** The furthest apart any loaded joint has been from itself within one plant. */
    fun slide(): Worst = overLoaded { f, joint ->
        (f - 1 downTo 0).asSequence().takeWhile { joint in take[it].loaded }
            .maxOfOrNull { (take[f][joint] - take[it][joint]).length * 1000 } ?: 0.0
    }

    /** The largest gap between a loaded joint and the ground, above or below. */
    fun hover(): Worst = overLoaded { f, joint -> abs(depth(take[f][joint])) }

    /** Change of pelvis height, as if every frame lasted a sixtieth of a second. */
    fun pelvisStep(): Worst = (1..take.lastIndex).map { f ->
        Worst(abs(take[f][PELVIS].y - take[f - 1][PELVIS].y) * 1000 / (60 * dt), f, PELVIS)
    }.maxBy { it.value }

    /** Speed relative to the pelvis, or in the world. */
    fun speed(inWorld: Boolean = false): Worst = overJoints(1..take.lastIndex) { f, joint -> velocity(f, joint, inWorld).length }

    /** Metres per second squared. A pop shows as a spike that grows as the frames get closer. */
    fun acceleration(inWorld: Boolean = false): Worst = overJoints(2..take.lastIndex) { f, joint ->
        (velocity(f, joint, inWorld) - velocity(f - 1, joint, inWorld)).length / dt
    }

    /** The straightest knee. 0 is locked and less than 0 bends the wrong way. */
    fun leastBend(): Worst = overKnees(::bend).minBy { it.value }

    fun mostBend(): Worst = overKnees(::bend).maxBy { it.value }

    /** How far a clearly bent knee points away from its own toes. */
    fun kneeOffToes(): Worst = overKnees { figure, leg ->
        if (abs(bend(figure, leg)) < 10) 0.0 else abs(kneeTurn(figure, leg))
    }.maxBy { it.value }

    /** Change of length against a figure known to be right. */
    fun boneError(rest: Figure = take[0]): Worst = take.indices.flatMap { f ->
        BONES.map { (a, b) -> Worst(abs((take[f][a] - take[f][b]).length - (rest[a] - rest[b]).length) * 1000, f, b) }
    }.maxBy { it.value }

    /** The deepest point below ground. It looks along the bones too, because a stair edge can pass between heel and toe. */
    fun sunk(): Worst = take.indices.flatMap { f ->
        BONES.map { (a, b) -> Worst(along(take[f][a], take[f][b]).maxOf(::depth).coerceAtLeast(0.0), f, b) }
    }.maxBy { it.value }

    fun support(): Support {
        fun share(holds: (Boolean, Boolean) -> Boolean) = take.count { holds(it.carries(LEFT_FOOT), it.carries(RIGHT_FOOT)) } / take.size.toDouble()
        return Support(share { l, _ -> l }, share { _, r -> r }, share { l, r -> l && r }, share { l, r -> !l && !r })
    }

    /** The longest time in milliseconds with nothing loaded, ending at the frame given. */
    fun flight(): Worst {
        var frames = 0
        return take.mapIndexed { f, figure ->
            frames = if (figure.loaded.isEmpty()) frames + 1 else 0
            Worst(frames * dt * 1000, f, PELVIS)
        }.maxBy { it.value }
    }

    /** The shortest whole plant of a foot in milliseconds. Flicker here would hide a slide. Null when no plant both begins and ends. */
    fun shortestPlant(): Worst? = listOf(LEFT_FOOT, RIGHT_FOOT).flatMap { foot ->
        val changes = (1..take.lastIndex).filter { take[it].carries(foot) != take[it - 1].carries(foot) }
        changes.zipWithNext().filter { (from, _) -> take[from].carries(foot) }
            .map { (from, to) -> Worst((to - from) * dt * 1000, from, foot[0]) }
    }.minByOrNull { it.value }

    /** The least room from left to right between matching foot joints, across the hips. Less than 0 is crossed. */
    fun feetApart(): Worst = take.flatMapIndexed { f, figure ->
        val hips = figure[RIGHT_HIP] - figure[LEFT_HIP]
        val right = P3(hips.x, 0.0, hips.z).unit()
        LEFT_FOOT.zip(RIGHT_FOOT) { l, r -> Worst(((figure[r] - figure[l]) dot right) * 1000, f, l) }
    }.minBy { it.value }

    /** The closest the centre lines of the two legs come below the hips. About 90 means that the boots touch. */
    fun legsApart(): Worst = take.flatMapIndexed { f, figure ->
        fun points(leg: List<Joint>) = leg.drop(1).zipWithNext { a, b -> along(figure[a], figure[b]).map { b to it } }.flatten()
        val others = points(RIGHT_LEG)
        points(LEFT_LEG).map { (joint, at) -> Worst(others.minOf { (at - it.second).length } * 1000, f, joint) }
    }.minBy { it.value }

    private fun Figure.carries(foot: List<Joint>) = foot.any { it in loaded }

    private fun depth(at: P3) = (ground(at.x, at.z) - at.y) * 1000

    private fun along(a: P3, b: P3) = (0..8).map { a + (b - a) * (it / 8.0) }

    private fun velocity(f: Int, joint: Joint, inWorld: Boolean): P3 {
        fun at(frame: Int) = if (inWorld) take[frame][joint] else take[frame][joint] - take[frame][PELVIS]
        return (at(f) - at(f - 1)) * (1 / dt)
    }

    /** Turn of the knee's bend from the foot's direction, seen along the shin. */
    private fun kneeTurn(figure: Figure, leg: List<Joint>): Double {
        val (hip, knee, ankle, heel, toe) = leg.map { figure[it] }
        val shin = (ankle - knee).unit()
        val foot = (toe - heel).unit().squareTo(shin)
        // A foot stretched in line with the shin says nothing, so ask the hips.
        val front = (if (foot.length > 0.2) foot else figure.front().squareTo(shin)).unit()
        val bend = (knee - hip).squareTo(shin)
        return atan2((front cross bend) dot shin, front dot bend) * 180 / PI
    }

    private fun bend(figure: Figure, leg: List<Joint>): Double {
        val (hip, knee, ankle) = leg.map { figure[it] }
        val thigh = knee - hip
        val shin = ankle - knee
        val angle = atan2((thigh cross shin).length, thigh dot shin) * 180 / PI
        return if (angle > 0.0 && abs(kneeTurn(figure, leg)) > 90) -angle else angle
    }

    private fun overKnees(value: (Figure, List<Joint>) -> Double) = take.flatMapIndexed { f, figure ->
        listOf(LEFT_LEG, RIGHT_LEG).map { Worst(value(figure, it), f, it[1]) }
    }

    private fun overJoints(frames: IntRange, value: (Int, Joint) -> Double) =
        frames.flatMap { f -> Joint.entries.map { Worst(value(f, it), f, it) } }.maxBy { it.value }

    private fun overLoaded(value: (Int, Joint) -> Double) =
        take.flatMapIndexed { f, figure -> figure.loaded.map { Worst(value(f, it), f, it) } }.maxByOrNull { it.value }
            ?: error("Nothing was ever loaded, so there is no contact to measure")
}
