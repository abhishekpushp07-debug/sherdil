package app.sherdil.game.ridges

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class KashmirRidgesTest {
    private val ranges = KashmirRidges.build()

    @Test fun everyBeltIsClosedAroundTheMapWithOnlyBuriedBoundaryEdges() {
        assertEquals(3, ranges.size)
        for (mesh in ranges) {
            val p = mesh.positions
            val count = p.size / 3
            assertTrue(count in 1..65535)
            assertEquals(3 * count, p.size)
            assertEquals(p.size, mesh.colors.size)
            assertTrue(mesh.colors.all { it in 0f..1f })
            for (i in p.indices step 3) {
                val x = p[i] - 80f
                val z = p[i + 2] - 110f
                assertTrue(abs(x) > 80f || abs(z) > 110f)
                assertTrue(x * x + z * z < 390f * 390f)
                assertTrue(p[i + 1] in -12f..185f)
            }
            val open = HashSet<Long>()
            fun edge(a: Int, b: Int) {
                val reverse = (b.toLong() shl 32) or a.toLong()
                if (!open.remove(reverse)) assertTrue(open.add((a.toLong() shl 32) or b.toLong()))
            }
            val indices = mesh.indices
            assertEquals(0, indices.size % 3)
            for (i in indices.indices step 3) {
                val a = 3 * (indices[i].toInt() and 65535)
                val b = 3 * (indices[i + 1].toInt() and 65535)
                val c = 3 * (indices[i + 2].toInt() and 65535)
                val up = (p[b + 2] - p[a + 2]) * (p[c] - p[a]) -
                    (p[b] - p[a]) * (p[c + 2] - p[a + 2])
                assertTrue("Flipped or collapsed face", up > 0f)
                edge(a, b)
                edge(b, c)
                edge(c, a)
            }
            assertTrue(open.isNotEmpty())
            for (edge in open) {
                assertTrue("Exposed seam", p[(edge shr 32).toInt() + 1] < 0f && p[edge.toInt() + 1] < 0f)
            }
        }
    }

    @Test fun compassProfilesAreDistinctBySilhouetteAlone() {
        // Slope of the sightline from a standing eye at the centre of the map.
        val horizon = FloatArray(360)
        for (mesh in ranges) {
            val p = mesh.positions
            for (i in p.indices step 3) {
                val x = p[i] - 80f
                val z = p[i + 2] - 110f
                val bearing = ((Math.toDegrees(atan2(x.toDouble(), -z.toDouble())) + 360.5) % 360).toInt()
                horizon[bearing] = maxOf(horizon[bearing], (p[i + 1] - 1.7f) / sqrt(x * x + z * z))
            }
        }
        assertTrue(horizon.all { it > .08f })
        val left = (350..358).maxOf { horizon[it] }
        val right = (2..10).maxOf { horizon[it] }
        assertTrue("North notch", minOf(left, right) > horizon[0] + .045f)
        assertTrue("Uneven shoulders", abs(left - right) > .02f)
        assertTrue("West pass", minOf(horizon[257], horizon[283]) > horizon[270] + .08f)
        assertTrue("East spur", horizon[84] > horizon[115] + .08f)
        assertTrue("South scree", (163..197).maxOf { horizon[it] } < horizon[84])
        assertTrue(horizon.indices.maxBy { horizon[it] } in (350..359) + (0..10))
    }

    @Test fun lightingSeparatesNearRockColdDistanceAndBrokenSnow() {
        val near = ranges.first().colors
        val far = ranges.last().colors
        assertTrue(near.average() + .08 < far.average())
        assertTrue((far.indices step 3).count { far[it + 2] > far[it] } > far.size / 4)
        var pale = 0
        var exposed = 0
        val p = ranges.last().positions
        for (i in p.indices step 3) {
            if (p[i + 1] > 100f) {
                if (far[i + 1] > .55f) pale++
                if (far[i + 1] < .30f) exposed++
            }
        }
        assertTrue("Snow and rock at summit elevation", pale > 30 && exposed > 30)
    }

    @Test fun woodedFoothillsAndBlueEscarpmentLeaveRoomForTheSnowFields() {
        val (near, middle, far) = ranges
        fun RidgeMesh.count(predicate: (Float, Float, Float, Float) -> Boolean) =
            (positions.indices step 3).count {
                predicate(positions[it + 1], colors[it], colors[it + 1], colors[it + 2])
            }
        assertEquals(0, near.count { h, _, _, _ -> h > 30f })
        val woods = near.count { h, r, g, b -> h > 0f && g > r && g > b }
        assertTrue("Evergreen cover", woods > near.positions.size / 6)
        val blue = middle.count { h, r, _, b -> h > 0f && b > r + .035f }
        assertTrue("Blue middle distance", blue > middle.positions.size / 6)
        val shelves = middle.count { h, _, g, _ -> h in 32f..65f && g > .40f }
        assertTrue("Low snow shelves", shelves > 100)
        val high = far.count { h, _, _, _ -> h > 100f }
        val snow = far.count { h, _, g, _ -> h > 100f && g > .40f }
        assertTrue("Broken snowfields", snow in high / 3..9 * high / 10)
    }

    @Test fun changingOriginOnlyTranslatesTheSameDeterministicMesh() {
        val translated = KashmirRidges.build(0f, -90f)
        ranges.zip(translated).forEach { (original, moved) ->
            assertArrayEquals(original.colors, moved.colors, 0f)
            assertArrayEquals(original.indices, moved.indices)
            for (i in original.positions.indices step 3) {
                assertEquals(original.positions[i] - 80f, moved.positions[i], .0001f)
                assertEquals(original.positions[i + 1], moved.positions[i + 1], 0f)
                assertEquals(original.positions[i + 2] - 200f, moved.positions[i + 2], .0001f)
            }
        }
        assertThrows(IllegalArgumentException::class.java) { KashmirRidges.build(Float.NaN) }
        assertThrows(IllegalArgumentException::class.java) { KashmirRidges.build(centerZ = Float.POSITIVE_INFINITY) }
    }
}
