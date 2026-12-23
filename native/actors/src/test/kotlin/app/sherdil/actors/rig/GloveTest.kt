package app.sherdil.actors.rig

import app.sherdil.actors.rig.tools.PARTS
import app.sherdil.actors.rig.tools.THICKNESS
import app.sherdil.actors.rig.tools.fists
import app.sherdil.actors.rig.tools.flatHands
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertTrue

/** Fingers are read from the mesh and held against the bones of their neighbours. */
class GloveTest {
    private fun Solved.chain(side: Side, digit: Digit) = (1..3).map { this[knuckle(side, digit, it)] }.let { (a, b, c) -> listOf(a.at, b.at, c.at, c * (knuckle(side, digit, 3).offset * 0.6)) }

    private fun away(p: Vec3, a: Vec3, b: Vec3): Double {
        val along = b - a
        return (p - mix(a, b, (((p - a) dot along) / (along dot along)).coerceIn(0.0, 1.0))).length
    }

    /** Points of the mesh that hang on the outer two bones of a finger. */
    private fun finger(side: Side, digit: Digit, pose: Pose): List<Vec3> {
        val shape = PARTS.getValue("glove " + side.name.lowercase()).shape()
        val moved = Measure.skin(shape, palette(pose))
        val own = listOf(2, 3).map { knuckle(side, digit, it).joint }
        return (0 until shape.vertices).filter { v -> (0..3).sumOf { if (shape.joints[v * 4 + it] in own) shape.weights[v * 4 + it].toDouble() else 0.0 } > 0.6 }
            .map { Vec3(moved.positions[it * 3].toDouble(), moved.positions[it * 3 + 1].toDouble(), moved.positions[it * 3 + 2].toDouble()) }
    }

    /** How deep any finger sinks into another, in metres. */
    private fun crossing(side: Side, pose: Pose): Double {
        val man = solve(pose)
        var worst = 0.0
        for (one in Digit.entries) for (p in finger(side, one, pose).also { assertTrue(it.size > 10) }) for (other in Digit.entries) if (other != one) {
            val chain = man.chain(side, other)
            worst = max(worst, THICKNESS.getValue(other) - (1..2).minOf { away(p, chain[it], chain[it + 1]) })
        }
        return worst
    }

    @Test
    fun `no finger crosses another in an open hand or a fist`() {
        for (side in Side.entries) for ((name, pose) in listOf("at rest" to Pose(), "at ease" to AT_EASE, "flat" to flatHands(), "fist" to fists())) {
            val deep = crossing(side, pose)
            println("Glove $side $name: fingers sink %.1f mm into each other".format(deep * 1000))
            assertTrue(deep < 0.002, "$side $name: $deep")
        }
        val crossed = flatHands().apply { this[Bone.INDEX_1_R] = turnX(-20.0) }
        assertTrue(crossing(Side.RIGHT, crossed) > 0.002, "a first finger laid across the middle one must be seen")
        val shallow = fists().apply { for (number in 1..3) bend(knuckle(Side.RIGHT, Digit.THUMB, number), flex = 45.0) }
        assertTrue(crossing(Side.RIGHT, shallow) > 0.002, "a thumb pushed through the fist must be seen")
    }

    @Test
    fun `thumbs lie on opposite sides and fingers fold toward the palm`() {
        for (side in Side.entries) {
            val still = solve(Pose())
            assertTrue(still.chain(side, Digit.THUMB).last().z < still[hand(side)].at.z - 0.03, "$side thumb points ahead with the palm on the thigh")
            val open = solve(flatHands())
            val shut = solve(fists())
            fun inHand(man: Solved, digit: Digit, at: Int = 3) = man[hand(side)].inverse() * man.chain(side, digit)[at]
            for (digit in Digit.entries - Digit.THUMB) assertTrue(inHand(shut, digit, 2).x * -side.sign > inHand(open, digit, 2).x * -side.sign + 0.02, "$side $digit folds away from the palm")
            // The thumb closes outside the fist.
            assertTrue(inHand(shut, Digit.THUMB).x * -side.sign > 0.03)
            val long = (Digit.entries - Digit.THUMB).associateWith { -inHand(open, it).y }
            assertTrue(long.maxBy { it.value }.key == Digit.MIDDLE && long.minBy { it.value }.key == Digit.LITTLE, "$long")
        }
        fun side(s: Side) = solve(flatHands()).let { it[hand(s)].inverse() * it.chain(s, Digit.THUMB).last() }
        assertTrue((side(Side.RIGHT) - side(Side.LEFT).mirrored()).length < 1e-6)
    }
}
