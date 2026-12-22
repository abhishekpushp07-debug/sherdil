package app.sherdil.rules

import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RollTest {
    private fun world(vararg cover: Pair<CoverKind, Shape>, at: Vec2 = Vec2(30.0, 30.0), foe: Vec2? = null) = Scenario(
        id = "roll", size = Size(60.0, 60.0), soldier = at,
        cover = cover.mapIndexed { index, (kind, shape) -> ScenarioCover(kind, shape, id = 1L + index) },
        foes = listOfNotNull(foe).map { ScenarioFoe(9, FoeKind.BANDOOKCHI, it) },
    ).world(seed = 7)

    private fun World.play(input: Input, ticks: Int = 1) = apply { repeat(ticks) { Rules.BASE.step(this, input) } }

    private fun assertNear(want: Vec2, got: Vec2, what: String = "") = assertTrue(distance(want, got) < 1e-9, "$what expected $want, got $got")

    @Test
    fun `Roll · 3,5 metres in half a second`() {
        val at = Vec2(30.0, 30.0)
        val east = world()
        repeat(15) {
            assertNear(at + Vec2(3.5 / 15 * it, 0.0), east.soldier.pos, "Tick $it")
            // He cannot steer, stand up or duck half way.
            east.play(Input(mx = if (it == 0) 0.4 else -1.0, my = if (it == 0) 0.0 else 1.0, roll = true, stance = Stance.STAND))
            assertEquals(Stance.CROUCH to PI / 2, east.soldier.stance to east.soldier.heading)
            assertEquals(3.5 / 0.5, east.soldier.velocity.x, 1e-9)
        }
        assertNear(Vec2(33.5, 30.0), east.soldier.pos)
        east.play(Input(roll = true), ticks = 40)
        assertNear(Vec2(33.5, 30.0), east.soldier.pos, "A held button gives one roll")
        assertEquals(Stance.STAND, east.soldier.stance)
        east.play(Input()).play(Input(my = 1.0, roll = true), ticks = 15)
        assertNear(Vec2(33.5, 33.5), east.soldier.pos, "A new press gives another")

        val facing = world().also { it.soldier.heading = PI }
        assertNear(Vec2(30.0, 33.5), facing.play(Input(mx = 0.1, roll = true), ticks = 15).soldier.pos, "Without a push he goes where he faces")
        val called = world()
        assertTrue(startRoll(called, -PI / 2))
        assertFalse(startRoll(called, 0.0), "One roll at a time")
        assertNear(Vec2(26.5, 30.0), called.play(Input(), ticks = 15).soldier.pos)
        assertFalse(startRoll(world().also { it.soldier.hp = 0.0 }, 0.0))

        val prone = world().also { it.soldier.stance = Stance.PRONE }
        assertNear(Vec2(33.5, 30.0), prone.play(Input(mx = 1.0, roll = true), ticks = 15).soldier.pos)
        val tried = world(CoverKind.CRATE to Shape.Box(31.0, 30.5, 1.0, 1.0)).play(Input(mx = 1.0, roll = true, aad = true), ticks = 10)
        assertEquals(Guard.OPEN, tried.soldier.guard, "He does not stop at cover on the way")
    }
}
