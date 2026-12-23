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
