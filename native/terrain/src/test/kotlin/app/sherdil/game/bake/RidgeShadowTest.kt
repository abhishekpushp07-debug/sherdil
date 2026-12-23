package app.sherdil.game.bake

import app.sherdil.game.ridges.KashmirRidges
import app.sherdil.game.ridges.RidgeMesh
import kotlin.math.abs
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RidgeShadowTest {
    @Test fun realDuskLightFollowsTheInterveningRockFaces() {
        val original = KashmirRidges.build(dusk = true)
        val input = original.map {
            RidgeMesh(it.positions.copyOf(), it.colors.copyOf(), it.indices.copyOf(), it.duskUv!!.copyOf())
        }
        val baked = duskShadows(input)
        assertEquals(3, baked.size)
        var hits = 0
        var misses = 0
        for ((range, ridge) in original.withIndex()) {
            val light = ridge.duskUv!!
            val shadow = baked[range].duskUv!!
            assertArrayEquals(light, input[range].duskUv!!, 0f)
            for (mesh in listOf(input[range], baked[range])) {
                assertArrayEquals(ridge.positions, mesh.positions, 0f)
                assertArrayEquals(ridge.indices, mesh.indices)
            }
            assertArrayEquals(ridge.colors, input[range].colors, 0f)
            assertEquals(light.size, shadow.size)
            val receivers = (0 until light.size / 2).filter { i ->
                assertEquals(light[2 * i + 1], shadow[2 * i + 1], 0f)
                ridge.positions[3 * i + 1] >= 0f && light[2 * i] > .12f
            }
            // Stratify by source row and bearing, independently of the resulting shadows.
            assertTrue(receivers.size >= 64)
            repeat(64) { sample ->
                val i = receivers[(2 * sample + 1) * receivers.size / 128]
                val message = "Belt $range vertex $i"
                if (original.any { occludes(it, ridge.positions, 3 * i) }) {
                    hits++
                    assertTrue(message, shadow[2 * i] >= 0f && shadow[2 * i] < light[2 * i])
                } else {
                    misses++
                    assertEquals(message, light[2 * i], shadow[2 * i], 0f)
                }
            }
        }
        assertTrue("Hits $hits, misses $misses", hits >= 8 && misses >= 8)
    }

    @Test fun measureTheContactBiasWestwardEvenBetweenDifferentBelts() {
        fun triangle(vararg xyz: Float) = RidgeMesh(xyz, FloatArray(9), shortArrayOf(0, 1, 2),
            floatArrayOf(.8f, .7f, .8f, .7f, .8f, .7f))
        val receiver = triangle(0f, 10f, 0f, 1f, 10f, 0f, 0f, 10f, 1f)
        fun light(x: Float): Float {
            val cliff = triangle(x, 9f, -1f, x, 9f, 1f, x, 12f, 0f)
            return duskShadows(listOf(receiver, cliff)).first().duskUv!![0]
        }
        assertEquals(.8f, light(-.50f), 0f)
        assertTrue(light(-.51f) < .8f)
        assertEquals(.8f, light(.51f), 0f)
    }

    // Two-sided Möller–Trumbore in world space. Cast only 192 rays, no bake acceleration data.
    private fun occludes(mesh: RidgeMesh, origin: FloatArray, at: Int): Boolean {
        val x = origin[at].toDouble()
        val y = origin[at + 1].toDouble()
        val z = origin[at + 2].toDouble()
        val p = mesh.positions
        fun offset(i: Int) = 3 * (mesh.indices[i].toInt() and 65535)
        for (i in mesh.indices.indices step 3) {
            val a = offset(i)
            val b = offset(i + 1)
            val c = offset(i + 2)
            if (p[a] >= x - .5 && p[b] >= x - .5 && p[c] >= x - .5) continue
            if (p[a + 1] <= y && p[b + 1] <= y && p[c + 1] <= y) continue
            if (p[a + 2] >= z && p[b + 2] >= z && p[c + 2] >= z) continue
            val ex = p[b].toDouble() - p[a]
            val ey = p[b + 1].toDouble() - p[a + 1]
            val ez = p[b + 2].toDouble() - p[a + 2]
            val fx = p[c].toDouble() - p[a]
            val fy = p[c + 1].toDouble() - p[a + 1]
            val fz = p[c + 2].toDouble() - p[a + 2]
            val hx = .43 * fz + .20 * fy
            val hy = -.20 * fx + .88 * fz
            val hz = -.88 * fy - .43 * fx
            val det = ex * hx + ey * hy + ez * hz
            if (abs(det) < 1e-10) continue
            val sx = x - p[a]
            val sy = y - p[a + 1]
            val sz = z - p[a + 2]
            val u = (sx * hx + sy * hy + sz * hz) / det
            if (u !in 0.0..1.0) continue
            val qx = sy * ez - sz * ey
            val qy = sz * ex - sx * ez
            val qz = sx * ey - sy * ex
            val v = (-.88 * qx + .43 * qy - .20 * qz) / det
            if (v < 0 || u + v > 1) continue
            val t = (fx * qx + fy * qy + fz * qz) / det
            if (.88 * t > .50) return true
        }
        return false
    }
}
