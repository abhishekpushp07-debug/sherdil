package app.sherdil.rules

import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals

class FacingTest {
    private val north = 0.0
    private val east = PI / 2
    private val west = -PI / 2

    /** A soldier with a foe twenty metres east of him, and a rock to the south to duck behind. */
    private fun world(foe: Vec2 = Vec2(50.0, 30.0)) = Scenario(
        "facing", Size(60.0, 60.0), soldier = Vec2(30.0, 30.0),
        cover = listOf(ScenarioCover(CoverKind.ROCK, Shape.Box(29.0, 30.6, 2.0, 0.5))),
        foes = listOf(ScenarioFoe(5, FoeKind.BANDOOKCHI, foe)),
    ).world(seed = 7)

    private fun World.step(input: Input = Input()): Double {
        Rules.BASE.step(this, input)
        return soldier.heading
    }

    @Test
    fun `Aim · he turns to his target at once and keeps facing it while he walks`() {
        val world = world()
        assertEquals(north, world.soldier.heading)
        assertEquals(east, world.step(Input(holdFire = true)), 1e-12)
        assertEquals(5, world.soldier.aim.target)

        val from = world.soldier.pos.x
        for (tick in 1..30) assertEquals(east, world.step(Input(mx = -0.5, holdFire = true)), 1e-12, "Walking west, tick $tick")
        assertEquals(from - 2.2, world.soldier.pos.x, 1e-9)
    }

    @Test
    fun `Aim · without a target he faces where he walks`() {
        val walk = Input(mx = -0.5)
        val losses: Map<String, (World) -> Unit> = mapOf(
            "killed" to { it.foes[0].hp = 0.0 },
            "surrendered" to { it.foes[0].surrendered = true },
            "hidden" to { it.addCover(CoverKind.BRICK_WALL, Shape.Box(40.0, 20.0, 1.0, 20.0)) },
        )
        for ((name, lose) in losses) {
            val world = world()
            assertEquals(east, world.step(walk), 1e-12)
            lose(world)
            assertEquals(west, world.step(walk), 1e-12, name)
            assertEquals(west, world.step(), 1e-12, "$name, and he stands still")
        }
    }

    @Test
    fun `Aim · a sprint, a roll, a climb and a duck keep their own heading`() {
        // A chosen target stays his target while his hands and legs are busy.
        fun chosen() = world().apply { step(Input(tap = 5)) }
        val sprint = chosen()
        repeat(5) { assertEquals(west, sprint.step(Input(mx = -1.0, sprint = true)), 1e-12) }
        assertEquals(5, sprint.soldier.aim.target)

        for (action in listOf(Action.Roll(1.0, 9), Action.Climb(9))) {
            val busy = chosen()
            busy.soldier.action = action
            busy.soldier.heading = 1.0
            assertEquals(1.0, busy.step(), "$action")
            assertEquals(5, busy.soldier.aim.target)
        }

        val duck = chosen()
        assertEquals(PI, duck.step(Input(aad = true)), 1e-12)
        assertEquals(5, duck.soldier.aim.target)
        repeat(PEEK_TICKS - 1) { assertEquals(PI, duck.step(), 1e-12) }
        assertEquals(east, duck.step(), 1e-12, "He turns to him as he rises")
    }

    @Test
    fun `Aim · a foe on the same spot turns nobody`() {
        val world = world(foe = Vec2(30.0, 30.0))
        world.soldier.heading = 1.0
        assertEquals(1.0, world.step(Input(holdFire = true)))
        assertEquals(5, world.soldier.aim.target)
    }
}
