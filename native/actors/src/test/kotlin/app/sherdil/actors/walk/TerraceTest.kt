package app.sherdil.actors.walk

import app.sherdil.rules.Gait
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Surface
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.math.PI
import kotlin.math.floor
import kotlin.test.Test
import kotlin.test.assertTrue

/** The south slope of Pehli Raat: eight terraces, each 3 m deep and half a metre high. Everyone who attacks or falls back walks over them. */
class TerraceTest {
    private class Case(val name: String, val measure: Measure) {
        override fun toString() = name
    }

    /** The first edge lies a little farther on in every case, so that it meets him at every part of his step. */
    private fun cases(gait: Gait, up: Boolean, degrees: Int = 0) = (0 until 12).map { it * 0.25 }.map { later ->
        val turn = degrees * PI / 180
        fun ground(x: Double, y: Double): Double {
            val way = (x - 24 - later) * StrictMath.cos(turn) + (y - 50) * StrictMath.sin(turn)
            return 40 + (floor(way / 3) + 1).coerceIn(0.0, 8.0) * if (up) 0.5 else -0.5
        }
        val slope = object : Terrain {
            override fun height(at: Vec2) = ground(at.x, at.y)
            override fun surface(at: Vec2) = Surface.SNOW
        }
        val world = World(seed = 7, Size(100.0, 100.0), Soldier(0, Vec2(20.0, 50.0), 100.0), nextId = 1, terrain = slope)
        val take = film(world, 110, 2) { stick(gait) }
        Case("$gait ${if (up) "up" else "down"} at $degrees degrees, $later m on", Measure(take.figures, take.dt, ::ground))
    }

    private val everywhere by lazy {
        listOf(Gait.WALK, Gait.RUN, Gait.SPRINT).flatMap { gait -> listOf(true, false).flatMap { up -> listOf(0, 45).flatMap { cases(gait, up, it) } } }
    }

    private fun hold(limit: Double, cases: List<Case>, of: (Measure) -> Worst) {
        val broken = cases.map { it to of(it.measure) }.filter { it.second.value > limit }.sortedByDescending { it.second.value }
        assertTrue(broken.isEmpty(), "${broken.size} of ${cases.size} cases pass $limit: ${broken.take(5)}")
    }

    @Test fun `every boot stands whole on one terrace and does not slide`() {
        hold(10.0, everywhere) { it.hover() }
        hold(10.0, everywhere) { it.slide() }
    }

    @Test fun `he steps up a terrace without a leap`() {
        hold(155.0, cases(Gait.WALK, true) + cases(Gait.WALK, true, 45)) { it.flight() }
        hold(260.0, cases(Gait.RUN, true) + cases(Gait.RUN, true, 45)) { it.flight() }
    }

    @Test fun `he drops down a terrace for no longer than the fall takes`() {
        hold(175.0, cases(Gait.WALK, false) + cases(Gait.WALK, false, 45)) { it.flight() }
        hold(300.0, cases(Gait.RUN, false) + cases(Gait.RUN, false, 45)) { it.flight() }
    }

    @Test fun `no boot goes through the edge of a terrace on the way up`() = hold(50.0, cases(Gait.WALK, true) + cases(Gait.RUN, true)) { it.sunk() }

    @Test fun `no boot is flung about on a terrace`() =
        hold(45.0, listOf(true, false).flatMap { cases(Gait.WALK, it) + cases(Gait.RUN, it) }) { it.speed(true, BOOTS) }

    @Test fun `no boot goes deep into a terrace, whatever he does`() = hold(140.0, everywhere) { it.sunk() }
}
