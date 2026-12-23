package app.sherdil.actors.rig

import app.sherdil.actors.rig.tools.PARTS
import app.sherdil.actors.rig.tools.flatHands
import app.sherdil.actors.rig.tools.looking
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertTrue

/** Wide nets under gloves and headgear in motion. */
class FingerAndHelmetTest {
    private fun Shape.at(i: Int) = Vec3(positions[i * 3].toDouble(), positions[i * 3 + 1].toDouble(), positions[i * 3 + 2].toDouble())
    private fun Shape.holds(p: Vec3) = Measure.winding(positions, indices, p.array()) > 0.5

    @Test
    fun `ten fingers stand apart and each bends in its own three joints`() {
        for (side in Side.entries) {
            val glove = PARTS.getValue("glove " + side.name.lowercase()).shape()
            // The finger whose outer two joints carry most of a corner.
            val owner = List(glove.vertices) { v ->
                val most = (0..3).maxBy { glove.weights[v * 4 + it] }
                Digit.entries.firstOrNull { digit -> (2..3).any { knuckle(side, digit, it).joint == glove.joints[v * 4 + most] } }
            }
            val webbed = (0 until glove.triangles).count { t -> (0..2).mapNotNull { owner[glove.indices[t * 3 + it]] }.toSet().size > 1 }
            assertTrue(webbed == 0, "$side: $webbed triangles run from one finger to another")
            val poses = listOf("flat" to flatHands()) + (1..3).map { joint ->
                "bent at $joint" to flatHands().apply { for (digit in Digit.entries) bend(knuckle(side, digit, joint), flex = if (digit == Digit.THUMB) 40.0 else 65.0) }
            }
            for ((name, pose) in poses) {
                val man = solve(pose)
                val moved = Measure.skin(glove, palette(pose))
                for (digit in Digit.entries) {
                    val last = knuckle(side, digit, 3)
                    val tip = man[last] * (last.offset * 0.6)
                    assertTrue(moved.holds(tip) && Measure.distance(moved.positions, moved.indices, tip.array()) > 0.003, "$side $name: the bone of the $digit has left its glove")
                }
                for ((a, b) in Digit.entries.drop(1).zipWithNext()) for (number in 2..3) {
                    val between = (man[knuckle(side, a, number)].at + man[knuckle(side, b, number)].at) * 0.5
                    assertTrue(!moved.holds(between), "$side $name: $a and $b are one")
                }
            }
        }
    }

    /** Where the head can go at most: both ways round, up and down, to both sides, and two of them at once. */
    private val limits = listOf(-1.0, 0.0, 1.0).flatMap { turn -> listOf(-45.0, 0.0, 40.0).map { down -> looking(turn = 75 * turn, down = down) } } +
        listOf(-35.0, 35.0).map { looking(tilt = it) }

    /** The nearest thing on a line, or null. */
    private fun Shape.along(from: Vec3, way: Vec3) = (0 until triangles).mapNotNull { t ->
        val (a, b, c) = (0..2).map { at(indices[t * 3 + it]) }
        val across = (b - a) cross (c - a)
        val slope = across dot way
        val far = (across dot (a - from)) / slope
        val hit = from + way * far
        far.takeIf { kotlin.math.abs(slope) > 1e-14 && far > 0 && listOf(a to b, b to c, c to a).all { (p, q) -> ((q - p) cross (hit - p)) dot across >= 0 } }
    }.minOrNull()

    @Test
    fun `at every limit both eyes see out between rim and gaiter, and the helmet stays where it sits on the head`() {
        val helmet = PARTS.getValue("helmet").shape()
        val gaiter = PARTS.getValue("gaiter").shape()
        val eyes = PARTS.getValue("head").shape(setOf(Surface.GLASS))
        val sat = palette(AT_EASE)
        fun Shape.onHead(pose: Pose, skin: FloatArray) = solve(pose)[Bone.HEAD].inverse().let { back -> Measure.skin(this, skin).let { s -> indices.distinct().map { back * s.at(it) } } }
        val rest = helmet.onHead(AT_EASE, sat)
        val glass = eyes.onHead(AT_EASE, sat)
        val centres = Side.entries.map { side -> glass.filter { it.x * side.sign > 0 }.let { all -> all.reduce { a, b -> a + b } * (1.0 / all.size) } }
        assertTrue((centres[0] - centres[1].mirrored()).length < 0.002, "eyes at $centres")
        for ((i, pose) in limits.withIndex()) {
            val skin = palette(pose)
            var slip = 0.0
            for ((was, now) in rest.zip(helmet.onHead(pose, skin)) + glass.zip(eyes.onHead(pose, skin))) slip = max(slip, (was - now).length)
            assertTrue(slip < 0.0005, "limit $i: helmet or eyes slip ${slip * 1000} mm on the head")
            val head = solve(pose)[Bone.HEAD]
            val cloths = listOf("helmet" to helmet, "gaiter" to gaiter).map { (name, cloth) -> name to Measure.skin(cloth, skin) }
            for (eye in centres) for (up in listOf(-20.0, 0.0, 25.0)) for (aside in listOf(-40.0, 0.0, 40.0)) for ((name, cloth) in cloths) {
                val seen = cloth.along(head * eye, head.turn * (turnY(aside) * turnX(up) * Vec3.FORWARD))
                assertTrue(seen == null, "limit $i: the $name covers the eye at ${eye.x} for a look $up up and $aside aside, $seen m away")
            }
        }
    }
}
