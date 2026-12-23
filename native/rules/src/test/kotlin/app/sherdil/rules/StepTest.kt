package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.math.PI
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StepTest {
    private val range = SCENARIOS.getValue("range")().copy(cover = emptyList(), foes = emptyList())
    private val rules = Rules.BASE

    private fun walk(input: Input, ticks: Int, world: World = range.world(seed = 7)): World {
        repeat(ticks) { rules.step(world, input) }
        return world
    }

    private fun World.travelled(): Double {
        val dx = soldier.pos.x - range.soldier.x
        val dy = soldier.pos.y - range.soldier.y
        return sqrt(dx * dx + dy * dy)
    }

    @Test
    fun `Step · thirty steps are one second`() {
        val world = walk(Input(), ticks = 30)
        assertEquals(30, world.tick)
        assertEquals(1.0, world.tick * DT, 1e-12)
        assertEquals(range.soldier, world.soldier.pos)
    }

    @Test
    fun `Step · events last one tick and death ends the run`() {
        val world = range.world(seed = 7)
        world.events += Event.Lost()
        rules.step(world, Input())
        assertEquals(emptyList(), world.events)

        world.soldier.hp = 0.0
        rules.step(world, Input())
        assertEquals(Status.LOST, world.status)
        assertEquals(listOf<Event>(Event.Lost()), world.events)
        assertEquals(2, world.tick)

        rules.step(world, Input(mx = 1.0))
        assertEquals(2, world.tick)
        assertEquals(listOf<Event>(Event.Lost()), world.events)
        assertEquals(range.soldier, world.soldier.pos)
    }

    @Test
    fun `Step · walking covers 2,2 metres in a second`() {
        for ((input, heading) in listOf(
            Input(mx = 0.5) to PI / 2, Input(mx = -0.5) to -PI / 2, Input(my = -0.5) to 0.0, Input(my = 0.5) to PI,
            Input(mx = 0.3, my = 0.3) to PI * 3 / 4,
        )) {
            val world = walk(input, ticks = 30, range.copy(soldier = Vec2(30.0, 60.0)).world(seed = 7))
            val moved = Vec2(world.soldier.pos.x - 30.0, world.soldier.pos.y - 60.0)
            assertEquals(2.2, sqrt(moved.x * moved.x + moved.y * moved.y), 1e-9, "$input")
            assertEquals(heading, world.soldier.heading, 1e-12, "$input")
        }
    }

    @Test
    fun `Input · a bad stick value is harmless`() {
        for (bad in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
            assertEquals(range.soldier, walk(Input(mx = bad, my = bad), ticks = 5).soldier.pos)
        }
        val north = walk(Input(mx = Double.NaN, my = -1.0), ticks = 30)
        assertEquals(range.soldier.x, north.soldier.pos.x)
        val fair = walk(Input(my = -1.0), ticks = 30).travelled()
        for (wild in listOf(Input(mx = 5.0, my = -5.0), Input(mx = -1e308, my = -1e308), Input(mx = 1.0, my = -1.0))) {
            assertEquals(fair, walk(wild, ticks = 30).travelled(), 1e-9, "$wild")
        }
    }

    @Test
    fun `Step · the soldier stays inside the map`() {
        for ((input, corner) in listOf(
            Input(mx = -1.0, my = -1.0) to Vec2(0.35, 0.35),
            Input(mx = 1.0, my = 1.0) to Vec2(59.65, 119.65),
        )) {
            val world = range.world(seed = 7)
            repeat(3000) {
                rules.step(world, input)
                val (x, y) = world.soldier.pos
                assertTrue(x in 0.35..59.65 && y in 0.35..119.65, "Tick ${world.tick} at $x, $y")
            }
            assertEquals(corner, world.soldier.pos)
        }
    }
}
