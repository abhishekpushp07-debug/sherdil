package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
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

    @Test
    fun `Roll · 70 percent of bullets miss`() {
        val world = world(foe = Vec2(30.0, 10.0))
        val foe = world.foes[0]
        fun chance() = hitChance(world, foe, world.soldier, Weapon.INSAS)
        val standing = chance()
        assertTrue(standing > 0.5)
        // Straight at the foe, across and away: only the roll counts.
        for (degrees in 0..315 step 45) {
            val rolling = world.copy().also { startRoll(it, degrees * PI / 180) }
            repeat(15) {
                rolling.play(Input())
                rolling.soldier.pos = Vec2(30.0, 30.0)
                if (it < 14) assertEquals(0.3 * standing, hitChance(rolling, foe, rolling.soldier, Weapon.INSAS), 1e-9, "$degrees degrees, tick $it")
            }
            assertEquals(standing, hitChance(rolling, foe, rolling.soldier.also { it.velocity = Vec2(0.0, 0.0) }, Weapon.INSAS), 1e-9, "He is easy to hit while he gets up")
        }

        startRoll(world, PI / 2)
        val hits = (1..2000).count {
            world.events.clear()
            world.soldier.hp = Player.HP
            shootAt(world, foe, Weapon.INSAS, world.soldier, chance())
            world.events.any { event -> event is Event.Hit }
        }
        assertEquals(0.3 * standing, hits / 2000.0, 0.03)
    }

    @Test
    fun `Roll · a roll breaks a lock`() {
        fun aimedAt(first: Boolean, second: Boolean) = world(foe = Vec2(30.0, 10.0)).also {
            it.addFoe(FoeKind.NISHANCHI, Vec2(10.0, 30.0))
            it.foes[0].aiming = first
            it.foes[1].aiming = second
        }
        fun World.broken(ticks: Int = 1) = (1..ticks).sumOf { play(Input(roll = true)).events.count { event -> event == Event.LockBroken } }

        for ((first, second) in listOf(true to true, true to false, false to true)) {
            val world = aimedAt(first, second)
            assertEquals(1, world.broken())
            assertTrue(world.foes.none { it.aiming })
            world.foes[0].aiming = true
            assertEquals(0, world.broken(ticks = 14), "Only the start of a roll shakes him off")
            assertTrue(world.foes[0].aiming)
        }
        assertEquals(0, aimedAt(first = false, second = false).broken())
        val gone = aimedAt(first = true, second = true).also { it.foes[0].hp = 0.0; it.foes[1].surrendered = true }
        assertEquals(0, gone.broken(), "Neither the dead nor those who gave up aim at anyone")
        val one = aimedAt(first = true, second = true).also { it.foes[0].hp = 0.0 }
        assertEquals(1, one.broken())
        assertFalse(one.foes[1].aiming)
        val tired = aimedAt(first = true, second = true).also { it.soldier.stamina = 10.0 }
        assertEquals(0, tired.broken())
        assertTrue(tired.foes.all { it.aiming }, "Without a roll they keep him in their sights")
    }

    @Test
    fun `Roll · no fire or reload while rolling`() {
        val roll = Input(my = 1.0, roll = true, reload = true)
        fun armed(weapon: Weapon, rounds: Int) =
            world(CoverKind.SANDBAG_WALL to Shape.Box(28.0, 29.0, 4.0, 0.4), foe = Vec2(30.0, 10.0)).also {
                it.soldier[Slot.LONG0] = it.newGun(weapon, rounds)
                it.soldier.ammo.add(checkNotNull(weapon.calibre), 100)
            }

        val world = armed(Weapon.INSAS, rounds = 3).play(Input(aad = true, reload = true), ticks = 40)
        assertTrue(world.soldier.action is Action.Reload && world.soldier.guard == Guard.DUCKED)
        val seen = (1..24).flatMap { world.play(roll).events.toList().also { _ -> assertEquals(Guard.OPEN, world.soldier.guard) } }
        assertEquals(listOf(Event.ReloadCancelled(Weapon.INSAS)), seen.filterIsInstance<Event.ReloadCancelled>())
        assertEquals(1, seen.count { it == Event.LeftCover })
        assertEquals(0, seen.count { it is Event.Shot || it is Event.ReloadStarted })
        assertEquals(3, world.soldier.gun?.rounds)
        assertNull(world.soldier.action)

        val swapping = armed(Weapon.INSAS, rounds = 3).also { it.soldier[Slot.SIDE] = it.newGun(Weapon.PISTOL) }.play(Input(swap = Slot.SIDE), ticks = 2)
        assertTrue(swapping.soldier.action is Action.Swap)
        assertTrue(swapping.play(roll).soldier.action is Action.Roll)
        assertEquals(Slot.LONG0, swapping.play(roll, ticks = 40).soldier.hand, "The roll dropped the swap")

        // A belt past its middle must be finished first.
        fun belt(seconds: Int) = armed(Weapon.LMG, rounds = 0).play(Input(reload = true, holdFire = true), ticks = seconds * 30)
        val late = belt(4)
        val before = late.soldier.stamina
        late.foes[0].aiming = true
        assertFalse(Event.LockBroken in late.play(Input(roll = true, holdFire = true)).events)
        assertTrue(late.foes[0].aiming, "A roll he does not make shakes nobody off")
        assertTrue(late.soldier.action is Action.Reload)
        assertEquals(before, late.soldier.stamina)
        late.play(Input(roll = true, holdFire = true), ticks = 60)
        assertEquals(100, late.soldier.gun?.rounds)
        assertTrue(belt(2).play(roll).soldier.action is Action.Roll)

        val tired = armed(Weapon.INSAS, rounds = 3).also { it.soldier.stamina = 10.0 }.play(Input(aad = true, reload = true), ticks = 10)
        tired.soldier.stamina = 10.0
        assertEquals(listOf<Event>(Event.Tired), tired.play(Input(roll = true, aad = true)).events)
        assertTrue(tired.soldier.action is Action.Reload && tired.soldier.guard == Guard.DUCKED, "Too tired to roll, he loses nothing")
    }

    @Test
    fun `Roll · ending at cover ducks`() {
        val roll = Input(mx = 1.0, roll = true, holdFire = true)
        val rest = Input(holdFire = true)
        fun rolled(gap: Double, press: Input = roll) = world(CoverKind.CRATE to Shape.Box(33.5 + gap, 29.5, 1.0, 1.0)).play(press, ticks = 14)
            .also { assertEquals(Guard.OPEN, it.soldier.guard) }.play(press)

        val world = rolled(0.5)
        assertEquals(Guard.DUCKED to 1L, world.soldier.guard to world.soldier.shelter?.cover)
        assertEquals(1, world.events.count { it == Event.Ducked })
        assertTrue(world.soldier.action is Action.Recover)
        val seen = (1..60).flatMap { world.play(rest).events.toList() }
        assertEquals(emptyList(), seen, "He never touched the button, so letting go of it does not raise him")
        assertEquals(Guard.DUCKED to PI / 2, world.soldier.guard to world.soldier.heading)

        val pressed = world.copy().play(rest.copy(aad = true)).play(rest, ticks = 5)
        assertEquals(Guard.DUCKED, pressed.soldier.guard)
        assertEquals(Guard.PEEKING, pressed.play(rest).soldier.guard)
        val held = rolled(0.5, roll.copy(aad = true)).play(rest.copy(aad = true), ticks = 9).play(rest, ticks = 6)
        assertEquals(Guard.PEEKING, held.soldier.guard, "Held through the roll, the button works as always")

        // Longer than he takes to rise.
        world.play(rest.copy(my = 0.5), ticks = 2 * PEEK_TICKS + 2)
        assertEquals(Guard.DUCKED, world.soldier.guard, "He creeps along it")
        while (world.soldier.guard != Guard.OPEN) world.play(rest.copy(mx = -0.5)).also { assertTrue(it.soldier.pos.x > 32.0) }
        assertEquals(Stance.STAND, world.play(rest, ticks = 20).soldier.stance)

        assertEquals(Guard.DUCKED, rolled(0.8).soldier.guard)
        assertEquals(Guard.OPEN, rolled(0.81).soldier.guard, "Out of reach")
    }

    @Test
    fun `Roll · nobody is caught by cover he runs from`() {
        fun crate(west: Double, north: Double = 30.5) = CoverKind.CRATE to Shape.Box(west, north, 1.0, 1.0)
        val roll = Input(mx = 1.0, roll = true)
        val run = Input(mx = 1.0)
        fun rolled(vararg cover: Pair<CoverKind, Shape>, then: Input = run, ticks: Int = 15) = world(*cover).play(roll).play(then, ticks = ticks - 1)

        val open = rolled(ticks = 45).soldier.pos
        for (passed in listOf(crate(31.9, north = 30.4), crate(32.4), crate(33.0), crate(33.4))) {
            val world = rolled(passed, ticks = 45)
            assertEquals(Guard.OPEN, world.soldier.guard)
            assertNear(open, world.soldier.pos, "Nothing holds him back from passing $passed.")
            assertEquals(Guard.DUCKED, rolled(passed, then = Input()).soldier.guard, "The stick rests beside $passed")
            assertEquals(Guard.DUCKED, rolled(passed, then = Input(mx = 0.1)).soldier.guard, "The stick hardly moves beside $passed")
            assertEquals(Guard.DUCKED, rolled(passed, then = run.copy(aad = true)).soldier.guard, "He asks for $passed")
        }
        val ahead = CoverKind.HUT_WALL to Shape.Box(34.0, 20.0, 0.1, 20.0)
        assertEquals(Guard.DUCKED, rolled(ahead).soldier.guard, "A thin wall stands ahead of him")
        for (tenths in 0..9) {
            val segments = List(20) { CoverKind.STONE_WALL_HIGH to Shape.Box(25.0 + it + tenths / 10.0, 30.5, 1.0, 0.4) }
            assertEquals(Guard.DUCKED, rolled(*segments.toTypedArray()).soldier.guard, "He rolls along his own wall, with seams at $tenths tenths")
        }
        // A crate he leaves behind is nearer than the wall he rolled to.
        val wall = CoverKind.STONE_WALL_LOW to Shape.Box(34.1, 27.0, 0.4, 6.0)
        assertEquals(2L, rolled(crate(32.1, north = 30.4), wall).soldier.shelter?.cover)
        fun wallAt(west: Double) = CoverKind.STONE_WALL_LOW to Shape.Box(west, 27.0, 0.4, 6.0)
        assertEquals(Guard.OPEN, rolled(crate(32.1, north = 30.4), wallAt(35.5)).soldier.guard, "The next wall is still two metres away")
        assertEquals(Guard.DUCKED, rolled(crate(34.0)).soldier.guard, "He has not passed this crate a little farther on")
        assertEquals(1L, rolled(crate(32.1, north = 30.4), wall, then = Input()).soldier.shelter?.cover, "Without the stick the nearest is his")
    }

    @Test
    fun `Roll · cover fights replay the same`() {
        val fight = SCENARIOS.getValue("takecover")()
        val log = InputLog(fight.id, seed = 7)
        val live = fight.world(seed = 7)
        val prints = mutableListOf<String>()
        repeat(180) {
            val input = coverDrill(live)
            log.record(live, input)
            Rules.BASE.step(live, input)
            prints += live.fingerprint()
        }
        assertEquals(live.fingerprint(), log.play(fight, Rules.BASE).fingerprint())
        assertEquals(5, log.entries.size, "Every change of his buttons is in the log: ${log.entries}")

        // From the middle of any part a copy plays on alike.
        for (start in listOf(3, 33, 60, 92, 125, 137)) {
            val copy = fight.world(seed = 7).also { world -> repeat(start) { Rules.BASE.step(world, coverDrill(world)) } }.copy()
            for (tick in start until 180) {
                Rules.BASE.step(copy, coverDrill(copy))
                assertEquals(prints[tick], copy.fingerprint(), "A copy from $start at tick $tick")
            }
        }

        fun changed(ticks: Int, change: (Soldier) -> Unit): Boolean {
            val world = fight.world(seed = 7).also { world -> repeat(ticks) { Rules.BASE.step(world, coverDrill(world)) } }
            return world.fingerprint() != world.copy().also { change(it.soldier) }.fingerprint()
        }
        assertFalse(changed(60) {})
        assertTrue(changed(60) { it.shelter = it.shelter?.copy(guard = Guard.DUCKED) })
        assertTrue(changed(125) { it.action = Action.Roll((it.action as Action.Roll).heading, it.action!!.ticksLeft - 1) })
        assertTrue(changed(125) { it.action = Action.Roll((it.action as Action.Roll).heading + 0.1, it.action!!.ticksLeft) })
        assertTrue(changed(137) { it.action = Action.Climb((it.action as Action.Recover).ticksLeft) }, "Getting up is not climbing")
        assertTrue(changed(137) { it.action = Action.Recover((it.action as Action.Recover).ticksLeft - 1) })
    }

    @Test
    fun `Roll · the way he comes clear keeps his room from everything else`() {
        val rng = Rng(5)
        var moved = 0
        repeat(3000) {
            val at = Vec2(rng.between(28.0, 32.0), rng.between(28.0, 32.0))
            val posts = List(3) { CoverKind.ROCK to Shape.Circle(at.x + rng.between(-1.5, 1.5), at.y + rng.between(-1.5, 1.5), 0.2) }
            if (posts.any { (_, post) -> post.gap(at) < 0.35 }) return@repeat
            val world = world(*posts.toTypedArray(), at = at)
            // Two pieces land on him at once.
            repeat(2) {
                val w = rng.between(0.1, 1.0)
                val h = rng.between(0.1, 1.0)
                world.addCover(CoverKind.CRATE, Shape.Box(at.x - w * rng.next(), at.y - h * rng.next(), w, h))
            }
            if (!comeClear(world)) return@repeat
            moved++
            val to = world.soldier.pos
            for (piece in world.cover) assertTrue(piece.shape.gap(to) >= 0.35 - 1e-6, "$to is not clear of $piece")
            for (piece in world.cover.take(3)) for (share in 1..20) {
                assertTrue(piece.shape.gap(at + (to - at) * (share / 20.0)) >= 0.349, "He squeezed past $piece from $at to $to")
            }
        }
        assertTrue(moved > 500, "$moved")
    }

    @Test
    fun `Roll · something nearer farther on does not take him from the wall he runs along`() {
        val wall = CoverKind.STONE_WALL_HIGH to Shape.Box(25.0, 30.5, 20.0, 0.4)
        val crate = CoverKind.CRATE to Shape.Box(34.8, 28.6, 1.0, 1.0)
        val world = world(wall, crate).play(Input(mx = 1.0, roll = true)).play(Input(mx = 1.0), ticks = 14)
        assertEquals(1L, world.soldier.shelter?.cover)
    }

    @Test
    fun `Roll · cover far ahead does not make him stop`() {
        val crate = CoverKind.CRATE to Shape.Box(32.4, 30.5, 1.0, 1.0)
        val world = world(crate, CoverKind.STONE_WALL_LOW to Shape.Box(36.2, 27.0, 0.4, 6.0)).play(Input(mx = 1.0, roll = true)).play(Input(mx = 1.0), ticks = 14)
        assertEquals(Guard.OPEN, world.soldier.guard, "The wall is 2.7 m away")
    }

    private fun clear(world: World) = world.cover.all { piece -> (0 until 64).all { world.soldier.pos + forward(it * PI / 32) * 0.349 !in piece.shape } }

    @Test
    fun `Roll · walls stop the roll`() {
        val wall = CoverKind.HUT_WALL to Shape.Box(31.0, 20.0, 0.2, 20.0)
        for (degrees in 45..135 step 15) for (metres in listOf(0.35, 0.4, 1.0)) {
            val world = world(wall, at = Vec2(31.0 - metres, 30.0))
            startRoll(world, degrees * PI / 180)
            repeat(15) {
                assertTrue(world.soldier.action is Action.Roll, "A wall does not end the roll")
                world.play(Input())
            }
            assertTrue(world.soldier.action is Action.Recover)
            assertEquals(30.65, world.soldier.pos.x, 1e-9, "$degrees degrees from $metres m")
            assertEquals(degrees == 90, abs(world.soldier.pos.y - 30.0) < 1e-9, "He slides along it")
        }
        val corner = world(at = Vec2(1.0, 1.0)).also { startRoll(it, -PI / 4) }.play(Input(), ticks = 15)
        assertNear(Vec2(0.35, 0.35), corner.soldier.pos, "The map ends here")
    }

    @Test
    fun `Roll · a piece that comes down on him leaves him clear on his side of the wall`() {
        val wall = Shape.Box(20.0, 28.0, 20.0, 0.2)
        val rng = Rng(3)
        repeat(400) {
            val at = Vec2(rng.between(25.0, 35.0), rng.between(28.55, 29.5))
            val w = rng.between(0.1, 2.5)
            val h = rng.between(0.1, 2.5)
            val fallen = Shape.Box(at.x - w * rng.next(), at.y - h * rng.next(), w, h)
            for (rolls in listOf(true, false)) {
                val world = world(CoverKind.HUT_WALL to wall, at = at)
                if (rolls) startRoll(world, rng.between(-PI, PI))
                world.play(Input(aad = !rolls, holdFire = true), ticks = 3)
                world.addCover(CoverKind.CRATE, fallen)
                world.play(Input(aad = !rolls, holdFire = true))
                assertTrue(clear(world), "Rolls: $rolls, he is at ${world.soldier.pos} with $fallen on him")
                assertTrue(world.soldier.pos.y > 28.5, "He went through the wall to ${world.soldier.pos}")
            }
        }
    }

    @Test
    fun `Roll · it leaves a roof only where he could walk off it`() {
        // Four walls with a door to the east. On the roof above them the walls are the edge.
        val hut = arrayOf(
            Shape.Box(28.0, 28.0, 4.0, 0.2), Shape.Box(28.0, 31.8, 4.0, 0.2), Shape.Box(28.0, 28.2, 0.2, 3.6),
            Shape.Box(31.8, 28.2, 0.2, 1.2), Shape.Box(31.8, 30.6, 0.2, 1.2),
        ).map { CoverKind.HUT_WALL to it }.toTypedArray()
        var left = 0
        for (raised in listOf(0.0, 3.0)) for (degrees in 0 until 360 step 5) {
            val rolled = world(*hut).also { it.soldier.raised = raised; startRoll(it, degrees * PI / 180) }.play(Input(), ticks = 15)
            val walked = slide(world(*hut), Vec2(30.0, 30.0), forward(degrees * PI / 180) * Player.ROLL_METRES).end
            assertTrue(distance(walked, rolled.soldier.pos) < 0.05, "$degrees degrees: he walks to $walked and rolls to ${rolled.soldier.pos}")
            assertEquals(raised, rolled.soldier.raised, "The mission says which floor he is on")
            if (rolled.soldier.pos.x > 32.0) left++
        }
        assertTrue(left in 2..20, "$left rolls went out by the door")

        // Nothing below him is cover, with the stick or without it.
        val crate = CoverKind.STONE_WALL_LOW to Shape.Box(34.0, 28.0, 0.4, 4.0)
        for (after in listOf(Input(), Input(mx = 1.0), Input(aad = true))) for ((raised, guard) in listOf(0.0 to Guard.DUCKED, 3.0 to Guard.OPEN)) {
            val world = world(crate).also { it.soldier.raised = raised; startRoll(it, PI / 2) }.play(after, ticks = 15)
            assertEquals(guard, world.soldier.guard, "$after, $raised metres up")
        }
        // Walking treats what lies below him as solid, so he comes clear of it as well.
        val onIt = world().also { it.soldier.raised = 3.0; startRoll(it, 0.0) }.play(Input(), ticks = 5)
        onIt.addCover(CoverKind.STONE_WALL_LOW, Shape.Box(onIt.soldier.pos.x - 1.0, onIt.soldier.pos.y - 0.2, 2.0, 0.4))
        assertTrue(clear(onIt.play(Input())), "${onIt.soldier.pos}")

        // Among low and high pieces only the high one counts, 1.2 metres up.
        val low = CoverKind.STONE_WALL_LOW to Shape.Box(34.0, 28.0, 0.4, 2.2)
        fun lands(high: Shape) = world(low, CoverKind.STONE_WALL_HIGH to high).also { it.soldier.raised = 1.2; startRoll(it, PI / 2) }
            .play(Input(mx = 1.0), ticks = 15).soldier.shelter?.cover
        assertNull(lands(Shape.Box(34.4, 28.0, 0.4, 2.2)), "The high wall is out of reach behind the low one")
        assertEquals(2L, lands(Shape.Box(28.0, 30.7, 12.0, 0.2)), "He runs along the high wall")
        // Nor does it take over when the wall that rose above him breaks.
        val taken = world(CoverKind.STONE_WALL_HIGH to Shape.Box(28.0, 28.7, 4.0, 0.5), CoverKind.STONE_WALL_LOW to Shape.Box(28.0, 28.5, 4.0, 0.7), at = Vec2(30.0, 29.7))
            .also { it.soldier.raised = 1.0 }.play(Input(aad = true))
        assertEquals(1L, taken.soldier.shelter?.cover)
        taken.removeCover(1)
        assertNull(taken.play(Input()).soldier.shelter)
    }

    @Test
    fun `Roll · a panel that closes on him never holds him inside`() {
        val rng = Rng(27)
        var pushed = 0
        for (added in 0..14) for (degrees in 0 until 360 step 30) for (thick in listOf(0.05, 0.4, 1.0)) {
            val roll = startedAt(degrees * PI / 180).play(Input(), ticks = added)
            val open = roll.copy().play(Input())
            val at = roll.soldier.pos
            // Its near face comes down somewhere across him, from every side in turn.
            for ((x, y) in listOf(1.0 to 0.0, -1.0 to 0.0, 0.0 to 1.0, 0.0 to -1.0)) {
                val face = rng.between(-0.3, 0.3)
                val middle = Vec2(at.x + x * (face + thick / 2), at.y + y * (face + thick / 2))
                val panel = if (x != 0.0) Shape.Box(middle.x - thick / 2, middle.y - 2.0, thick, 4.0) else Shape.Box(middle.x - 2.0, middle.y - thick / 2, 4.0, thick)
                for (stays in listOf(1, 4, 30)) {
                    val world = roll.copy()
                    val id = world.addCover(CoverKind.HUT_WALL, panel)
                    repeat(30) { tick ->
                        if (tick == stays) world.removeCover(id)
                        world.play(Input())
                        assertEquals(added + tick + 1 < 15, world.soldier.action is Action.Roll, "A panel at $added does not change how long he rolls")
                        assertTrue(clear(world), "A panel at $added, $degrees degrees: he is at ${world.soldier.pos} in $panel after $tick")
                    }
                    if (distance(world.soldier.pos, open.soldier.pos) > 0.05) pushed++
                    assertNull(world.soldier.action, "The roll ends as always")
                }
            }
        }
        assertTrue(pushed > 1000, "$pushed")
    }

    @Test
    fun `Roll · a panel that closes on him while he gets up never holds him inside`() {
        val rng = Rng(28)
        // A wall stands on each side, two metres from where he gets up. No panel may push him past one.
        val walls = listOf(Shape.Box(28.0, 24.4, 4.0, 0.1), Shape.Box(28.0, 28.5, 4.0, 0.1), Shape.Box(27.9, 24.4, 0.1, 4.2), Shape.Box(32.0, 24.4, 0.1, 4.2))
        for (rested in 0 until RECOVER_TICKS) for (walks in listOf(Input(), Input(mx = 0.7, my = 0.7))) {
            val start = startedAt(0.0).play(Input(), ticks = 15)
            for (wall in walls) start.addCover(CoverKind.HUT_WALL, wall)
            start.play(walks, ticks = rested)
            assertEquals(Action.Recover(RECOVER_TICKS - rested), start.soldier.action)
            val at = start.soldier.pos
            for ((x, y) in listOf(1.0 to 0.0, -1.0 to 0.0, 0.0 to 1.0, 0.0 to -1.0)) for (slides in listOf(false, true)) repeat(5) {
                val world = start.copy()
                // It drops on him, or slides shut by a quarter of a metre each tick.
                var face = if (slides) 0.6 else rng.between(-0.3, 0.3)
                var panel: Long? = null
                for (tick in rested + 1..RECOVER_TICKS + 1) {
                    if (panel == null || slides && face > -0.2) {
                        panel?.let(world::removeCover)
                        val middle = Vec2(at.x + x * (face + 0.2), at.y + y * (face + 0.2))
                        panel = world.addCover(CoverKind.CRATE, if (x != 0.0) Shape.Box(middle.x - 0.2, middle.y - 0.8, 0.4, 1.6) else Shape.Box(middle.x - 0.8, middle.y - 0.2, 1.6, 0.4))
                        face -= 0.25
                    }
                    world.play(walks)
                    val what = "From $x, $y after $rested ticks, slides: $slides, tick $tick"
                    if (tick <= RECOVER_TICKS) assertTrue(clear(world), "$what: he is at ${world.soldier.pos}")
                    assertTrue(world.soldier.pos.x in 28.35 - 1e-9..31.65 + 1e-9 && world.soldier.pos.y in 24.85 - 1e-9..28.15 + 1e-9, "$what: he is past a wall at ${world.soldier.pos}")
                    assertEquals(if (tick < RECOVER_TICKS) Action.Recover(RECOVER_TICKS - tick) else null, world.soldier.action, what)
                }
            }
        }

        // Close behind him is a thin wall. Past it would be the shortest way out, but he goes round the panel instead.
        for (rested in 0 until RECOVER_TICKS) for ((x, y) in listOf(1.0 to 0.0, -1.0 to 0.0, 0.0 to 1.0, 0.0 to -1.0)) {
            val world = startedAt(0.0).play(Input(), ticks = 15 + rested)
            val at = world.soldier.pos
            fun across(from: Double, thick: Double, wide: Double): Shape {
                val middle = Vec2(at.x + x * (from + thick / 2), at.y + y * (from + thick / 2))
                return if (x != 0.0) Shape.Box(middle.x - thick / 2, middle.y - wide / 2, thick, wide) else Shape.Box(middle.x - wide / 2, middle.y - thick / 2, wide, thick)
            }
            world.addCover(CoverKind.HUT_WALL, across(from = -0.5, thick = 0.1, wide = 8.0))
            world.addCover(CoverKind.CRATE, across(from = -0.1, thick = 1.0, wide = 1.6))
            world.play(Input())
            assertTrue(clear(world), "${world.soldier.pos}")
            val ahead = world.soldier.pos - at
            assertTrue(ahead.x * x + ahead.y * y > -0.4, "He went through the wall from $at to ${world.soldier.pos}")
        }

        // The map ends beside him.
        val edge = world(at = Vec2(30.0, 3.0)).also { startRoll(it, 0.0) }.play(Input(), ticks = 16)
        assertNear(Vec2(30.0, 0.35), edge.soldier.pos)
        edge.addCover(CoverKind.CRATE, Shape.Box(29.0, 0.5, 2.0, 1.0))
        assertTrue(clear(edge.play(Input())), "${edge.soldier.pos}")
        assertTrue(edge.soldier.pos.y >= 0.35 - 1e-9)
    }

    private fun startedAt(heading: Double) = world().also { startRoll(it, heading) }

    @Test
    fun `Roll · nothing else happens to his body meanwhile`() {
        for (heading in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
            val world = world()
            assertFalse(startRoll(world, heading), "$heading")
            assertEquals(emptyList(), world.events)
            assertEquals(Player.STAMINA to null, world.soldier.stamina to world.soldier.action)
        }
        for (stamina in listOf(100.0, 10.0)) {
            val climbing = world().also { it.soldier.action = Action.Climb(10); it.soldier.stamina = stamina }
            assertFalse(startRoll(climbing, 0.0))
            assertEquals(Action.Climb(10), climbing.soldier.action)
            assertEquals(emptyList(), climbing.events, "A climb is no moment to call him tired")
        }

        val changing = world().play(Input(stance = Stance.PRONE), ticks = 10)
        val seen = (0 until 15).flatMap { tick ->
            changing.play(Input(mx = 1.0, roll = tick == 0, stance = Stance.PRONE))
            if (tick < 14) assertNull(changing.soldier.change, "Tick $tick")
            changing.events.toList()
        }
        assertTrue(seen.none { it is Event.StanceChanged }, "$seen")
    }

    @Test
    fun `Roll · he gets up as he stood before`() {
        fun after(world: World) = world.play(Input(my = 1.0, roll = true)).play(Input(), ticks = 40).soldier.stance
        for ((stance, then) in listOf(Stance.STAND to Stance.STAND, Stance.CROUCH to Stance.CROUCH, Stance.PRONE to Stance.STAND)) {
            assertEquals(then, after(world().also { it.soldier.stance = stance }), "$stance")
            assertEquals(then, after(world().play(Input(stance = stance), ticks = 2)), "On his way to $stance")
            val wall = CoverKind.SANDBAG_WALL to Shape.Box(28.0, 29.0, 4.0, 0.4)
            assertEquals(then, after(world(wall).also { it.soldier.stance = stance }.play(Input(aad = true))), "$stance, then in cover")
        }
    }

    @Test
    fun `Roll · the last legal roll is paid once`() {
        fun World.heavy() = also { it.soldier[Slot.LONG0] = it.newGun(Weapon.LMG, 0) }
        for ((cost, start) in listOf<Pair<Double, () -> World>>(35.0 to { world() }, 43.75 to { world().heavy() })) {
            val short = start().also { it.soldier.stamina = cost - 1e-6 }
            val before = short.fingerprint()
            assertFalse(startRoll(short, 0.0))
            assertEquals(before, short.fingerprint(), "Too little by a hair, and nothing changes")

            val world = start().also { it.soldier.stamina = cost }
            assertTrue(startRoll(world, 0.0))
            assertEquals(0.0, world.soldier.stamina)
            var refused = 0
            while (true) {
                val state = world.fingerprint()
                if (startRoll(world, PI / 2)) break
                assertEquals(state, world.fingerprint(), "The refusal $refused ticks after the first roll changes nothing")
                refused++
                world.play(Input(holdFire = true))
            }
            assertTrue(refused >= EXHAUSTED_TICKS, "$refused")
            assertTrue(world.soldier.stamina >= 0.0)

            val breathless = start().also { it.soldier.lockTicks = 1 }
            assertFalse(startRoll(breathless, 0.0), "He is still out of breath")

            // The buttons say the same as the call.
            val pressed = start().also { it.soldier.stamina = cost }
            val rolls = (0 until 40).count { tick ->
                val rolling = pressed.soldier.action is Action.Roll
                pressed.play(Input(roll = tick % 2 == 0, holdFire = true))
                !rolling && pressed.soldier.action is Action.Roll
            }
            assertEquals(1, rolls)
        }
    }

    @Test
    fun `Roll · costs 35 stamina and recovers`() {
        val roll = Input(mx = 1.0, roll = true)
        val world = world(foe = Vec2(40.0, 25.0))
        // He has been aiming, so only the roll keeps him from shooting.
        world.play(Input(holdFire = true), ticks = 30)
        world.play(roll)
        assertEquals(65.0, world.soldier.stamina, 1e-9)
        world.play(Input(), ticks = 14)
        assertEquals(65.0, world.soldier.stamina, 1e-9, "He gets no breath back while he rolls")

        val at = world.soldier.pos
        repeat(9) {
            assertFalse(startRoll(world, 0.0), "Tick $it after the roll")
            world.play(Input(my = 0.5, roll = it % 2 == 1))
            assertTrue(world.events.none { event -> event is Event.Shot || event == Event.Tired })
            assertNull(world.soldier.aim.settledOn, "He cannot even steady his gun yet")
        }
        assertTrue(world.soldier.pos.y > at.y + 0.3, "He can walk")
        assertEquals(at.x, world.soldier.pos.x)
        assertEquals(65.0 + 9 * Player.REFILL / 30, world.soldier.stamina, 1e-9)
        assertEquals(Stance.STAND, world.soldier.stance)
        assertTrue(world.copy().play(Input(roll = true)).soldier.action is Action.Roll, "Now he can roll again")
        assertTrue((1..30).any { world.play(Input()).events.any { event -> event is Event.Shot } })

        val tired = world().also { it.soldier.stamina = 34.9 }
        tired.play(roll)
        assertEquals(1, tired.events.count { it == Event.Tired })
        assertFalse(tired.soldier.action is Action.Roll)
        assertTrue(tired.soldier.stamina >= 34.9, "A refusal costs nothing")
        tired.play(roll)
        assertEquals(0, tired.events.count { it == Event.Tired }, "A held button complains once")
        assertTrue(world().also { it.soldier.stamina = 35.0 }.play(roll).soldier.action is Action.Roll)
    }
}
