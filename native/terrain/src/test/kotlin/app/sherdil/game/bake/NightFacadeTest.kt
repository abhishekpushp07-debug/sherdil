package app.sherdil.game.bake

import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test

class NightFacadeTest {
    private val posts = nightPosts(chowki7().withArmouryDoor().start(7L))
    private data class Point(val x: Double, val y: Double, val z: Double, val red: Int, val finish: Double)

    private fun faces(id: Long): List<List<Point>> {
        val data = ByteBuffer.wrap(posts.getValue(id).encode()).order(ByteOrder.LITTLE_ENDIAN)
        val count = data.int
        val indices = data.int
        val points = List(count) {
            val x = data.float.toDouble()
            val y = data.float.toDouble()
            val z = data.float.toDouble()
            val color = data.int
            val finish = (data.int and 65535) / 65535.0
            Point(x, y - nightLevel(z), z, color and 255, finish)
        }
        return List(indices / 3) { List(3) { points[data.short.toInt() and 65535] } }
    }

    @Test fun theApproachShowsPlasterAndTimberOverAStoneFootingWithSlopingDripSills() {
        for ((id, front, middle) in listOf(Triple(232L, 99.0, 84.0), Triple(237L, 100.0, 54.0))) {
            val outer = faces(id).filter { it.all { p -> p.z > front } }
            val courses = outer.filter { it.all { p -> abs(p.finish - .30) < .001 && p.y < 1.1 } }
            assertTrue("Weathered block faces", courses.size >= 48)
            val finish = if (id == 232L) .20 else .40
            assertTrue("Upper infill", outer.any { it.all { p -> abs(p.finish - finish) < .001 && p.y > .85 } })
            for (side in listOf(-1, 1)) {
                val centre = middle + side * if (id == 232L) 1.5 else 2.25
                val bay = outer.filter { it.all { p -> abs(p.x - centre) < .72 } }
                assertTrue("Drip edge falls away from the casement", bay.any { tri ->
                    tri.any { it.z - front > .115 && it.y in 1.08..1.16 } &&
                        tri.any { it.z - front in 0.06..0.10 && it.y in 1.19..1.23 }
                })
                assertTrue("Iron or carved lattice over the transom", bay.count { tri ->
                    tri.all { it.y in 1.89..2.19 && it.z - front in 0.065..0.106 && it.red < 125 }
                } >= 6)
            }
        }
    }

    @Test fun bunkerHasSlopedStoneAReinforcedSkinAndArmouredShuttersOnEveryFace() {
        for (id in 230L..233L) {
            fun out(p: Point) = when (id) {
                230L -> 93.0 - p.z
                231L -> 81.0 - p.x
                232L -> p.z - 99.0
                else -> p.x - 87.0
            }
            val exterior = faces(id).filter { tri -> tri.all { out(it) > 0 } }
            fun Point.has(f: Double) = abs(finish - f) < .001
            assertTrue("Battered stone face on $id", exterior.count { tri ->
                tri.all { it.has(.30) && it.y < 1.1 } &&
                    tri.maxOf { out(it) } - tri.minOf { out(it) } > .011
            } >= 32)
            assertTrue("Solid cast skin around each port $id", exterior.any { tri ->
                tri.all { it.has(.40) } && tri.maxOf { it.y } - tri.minOf { it.y } > 1.0
            })
            for ((low, high) in listOf(1.20 to 1.47, 1.87 to 2.21)) {
                val ports = if (id == 231L || id == 232L) 2 else 1
                assertTrue("Closed steel above and below the glass on $id", exterior.count { tri ->
                    tri.all { it.has(.80) && it.y in low..high && out(it) > .095 } &&
                        tri.maxOf { it.y } - tri.minOf { it.y } > .19
                } >= ports * 2)
            }
        }
    }

    @Test fun chippedFlagsLinkBothSillsToTheYardAndRemainBelowBootClearance() {
        // The signal landing is fitted slate. Rounded flags remain at the armoury.
        val paving = faces(-1L).filter { tri ->
            tri.all { abs(it.finish - .30) < .001 } || tri.all { abs(it.finish - .28) < .001 }
        }
        assertTrue("No added draw and at most 1,000 triangles", paving.size in 360..1000)
        val stones = paving.flatten()
        assertTrue("Keep paving below 30 mm", stones.all { it.y in -.020.. .030 })
        for ((x, z, side) in listOf(Triple(54.3, 92.0, 1), Triple(81.95, 93.0, -1))) {
            val finish = if (side < 0) .28 else .30
            val approach = stones.filter { abs(it.finish - finish) < .001 }
            val apron = approach.filter { abs(it.x - x) < .59 && it.z > 90.25 }
            assertTrue("Do not overlap timber at $x", apron.isNotEmpty() && apron.all { it.z < z - .24 })
            assertTrue("Reach the sill at $x", apron.any { it.z > z - .44 && it.y > .01 })
            for (i in 0..3) {
                val at = x + side * (i + .35)
                val step = approach.filter { abs(it.x - at) < .49 && abs(it.z - 90.55) < .60 }
                assertTrue("Embedded at $at", step.any { it.y < 0 })
                assertTrue("Walkable stone top at $at", step.any { it.y > .01 })
            }
        }
    }

    @Test fun attachedTrimLeavesBothEntrancesOpenAndStaysWithinTheExistingDraws() {
        val panels = (230L..238L).associateWith(::faces)
        assertTrue("Bound the facade to 1,000 extra triangles", panels.values.sumOf { it.size } <= 4744)
        for ((x, z) in listOf(54.3 to 92.0, 81.95 to 93.0)) {
            for (tri in panels.values.flatten()) {
                if (tri.minOf { it.y } > 2.12 || tri.maxOf { it.y } < .08) continue
                if (tri.maxOf { it.z } < z - .15 || tri.minOf { it.z } > z + .35) continue
                assertTrue("Clear doorway to both jambs",
                    tri.maxOf { it.x } <= x - .60 || tri.minOf { it.x } >= x + .60)
            }
        }
    }
}
