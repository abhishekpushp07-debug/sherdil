package app.sherdil.ai.minds

import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WalkTest {
    private val start = Vec2(20.0, 20.0)

    /** Walks until something other than WALKING happens, and answers with that and the ticks it took. */
    private fun World.walk(speed: Double, limit: Int = 900, to: (Int) -> Vec2): Pair<Walk, Int> {
        val foe = foes[0]
        repeat(limit) { index ->
            val from = foe.pos
            val heading = foe.heading
            var walk = Walk.WALKING
            play(1, Rules.BASE.with(Stage.AI) { walk = walkTo(this, foe, to(index), speed) })
            assertTrue(distance(from, foe.pos) <= speed * DT + 1e-9, "He jumped")
            assertTrue(abs(turn(heading, foe.heading)) <= PI * DT + 1e-9, "He snapped round")
            assertEquals((foe.pos.x - from.x) / DT, foe.velocity.x, 1e-6)
            assertEquals((foe.pos.y - from.y) / DT, foe.velocity.y, 1e-6)
            if (walk != Walk.WALKING) return walk to index + 1
        }
        return Walk.WALKING to limit
    }

    @Test
    fun `Walk · ten clear metres at two metres a second take five seconds`() {
        val world = field(start)
        val (walk, ticks) = world.walk(2.0) { Vec2(20.0, 10.0) }
        assertEquals(Walk.ARRIVED, walk)
        assertTrue(ticks / 30.0 in 4.8..5.1, "It took ${ticks / 30.0} s")
        assertTrue(distance(world.foes[0].pos, Vec2(20.0, 10.0)) <= 0.3)
        assertEquals(Walk.ARRIVED to 1, world.walk(2.0) { Vec2(20.0, 10.0) }, "He stays where he arrived")
        assertEquals(Vec2(0.0, 0.0), world.foes[0].velocity)
    }

    @Test
    fun `Walk · he turns round before he walks back`() {
        val world = field(start)
        world.walk(2.0, limit = 20) { Vec2(20.0, 30.0) }
        assertEquals(start, world.foes[0].pos)
        assertEquals(Walk.ARRIVED, world.walk(2.0) { Vec2(20.0, 30.0) }.first)
        assertEquals(PI, abs(world.foes[0].heading), 1e-6)
    }

    @Test
    fun `Walk · a wide wall stops him and he says so`() {
        for (drift in listOf(0.0, 0.01)) {
            val world = field(start)
            world.addCover(CoverKind.BRICK_WALL, Shape.Box(17.0, 18.0, 6.0, 0.4))
            val (walk, ticks) = world.walk(2.0) { Vec2(20.0, 10.0 - it * drift) }
            assertEquals(Walk.STUCK, walk)
            assertTrue(ticks / 30.0 in 3.0..4.5, "It took ${ticks / 30.0} s")
            assertTrue(world.walk(2.0) { Vec2(20.0, 10.0) }.second >= 90, "The next try is a fresh one")
        }
    }

    @Test
    fun `Walk · a new goal and a time far away start a fresh try`() {
        val world = field(start)
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(17.0, 18.0, 6.0, 0.4))
        assertEquals(Walk.WALKING, world.walk(2.0, limit = 100) { Vec2(20.0, 10.0) }.first)
        assertEquals(Walk.WALKING, world.walk(2.0, limit = 80) { Vec2(20.0, 5.0) }.first)
        world.foes[0].pos = Vec2(21.0, 18.75)
        world.play(30)
        assertEquals(Walk.WALKING, world.walk(2.0, limit = 80) { Vec2(20.0, 5.0) }.first)
    }
}
