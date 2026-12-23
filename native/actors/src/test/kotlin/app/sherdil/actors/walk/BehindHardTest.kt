package app.sherdil.actors.walk

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.forward
import app.sherdil.rules.minus
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertTrue

/** What a hasty thumb does behind cover. The breaker's sweep of 1284 cases found a loaded boot up to 156 mm off its place here. */
class BehindHardTest {
    private fun wall(from: Double = 40.0, to: Double = 60.0, heading: Double = 0.0, stance: Stance = Stance.STAND, at: Vec2 = Vec2(50.0, 50.5)): World =
        Scenario("wall", Size(100.0, 100.0), at, cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(from, 49.4, to - from, 0.6)))).world(7).also {
            it.soldier.heading = heading
            it.soldier.stance = stance
        }

    /** The furthest that a loaded boot is off its place, in metres, and the tick. */
    private fun worst(world: World, ticks: Int, input: (Int) -> Input): Pair<Double, Double> {
        val walker = Walker(world.soldier.id, seed = 7).also { it.observe(world) }
        var worst = 0.0 to 0.0
        for (tick in 1..ticks) {
            Rules.BASE.step(world, input(tick))
            walker.observe(world)
            for (part in 1..4) walker.sample(part / 4.0).miss.let { if (it > worst.first) worst = it to tick + part / 4.0 - 1 }
        }
        return worst
    }

    private fun hold(cases: Map<String, Pair<Double, Double>>) {
        val faults = cases.filter { it.value.first > 0.04 }
        assertTrue(faults.isEmpty(), "A loaded boot is off its place by " + faults.entries.joinToString { (name, at) -> "%.0f mm at %.2f, %s".format(at.first * 1000, at.second, name) })
    }

    @Test
    fun `Cover · with his back to the wall he turns as he ducks and his boots hold`() = hold(
        listOf(90, 135, 180, 225, 270).flatMap { degrees ->
            listOf(Stance.STAND, Stance.CROUCH).map { stance ->
                "$degrees $stance" to worst(wall(heading = degrees * PI / 180, stance = stance), 40) { Input(aad = it >= 10, stance = if (it < 10) stance else null) }
            }
        }.toMap(),
    )

    @Test
    fun `Cover · to and fro along the wall his boots hold`() = hold(
        (5..15).flatMap { every ->
            listOf(0.5, -0.5).flatMap { push ->
                listOf(3, 8, 12).map { start ->
                    "every $every at $push from $start" to worst(wall(), 75) { Input(aad = true, mx = if (it < start) 0.0 else if ((it - start) / every % 2 == 0) push else -push) }
                }
            }
        }.toMap(),
    )

    @Test
    fun `Cover · where the wall ends his boots hold`() = hold(
        listOf(0.4, 0.8, 1.2, 1.6).flatMap { far ->
            listOf(0.5, -0.5).map { push ->
                "after $far m at $push" to worst(if (push > 0) wall(to = 50 + far) else wall(from = 50 - far), 90) { Input(aad = true, mx = if (it >= 8) push else 0.0) }
            }
        }.toMap(),
    )

    @Test
    fun `Cover · he runs in, ducks and walks on, and his boots hold`() = hold(
        mapOf(Gait.WALK to 2.2, Gait.RUN to 4.2, Gait.SPRINT to 6.0).flatMap { (gait, speed) ->
            listOf(90, -90, 45, -45).flatMap { degrees ->
                (12..23).map { tick ->
                    val way = forward(degrees * PI / 180)
                    "$gait to $degrees, ducks at $tick" to worst(wall(at = Vec2(50.0, 50.5) - way * (speed / 30 * tick), heading = degrees * PI / 180), 45) { stick(gait, way).copy(aad = it >= tick) }
                }
            }
        }.toMap(),
    )

    @Test
    fun `Cover · he gets up, turns and runs off, and his boots hold`() = hold(
        listOf(Gait.WALK, Gait.RUN, Gait.SPRINT).flatMap { gait ->
            listOf(90, 135, 180, -90, -135).flatMap { degrees ->
                (0..6).map { after -> "$gait to $degrees after $after" to worst(wall(), 45) { (if (it >= 20 + after) stick(gait, forward(degrees * PI / 180)) else Input()).copy(aad = it < 20) } }
            }
        }.toMap(),
    )
}
