package app.sherdil.rules

import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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
        assertEquals(world.foe(6)!!.pos, soldier.aim.seenAt)
    }

    /** His magazine is empty, and he aims at the man in the east without a tap. A nearer man comes from the south. */
    private fun reloading() = world().apply {
        step(Input(holdFire = true))
        foes += Foe(6, FoeKind.BANDOOKCHI, Vec2(30.0, 42.0), 1e9, Routine.Stand)
        foes[0].hp = 1e9
        soldier.gun!!.rounds = 0
        step(Input(mx = -0.5, reload = true))
        assertEquals(5L to true, soldier.aim.target to (soldier.action is Action.Reload))
    }

    @Test
    fun `Aim · he watches his man while he reloads and backs away`() {
        var seen = 0.0
        val watched = Rules.BASE.with(Stage.SENSES) { seen = it.soldier.heading }
        val world = reloading()
        val soldier = world.soldier
        val man = world.foe(5)!!
        var ticks = 0
        while (soldier.action != null) {
            assertTrue(ticks++ < 100)
            val before = man.pos
            val from = soldier.pos
            man.pos = Vec2(50.0, 30.0 + ticks * 0.05)
            watched.step(world, Input(mx = -0.5))
            assertEquals(headingOf(before - from), seen, 1e-12, "What a foe sees on tick $ticks")
            assertEquals(headingOf(man.pos - soldier.pos), soldier.heading, 1e-12)
            assertEquals(0, world.events.count { it is Event.Shot })
        }
        assertEquals(71, ticks)
        assertTrue(soldier.pos.x < 26.0)

        val turned = world.step(Input(mx = -0.5))
        assertEquals(headingOf(world.foe(6)!!.pos - soldier.pos), turned, 1e-12, "Then the nearer man comes first")
        assertEquals(6L to world.foe(6)!!.pos, soldier.aim.target to soldier.aim.seenAt)
        assertEquals(listOf(11), (2..11).filter { world.step(); world.events.any { it is Event.Shot } }, "and he settles in full")
    }

    @Test
    fun `Aim · a man who hides from a reload is watched where he was last seen`() {
        // The first one is gone on the very tick after the reload began.
        for (inView in listOf(null, Input(), Input(tap = 5))) {
            val world = reloading()
            val soldier = world.soldier
            val man = world.foe(5)!!
            if (inView != null) world.step(inView)
            val last = man.pos
            val wall = world.addCover(CoverKind.BRICK_WALL, Shape.Box(40.0, 20.0, 1.0, 20.0))
            repeat(65) { tick ->
                man.pos = Vec2(50.0, 29.8 - tick * 0.1)
                assertEquals(headingOf(last - soldier.pos), world.step(Input(mx = -0.3)), 1e-12, "In view for $inView, hidden for ${tick + 1} ticks")
            }
            world.removeCover(wall)
            assertEquals(headingOf(man.pos - soldier.pos), world.step(), 1e-12, "Seen again")
        }
    }

    @Test
    fun `Aim · a reload watches nobody who is dead, gone, a prisoner or was never his man`() {
        val losses = listOf<(World) -> Unit>({ it.foes[0].hp = 0.0 }, { it.foes[0].surrendered = true }, { it.foes.removeAt(0) })
        for (lose in losses) {
            val world = reloading()
            lose(world)
            assertEquals(west, world.step(Input(mx = -0.5)), 1e-12)
            assertEquals(null, world.soldier.aim.watched)
            assertEquals(null, world.soldier.aim.seenAt)
            assertTrue(world.soldier.action is Action.Reload)
        }
        val gaveUp = reloading()
        gaveUp.step()
        assertTrue(cancelReload(gaveUp))
        assertEquals(headingOf(gaveUp.foe(6)!!.pos - gaveUp.soldier.pos), gaveUp.step(), 1e-12, "A reload he gives up ends it too")

        val alone = world(foe = Vec2(50.0, 55.0)).apply { foes[0].surrendered = true }
        alone.soldier.gun!!.rounds = 0
        repeat(3) { assertEquals(west, alone.step(Input(mx = -0.5, reload = true)), 1e-12) }
    }

    @Test
    fun `Aim · he watches nobody while he swaps guns or loads round by round`() {
        val away = Input(mx = -0.5, holdFire = true)
        val swap = world().apply { step(Input(holdFire = true)) }
        swap.step(Input(holdFire = true, swap = Slot.SIDE))
        assertEquals(west, swap.step(away), 1e-12)
        assertTrue(swap.soldier.action is Action.Swap)

        val shotgun = world(foe = Vec2(40.0, 30.0)).apply { soldier[soldier.hand] = newGun(Weapon.SHOTGUN, rounds = 1) }
        shotgun.soldier.ammo.add(Weapon.SHOTGUN.calibre!!, 10)
        shotgun.step(Input(holdFire = true))
        shotgun.step(Input(holdFire = true, reload = true))
        assertEquals(east, shotgun.step(away), 1e-12, "This gun stays ready, so he aims on")
        assertEquals(5, shotgun.soldier.aim.target)
        shotgun.addCover(CoverKind.BRICK_WALL, Shape.Box(35.0, 20.0, 1.0, 20.0))
        assertEquals(west, shotgun.step(away), 1e-12)
        assertTrue(shotgun.soldier.action is Action.Reload)
    }

    @Test
    fun `Aim · nobody sees him watch a man who has just died`() {
        for (tap in listOf(null, 6L)) {
            val world = reloading()
            world.step()
            assertEquals(5, world.soldier.aim.watched)
            world.step(Input(tap = tap))
            val man = world.foe(tap ?: 5)!!.also { it.hp = 1.0 }
            shootAt(world, world.soldier, Weapon.INSAS, man, chance = 1.0)
            assertEquals(0.0, man.hp)
            assertEquals(null, world.soldier.aim.seenAt)
            var seen = 0.0
            Rules.BASE.with(Stage.SENSES) { seen = it.soldier.heading }.step(world, Input(mx = -0.5))
            assertEquals(west, seen, 1e-12, "Tapped $tap")
        }
    }

    @Test
    fun `Aim · a tap on another man forgets the place of the first`() {
        val world = world().apply { foes += Foe(6, FoeKind.BANDOOKCHI, Vec2(30.0, 50.0), 100.0, Routine.Stand) }
        world.step(Input(tap = 5, holdFire = true))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(40.0, 20.0, 1.0, 20.0))
        assertEquals(east, world.step(Input(holdFire = true)), 1e-12)
        assertEquals(PI, world.step(Input(tap = 6, holdFire = true)), 1e-12)
        assertEquals(Vec2(30.0, 50.0), world.soldier.aim.seenAt)
    }

    @Test
    fun `Aim · a foe on the same spot turns nobody`() {
        val world = world(foe = Vec2(30.0, 30.0))
        world.soldier.heading = 1.0
        assertEquals(1.0, world.step(Input(holdFire = true)))
        assertEquals(5, world.soldier.aim.target)
    }
}
