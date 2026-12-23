package app.sherdil.rules

import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ClimbTest {
    private val climb = Input(climb = true, holdFire = true)
    private val rest = Input(holdFire = true)
    private val bags = CoverKind.SANDBAG_WALL to Shape.Box(26.0, 28.4, 8.0, 0.6)

    /** He stands south of the sandbags and looks north at them. */
    private fun world(vararg cover: Pair<CoverKind, Shape> = arrayOf(bags), at: Vec2 = Vec2(30.0, 29.5), zones: List<Zone> = emptyList()) = Scenario(
        id = "climb", size = Size(60.0, 60.0), soldier = at,
        cover = cover.mapIndexed { index, (kind, shape) -> ScenarioCover(kind, shape, id = 1L + index) }, zones = zones,
    ).world(seed = 7)

    private fun World.play(input: Input, ticks: Int = 1) = apply { repeat(ticks) { Rules.BASE.step(this, input) } }

    private fun assertNear(want: Vec2, got: Vec2, what: String = "") = assertTrue(distance(want, got) < 1e-9, "$what expected $want, got $got")

    private fun Double.rounded() = Math.round(this * 1e6) / 1e6

    private fun assertRefused(world: World, why: String) {
        val at = world.soldier.pos
        val stamina = world.soldier.stamina
        world.play(climb)
        assertFalse(world.soldier.action is Action.Climb, why)
        assertEquals(at, world.soldier.pos.takeIf { world.soldier.action !is Action.Roll } ?: at, why)
        assertTrue(world.soldier.stamina >= stamina, "$why, and it costs nothing")
    }

    @Test
    fun `Climb · over low cover to the other side`() {
        val world = world()
        for (tick in 1..24) {
            world.play(Input(climb = true, mx = if (tick == 1) 0.0 else 1.0, aad = true, stance = Stance.PRONE))
            assertNear(Vec2(30.0, 29.5 - 1.45 * tick / 24), world.soldier.pos, "Tick $tick")
            assertEquals(Stance.CROUCH to Guard.OPEN, world.soldier.stance to world.soldier.guard)
            assertEquals(-1.45 / 24 * 30, world.soldier.velocity.y, 1e-9)
        }
        assertNull(world.soldier.action)
        assertEquals(100.0 - 24 * CLIMB_COST / 30, world.soldier.stamina, 1e-9)
        world.play(climb, ticks = 30)
        assertNear(Vec2(30.0, 28.05), world.soldier.pos, "A held button gives one climb")
        assertEquals(Stance.STAND, world.soldier.stance)

        fun ends(world: World, press: Input = climb) = world.play(press).play(rest, ticks = 23).soldier.pos
        assertNear(Vec2(30.0, 28.05), ends(world().also { it.soldier.heading = PI }, climb.copy(my = -0.5)), "He pushes towards it")
        assertNear(Vec2(30.0, 27.45), ends(world(CoverKind.ROCK to Shape.Circle(30.0, 28.4, 0.6))), "Over a rock")
        val ducked = world().play(Input(aad = true, holdFire = true), ticks = 5)
        assertEquals(1, ducked.play(climb).events.count { it == Event.LeftCover })
        assertNear(Vec2(30.0, 28.05), ducked.play(rest, ticks = 23).soldier.pos)
        val low = world().also { it.soldier.stance = Stance.CROUCH }.play(climb).play(rest, ticks = 60)
        assertEquals(Stance.CROUCH, low.soldier.stance, "He chose to stay low")
    }

    @Test
    fun `Climb · refused without a free place on the other side`() {
        for (stick in listOf(Vec2(0.0, 1.0), Vec2(1.0, 0.0), Vec2(0.9, -0.5), Vec2(0.0, 0.5))) {
            val at = world().play(climb.copy(mx = stick.x, my = stick.y))
            assertFalse(at.soldier.action is Action.Climb, "He pushes away from it with $stick")
        }
        val high = CoverKind.STONE_WALL_HIGH to Shape.Box(26.0, 28.4, 8.0, 0.6)
        val low = CoverKind.CRATE to Shape.Box(29.5, 30.2, 1.0, 0.8)
        assertRefused(world(high, low).play(Input(aad = true, holdFire = true)), "He hides behind the high wall, not behind the crate at his back")
        assertRefused(world(CoverKind.BRICK_WALL to bags.second), "Too high")
        assertRefused(world(at = Vec2(30.0, 29.9)), "Out of reach")
        assertRefused(world(CoverKind.SANDBAG_WALL to Shape.Box(26.0, 26.9, 8.0, 2.1)), "Too wide")
        assertRefused(world(bags, CoverKind.CRATE to Shape.Box(29.5, 26.7, 1.0, 1.1)), "A crate stands where he would land")
        assertRefused(world(bags, CoverKind.HUT_WALL to Shape.Box(26.0, 28.6, 8.0, 0.2)), "A wall stands on the sandbags")
        assertRefused(world(CoverKind.SANDBAG_WALL to Shape.Box(26.0, 0.3, 8.0, 0.6), at = Vec2(30.0, 1.4)), "The map ends there")
        for (someone in listOf<(World) -> Unit>({ it.addFoe(FoeKind.BANDOOKCHI, Vec2(30.3, 28.0)) }, { it.civilians += Civilian(50, Vec2(30.3, 28.0)) })) {
            assertRefused(world().also(someone), "Somebody stands there")
        }
        val fallen = world().also { world -> world.foe(world.addFoe(FoeKind.BANDOOKCHI, Vec2(30.3, 28.0)))!!.hp = 0.0 }
        assertTrue(fallen.play(climb).soldier.action is Action.Climb)

        val tired = world().also { it.soldier.lockTicks = 9; it.soldier.stamina = 10.0 }
        assertRefused(tired, "He is out of breath")
        assertEquals(listOf<Event>(Event.Tired), tired.events)
        assertRefused(world().also { it.soldier.hp = 0.0 }, "He is dead")
        val belt = world().also {
            it.soldier[Slot.LONG0] = it.newGun(Weapon.LMG, 0)
            it.soldier.ammo.add(Calibre.MM762, 100)
        }.play(Input(reload = true, holdFire = true), ticks = 120)
        assertRefused(belt, "The belt must be finished")
        val loading = world().also { it.soldier.gun?.rounds = 3 }.play(Input(reload = true, holdFire = true), ticks = 5)
        assertTrue(loading.play(climb).events.any { it is Event.ReloadCancelled })
        assertTrue(loading.soldier.action is Action.Climb)
        assertRefused(world().also { startRoll(it, PI) }.play(rest), "He rolls")
    }

    @Test
    fun `Climb · a low ceiling keeps him on his side`() {
        fun under(ceiling: Double?, shape: Shape, ground: Double = 0.0) =
            world(bags, zones = listOf(Zone(shape, Surface.GROUND, ground, ceiling), Zone(Shape.Box(0.0, 0.0, 60.0, 60.0), Surface.GROUND, ground)))
        val landing = Shape.Box(20.0, 20.0, 20.0, 8.35)
        val over = Shape.Box(20.0, 28.4, 20.0, 0.6)
        // Crouched he is 1.2 metres high, and the sandbags lift him one metre.
        for (ground in listOf(0.0, 40.0)) {
            assertRefused(under(1.19, landing, ground), "No room to land")
            assertRefused(under(2.19, over, ground), "No room above the sandbags")
            assertRefused(under(1.0, Shape.Box(20.0, 20.0, 20.0, 7.8), ground), "His head lands in the open, but not the rest of him")
            for (free in listOf(under(1.2, landing, ground), under(2.2, over, ground), under(null, over, ground), under(0.1, Shape.Box(20.0, 20.0, 20.0, 7.6), ground))) {
                assertNear(Vec2(30.0, 28.05), free.play(climb).play(rest, ticks = 23).soldier.pos)
            }
        }
        assertRefused(under(2.19, Shape.Box(20.0, 28.6, 20.0, 0.1)), "A beam over the middle of the sandbags, and open sky where he lands")
        val low = world(zones = listOf(Zone(landing, Surface.GROUND, 0.0, 1.0)))
        val high = world(zones = listOf(Zone(landing, Surface.GROUND, 0.0)))
        assertTrue(low.fingerprint() != high.fingerprint())
        assertEquals(listOf(1.0, null, null), listOf(low.terrain.ceiling(Vec2(30.0, 25.0)), low.terrain.ceiling(Vec2(30.0, 40.0)), high.terrain.ceiling(Vec2(30.0, 25.0))))
    }

    @Test
    fun `Climb · on top he is the easiest target there is`() {
        val from = mapOf("north" to Vec2(30.0, 8.7), "south" to Vec2(30.0, 48.7), "east" to Vec2(50.0, 28.7), "west" to Vec2(10.0, 28.7))
        // A mission may say every tick which floor he is on.
        val rules = listOf(Rules.BASE, Rules.BASE.with(Stage.MOVE) { it.soldier.raised = 0.0 })
        for (rule in rules) for (kind in listOf(CoverKind.SANDBAG_WALL, CoverKind.CRATE, CoverKind.STONE_WALL_LOW)) for ((side, place) in from) {
            val world = world(kind to bags.second).also { it.addFoe(FoeKind.BANDOOKCHI, place) }
            fun chance(world: World) = hitChance(world, world.foes[0], world.soldier, Weapon.INSAS)
            var ticks = 0
            for (tick in 1..24) {
                rule.step(world, if (tick == 1) climb else rest)
                val onTop = world.soldier.pos in bags.second
                assertEquals(if (onTop) 1.0 else 0.0, world.soldier.raised, "Tick $tick")
                if (!onTop) continue
                ticks++
                val open = world().also {
                    it.removeCover(1)
                    it.addFoe(FoeKind.BANDOOKCHI, place)
                    it.soldier.pos = world.soldier.pos
                    it.soldier.stance = Stance.CROUCH
                }
                assertTrue(chance(open) > 0.2)
                assertTrue(chance(world) >= chance(open), "From the $side on $kind, tick $tick: ${chance(world)} against ${chance(open)} in the open")
                assertTrue(lineOfSight(world, world.soldier, world.foes[0]))
            }
            assertEquals(10, ticks)
        }
        // A blast low on the ground reaches him from both sides of the wall. Only the length of the wall itself can stop one.
        val high = world().play(climb).play(rest, ticks = 11)
        for (degrees in -75..75 step 15) for (metres in listOf(3.0, -3.0, 5.0, -5.0)) {
            val centre = high.soldier.pos + forward(degrees * PI / 180) * metres
            assertEquals(1.0, bulletPath(high, centre, 0.2, high.soldier.pos, high.soldier.eyes, penetration = 0).scale, "$metres m at $degrees degrees")
        }
        // The second piece of a joined wall lifts him just as well.
        val rows = listOf(bags.second, Shape.Box(26.0, 27.8, 8.0, 0.6))
        for ((side, place) in from) {
            val world = world(*rows.map { CoverKind.SANDBAG_WALL to it as Shape }.toTypedArray()).also { it.addFoe(FoeKind.BANDOOKCHI, place) }
            val hit = (1..24).filter { tick ->
                world.play(if (tick == 1) climb else rest)
                val onTop = rows.any { world.soldier.pos in it }
                if (onTop) assertTrue(hitChance(world, world.foes[0], world.soldier, Weapon.INSAS) > 0.2, "From the $side at tick $tick, at ${world.soldier.pos}")
                onTop && world.soldier.pos !in rows[0]
            }
            assertTrue(hit.size >= 5, "He is on the second piece for ${hit.size} ticks")
        }
        // A mission that puts him on another floor on the way is right.
        val roof = Rules.BASE.with(Stage.MOVE) { if (it.tick > 9) it.soldier.raised = 3.0 }
        val lifted = world()
        for (tick in 1..30) roof.step(lifted, if (tick == 1) climb else rest).also { if (tick > 12) assertEquals(3.0, lifted.soldier.raised, "Tick $tick") }
        // The piece breaks under him.
        val falls = world().play(climb).play(rest, ticks = 11)
        assertEquals(1.0, falls.soldier.raised)
        falls.removeCover(1)
        assertEquals(0.0, falls.play(rest).soldier.raised)
    }

    @Test
    fun `Climb · whatever he looks at, he climbs what is before him`() {
        for (heading in listOf(0.0, PI / 2, PI, -PI / 2)) {
            val open = world().also { it.soldier.heading = heading }
            assertNear(Vec2(30.0, 28.05), open.play(climb).play(rest, ticks = 23).soldier.pos, "Facing $heading")
        }
        // A foe behind him turns him round, in the open and behind his cover.
        for (aad in listOf(false, true)) {
            val world = world().also { it.addFoe(FoeKind.BANDOOKCHI, Vec2(30.0, 45.0)) }.play(Input(aad = aad, holdFire = true), ticks = 5).play(rest, ticks = 20)
            assertEquals(PI, abs(world.soldier.heading), 0.01)
            assertNear(Vec2(30.0, 28.05), world.play(climb).play(rest, ticks = 23).soldier.pos, "In cover: $aad")
        }
        // Behind his wall there is also a crate, nearer to him than the wall.
        val between = world(bags, CoverKind.CRATE to Shape.Box(29.5, 29.86, 1.0, 0.8))
        between.soldier.shelter = Shelter(cover = 1, heading = 0.0, Guard.DUCKED)
        assertNear(Vec2(30.0, 28.05), between.play(climb).play(rest, ticks = 23).soldier.pos, "The wall he hides behind comes first")
    }

    @Test
    fun `Climb · pieces that join are one wall`() {
        for (width in listOf(0.3, 0.6, 1.0, 2.0)) for (place in 0 until 100) {
            val row = Array(20) { CoverKind.SANDBAG_WALL to Shape.Box(30.0 - 10 * width + it * width, 28.4, width, 0.6) as Shape }
            val at = Vec2(30.0 - width + place * width / 50, 29.5)
            assertNear(Vec2(at.x, 28.05), world(*row, at = at).play(climb).play(rest, ticks = 23).soldier.pos, "Pieces of $width m, from ${at.x}")
        }

        // The same yard stands in several places, because the game looks pieces up by where they lie on the map.
        fun ends(vararg more: Pair<CoverKind, Shape>) = (0..12).map { shift ->
            val by = Vec2(shift * 0.7, shift * 0.7)
            val yard = arrayOf(bags, *more).map { (kind, shape) -> kind to (shape as Shape.Box).let { it.copy(x = it.x + by.x, y = it.y + by.y) } }
            val end = world(*yard.toTypedArray(), at = Vec2(30.0, 29.5) + by).play(climb).play(rest, ticks = 23).soldier.pos - by
            Vec2(end.x.rounded(), end.y.rounded())
        }.toSet().single()
        fun assertStays(what: String, vararg more: Pair<CoverKind, Shape>) = assertNear(Vec2(30.0, 29.5), ends(*more), what)
        fun behind(depth: Double) = CoverKind.SANDBAG_WALL to Shape.Box(26.0, 28.4 - depth, 8.0, depth) as Shape
        assertNear(Vec2(30.0, 27.45), ends(behind(0.6)), "Two rows are one thick wall")
        val rows = listOf(28.1, 27.8).map { CoverKind.CRATE to Shape.Box(26.0, it, 8.0, 0.3) as Shape }
        assertNear(Vec2(30.0, 27.45), ends(*rows.toTypedArray()), "Each row touches only the next")
        assertNear(Vec2(30.0, 26.65), ends(behind(1.4)), "Two metres in all")
        assertStays("Too thick together", behind(1.42))
        assertNear(Vec2(30.0, 27.71), ends(CoverKind.CRATE to Shape.Box(30.2, 28.0, 0.8, 0.4)), "A crate leans on it beside his landing, so he goes past that too")
        assertStays("Round the crate it is too far", CoverKind.CRATE to Shape.Box(30.2, 26.9, 0.8, 1.5))
        assertStays("A high piece blocks his shoulder", CoverKind.BRICK_WALL to Shape.Box(30.3, 28.0, 2.0, 0.4))
        assertStays("A high piece stands in the row", CoverKind.BRICK_WALL to Shape.Box(30.3, 28.4, 2.0, 0.6))
        assertStays("A crate that does not touch it is something else", CoverKind.CRATE to Shape.Box(29.5, 27.5, 1.0, 0.8))
    }

    @Test
    fun `Climb · not from one floor to another`() {
        assertRefused(world().also { it.soldier.raised = 3.0 }, "The sandbags stand below his roof")
        assertRefused(world().also { it.soldier.raised = 0.5 }, "Half below him they are no longer something to climb over")
        fun hill(from: Double, to: Double) = world(bags, zones = listOf(
            Zone(Shape.Box(0.0, 0.0, 60.0, 28.7), Surface.GROUND, to), Zone(Shape.Box(0.0, 0.0, 60.0, 60.0), Surface.GROUND, from),
        ))
        for ((from, to) in listOf(3.0 to 0.0, 0.0 to 3.0, 1.0 to 0.0, 0.0 to 1.0)) assertRefused(hill(from, to), "From $from down or up to $to")
        for ((from, to) in listOf(3.0 to 3.0, 0.6 to 0.0, 0.0 to 0.6)) {
            assertNear(Vec2(30.0, 28.05), hill(from, to).play(climb).play(rest, ticks = 23).soldier.pos, "A slope from $from to $to")
        }
    }

    @Test
    fun `Climb · the limits are exact`() {
        fun starts(world: World) = world.play(climb).soldier.action is Action.Climb
        assertTrue(starts(world(CoverKind.SANDBAG_WALL to Shape.Box(26.0, 27.0, 8.0, 2.0))))
        assertFalse(starts(world(CoverKind.SANDBAG_WALL to Shape.Box(26.0, 26.98, 8.0, 2.02))))
        for ((metres, free) in listOf(0.69 to false, 0.71 to true)) {
            assertEquals(free, starts(world().also { it.addFoe(FoeKind.BANDOOKCHI, Vec2(30.0, 28.05 - metres)) }), "Someone $metres m from the landing")
        }
        // Past a corner his way is slanted, and he still lands clear of the piece.
        for (step in 0..20) {
            val world = world(CoverKind.CRATE to Shape.Box(30.0 + step * 0.03, 28.2, 1.0, 0.8), at = Vec2(29.9, 29.4))
            if (!starts(world)) continue
            val to = (world.soldier.action as Action.Climb).way!!.to
            assertTrue(distance(to, world.cover[0].shape.nearest(to)) >= 0.35 - 1e-9, "$to at step $step")
        }
    }

    @Test
    fun `Climb · one press, one climb, and nothing else on the way`() {
        val second = CoverKind.SANDBAG_WALL to Shape.Box(26.0, 27.0, 8.0, 0.4)
        val sideways = world(bags, second).also { it.soldier.heading = 0.9 }
        val steps = (1..24).flatMap { tick ->
            sideways.play(Input(climb = true, mx = if (tick == 1) 0.0 else 1.0, holdFire = true))
            assertEquals(0.0, turn(0.0, sideways.soldier.heading), 1e-9)
            sideways.events.filterIsInstance<Event.Step>()
        }
        assertEquals(emptyList(), steps, "He takes no steps up there")
        assertNear(Vec2(30.0, 28.05), sideways.play(climb, ticks = 30).soldier.pos, "The next wall needs another press")

        val swapping = world().also { it.soldier[Slot.SIDE] = it.newGun(Weapon.PISTOL) }.play(Input(swap = Slot.SIDE, holdFire = true), ticks = 2)
        assertTrue(swapping.play(climb).soldier.action is Action.Climb)
        assertEquals(Slot.LONG0, swapping.play(rest, ticks = 40).soldier.hand, "The climb dropped the swap")

        for (tick in 1..23) {
            val rolling = world(at = Vec2(30.0, 32.0)).also { startRoll(it, 0.0) }.play(rest, ticks = tick).play(climb)
            assertFalse(rolling.soldier.action is Action.Climb, "A roll and the rest after it come first, tick $tick")
        }
        for (tick in 1..23) {
            val gone = world().play(climb).play(rest, ticks = tick - 1).also { it.removeCover(1) }
            assertNear(Vec2(30.0, 28.05), gone.play(rest, ticks = 24 - tick).soldier.pos, "He goes on when the piece breaks at $tick")
        }
    }

    @Test
    fun `Climb · he never goes through a high wall that closes on his way`() {
        for (tick in 2..23) for (south in listOf(27.7, 28.0, 28.3, 28.6, 28.9, 29.1)) {
            val panel = Shape.Box(20.0, south, 20.0, 0.1)
            val world = world().play(climb).play(rest, ticks = tick - 1)
            // It comes down clear of him, before him or behind him.
            if (panel.gap(world.soldier.pos) < 0.35) continue
            world.addCover(CoverKind.HUT_WALL, panel)
            val at = world.soldier.pos
            world.play(rest, ticks = 40)
            assertEquals(at.y > south, world.soldier.pos.y > south, "At tick $tick he is at $at, a wall closes at $south, and he ends at ${world.soldier.pos}")
        }
    }

    @Test
    fun `Climb · even the very next step is looked at`() {
        for (tick in 2..20) for (side in listOf(-1, 1)) {
            val world = world().play(climb).play(rest, ticks = tick - 1)
            // A post beside him, nearest at his next step. Before and after that he has as much room as now.
            val post = Shape.Circle(30.0 + side * 0.35, 29.5 - 1.45 * (tick + 1) / 24, 0.05)
            world.addCover(CoverKind.HUT_WALL, post)
            val room = post.gap(world.soldier.pos)
            world.play(rest)
            assertTrue(checkNotNull((world.soldier.action as Action.Climb).way).back, "At tick $tick")
            assertTrue(post.gap(world.soldier.pos) >= room - 1e-9)
        }
    }

    @Test
    fun `Climb · whatever high thing lands when, he stays on his side of it and ends clear`() {
        var stopped = 0
        for (kind in CoverKind.entries.filter { it.height == CoverHeight.LOW }) for (tick in 1..23) for (tenth in 0..36) for (thick in listOf(0.1, 0.4)) {
            val world = world(kind to bags.second).play(climb).play(rest, ticks = tick - 1)
            val panels = mutableListOf(Shape.Box(20.0, 26.9 + tenth / 10.0, 20.0, thick))
            // Half of the time a second one lands on the other side of him a little later.
            var at = world.soldier.pos
            val behind = panels[0].y > at.y && panels[0].gap(Vec2(30.0, 28.05)) >= 0.35
            world.addCover(CoverKind.HUT_WALL, panels[0])
            for (later in 1..30) {
                if (later == 4 && tenth % 2 == 0) {
                    panels += Shape.Box(20.0, if (panels[0].y > at.y) at.y - 1.1 else at.y + 1.0, 20.0, thick)
                    world.addCover(CoverKind.HUT_WALL, panels[1])
                }
                val under = panels.filter { at in it }
                world.play(rest)
                val what = "$kind, $panels after $tick ticks, then $later"
                for (panel in panels - under) assertNull(crossing(at, world.soldier.pos, panel), "$what: he goes from $at to ${world.soldier.pos}")
                at = world.soldier.pos
            }
            assertNull(world.soldier.action)
            assertEquals(0.0, world.soldier.raised)
            if (panels.size == 1) assertTrue(world.cover.all { it.shape.gap(at) >= 0.35 - 1e-9 }, "$kind, $panels after $tick ticks: he ends at $at")
            if (panels.size == 1 && behind) assertNear(Vec2(30.0, 28.05), at, "$panels closed behind him after $tick ticks, so he goes on")
            if (abs(at.x - 30.0) > 0.01 || abs(at.y - 28.05) > 0.01 && abs(at.y - 29.5) > 0.01) stopped++
        }
        assertTrue(stopped > 100, "$stopped")
    }

    @Test
    fun `Climb · shut in before and behind he ends at once, and no thin wall is jumped`() {
        // Over a wall two metres wide each step is longer than this panel is thick.
        val wide = CoverKind.SANDBAG_WALL to Shape.Box(26.0, 27.0, 8.0, 2.0)
        for (tick in 3..20) for (gap in listOf(0.001, 0.003, 0.01, 0.05)) {
            val world = world(wide).play(climb).play(rest, ticks = tick - 1)
            val at = world.soldier.pos
            val ahead = Shape.Box(20.0, at.y - gap - 0.1, 20.0, 0.1)
            world.addCover(CoverKind.HUT_WALL, ahead)
            for (step in 1..30) assertTrue(world.play(rest).soldier.pos.y > ahead.y + 0.1, "After $tick ticks a panel lands $gap m before him")
        }
        val shut = world().play(climb).play(rest, ticks = 11)
        val at = shut.soldier.pos
        for (south in listOf(at.y - 0.5, at.y + 0.4)) shut.addCover(CoverKind.HUT_WALL, Shape.Box(20.0, south, 20.0, 0.1))
        assertNull(shut.play(rest).soldier.action)

        // People stand everywhere, so he gets clear of the pieces and stays beside somebody.
        val crowd = world().play(climb).play(rest, ticks = 9)
        crowd.addCover(CoverKind.CRATE, Shape.Box(29.5, 27.4, 1.0, 0.9))
        for (x in 0..8) for (y in 0..8) crowd.civilians += Civilian(500L + 10 * x + y, Vec2(26.0 + x * 0.9, 26.0 + y * 0.9))
        crowd.addCover(CoverKind.CRATE, Shape.Box(29.6, 29.1, 0.8, 0.8))
        crowd.play(rest, ticks = 30)
        assertTrue(crowd.cover.all { it.shape.gap(crowd.soldier.pos) >= 0.35 - 1e-9 }, "${crowd.soldier.pos}")
        assertTrue(distance(crowd.soldier.pos, Vec2(30.0, 29.5)) < 1.5, "He does not leap over people to ${crowd.soldier.pos}")
    }

    @Test
    fun `Climb · when it is over he stands on the ground, even shut in`() {
        val world = world().play(climb).play(rest, ticks = 9)
        world.addCover(CoverKind.CRATE, Shape.Box(29.5, 27.4, 1.0, 0.9))
        // A crate takes the place he came from, and high walls stand round that.
        world.addCover(CoverKind.CRATE, Shape.Box(29.6, 29.1, 0.8, 0.8))
        val walls = listOf(Shape.Box(29.0, 29.0, 0.6, 2.0), Shape.Box(30.4, 29.0, 0.6, 2.0), Shape.Box(29.0, 29.9, 2.0, 0.6)).map { world.addCover(CoverKind.HUT_WALL, it) }
        world.play(rest, ticks = 40)
        assertNull(world.soldier.action)
        walls.forEach(world::removeCover)
        world.play(rest.copy(my = 1.0), ticks = 60)
        assertTrue(world.soldier.pos.y > 31.0, "He has walked away to ${world.soldier.pos}")
        assertEquals(0.0, world.soldier.raised)
    }

    @Test
    fun `Climb · turning back he does not end inside someone`() {
        for (someone in listOf<(World) -> Unit>({ it.addFoe(FoeKind.BANDOOKCHI, Vec2(30.0, 29.5)) }, { it.civilians += Civilian(50, Vec2(30.0, 29.5)) })) {
            val world = world().play(climb).play(rest, ticks = 9).also(someone)
            world.addCover(CoverKind.CRATE, Shape.Box(29.5, 27.4, 1.0, 0.9))
            world.play(rest, ticks = 40)
            val other = world.foes.firstOrNull()?.pos ?: world.civilians[0].pos
            assertTrue(distance(other, world.soldier.pos) > 0.3, "He stands in ${world.soldier.pos}, and so does somebody else")
        }
    }

    @Test
    fun `Climb · a wall on a ridge as high as a house is no low cover`() {
        val ridge = listOf(Zone(Shape.Box(20.0, 28.4, 20.0, 0.6), Surface.GROUND, 3.0), Zone(Shape.Box(0.0, 0.0, 60.0, 60.0), Surface.GROUND, 0.0))
        assertRefused(world(bags, zones = ridge), "Its top is 4 metres above his feet")
    }

    @Test
    fun `Climb · neither his shoulders nor a wall across a grid line are forgotten`() {
        val sky = Zone(Shape.Box(0.0, 0.0, 60.0, 60.0), Surface.GROUND, 0.0)
        for (west in listOf(30.3, 28.7)) assertRefused(world(bags, zones = listOf(Zone(Shape.Box(west, 20.0, 1.0, 20.0), Surface.GROUND, 0.0, 1.5), sky)), "A ceiling over his shoulder at $west")
        // The far row of the wall lies in another part of the map's grid than he does.
        for (tenth in 0 until 100) {
            val y = 25.0 + tenth / 10.0
            val rows = Array(6) { CoverKind.CRATE to Shape.Box(26.0, y - 0.3 * (it + 1), 8.0, 0.3) as Shape }
            assertNear(Vec2(30.0, y - 2.15), world(*rows, at = Vec2(30.0, y + 0.5)).play(climb).play(rest, ticks = 23).soldier.pos, "A wall at $y")
        }
    }

    @Test
    fun `Climb · without a way it ends where he stands`() {
        // Such a climb comes from a save that did not know the way.
        val open = world(at = Vec2(30.0, 40.0)).also { it.soldier.action = Action.Climb(5) }
        open.play(Input(my = -1.0, holdFire = true), ticks = 4)
        assertEquals(Action.Climb(1), open.soldier.action)
        open.play(Input(my = -1.0, holdFire = true))
        assertNull(open.soldier.action)
        assertEquals(Vec2(30.0, 40.0), open.soldier.pos)
        assertEquals(Stance.STAND, open.play(rest, ticks = 30).soldier.stance)

        val onTop = world().also {
            it.soldier.pos = Vec2(30.0, 28.6)
            it.soldier.action = Action.Climb(5)
        }.play(rest, ticks = 5)
        assertNull(onTop.soldier.action)
        assertTrue(onTop.cover[0].shape.gap(onTop.soldier.pos) >= 0.35 - 1e-9, "He gets off the sandbags to ${onTop.soldier.pos}")
    }

    @Test
    fun `Climb · out of breath on top, he still gets down`() {
        val world = world().also { it.soldier.stamina = 0.9 }.play(climb)
        val tired = (2..24).filter { Event.Tired in world.play(rest).events }
        assertEquals(listOf(5), tired, "A fifth of a point each tick")
        assertNear(Vec2(30.0, 28.05), world.soldier.pos)
        assertNull(world.soldier.action)
        assertEquals(0.0, world.soldier.stamina)
        assertEquals(EXHAUSTED_TICKS - 19, world.soldier.lockTicks)
        assertFalse(startRoll(world, 0.0), "He cannot roll")
        world.play(rest)
        assertRefused(world.also { it.soldier.heading = PI }, "Nor climb back")
        assertTrue(Event.Tired in world.events)
        assertTrue(world.play(rest, ticks = 30).also { it.soldier.heading = PI }.play(climb).soldier.action is Action.Climb, "Until he has rested")
    }

    @Test
    fun `Climb · whatever happens on the other side, he never ends inside a piece`() {
        // A crate comes down on the landing while he is on his way.
        val taken = Shape.Box(29.5, 27.4, 1.0, 0.9)
        for (tick in 1..23) {
            val world = world().play(climb).play(rest, ticks = tick - 1)
            val turnsAt = world.soldier.pos
            world.addCover(CoverKind.CRATE, taken)
            for (step in 1..tick) {
                world.play(rest)
                assertNear(turnsAt + Vec2(0.0, 1.45 * step / 24), world.soldier.pos, "Turned at $tick, step $step")
            }
            assertNear(Vec2(30.0, 29.5), world.soldier.pos)
            assertNull(world.soldier.action, "He is back where he began after as many ticks")
        }
        // His own side is taken as well.
        val both = world().play(climb).play(rest, ticks = 9)
        both.addCover(CoverKind.CRATE, taken)
        both.addCover(CoverKind.CRATE, Shape.Box(29.6, 29.1, 0.8, 0.8))
        both.play(rest, ticks = 10)
        assertNull(both.soldier.action)
        assertTrue(both.cover.all { distance(both.soldier.pos, it.shape.nearest(both.soldier.pos)) >= 0.35 - 1e-9 }, "${both.soldier.pos}")
        assertTrue(both.soldier.pos.y > 29.0)

        val copied = world().play(climb).play(rest, ticks = 9)
        assertEquals(copied.copy().play(rest, ticks = 30).fingerprint(), copied.play(rest, ticks = 30).fingerprint())
        val way = (world().play(climb).soldier.action as Action.Climb).way!!
        val ways = listOf(way, way.copy(piece = 5), way.copy(from = way.to), way.copy(to = way.from), way.copy(then = Stance.CROUCH), way.copy(back = true))
        assertEquals(6, ways.map { each -> world().also { it.soldier.action = Action.Climb(5, each) }.fingerprint() }.toSet().size)
    }

    @Test
    fun `Climb · shut in on a long wall he does not leap to its end`() {
        val world = world(CoverKind.SANDBAG_WALL to Shape.Box(20.0, 28.4, 20.0, 0.6)).play(climb).play(rest, ticks = 11)
        val at = world.soldier.pos
        world.civilians += Civilian(500, Vec2(35.0, at.y))
        for (south in listOf(at.y - 0.6, at.y + 0.5)) world.addCover(CoverKind.HUT_WALL, Shape.Box(10.0, south, 40.0, 0.1))
        world.play(rest)
        assertNull(world.soldier.action)
        assertTrue(distance(at, world.soldier.pos) < 3.0, "In one tick he gets from $at to ${world.soldier.pos}, past somebody")

        // The end of a shorter wall is near enough up to 2.7 metres.
        for ((east, there) in listOf(32.3 to 32.65, 32.45 to 30.0)) {
            val short = world(CoverKind.SANDBAG_WALL to Shape.Box(20.0, 28.4, east - 20.0, 0.6)).play(climb).play(rest, ticks = 11)
            for (south in listOf(at.y - 0.6, at.y + 0.5)) short.addCover(CoverKind.HUT_WALL, Shape.Box(10.0, south, 40.0, 0.1))
            assertEquals(there, short.play(rest, ticks = 5).soldier.pos.x, 0.051, "The wall ends at $east")
        }
    }

    @Test
    fun `Climb · however thin a panel beside him is, he does not end behind it`() {
        for (thick in listOf(0.01, 0.03, 0.045)) for (side in listOf(-1, 1)) {
            val world = world().play(climb).play(rest, ticks = 11)
            val at = world.soldier.pos
            val panel = Shape.Box(20.0, if (side > 0) at.y + 0.002 else at.y - 0.002 - thick, 20.0, thick)
            world.addCover(CoverKind.HUT_WALL, panel)
            world.addCover(CoverKind.HUT_WALL, Shape.Box(20.0, if (side > 0) at.y - 0.45 else at.y + 0.35, 20.0, 0.1))
            world.play(rest, ticks = 40)
            assertEquals(at.y > panel.y, world.soldier.pos.y > panel.y, "$thick m thick at ${panel.y}: he goes from $at to ${world.soldier.pos}")
        }
    }

    @Test
    fun `Climb · a mission floor as high as the wall stays his floor`() {
        val floor = Rules.BASE.with(Stage.MOVE) { if (it.tick > 9) it.soldier.raised = 1.0 }
        val world = world()
        for (tick in 1..30) floor.step(world, if (tick == 1) climb else rest).also { if (tick > 11) assertEquals(1.0, world.soldier.raised, "Tick $tick") }
        // Set once and never again, it stays as well.
        for (tick in listOf(3, 11, 20, 24)) {
            val once = Rules.BASE.with(Stage.MOVE) { if (it.tick == tick.toLong()) it.soldier.raised = 3.0 }
            val man = world()
            for (later in 0..30) {
                once.step(man, if (later == 0) climb else rest)
                if (later > tick) assertEquals(3.0, man.soldier.raised, "Set at $tick, then $later")
            }
        }
    }

    @Test
    fun `Climb · what lands right on him, how far he steps aside and where he looks`() {
        // It lands on him while the far side stays free, so he goes on.
        val under = world().play(climb).play(rest, ticks = 11)
        under.addCover(CoverKind.HUT_WALL, Shape.Box(29.0, under.soldier.pos.y - 0.1, 2.0, 0.2))
        assertNear(Vec2(30.0, 28.05), under.play(rest, ticks = 13).soldier.pos)

        // Only what is low lifts him.
        val inside = world().play(climb).play(rest, ticks = 2)
        inside.addCover(CoverKind.HUT_WALL, Shape.Box(29.0, inside.soldier.pos.y - 0.1, 2.0, 0.2))
        assertEquals(0.0, inside.play(rest).soldier.raised)

        // Turned back, he looks where he goes.
        val back = world().play(climb).play(rest, ticks = 11)
        back.addCover(CoverKind.CRATE, Shape.Box(29.5, 27.4, 1.0, 0.9))
        assertEquals(PI, abs(turn(0.0, back.play(rest).soldier.heading)), 1e-9)

        // People stand to both sides of his start for this far, and a high wall behind it.
        for ((reach, aside) in listOf(0.6 to true, 1.0 to false)) {
            val world = world().play(climb).play(rest, ticks = 9)
            world.addCover(CoverKind.CRATE, Shape.Box(29.5, 27.4, 1.0, 0.9))
            world.addCover(CoverKind.HUT_WALL, Shape.Box(20.0, 29.86, 20.0, 0.4))
            for (x in listOf(-reach, 0.0, reach)) world.civilians += Civilian(500 + (10 * x).toLong(), Vec2(30.0 + x, 29.5))
            world.play(rest, ticks = 40)
            assertEquals(if (aside) 1.3 else 0.0, abs(world.soldier.pos.x - 30.0), 0.051, "People up to $reach m aside: ${world.soldier.pos}")
        }
    }
}
