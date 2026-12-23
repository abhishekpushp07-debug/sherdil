package app.sherdil.actors.hold.tools

import app.sherdil.actors.hold.Hold
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Digit
import app.sherdil.actors.rig.JOINT_FLOATS
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.hand
import app.sherdil.actors.rig.joint
import app.sherdil.actors.rig.knuckle
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.tools.BODY
import app.sherdil.actors.rig.tools.posed
import kotlin.math.abs

/** One point of the drawn man's surface and the way it faces. */
class SkinPoint(val at: Vec3, val out: Vec3)

/** A triangle of the drawn man's surface with a normal at each corner. */
class SkinFace(val corners: List<SkinPoint>) {
    private val across = (corners[1].at - corners[0].at) cross (corners[2].at - corners[0].at)
    val area = across.length / 2
    val middle = SkinPoint((corners[0].at + corners[1].at + corners[2].at) * (1 / 3.0), across.unit())

    /** The nearest place on the triangle. */
    fun nearest(p: Vec3): SkinPoint {
        val (a, b, c) = corners.map { it.at }
        val n = across.unit()
        val flat = p - n * ((p - a) dot n)
        fun side(from: Vec3, to: Vec3) = ((to - from) cross (flat - from)) dot n
        val shares = listOf(side(b, c), side(c, a), side(a, b)).map { it / (2 * area) }
        if (shares.all { it >= 0 }) return at(shares)
        return listOf(0 to 1, 1 to 2, 2 to 0).map { (i, j) ->
            val edge = corners[j].at - corners[i].at
            val along = (((p - corners[i].at) dot edge) / (edge dot edge)).coerceIn(0.0, 1.0)
            at((0..2).map { if (it == i) 1 - along else if (it == j) along else 0.0 })
        }.minBy { (it.at - p).length }
    }

    /** How far away the triangle is along a line, or null when the line misses it. */
    fun along(from: Vec3, way: Vec3): Double? {
        val slope = across dot way
        if (abs(slope) < 1e-12) return null
        val far = (across dot (corners[0].at - from)) / slope
        val hit = from + way * far
        val inside = (0..2).all { ((corners[(it + 1) % 3].at - corners[it].at) cross (hit - corners[it].at)) dot across >= 0 }
        return far.takeIf { it >= 0 && inside }
    }

    private fun at(shares: List<Double>): SkinPoint {
        fun mixed(of: (SkinPoint) -> Vec3) = of(corners[0]) * shares[0] + of(corners[1]) * shares[1] + of(corners[2]) * shares[2]
        return SkinPoint(mixed { it.at }, mixed { it.out })
    }
}

private class Skin(pose: Pose, bones: Set<Bone>) {
    private val palette = BODY.posed(pose).palette
    private val joints = bones.map { it.joint }.toSet()

    fun holds(i: Int) = (0..3).sumOf { k -> if (BODY.joints[i * 4 + k] in joints) BODY.weights[i * 4 + k].toDouble() else 0.0 } > 0.5
    fun point(i: Int) = SkinPoint(move(BODY.places, i, 1f), move(BODY.normals, i, 0f).unit())

    private fun move(v: FloatArray, i: Int, place: Float): Vec3 {
        val out = DoubleArray(3)
        for (k in 0..3) {
            val m = BODY.joints[i * 4 + k] * JOINT_FLOATS
            val w = BODY.weights[i * 4 + k].toDouble()
            for (a in 0..2) out[a] += w * (palette[m + a] * v[i * 3] + palette[m + 4 + a] * v[i * 3 + 1] + palette[m + 8 + a] * v[i * 3 + 2] + palette[m + 12 + a] * place)
        }
        return Vec3(out[0], out[1], out[2])
    }
}

/** The corners of the surface that hangs mostly on these bones, where the pose puts them. */
fun skinOf(pose: Pose, bones: Set<Bone>) = Skin(pose, bones).run { (0 until BODY.vertices).filter(::holds).map(::point) }

/** The same surface as whole triangles, so that a coarse mesh measures like a fine one. */
fun facesOf(pose: Pose, bones: Set<Bone>) = Skin(pose, bones).run {
    BODY.parts.values.flatMap { it.toList().chunked(3) }.filter { it.all(::holds) }.map { SkinFace(it.map(::point)) }.filter { it.area > 1e-10 }
}

/** How two gloves lie on each other, in millimetres. */
class Gloves(hold: Hold) {
    private val right = facesOf(hold.pose, gloveOf(Side.RIGHT))

    /** From each piece of the left palm to the right glove, with its area. Below 0 it is inside. */
    private val palm = facesOf(hold.pose, setOf(Bone.HAND_L)).filter { it.middle.out dot palmOut(hold.pose) > 0.5 }.map { backOut(it.middle) to it.area }
    private val fingers = facesOf(hold.pose, gloveOf(Side.LEFT) - Bone.HAND_L).map { gap(it.middle) to it.area }

    /** The share of the left palm that lies within 5 mm of the right glove. */
    val touching = palm.near()
    val palmDeep = -palm.minOf { it.first }
    val fingersDeep = -fingers.minOf { it.first }
    val fingersTouching = fingers.near()

    /** The share of the left fingers inside the right glove. Depth says little about them: no way out of a finger is long. */
    val fingersInside = fingers.within(0.0)

    private fun List<Pair<Double, Double>>.near() = within(5.0)
    private fun List<Pair<Double, Double>>.within(gap: Double) = filter { it.first < gap }.sumOf { it.second } / sumOf { it.second }

    /** The distance to the nearest piece of the right glove. It suits fingers, which lie along the glove. */
    private fun gap(skin: SkinPoint): Double {
        val near = right.map { it.nearest(skin.at) }.minBy { (it.at - skin.at).length }
        return (skin.at - near.at).length * if ((skin.at - near.at) dot near.out < 0) -1000 else 1000
    }

    /** Inside, how far the palm has to back off to be out again. The nearest way out of a finger is never more than half a finger. */
    private fun backOut(skin: SkinPoint): Double {
        val gap = gap(skin)
        return if (gap >= 0) gap else -(right.mapNotNull { it.along(skin.at, -skin.out) }.minOrNull() ?: 0.0) * 1000
    }

    override fun toString() = "%.0f%% of the palm and %.0f%% of the fingers touch, at most %.1f and %.1f mm deep, %.0f%% of the fingers inside".format(touching * 100, fingersTouching * 100, palmDeep, fingersDeep, fingersInside * 100)
}

private fun gloveOf(side: Side) = setOf(hand(side)) + Digit.entries.flatMap { digit -> (1..3).map { knuckle(side, digit, it) } }

/** The way the left palm faces. */
private fun palmOut(pose: Pose) = solve(pose)[Bone.HAND_L].turn * Vec3.RIGHT
