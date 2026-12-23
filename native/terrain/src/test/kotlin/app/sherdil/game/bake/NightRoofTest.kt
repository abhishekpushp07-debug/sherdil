package app.sherdil.game.bake

import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertTrue
import org.junit.Test

class NightRoofTest {
    private val posts = nightPosts(chowki7().withArmouryDoor().start(7L))
    private data class Point(val x: Double, val y: Double, val z: Double, val finish: Double)

    private fun faces(id: Long): List<List<Point>> {
        val data = ByteBuffer.wrap(posts.getValue(id).encode()).order(ByteOrder.LITTLE_ENDIAN)
        val count = data.int
        val indices = data.int
        val points = List(count) {
            val x = data.float.toDouble()
            val y = data.float.toDouble()
            val z = data.float.toDouble()
            data.int
            Point(x, y - nightLevel(z), z, (data.int and 65535) / 65535.0)
        }
        return List(indices / 3) { List(3) { points[data.short.toInt() and 65535] } }
    }

    private fun topAt(faces: List<List<Point>>, x: Double, z: Double): Double? {
        fun area(a: Point, b: Point) = (a.x - x) * (b.z - z) - (a.z - z) * (b.x - x)
        var top: Double? = null
        for ((a, b, c) in faces) {
            val total = area(a, b) + area(b, c) + area(c, a)
            if (abs(total) < 1e-9) continue
            val u = area(b, c) / total
            val v = area(c, a) / total
            val w = 1.0 - u - v
            if (minOf(u, v, w) < -1e-7) continue
            val height = a.y * u + b.y * v + c.y * w
            if (top == null || height > top) top = height
        }
        return top
    }

    @Test fun bothPitchesHaveContinuousFoldedMetalAndPartialSnowEmbeddedAtTheEdges() {
        val roof = faces(-3L)
        val sheets = roof.filter { it.all { p -> abs(p.finish - .60) < .001 } }
        val snow = roof.filter { it.all { p -> abs(p.finish - .70) < .001 } }
        for (side in listOf(-1, 1)) {
            var patches = 0
            var crest = 0.0
            for (i in 0..31) for (j in 0..15) {
                val x = 49.01 + i * .32
                val run = .19 + j * .29
                val z = 96.0 + side * run
                val metal = checkNotNull(topAt(sheets, x, z)) { "Open roof above ($x, $z)" }
                val rise = metal + run * .68
                assertTrue("Corrugations stay close to the pitch", rise in 5.95..6.1)
                val depth = (topAt(snow, x, z) ?: continue) - metal
                if (depth > .008) patches++
                crest = maxOf(crest, depth)
            }
            assertTrue("Snow and exposed tin on each slope", patches in 48..330)
            assertTrue("Wind-packed ridges", crest in 0.09..0.235)
        }
        // Every open edge of the snow mesh must end inside the roof, never in mid-air.
        val edges = mutableSetOf<Pair<Point, Point>>()
        for (face in snow) for (i in 0..2) {
            val a = face[i]
            val b = face[(i + 1) % 3]
            if (!edges.remove(b to a)) edges.add(a to b)
        }
        assertTrue(edges.isNotEmpty())
        for ((a, _) in edges) assertTrue(a.y < checkNotNull(topAt(sheets, a.x, a.z)))
    }

    @Test fun reinforcementEndsBelowTheRoofAndLeavesTheLandingAndSignalOpen() {
        val signal = faces(-2L)
        val points = signal.flatten()
        assertTrue("Heavy south fascia", points.any { it.z > 99.12 && it.y in 2.5..2.65 })
        assertTrue("East stair opening", signal.none { face ->
            face.maxOf { it.x } > 87.001 && face.minOf { it.z } < 98.70 && face.maxOf { it.z } > 97.40
        })
        val approach = listOf(86.98 to 98.05, 86.0 to 97.0, 85.0 to 96.0, 84.0 to 95.60)
        for ((x, z) in approach) assertTrue(checkNotNull(topAt(signal, x, z)) in 2.999..3.02)
        fun Point.mast() = hypot(x - 86.05, z - 94.15) < .9
        fun Point.basket() = hypot(x - 84.0, z - 95.0) < .5
        assertTrue(points.any { it.mast() && it.y > 8.3 })
        assertTrue(points.any { it.basket() && it.y > 3.5 })
        assertTrue("Clear sight over the edge", points.all { it.y <= 3.02 || it.mast() || it.basket() })
        assertTrue("Two roofs including mast, baskets and lamps", signal.size + faces(-3L).size <= 2312)
    }
}
