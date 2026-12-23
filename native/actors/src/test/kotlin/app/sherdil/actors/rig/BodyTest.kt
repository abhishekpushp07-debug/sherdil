package app.sherdil.actors.rig

import app.sherdil.actors.rig.tools.GUIDES
import app.sherdil.actors.rig.tools.Guide
import app.sherdil.actors.rig.tools.Mesh
import app.sherdil.actors.rig.tools.PARTS
import kotlin.math.abs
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
}
