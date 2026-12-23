package app.sherdil.game.bake

import app.sherdil.actors.rig.Vec3
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan
import org.junit.Assert.assertEquals
import org.junit.Test

/** Frozen 960 × 540 camera poses from BunkerEntryTest's three sights.bin frames.
 * This checks the post meshes. The live camera, actors and lighting remain separate checks. */
class NightSightTest {
    private class View(val eye: Vec3, bearing: Double, elevation: Double) {
        private val yaw = Math.toRadians(bearing)
        private val pitch = Math.toRadians(elevation)
        private val right = Vec3(cos(yaw), .0, sin(yaw))
        private val ahead = Vec3(sin(yaw) * cos(pitch), sin(pitch), -cos(yaw) * cos(pitch))
        private val up = right cross ahead
        private val focal = 270.0 / tan(Math.toRadians(23.0))

        fun ray(x: Int, y: Int) = ahead + right * ((x - 480) / focal) + up * ((270 - y) / focal)
    }

    private class Panel(val id: Long, val a: Vec3, b: Vec3, c: Vec3) {
        val ab = b - a
        val ac = c - a
    }

    private fun panels(): List<Panel> = buildList {
        for ((id, mesh) in nightPosts(chowki7().withArmouryDoor().start(7L))) {
            val data = ByteBuffer.wrap(mesh.encode()).order(ByteOrder.LITTLE_ENDIAN)
            val vertices = data.int
            val indices = data.int
            val points = List(vertices) {
                val p = Vec3(data.float.toDouble(), data.float.toDouble(), data.float.toDouble())
                data.long // Colour, layer and finish
                p
            }
            fun next() = points[data.short.toInt() and 65535]
            repeat(indices / 3) { add(Panel(id, next(), next(), next())) }
        }
    }

    // The valley material is double sided. Keep the first depth of each piece
    // even when the same ray also passes through its rear wall.
    private fun View.hits(scene: List<Panel>, x: Int, y: Int): List<Long> {
        val direction = ray(x, y)
        val depths = mutableMapOf<Long, Double>()
        for (panel in scene) {
            val p = direction cross panel.ac
            val det = panel.ab dot p
            if (abs(det) < 1e-10) continue
            val from = eye - panel.a
            val u = (from dot p) / det
            if (u !in 0.0..1.0) continue
            val q = from cross panel.ab
            val v = (direction dot q) / det
            if (v < .0 || u + v > 1.0) continue
            val depth = (panel.ac dot q) / det
            if (depth > .0 && depth < (depths[panel.id] ?: Double.POSITIVE_INFINITY)) depths[panel.id] = depth
        }
        return depths.keys.sortedBy { depths.getValue(it) }
    }

    @Test fun southFramesTheParapetWhileTheEasternTrenchAndRoofSeeTheTankInFrontOfTheCache() {
        val scene = panels()
        val south = View(Vec3(81.12682, 4.95723, 134.17502), 359.0, -1.35853)
        val east = View(Vec3(85.43177, 8.19312, 118.51752), 78.0, -7.92462)
        val roof = View(Vec3(80.34955, 9.24669, 96.47447), 113.0, -11.47368)
        fun View.patch(id: Long, xs: IntProgression, ys: IntProgression) {
            for (x in xs) for (y in ys) {
                assertEquals("First post at ($x,$y) from $eye", id, hits(scene, x, y).firstOrNull())
            }
        }
        south.patch(201L, 494..680 step 62, 256..280 step 12)
        east.patch(ChowkiId.TANK, 550..598 step 24, 245..279 step 17)
        roof.patch(ChowkiId.TANK, 594..628 step 17, 207..229 step 11)

        // Negative controls. The farther object projects into the very same
        // pixel but must lose the depth test against the nearer one.
        assertEquals(listOf(201L, 232L), south.hits(scene, 545, 265).take(2))
        val screened = listOf(ChowkiId.TANK, ChowkiId.CACHE)
        assertEquals(screened, east.hits(scene, 598, 263).take(2))
        assertEquals(screened, roof.hits(scene, 610, 216).take(2))
    }
}
