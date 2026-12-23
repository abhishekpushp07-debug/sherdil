package app.sherdil.actors.walk

import app.sherdil.rules.Gait
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.math.PI
import kotlin.math.floor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The two stepped grounds of Chowki 7: its south slope with 20 edges of 0.2 m, and the stair of 18 rises to its roof. The numbers of the slope
 * are those of c94b5f1a9, because this build cannot see that map. The stair of the first tests is a bare shape. [DeckTest] walks the one that the rules build.
 */
class PostTest {
    private class Case(val name: String, val take: Take, val measure: Measure)

    private fun slope(way: Double) = (floor(way * 19 / 21) + 1).coerceIn(0.0, 20.0) * 0.2

    /** 17 treads of 0.30 m, and with the last rise he is on the landing at 3.0 m. */
    private fun stair(way: Double) = if (way >= 5.1) 3.0 else (floor(way / 0.30 + 1e-9) + 1).coerceAtLeast(0.0) * 0.167

    /** He goes east, and the first edge lies a little farther on in every case. */
    private fun cases(shape: (Double) -> Double, gait: Gait, stance: Stance, degrees: List<Int>, ticks: Int = 170) = degrees.flatMap { turned ->
        (0 until 4).map { part ->
            val turn = turned * PI / 180
            fun ground(x: Double, y: Double) = 40 + shape((x - 23 - part * 0.27) * StrictMath.cos(turn) + (y - 50) * StrictMath.sin(turn))
            val hill = object : Terrain {
                override fun height(at: Vec2) = ground(at.x, at.y)
                override fun surface(at: Vec2) = Surface.GROUND
            }
            val take = film(World(seed = 7, Size(100.0, 100.0), Soldier(0, Vec2(20.0, 50.0), 100.0), nextId = 1, terrain = hill), ticks, 4) { stick(gait).copy(stance = stance) }
            Case("$gait $stance at $turned degrees, part $part", take, Measure(take.figures, take.dt, ::ground))
        }
    }

    private val angles = listOf(0, 30, 60)
    private val upright = listOf(Gait.WALK, Gait.RUN, Gait.SPRINT)
    private fun up(way: Double) = slope(way)
    private fun down(way: Double) = slope(21 - way - 1e-9)

    private fun hold(limit: Double, cases: List<Case>, of: (Measure) -> Worst) {
        val broken = cases.map { it.name to of(it.measure) }.filter { it.second.value > limit }.sortedByDescending { it.second.value }
        assertTrue(broken.isEmpty(), "${broken.size} of ${cases.size} cases pass $limit: ${broken.take(4)}")
    }

    @Test fun `up the south slope every boot stands on its step and none is flung about`() {
        val crouched = cases(::up, Gait.WALK, Stance.CROUCH, angles)
        val all = upright.flatMap { cases(::up, it, Stance.STAND, angles) } + crouched
        // At a sprint a toe catches an edge now and then.
        hold(17.0, all) { it.sunk() }
        hold(5.0, all.filter { "SPRINT" !in it.name }) { it.sunk() }
        hold(5.0, all) { it.slide() }
        hold(5.0, all) { it.hover() }
        hold(20.0, all) { it.speed(true, BOOTS) }
        hold(0.0, crouched) { it.flight() }
        hold(30.0, cases(::up, Gait.WALK, Stance.STAND, angles)) { it.flight() }
    }

    @Test fun `down the south slope he walks, runs, sprints and crouches without falling into a step`() {
        val crouched = cases(::down, Gait.WALK, Stance.CROUCH, angles)
        val walked = cases(::down, Gait.WALK, Stance.STAND, angles)
        val run = cases(::down, Gait.RUN, Stance.STAND, angles)
        val all = walked + run + cases(::down, Gait.SPRINT, Stance.STAND, angles) + crouched
        hold(5.0, walked + crouched) { it.sunk() }
        hold(7.0, run) { it.sunk() }
        // A sprinter's toe is 11 mm in the ground, on the level as well.
        hold(11.0, all) { it.sunk() }
        hold(13.0, all) { it.slide() }
        hold(30.0, all) { it.speed(true, BOOTS) }
        hold(0.0, walked + crouched) { it.flight() }
    }

    @Test fun `he climbs the whole roof stair, the last step and the landing with it`() {
        val crouched = cases(::stair, Gait.WALK, Stance.CROUCH, listOf(0), 300)
        val all = crouched + cases(::stair, Gait.RUN, Stance.STAND, listOf(0))
        hold(5.0, all) { it.sunk() }
        hold(5.0, all) { it.slide() }
        hold(0.0, crouched) { it.flight() }
        for (case in all) assertEquals(43.0, case.take.contacts.last().at.y, 0.03, case.name)
    }
}
