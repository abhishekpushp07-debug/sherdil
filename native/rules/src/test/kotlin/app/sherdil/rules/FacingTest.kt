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
    fun `Aim · whoever looks at him sees him face his target while he walks`() {
        var seen = 0.0
        val watched = Rules.BASE.with(Stage.SENSES) { seen = it.soldier.heading }
        val world = world()
        fun step(input: Input) = watched.step(world, input)
        step(Input(holdFire = true))
        for (tick in 1..20) {
            // What a foe sees is never older than one tick, also when the target moves.
            val before = world.soldier.heading
            world.foes[0].pos = Vec2(50.0, 30.0 + tick * 0.1)
            step(Input(mx = -0.5, my = if (tick > 10) 0.5 else 0.0, holdFire = true))
            assertEquals(before, seen, "Tick $tick")
            assertEquals(headingOf(world.foes[0].pos - world.soldier.pos), world.soldier.heading, 1e-12)
        }
        step(Input(mx = -1.0, sprint = true))
        assertEquals(west, seen, 1e-12, "A sprint turns him at once")
        assertEquals(null, world.soldier.aim.target)
        step(Input(my = -0.5))
        assertEquals(north, seen, 1e-12, "and so does the stick when he had no target")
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
    fun `Aim · he watches the place where a tapped man went out of sight`() {
        val world = world().apply { foes += Foe(6, FoeKind.BANDOOKCHI, Vec2(30.0, 50.0), 100.0, Routine.Stand) }
        val soldier = world.soldier
        val man = world.foe(5)!!
        fun toward(at: Vec2) = headingOf(at - soldier.pos)
        val hold = Input(holdFire = true)
        world.step(Input(tap = 5, holdFire = true))
        man.pos = Vec2(50.0, 31.0)
        assertEquals(toward(man.pos), world.step(hold), 1e-12, "In view he is followed")

        val last = man.pos
        val wall = world.addCover(CoverKind.BRICK_WALL, Shape.Box(40.0, 20.0, 1.0, 20.0))
        repeat(30) { tick ->
            man.pos = Vec2(50.0, 30.8 - tick * 0.2)
            assertEquals(toward(last), world.step(hold), 1e-12, "Hidden for ${tick + 1} ticks")
        }
        repeat(15) {
            val heading = world.step(Input(my = -0.5, holdFire = true))
            assertEquals(toward(last), heading, 1e-12, "The same place, while he walks himself")
        }
        world.removeCover(wall)
        assertEquals(toward(man.pos), world.step(hold), 1e-12, "Seen again, so his true place at once")

        world.addCover(CoverKind.BRICK_WALL, Shape.Box(40.0, 20.0, 1.0, 20.0))
        val again = man.pos
        man.pos = Vec2(50.0, 28.0)
        repeat(59) { assertEquals(toward(again), world.step(hold), 1e-12) }
        assertEquals(5, soldier.aim.target)
        assertEquals(toward(world.foe(6)!!.pos), world.step(hold), 1e-12, "The wait is over and he takes the man in view")
        assertEquals(null, soldier.aim.tappedAt)
    }

    @Test
    fun `Aim · a tap on another man forgets the place of the first`() {
        val world = world().apply { foes += Foe(6, FoeKind.BANDOOKCHI, Vec2(30.0, 50.0), 100.0, Routine.Stand) }
        world.step(Input(tap = 5, holdFire = true))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(40.0, 20.0, 1.0, 20.0))
        assertEquals(east, world.step(Input(holdFire = true)), 1e-12)
        assertEquals(PI, world.step(Input(tap = 6, holdFire = true)), 1e-12)
        assertEquals(Vec2(30.0, 50.0), world.soldier.aim.tappedAt)
    }

    @Test
    fun `Aim · a foe on the same spot turns nobody`() {
        val world = world(foe = Vec2(30.0, 30.0))
        world.soldier.heading = 1.0
        assertEquals(1.0, world.step(Input(holdFire = true)))
        assertEquals(5, world.soldier.aim.target)
    }
}
