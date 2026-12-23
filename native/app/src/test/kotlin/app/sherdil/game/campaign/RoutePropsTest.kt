package app.sherdil.game.campaign

import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class RoutePropsTest {
    private val overlays = setOf(
        Feature.GUARD, Feature.SNIPER, Feature.GLINT, Feature.BLAST,
        Feature.DANGER, Feature.SAFE, Feature.SIGNAL, Feature.TRACK,
    )

    @Test fun everyPhysicalPropHasAReusableValidFilamentBatch() {
        for (kind in Feature.entries) {
            val mesh = routeProp(kind)
            if (kind in overlays) {
                assertNull(kind.name, mesh)
                continue
            }
            requireNotNull(mesh)
            assertSame(mesh, routeProp(kind))
            assertTrue(kind.name, mesh.indexCount in 3..15_000 && mesh.indexCount % 3 == 0)
            assertEquals(mesh.count * 20, mesh.vertices.remaining())
            assertEquals(mesh.indexCount * 2, mesh.indices.remaining())
            assertTrue(mesh.vertices.isDirect && mesh.indices.isDirect)

            val faces = mesh.indices.duplicate().order(ByteOrder.nativeOrder())
            repeat(mesh.indexCount) { assertTrue((faces.short.toInt() and 0xffff) < mesh.count) }
            val vertices = mesh.vertices.duplicate().order(ByteOrder.nativeOrder())
            var shadow = false
            repeat(mesh.count) {
                for (axis in 0..2) {
                    val point = vertices.float
                    assertTrue(point.isFinite())
                    assertTrue(kotlin.math.abs(point - mesh.bounds[axis]) <= mesh.bounds[axis + 3] + .001f)
                    if (axis == 1 && point == .018f) shadow = true
                }
                vertices.position(vertices.position() + 3)
                val material = vertices.get().toInt() and 255
                assertTrue(material in setOf(10, 40, 60, 80, 100))
                val u = vertices.short.toInt() and 0xffff
                val v = vertices.short.toInt() and 0xffff
                assertTrue(if (material == 100) u != 0 || v != 0 else u == 0 && v == 0)
            }
            assertTrue("$kind has a contact shadow", shadow)
        }
    }

    @Test fun roofScaleAndSpruceMaterialAreDistinct() {
        val house = requireNotNull(routeProp(Feature.HOUSE))
        val school = requireNotNull(routeProp(Feature.SCHOOL))
        assertTrue(school.bounds[3] > house.bounds[3])
        val tree = requireNotNull(routeProp(Feature.TREE))
        assertTrue(tree.bounds[1] + tree.bounds[4] >= 7f)
        assertTrue((0 until tree.count).any { tree.vertices.get(it * 20 + 15).toInt() == 100 })
        val rock = requireNotNull(routeProp(Feature.ROCK))
        assertEquals(1f, rock.bounds[3], .16f)
    }

    @Test fun aFamilyMarkerContainsOneCenteredAdult() {
        val mesh = requireNotNull(routeProp(Feature.FAMILY))
        val vertices = mesh.vertices.duplicate().order(ByteOrder.nativeOrder())
        val body = (0 until mesh.count).mapNotNull { index ->
            val offset = index * 20
            val x = vertices.getFloat(offset)
            val y = vertices.getFloat(offset + 4)
            if (y >= .075f) x to y else null
        }
        val head = body.filter { (_, y) -> y > 1.49f }
        assertTrue("An adult head is present", head.isNotEmpty())
        assertTrue(head.all { (x, _) -> x in -.16f.. .16f })
        assertTrue("A second figure must not extend past the adult's sleeves",
            body.all { (x, _) -> x in -.40f.. .40f })
        assertTrue(body.maxOf { (_, y) -> y } in 1.70f..1.85f)
    }
}
