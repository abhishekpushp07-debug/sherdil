package app.sherdil.game.bake

import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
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

    private fun perimeter(snow: List<List<Point>>): List<Point> {
        val edges = mutableSetOf<Pair<Point, Point>>()
        for (face in snow) for (i in 0..2) {
            val a = face[i]
            val b = face[(i + 1) % 3]
            if (!edges.remove(b to a)) edges.add(a to b)
        }
        assertTrue(edges.isNotEmpty())
        return edges.map { it.first }
    }

    @Test fun pinjrakariVentsStayBelowTheSlopingVergeOnBothGables() {
        val house = faces(-3)
        for (x in listOf(49.5, 58.5)) for (sign in listOf(-1, 1)) {
            val light = house.filter { tri -> tri.all { v ->
                val offset = (v.z - 96.0) * sign
                abs(v.x - x) in .040.. .053 && v.finish == 0.0 &&
                    offset in 1.78..2.93 && v.y in 3.31..3.93 && v.y < 5.89 - .68 * offset
            } }
            assertTrue("Four lozenges above the tie at $x, side $sign", light.size == 8)
        }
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
        for (a in perimeter(snow)) assertTrue(a.y < checkNotNull(topAt(sheets, a.x, a.z)))
    }

    @Test fun southFacingSlabHasExposedCoreAndRecessedSnowSupport() {
        val signal = faces(-2L)
        val snow = signal.filter { it.all { p -> abs(p.finish - .7) < .001 } }
        val slab = signal - snow.toSet()
        // Project from the south, comparing the first surface along each probe.
        val front = slab.map { face -> face.map { Point(it.x, it.z, it.y, it.finish) } }
        fun reach(x: Double, h: Double) = checkNotNull(topAt(front, x, h)) - 99.0
        for (x in listOf(82.5, 85.5)) {
            val core = reach(x, 2.70)
            assertTrue("Core sits outboard of the wall", core in 0.14..0.19)
            assertTrue("A drip edge shelters the core", reach(x, 2.93) > core + .09)
            assertTrue("Lower retaining angle", reach(x, 2.53) > core + .04)
            assertTrue("Rain hood over each shutter", reach(x, 2.34) > .46)
            assertTrue("Keep the shutter lights clear", front.none { face ->
                face.minOf { it.x } < x + .44 && face.maxOf { it.x } > x - .44 &&
                    face.maxOf { it.y } > 99.0 && face.minOf { it.z } < 2.20
            })
            assertTrue("Wind-loaded visor", snow.flatten().any {
                abs(it.x - x) < .58 && it.z > 99.4 && it.y in 2.40..2.50
            })
        }
        assertTrue("Web straps between the windows", reach(83.71, 2.70) > .20)
        assertTrue("Snow curls down onto the south face", snow.flatten().any { it.z > 99.30 && it.y < 2.92 })
        assertTrue("No snow on the playable deck", snow.flatten().none { it.z <= 99.0 && it.x >= 81.0 })
        val hoods = slab.filter { it.all { p -> abs(p.finish - .6) < .001 && p.y < 2.53 } }
        for (p in perimeter(snow)) {
            val support = if (p.y < 2.55) hoods else slab
            assertTrue("Free snow edge $p must end below its support",
                p.y < checkNotNull(topAt(support, p.x, p.z)))
        }
    }

    @Test fun signalFireHasAnOpenIronRimWithFuelAndSupportFromTheDeck() {
        val signal = faces(-2L)
        fun Point.radius() = hypot(x - 84.0, z - 95.0)
        val basket = signal.filter { face -> face.all { it.radius() < .5 } }
        val rim = basket.filter { face -> face.all {
            abs(it.finish - .8) < .001 && it.radius() in 0.39..0.49 && it.y in 3.479..3.571
        } }
        val fuel = basket.filter { face -> face.all { abs(it.finish - .1) < .001 || abs(it.finish - .2) < .001 } }
        assertTrue("Keep the throat open", basket.flatten().none { it.radius() < .30 && it.y > 3.451 })
        var timberInside = false
        // Cut between the spokes as well as near them. Rod tips alone do not make a hoop.
        for (i in 0..15) {
            val angle = (i + .23) * PI / 8
            val dx = cos(angle)
            val dz = sin(angle)
            fun across(p: Point) = (p.x - 84) * dz - (p.z - 95) * dx
            val cut = rim.filter { face ->
                face.all { (it.x - 84) * dx + (it.z - 95) * dz > .34 } &&
                    face.minOf(::across) <= 0 && face.maxOf(::across) >= 0
            }.flatten()
            assertTrue("Continuous iron band at bearing $i", cut.isNotEmpty() &&
                cut.maxOf { it.y } - cut.minOf { it.y } >= .035)
            for (r in listOf(.0, .15, .295)) {
                val x = 84 + r * dx
                val z = 95 + r * dz
                val top = checkNotNull(topAt(signal, x, z))
                assertTrue("Keep the opening clear", top <= 3.451)
                if ((topAt(fuel, x, z) ?: 0.0) in 3.04..3.451) timberInside = true
            }
        }
        assertTrue("Timber inside the bowl", timberInside)
        // Follow the height intervals of the bowl and supports, excluding the fuel itself.
        val structure = basket.filter { face -> face.none { it.finish in 0.09..0.21 } }
        var supported = 3.018
        for (face in structure.sortedBy { it.minOf { p -> p.y } }) {
            if (face.minOf { it.y } <= supported + .002) supported = maxOf(supported, face.maxOf { it.y })
        }
        assertTrue("No vertical gap between deck, bowl and rim", supported > 3.50)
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
        // The previous signal assembly was 616 triangles. Reserve at most 480 more
        // for the cast edge, steel, overhangs and snow. The armoury still has 1,536.
        assertTrue("Signal assembly including mast and basket", signal.size <= 616 + 480)
        assertTrue("Both roofs and lamps", signal.size + faces(-3L).size <= 2632)
    }
}
