package app.sherdil.actors.rig

import app.sherdil.actors.rig.tools.GUIDES
import app.sherdil.actors.rig.tools.Guide
import app.sherdil.actors.rig.tools.Mesh
import app.sherdil.actors.rig.tools.PARTS
import app.sherdil.rules.StanceRow
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

fun Vec3.array() = doubleArrayOf(x, y, z)
fun Mesh.shape(chosen: Set<Surface> = parts.keys) = Shape(places, normals, chosen.flatMap { parts[it]?.asList().orEmpty() }.toIntArray(), joints, weights)
fun Mesh.shape(pose: Pose) = Measure.skin(shape(), palette(pose))

/** The finished man, measured from the triangles the phone will draw. */
class BodyTest {
    private fun measured(guide: Guide, grown: Double = 1.0): Measure.Section {
        val shape = PARTS.getValue(guide.part).shape(Pose())
        for (i in shape.positions.indices step 3) shape.positions[i] *= grown.toFloat()
        return Measure.section(shape.positions, shape.indices, guide.at.array(), Vec3.UP.array(), Vec3.RIGHT.array())!!
    }

    private fun Guide.fits(cut: Measure.Section) = abs(cut.width - width) <= slack && (depth == 0.0 || abs(cut.depth - depth) <= slack)

    @Test
    fun `every part of him has the girth of a real soldier in winter cloth`() {
        val table = GUIDES.map { it to measured(it) }
        for ((guide, cut) in table) println("%-10s at %.3f m: %3.0f wide (%3.0f), %3.0f deep (%3.0f), ±%2.0f mm".format(guide.name, guide.at.y, cut.width * 1000, guide.width * 1000, cut.depth * 1000, guide.depth * 1000, guide.slack * 1000))
        for ((guide, cut) in table) assertTrue(cut.closed && guide.fits(cut), "${guide.name}: ${cut.width} by ${cut.depth}")
        val shoulders = GUIDES.first { it.name == "shoulders" }
        assertTrue(!shoulders.fits(measured(shoulders, 1.12)), "shoulders grown by 12% must fail")
    }

    @Test
    fun `every piece is closed and hangs on the skeleton`() {
        for ((name, mesh) in PARTS) {
            val shape = mesh.shape()
            val closure = Measure.closure(shape.positions, shape.indices)
            println("$name: ${mesh.triangles} triangles, ${mesh.vertices} vertices, $closure")
            assertTrue(closure.watertight, "$name $closure")
            assertEquals(0, Measure.badWeights(shape, JOINTS))
        }
    }

    private fun Shape.points(chosen: IntArray = indices) = chosen.distinct().map { Vec3(positions[it * 3].toDouble(), positions[it * 3 + 1].toDouble(), positions[it * 3 + 2].toDouble()) }
    private fun Mesh.points(surface: Surface, pose: Pose) = shape(pose).points(parts.getValue(surface))

    @Test
    fun `his heights are those of the rules`() {
        val at = solve(Pose())
        val sole = PARTS.getValue("boot right").shape(Pose()).points().minOf { it.y }
        val eye = PARTS.getValue("head").points(Surface.GLASS, Pose()).filter { it.x > 0 }.let { (it.maxOf(Vec3::y) + it.minOf(Vec3::y)) / 2 }
        val skull = PARTS.getValue("head").points(Surface.SKIN, Pose()).maxOf { it.y }
        val crown = PARTS.getValue("helmet").points(Surface.CAMOUFLAGE, Pose()).maxOf { it.y }
        println("Heights in metres. Sole %.3f, head joint %.3f, eye %.3f (game %.3f), top of the skull %.3f, helmet crown %.3f".format(sole, at[Bone.HEAD].at.y, eye, StanceRow.STAND.eyes, skull, crown))
        assertEquals(0.0, sole, 0.001)
        assertEquals(StanceRow.STAND.eyes, eye, 0.02)
        assertTrue(at[Bone.HEAD].at.y in 1.53..1.58)
        assertEquals(1.73, skull, 0.005)
        assertTrue(crown in 1.770..1.785, "$crown")
    }

    @Test
    fun `the eye socket stays on the eyeballs when he looks aside`() {
        for (pose in listOf(Pose(), Pose().apply { bend(Bone.NECK, twist = 30.0); bend(Bone.HEAD, flex = 25.0, aside = 15.0, twist = 30.0) })) {
            val eyes = solve(pose)[Socket.EYES]
            // The socket lies between the pupils, so it is measured in its own frame.
            val balls = PARTS.getValue("head").points(Surface.GLASS, pose).map { eyes.inverse() * it }
            assertEquals(0.0, balls.minOf { it.z }, 0.005, "pupils ahead of or behind the socket")
            assertEquals(0.0, (balls.minOf { it.y } + balls.maxOf { it.y }) / 2, 0.005, "pupils above or below the socket")
            assertEquals(0.0, (balls.minOf { it.x } + balls.maxOf { it.x }) / 2, 0.005)
        }
    }

    @Test
    fun `he stands on straight and equal legs under his spine`() {
        for (pose in listOf(Pose(), AT_EASE)) {
            val man = solve(pose)
            for (bone in listOf(Side.RIGHT, Side.LEFT)) {
                val (hip, knee, ankle) = listOf(man[thigh(bone)].at, man[shin(bone)].at, man[foot(bone)].at)
                val down = (knee.y - hip.y) / (ankle.y - hip.y)
                assertTrue(abs(knee.x - hip.x - (ankle.x - hip.x) * down) < 0.015, "$bone knee beside the line from hip to ankle")
                val z = listOf(hip.z, knee.z, ankle.z)
                assertTrue(z.max() - z.min() < 0.035, "$bone leg is not upright in profile: $z")
            }
            assertEquals((man[Bone.SHIN_R].at - man[Bone.THIGH_R].at).length, (man[Bone.SHIN_L].at - man[Bone.THIGH_L].at).length, 1e-9)
            assertEquals((man[Bone.FOOT_R].at - man[Bone.SHIN_R].at).length, (man[Bone.FOOT_L].at - man[Bone.SHIN_L].at).length, 1e-9)
            val hips = (man[Bone.THIGH_R].at + man[Bone.THIGH_L].at) * 0.5
            assertTrue(hypot(hips.x - man[Bone.WAIST].at.x, hips.z - man[Bone.WAIST].at.z) < 0.030, "the hips lie under the spine")

            val weight = PARTS.values.map { it.shape(pose).let { s -> centre(s.positions, s.indices) } }
            val balance = weight.map { (at, volume) -> at * volume }.reduce(Vec3::plus) * (1 / weight.sumOf { it.second })
            val back = man[Socket.HEEL_R].at.z
            val ball = man[Bone.TOE_R].at.z
            println("Balance: %.0f mm ahead of the heel, ball of the foot %.0f mm".format((back - balance.z) * 1000, (back - ball) * 1000))
            assertTrue(balance.z in ball..back && abs(balance.x) < 0.01, "he would fall over: $balance")
        }
    }

    /** The middle and the size of what closed surfaces hold. */
    private fun centre(positions: FloatArray, indices: IntArray): Pair<Vec3, Double> {
        var sum = Vec3.ZERO
        var volume = 0.0
        for (t in indices.indices step 3) {
            val (a, b, c) = (0..2).map { k -> indices[t + k] * 3 }.map { Vec3(positions[it].toDouble(), positions[it + 1].toDouble(), positions[it + 2].toDouble()) }
            val v = (a dot (b cross c)) / 6
            volume += v
            sum += (a + b + c) * (v / 4)
        }
        return sum * (1 / volume) to volume
    }
}
