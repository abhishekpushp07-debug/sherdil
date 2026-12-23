package app.sherdil.game.bake

import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NightPostsTest {
    @Test fun eachSandbagCoursePressesIntoItsSupportAcrossBothFacesOfTheTrench() {
        val world = chowki7().withArmouryDoor().start(1L)
        val posts = nightPosts(world)
        for (piece in world.cover.filter { it.kind == CoverKind.SANDBAG_WALL }) {
            val s = piece.shape as Shape.Box
            val data = ByteBuffer.wrap(posts.getValue(piece.id).encode()).order(ByteOrder.LITTLE_ENDIAN)
            val count = data.int
            val indices = data.int
            val x = DoubleArray(count)
            val y = DoubleArray(count)
            val z = DoubleArray(count)
            repeat(count) { i ->
                x[i] = data.float.toDouble() - s.x
                y[i] = data.float.toDouble()
                z[i] = data.float.toDouble() - s.y
                data.long
                assertTrue("Keep the approach gaps clear", x[i] in 0.0..s.w && z[i] in 0.0..s.h + .00001)
            }
            val corners = IntArray(indices) { data.short.toInt() and 65535 }
            // Vertical probes through the loaded part of each bag, including its end seams.
            // Shrink each interval by 4 mm at both ends to reject bags merely touching.
            for (side in listOf(.23, .77)) for (sample in 0..92) {
                val px = s.w * (sample + .361) / 93
                val pz = s.h * side
                fun area(i: Int, j: Int) = (x[i] - px) * (z[j] - pz) - (x[j] - px) * (z[i] - pz)
                val crossings = mutableListOf<Pair<Double, Int>>()
                for (i in corners.indices step 3) {
                    val a = corners[i]
                    val b = corners[i + 1]
                    val c = corners[i + 2]
                    val total = area(a, b) + area(b, c) + area(c, a)
                    if (kotlin.math.abs(total) < 1e-9) continue
                    val u = area(b, c) / total
                    val v = area(c, a) / total
                    val w = area(a, b) / total
                    if (minOf(u, v, w) < 0.0) continue
                    val entering = if (total > 0) 1 else -1
                    val height = y[a] * u + y[b] * v + y[c] * w - nightLevel(pz + s.y)
                    crossings.add((height + entering * .004) to entering)
                }
                crossings.sortBy { it.first }
                assertTrue("Buried lowest seam", crossings.first().first < -.015)
                var depth = 0
                for ((height, change) in crossings) {
                    depth += change
                    if (height < .92) assertTrue("Gap at x=$px, y=$height on wall ${piece.id}", depth > 0)
                }
                assertEquals(0, depth)
            }
        }
    }

    @Test fun everyBlockerHasItsOwnGroundedMeshAndDoorsRemainPassable() {
        val world = chowki7().withArmouryDoor().start(1L)
        val ruleHeight = world.terrain.height(Vec2(78.0, 131.0))
        val batches = nightPosts(world)
        assertEquals(ruleHeight, world.terrain.height(Vec2(78.0, 131.0)), 0.0)
        assertEquals(world.cover.map { it.id }.toSet() + setOf(-1L, -2L, -3L), batches.keys)
        var triangles = 0
        for ((id, mesh) in batches) {
            val data = ByteBuffer.wrap(mesh.encode()).order(ByteOrder.LITTLE_ENDIAN)
            val n = data.int
            val count = data.int
            assertTrue(n in 3..65535 && count > 0 && count % 3 == 0)
            triangles += count / 3
            val x = FloatArray(n)
            val y = FloatArray(n)
            val z = FloatArray(n)
            val rgb = IntArray(n)
            val layer = when (world.cover.find { it.id == id }?.kind) {
                CoverKind.ROCK, CoverKind.BOULDER -> 216
                CoverKind.BERM -> 219
                else -> 205
            }
            for (i in 0 until n) {
                x[i] = data.float
                y[i] = data.float
                z[i] = data.float
                rgb[i] = data.int
                assertEquals("Material for cover $id", layer, rgb[i] ushr 24)
                assertEquals(0, data.int)
            }
            if (id > 0) {
                val cover = world.cover.single { it.id == id }
                val box = when (val s = cover.shape) {
                    is Shape.Box -> s
                    is Shape.Circle -> Shape.Box(s.x - s.r, s.y - s.r, 2 * s.r, 2 * s.r)
                }
                val height = FloatArray(n) { y[it] - ((142.5f - z[it]) / 6f).coerceIn(0f, 4f) }
                assertTrue("Buried base for $id", height.min() <= 0f)
                if (cover.kind == CoverKind.BOULDER || cover.kind == CoverKind.ROCK) {
                    val buried = height.indices.filter { height[it] < -.08f }
                    assertTrue("Embedded stone feet", buried.isNotEmpty())
                    assertTrue("Stone seated on both sides of the slope",
                        buried.maxOf { z[it] } - buried.minOf { z[it] } > box.h * .65)
                    if (box.y > 120) {
                        assertTrue("Patch of fresh snow at the crown", height.indices.any { i ->
                            height[i] > .85 * cover.kind.height.metres && (rgb[i] and 255) > 194 &&
                                (rgb[i] shr 16 and 255) > 193
                        })
                        assertTrue("Exposed dark stone", height.indices.any { height[it] > .10 && (rgb[it] and 255) < 120 })
                    }
                }
                assertEquals("Cover class for $id", cover.kind.height.metres, height.max().toDouble(), .06)
                if (cover.kind == CoverKind.STONE_WALL_HIGH) {
                    for (end in listOf(box.y, box.y + box.h)) {
                        val edge = height.indices.filter { kotlin.math.abs(z[it] - end) < .05 }
                        assertTrue("No floating stonework", edge.any { height[it] < 0 })
                        assertTrue("Maintains crest height", edge.any { height[it] > 2.18f })
                    }
                }
                assertTrue("East/west footprint for $id", x.all { it >= box.x - .12 && it <= box.x + box.w + .12 })
                assertTrue("North/south footprint for $id", z.all { it >= box.y - .12 && it <= box.y + box.h + .12 })
                if (cover.kind == CoverKind.LOG_PILE) {
                    // The cuts are at slightly different X positions. Check both ends for contact
                    // with two logs below, so a pile cannot pass by its overall height alone.
                    for (east in listOf(false, true)) {
                        val ends = x.indices.filter { (x[it] > box.x + box.w / 2) == east }.groupBy { x[it] }.values
                        assertTrue(ends.size >= 3)
                        for (end in ends) {
                            val low = end.minOf { y[it] }
                            if (low <= nightLevel(z[end.first()].toDouble())) continue
                            val supports = ends.count { base ->
                                base.minOf { y[it] } < low && end.any { a -> base.any { b ->
                                    kotlin.math.hypot(y[a] - y[b], z[a] - z[b]) < .01f
                                } }
                            }
                            assertEquals("Suspended log in pile $id", 2, supports)
                        }
                    }
                }
            }
            fun index() = (data.short.toInt() and 65535).also { assertTrue(it < n) }
            repeat(count / 3) {
                val a = index()
                val b = index()
                val c = index()
                // A lintel or door frame must not leave an invisible obstruction after opening.
                fun spans(axis: FloatArray, value: Float) =
                    value in minOf(axis[a], axis[b], axis[c])..maxOf(axis[a], axis[b], axis[c])
                if (spans(y, 5.6f)) {
                    val north = minOf(z[a], z[b], z[c])
                    val south = maxOf(z[a], z[b], z[c])
                    if (id != ARMOURY_DOOR && north < 92.4f && south > 91.9f) assertTrue(!spans(x, 54.3f))
                    if (north < 93.4f && south > 92.9f) assertTrue(!spans(x, 81.95f))
                }
            }
            assertEquals(0, data.remaining())
        }
        assertTrue("Keep the whole post within budget", triangles < 30000)
    }
}
