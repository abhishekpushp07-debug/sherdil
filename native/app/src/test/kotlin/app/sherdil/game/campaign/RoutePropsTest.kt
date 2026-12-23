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

    @Test fun familyVariantsEachContainOneCenteredAdultWithDistinctHeightAndClothing() {
        val families = listOf(Feature.FAMILY, Feature.FAMILY_B, Feature.FAMILY_C,
            Feature.FAMILY_D, Feature.FAMILY_E, Feature.FAMILY_F)
        val heights = mutableSetOf<Float>()
        val bodyColors = mutableSetOf<Int>()
        for (kind in families) {
            val mesh = requireNotNull(routeProp(kind))
            val vertices = mesh.vertices.duplicate().order(ByteOrder.nativeOrder())
            val height = mesh.bounds[1] + mesh.bounds[4]
            assertTrue(kind.name, height in 1.50f..1.88f)
            heights += height
            var head = false
            var shadowX = 0f
            val colors = mutableListOf<Int>()
            repeat(mesh.count) { index ->
                val offset = index * 20
                val x = vertices.getFloat(offset)
                val y = vertices.getFloat(offset + 4)
                if (y >= .075f) assertTrue(kind.name, kotlin.math.abs(x) <= .41f)
                if (y > .86f * height) {
                    assertTrue(kind.name, kotlin.math.abs(x) <= .17f)
                    head = true
                }
                if (y == .018f) shadowX = maxOf(shadowX, kotlin.math.abs(x))
                if (y in .62f.. .79f) colors += vertices.getInt(offset + 12) and 0xffffff
            }
            assertTrue(kind.name, head)
            assertTrue("A contact shadow stays close to the feet in ${kind.name}", shadowX in .12f.. .27f)
            bodyColors += colors.groupingBy { it }.eachCount().maxBy { it.value }.key
        }
        assertEquals(families.size, heights.size)
        assertEquals(families.size, bodyColors.size)
    }
}
