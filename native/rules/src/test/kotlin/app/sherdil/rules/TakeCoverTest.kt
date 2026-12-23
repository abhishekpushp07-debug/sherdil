package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TakeCoverTest {
    private fun world(at: Vec2, vararg cover: Pair<CoverKind, Shape>, foe: Vec2? = null) = Scenario(
        id = "cover", size = Size(60.0, 60.0), soldier = at,
        cover = cover.mapIndexed { index, (kind, shape) -> ScenarioCover(kind, shape, id = 1L + index) },
        foes = listOfNotNull(foe).map { ScenarioFoe(9, FoeKind.BANDOOKCHI, it) },
    ).world(seed = 7)

    private fun World.play(input: Input, ticks: Int = 1) = apply { repeat(ticks) { Rules.BASE.step(this, input) } }

    @Test
    fun `Cover · soldier has open, ducked and peeking states`() {
        val world = world(Vec2(30.0, 30.0))
        val neutral = Input()
        for (button in listOf(neutral.aad, neutral.blind, neutral.roll, neutral.climb)) assertFalse(button)
        assertEquals(Guard.OPEN, world.play(neutral).soldier.guard)

        for (guard in listOf(Guard.DUCKED, Guard.PEEKING)) {
            world.soldier.shelter = Shelter(cover = 1, heading = 0.0, guard)
            assertEquals(guard, world.soldier.guard)
            assertEquals(guard, world.copy().soldier.guard)
        }
        val prints = Guard.entries.map { guard ->
            world.soldier.shelter = if (guard == Guard.OPEN) null else Shelter(cover = 1, heading = 0.0, guard)
            world.fingerprint()
        }
        assertEquals(3, prints.toSet().size)
        for (pressed in listOf(Input(aad = true), Input(blind = true), Input(roll = true), Input(climb = true))) {
            assertNotEquals(world().fingerprintAfter(neutral), world().fingerprintAfter(pressed), "$pressed is missing from the fingerprint")
        }
    }

    @Test
    fun `Cover · everything about his cover is in the fingerprint`() {
        val shelter = Shelter(cover = 1, heading = 0.0, Guard.DUCKED)
        val changed = listOf(
            shelter, shelter.copy(cover = 2), shelter.copy(heading = 1.0), shelter.copy(guard = Guard.PEEKING), shelter.copy(ticks = 1),
            shelter.copy(mark = 9), shelter.copy(before = Stance.CROUCH), shelter.copy(side = 1), shelter.copy(lean = Vec2(0.1, 0.0)),
            shelter.copy(waits = true),
        )
        val fields = Shelter::class.java.declaredFields.count { !java.lang.reflect.Modifier.isStatic(it.modifiers) }
        assertEquals(1 + fields, changed.size, "A new field needs an example here")
        val world = world()
        assertEquals(changed.size, changed.map { world.soldier.shelter = it; world.fingerprint() }.toSet().size)
    }

    @Test
    fun `Cover · nearest piece within 0,8 metres`() {
        val at = Vec2(9.2, 9.2)
        fun wall(gap: Double) = CoverKind.SANDBAG_WALL to Shape.Box(at.x - 2.0, at.y + gap, 4.0, 0.5)
        fun reach(vararg cover: Pair<CoverKind, Shape>) = coverInReach(world(Vec2(30.0, 30.0), *cover), at)

        val south = assertNotNull(reach(wall(0.7)))
        assertEquals(1L to Vec2(0.0, 1.0), south.piece.id to south.front)
        assertNotNull(reach(CoverKind.SANDBAG_WALL to Shape.Box(7.2, 10.0, 4.0, 0.5)), "The edge itself counts")
        assertNull(reach(wall(0.801)))
        assertNull(reach(wall(0.9)))
        assertNull(reach())
        assertNull(reach(CoverKind.SANDBAG_WALL to Shape.Box(at.x + 0.6, at.y + 0.6, 1.0, 1.0)), "A corner is measured straight, not along the axes")

        val boulder = CoverKind.BOULDER to Shape.Circle(at.x - 2.5, at.y, 2.0)
        assertEquals(2, reach(wall(0.7), boulder)?.piece?.id, "The nearer one wins")
        assertEquals(Vec2(-1.0, 0.0), reach(boulder)?.front)
        val west = CoverKind.CRATE to Shape.Box(at.x - 1.7, at.y - 0.5, 1.0, 1.0)
        val east = CoverKind.CRATE to Shape.Box(at.x + 0.7, at.y - 0.5, 1.0, 1.0)
        assertEquals(listOf(1L, 1L), listOf(reach(west, east)?.piece?.id, reach(east, west)?.piece?.id))
        val swapped = Scenario(
            id = "tie", size = Size(60.0, 60.0), soldier = Vec2(9.5, 9.5),
            cover = listOf(2L to 8.0, 1L to 10.0).map { (id, x) -> ScenarioCover(CoverKind.CRATE, Shape.Box(x, 9.0, 1.0, 1.0), id) },
        ).world(seed = 7)
        assertEquals(1, coverInReach(swapped, swapped.soldier.pos)?.piece?.id, "The lowest id wins a tie, wherever it is in the list")
        val middle = assertNotNull(reach(CoverKind.CRATE to Shape.Box(at.x - 0.5, at.y - 0.5, 1.0, 1.0)))
        assertEquals(1.0, middle.front.length, 1e-9, "Even the exact middle has a front")
        val inside = assertNotNull(reach(CoverKind.CRATE to Shape.Box(at.x - 0.1, at.y - 0.5, 1.0, 1.0)))
        assertEquals(1.0, inside.front.x, 1e-9, "From inside, the front is towards the middle")
    }

    @Test
    fun `Cover · holding aad ducks the soldier`() {
        val beside = world(sandbags(10.0), Vec2(29.0, 29.0))
        beside.soldier.heading = 2.0
        beside.soldier.change = StanceChange(Stance.PRONE, 9)
        beside.play(Input(aad = true, stance = Stance.STAND))
        with(beside.soldier) {
            assertEquals(Guard.DUCKED to 1L, guard to shelter?.cover)
            assertEquals(Stance.CROUCH to null, stance to change)
            assertEquals(0.0, heading, "He faces the wall")
        }
        assertEquals(1, beside.events.count { it == Event.Ducked })
        repeat(30) {
            beside.play(Input(aad = true, stance = Stance.PRONE))
            assertEquals(Guard.DUCKED to Stance.CROUCH, beside.soldier.guard to beside.soldier.stance, "Cover decides his stance")
            assertNull(beside.soldier.change)
            assertEquals(emptyList(), beside.events)
        }

        val far = world(sandbags(10.0), Vec2(29.0, 31.0)).play(Input(aad = true), ticks = 5)
        assertEquals(Guard.OPEN to Stance.STAND, far.soldier.guard to far.soldier.stance)
        far.play(Input(aad = true, my = -1.0), ticks = 20)
        assertEquals(Guard.DUCKED, far.soldier.guard, "He may hold the button on the way to the wall")
        assertEquals(Guard.OPEN, world(sandbags(10.0), Vec2(29.0, 29.0)).play(Input(), ticks = 5).soldier.guard)
    }

    @Test
    fun `Cover · front arc is 120 degrees`() {
        fun around(at: Vec2, degrees: Double, front: Double = 0.0) = at + forward(Math.toRadians(front + degrees)) * 20.0
        fun answers(world: World, body: Body, front: Double) = listOf(0.0, 59.0, 60.0, 61.0, 180.0, -59.0, -60.0, -61.0)
            .map { insideArc(world, body, around(body.pos, it, front)) }
        val wanted = listOf(true, true, true, false, false, true, true, false)

        for ((front, at, wall) in listOf(
            Triple(0.0, Vec2(30.0, 29.0), Shape.Box(28.0, 28.0, 4.0, 0.4)),
            Triple(90.0, Vec2(30.0, 29.0), Shape.Box(30.6, 27.0, 0.4, 4.0)),
            // Here the arc runs across the place where headings jump from 180 to -180 degrees.
            Triple(180.0, Vec2(30.0, 29.0), Shape.Box(28.0, 29.6, 4.0, 0.4)),
        )) {
            val world = world(at, CoverKind.SANDBAG_WALL to wall, foe = at)
            assertFalse(insideArc(world, world.soldier, around(at, 0.0, front)), "Nobody is safe before he ducks")
            world.play(Input(aad = true))
            assertEquals(wanted, answers(world, world.soldier, front), "Front $front")
            world.soldier.heading += 2.0
            assertEquals(wanted, answers(world, world.soldier, front), "Looking elsewhere changes nothing")
            assertFalse(insideArc(world, world.soldier, at))

            val foe = world.foes[0]
            foe.heading = 2.0
            assertEquals(wanted, answers(world, foe, front), "A foe uses the cover beside him")
            foe.posture = Posture.SHIELD
            assertEquals(wanted, answers(world, foe, Math.toDegrees(2.0)), "A shield protects where he holds it")
        }
        val open = world(Vec2(30.0, 30.0), foe = Vec2(20.0, 20.0))
        assertFalse(insideArc(open, open.foes[0], Vec2(20.0, 10.0)))
    }

    @Test
    fun `Cover · hard cover from the front gives zero`() {
        // He is just past the end of the piece, so the straight line to the foe misses it.
        val end = Shape.Box(28.0, 28.0, 2.0, 0.4)
        val at = Vec2(30.3, 29.0)
        val foe = Vec2(36.0, 10.0)
        for (kind in CoverKind.entries) {
            val world = world(at, kind to end, foe = foe)
            val standing = world.chanceOnSoldier()
            assertTrue(standing > 0.02, "$kind leaves a clear line")
            world.play(Input(aad = true, holdFire = true))
            val chance = world.chanceOnSoldier()
            if (kind.material in setOf(CoverMaterial.SANDBAG, CoverMaterial.STONE, CoverMaterial.EARTH, CoverMaterial.STEEL)) {
                assertEquals(0.0, chance, "$kind")
                repeat(100) { shootAt(world, world.foes[0], Weapon.INSAS, world.soldier, chance) }
                assertEquals(100, world.events.count { it is Event.Miss }, "$kind")
                assertEquals(Player.HP, world.soldier.hp)
            } else assertTrue(chance > 0.02, "Only the sight line counts behind $kind")
        }
    }

    @Test
    fun `Cover · low cover does not hide him from high ground`() {
        fun ducked(ground: Double, vararg more: ScenarioCover, guard: Guard = Guard.DUCKED) = Scenario(
            id = "ledge", size = Size(60.0, 60.0), soldier = Vec2(30.0, 29.0),
            cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(28.0, 28.0, 4.0, 0.4), id = 1)) + more,
            foes = listOf(ScenarioFoe(9, FoeKind.BANDOOKCHI, Vec2(30.0, 22.0))),
            zones = listOf(Zone(Shape.Box(20.0, 10.0, 20.0, 14.0), Surface.GROUND, ground)),
        ).world(seed = 7).play(Input(aad = true, holdFire = true)).also { it.soldier.shelter = it.soldier.shelter?.copy(guard = guard) }

        assertEquals(0.0, ducked(2.9).chanceOnSoldier())
        val high = ducked(3.0)
        val open = high.copy().also { it.soldier.shelter = null }
        assertEquals(Stance.CROUCH, open.soldier.stance)
        assertTrue(high.chanceOnSoldier() > 0.2)
        assertEquals(open.chanceOnSoldier(), high.chanceOnSoldier(), "As a man who crouches in the open")
        assertEquals(open.chanceOnSoldier() / 2, ducked(3.0, guard = Guard.PEEKING).chanceOnSoldier(), 1e-12, "Up, he keeps his half")
        assertEquals(0.0, ducked(3.0, ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(28.0, 23.0, 4.0, 0.4), id = 2)).chanceOnSoldier(), "No clear line")
    }

    @Test
    fun `Cover · a foe on his own side of the wall can hit him`() {
        // The wall ends at y = 28.4. The foe leans on it from the south too, so nothing stands between them.
        val world = world(sandbags(4.0), Vec2(30.0, 29.2), foe = Vec2(30.7, 28.75)).play(Input(aad = true, holdFire = true))
        assertEquals(Guard.DUCKED, world.soldier.guard)
        assertTrue(insideArc(world, world.soldier, world.foes[0].pos))
        val chance = world.chanceOnSoldier()
        assertTrue(chance > 0.02)
        assertEquals(chance, world.play(Input(holdFire = true), ticks = 10).chanceOnSoldier(), 1e-12, "Rising is no safer either")
    }

    @Test
    fun `Cover · outside the arc hits normally`() {
        for (degrees in listOf(61.0, 90.0, 180.0, -90.0)) {
            val at = Vec2(30.0, 29.0)
            val world = world(sandbags(1.0), at, foe = at + forward(Math.toRadians(degrees)) * 20.0)
            world.soldier.stance = Stance.CROUCH
            val open = world.chanceOnSoldier()
            assertTrue(open > 0.02, "$degrees degrees")
            world.play(Input(aad = true, holdFire = true))
            assertEquals(Guard.DUCKED, world.soldier.guard)
            assertEquals(open, world.chanceOnSoldier(), "$degrees degrees")
            world.soldier.heading = Math.toRadians(degrees)
            assertEquals(open, world.chanceOnSoldier(), "Turning to the flanker does not turn the wall")
        }
        val sheet = Shape.Box(33.0, 28.5, 0.5, 1.0)
        val screened = world(Vec2(29.0, 29.0), sandbags(4.0), CoverKind.TIN_SHEET to sheet, foe = Vec2(49.0, 29.0)).play(Input(aad = true))
        assertEquals(0.0, screened.chanceOnSoldier(), "Another piece can still block the flanker")
    }

    @Test
    fun `Cover · peeking past high cover clears the side`() {
        val duck = Input(aad = true, holdFire = true)
        val peek = Input(holdFire = true)
        val post = Shape.Box(28.0, 28.0, 2.0, 0.4)
        for (kind in listOf(CoverKind.STONE_WALL_HIGH, CoverKind.BRICK_WALL)) for ((x, side) in listOf(29.7 to 0.6, 28.3 to -0.6)) {
            val at = Vec2(x, 29.0)
            val world = world(at, kind to post, foe = Vec2(x, 10.0)).play(duck, ticks = 10)
            assertEquals(emptyList(), world.visible)
            world.play(peek, ticks = 10)
            assertEquals(Guard.PEEKING to Stance.STAND, world.soldier.guard to world.soldier.stance)
            assertEquals(side, world.soldier.pos.x - x, 1e-9, "$kind")
            assertEquals(listOf(9L), world.visible)
            world.play(duck, ticks = 10)
            assertEquals(Guard.DUCKED, world.soldier.guard)
            assertEquals(0.0, distance(at, world.soldier.pos), 1e-9, "He comes back")
            assertEquals(emptyList(), world.visible)
        }

        fun World.stepped(): Double {
            val from = soldier.pos
            play(duck, ticks = 10).play(peek, ticks = 10)
            return soldier.pos.x - from.x
        }
        val ahead = Vec2(29.7, 10.0)
        assertEquals(0.0, world(ahead.copy(y = 29.0), CoverKind.STONE_WALL_LOW to post, foe = ahead).stepped(), "He looks over low cover")
        assertEquals(0.0, world(Vec2(29.0, 29.0), CoverKind.BRICK_WALL to Shape.Box(20.0, 28.0, 18.0, 0.4), foe = ahead).stepped(), "Neither side is clear")
        assertEquals(0.0, world(Vec2(29.7, 29.0), CoverKind.BRICK_WALL to post, foe = Vec2(40.0, 25.0)).stepped(), "He sees well from here")
        val shut = world(Vec2(29.7, 29.0), CoverKind.BRICK_WALL to post, CoverKind.BRICK_WALL to Shape.Box(30.1, 28.0, 0.4, 4.0), foe = ahead)
        assertEquals(0.0, shut.stepped(), 1e-9, "Another wall stands there")

        val shutOut = world(Vec2(29.7, 29.0), CoverKind.BRICK_WALL to post, foe = ahead)
        shutOut.stepped()
        shutOut.addCover(CoverKind.CRATE, Shape.Box(28.9, 28.6, 1.0, 1.0))
        shutOut.play(duck, ticks = 10)
        assertTrue(shutOut.soldier.pos.x >= 30.25 - 1e-9, "The way back is shut")
        assertEquals(Vec2(0.0, 0.0), shutOut.soldier.shelter?.lean, "His place is where he stands now")
    }

    @Test
    fun `Cover · peeking looks for the last target first`() {
        val world = world(Vec2(30.0, 29.0), CoverKind.BRICK_WALL to Shape.Box(29.5, 28.0, 1.0, 0.4), foe = Vec2(24.0, 10.0))
        val nearer = world.addFoe(FoeKind.BANDOOKCHI, Vec2(36.0, 14.0))
        world.soldier.aim.target = 9
        world.play(Input(aad = true, holdFire = true), ticks = 5).play(Input(holdFire = true), ticks = 10)
        assertEquals(listOf(9L), world.visible)
        world.play(Input(aad = true, holdFire = true), ticks = 10)
        world.foes[0].surrendered = true
        world.play(Input(holdFire = true), ticks = 10)
        assertEquals(listOf(nearer), world.visible, "A man who gave up is no target")
    }

    @Test
    fun `Cover · a foe he cannot see from anywhere does not keep him down`() {
        val post = CoverKind.BRICK_WALL to Shape.Box(29.5, 28.0, 1.0, 0.4)
        val hut = CoverKind.HUT_WALL to Shape.Box(29.0, 21.0, 2.0, 0.4)
        fun up(world: World, andThen: (World) -> Unit = {}) =
            world.play(Input(aad = true, holdFire = true), ticks = 5).also(andThen).play(Input(holdFire = true), ticks = 10)

        val hidden = world(Vec2(30.0, 29.0), post, hut, foe = Vec2(30.0, 20.0))
        val farther = hidden.addFoe(FoeKind.BANDOOKCHI, Vec2(24.0, 10.0))
        assertEquals(listOf(farther), up(hidden).visible)
        assertEquals(29.4, hidden.soldier.pos.x, 1e-9)

        // The nearer foe shows only from the right, but he already sees the farther one.
        fun near() = world(Vec2(30.0, 29.0), post, foe = Vec2(33.0, 18.0))
        val second: (World) -> Unit = { it.addFoe(FoeKind.BANDOOKCHI, Vec2(45.0, 27.0)) }
        assertEquals(30.0, up(near(), second).soldier.pos.x, "One foe in view is enough")
        val fighting = near().also { it.soldier.aim.target = 9 }
        assertEquals(30.6, up(fighting, second).soldier.pos.x, 1e-9, "The foe he fought is worth a step")

        // Both show only from a side, and the nearer one decides which.
        val pair = world(Vec2(30.0, 29.0), post, foe = Vec2(36.0, 14.0)).also { it.addFoe(FoeKind.BANDOOKCHI, Vec2(24.0, 18.0)) }
        assertEquals(29.4, up(pair).soldier.pos.x, 1e-9)
    }

    @Test
    fun `Cover · he follows a foe who crosses, and does not dither between two`() {
        val duck = Input(aad = true, holdFire = true)
        val peek = Input(holdFire = true)
        val post = CoverKind.BRICK_WALL to Shape.Box(29.5, 28.0, 1.0, 0.4)
        val world = world(Vec2(30.0, 29.0), post, foe = Vec2(36.0, 14.0)).play(duck).play(peek, ticks = 10)
        assertEquals(30.6, world.soldier.pos.x, 1e-9)
        world.foes[0].pos = Vec2(24.0, 14.0)
        world.play(peek, ticks = 15)
        assertEquals(29.4 to listOf(9L), world.soldier.pos.x.rounded() to world.visible)
        world.foes[0].pos = Vec2(36.0, 24.0)
        world.play(peek, ticks = 15)
        assertEquals(30.0 to listOf(9L), world.soldier.pos.x.rounded() to world.visible, "Home comes before the other side")
        world.foes[0].pos = Vec2(24.0, 14.0)
        world.play(peek, ticks = 15)
        world.foes[0].pos = Vec2(30.0, 14.0)
        world.addCover(CoverKind.HUT_WALL, Shape.Box(20.0, 20.0, 20.0, 0.4))
        world.play(peek, ticks = 15)
        assertEquals(29.4, world.soldier.pos.x, 1e-9, "He waits where he last saw someone")

        val two = world(Vec2(30.0, 29.0), post, foe = Vec2(36.0, 14.0)).also { it.addFoe(FoeKind.BANDOOKCHI, Vec2(24.0, 14.5)) }
        two.play(duck).play(peek, ticks = 10)
        val place = two.soldier.pos
        repeat(60) {
            // Now one is nearer, now the other.
            two.foes[0].pos = Vec2(36.0, if (it % 2 == 0) 13.0 else 16.0)
            assertEquals(place, two.play(peek).soldier.pos)
        }
    }

    private fun Double.rounded() = Math.round(this * 1e6) / 1e6

    @Test
    fun `Cover · he picks the side that serves him best`() {
        val duck = Input(aad = true, holdFire = true)
        val peek = Input(holdFire = true)
        val post = CoverKind.BRICK_WALL to Shape.Box(29.5, 28.0, 1.0, 0.4)
        for ((left, right) in listOf(14.5 to 14.0, 14.0 to 14.5)) {
            // The higher y is nearer, and the nearer one comes first in the list.
            val places = listOf(Vec2(24.0, left), Vec2(36.0, right)).sortedByDescending { it.y }
            val world = world(Vec2(30.0, 29.0), post, foe = places[0]).also { it.addFoe(FoeKind.BANDOOKCHI, places[1]) }
            world.play(duck).play(peek, ticks = 10)
            assertEquals(if (left > right) 29.4 else 30.6, world.soldier.pos.x, 1e-9)
        }

        // He taps the button while he is out to the right. The foe on the left is nearer to his place, though not to where he is.
        val tapped = world(Vec2(30.0, 29.0), post, foe = Vec2(24.0, 14.1)).also { it.addFoe(FoeKind.BANDOOKCHI, Vec2(36.0, 14.0)) }
        tapped.play(duck)
        tapped.soldier.pos = Vec2(30.4, 29.0)
        tapped.soldier.shelter = tapped.soldier.shelter?.copy(lean = Vec2(0.4, 0.0))
        tapped.play(peek, ticks = 15)
        assertEquals(29.4, tapped.soldier.pos.x, 1e-9)

        val narrow = CoverKind.BRICK_WALL to Shape.Box(29.6, 28.0, 0.8, 0.4)
        val beside = CoverKind.BRICK_WALL to Shape.Box(30.65, 28.6, 0.4, 3.0)
        val hemmed = world(Vec2(30.0, 29.0), narrow, beside, foe = Vec2(30.0, 10.0)).play(duck).play(peek, ticks = 10)
        assertEquals(29.4 to listOf(9L), hemmed.soldier.pos.x.rounded() to hemmed.visible, "The right side is walled up")

        // Low cover hides nobody from a standing man, so he stays even when a hut hides the foe from here.
        val low = CoverKind.SANDBAG_WALL to Shape.Box(28.0, 28.0, 4.0, 0.4)
        val hut = CoverKind.HUT_WALL to Shape.Box(29.0, 24.0, 1.2, 0.4)
        val over = world(Vec2(30.0, 29.0), low, hut, foe = Vec2(30.0, 10.0)).play(duck).play(peek, ticks = 10)
        assertEquals(emptyList<Long>() to 30.0, over.visible to over.soldier.pos.x)
    }

    @Test
    fun `Cover · releasing aad peeks`() {
        val duck = Input(aad = true, holdFire = true)
        val peek = Input(holdFire = true)
        val low = world(sandbags(4.0), Vec2(30.0, 29.0), foe = Vec2(30.0, 10.0)).play(duck)
        fun guards(input: Input, ticks: Int) = List(ticks) { low.play(input).soldier.guard }
        val seen = mutableListOf<Event>()

        repeat(5) {
            assertEquals(Guard.DUCKED to 0.0, low.play(peek).soldier.guard to low.chanceOnSoldier(), "Tick ${it + 1}")
            seen += low.events
        }
        assertEquals(emptyList(), seen)
        assertEquals(Guard.PEEKING to Stance.STAND, low.play(peek).soldier.guard to low.soldier.stance)
        assertEquals(listOf<Event>(Event.Peeked), low.events)
        assertTrue(low.chanceOnSoldier() > 0.0)
        assertEquals(List(9) { Guard.PEEKING }, guards(peek, 9))

        assertEquals(List(4) { Guard.PEEKING } + Guard.DUCKED, guards(duck, 5))
        assertEquals(listOf<Event>(Event.Ducked), low.events)

        // A tap starts the wait again, in both directions.
        assertEquals(List(5) { Guard.DUCKED }, guards(peek, 5))
        guards(duck, 1)
        assertEquals(List(5) { Guard.DUCKED } + Guard.PEEKING, guards(peek, 6))
        guards(duck, 4)
        guards(peek, 1)
        assertEquals(List(4) { Guard.PEEKING } + Guard.DUCKED, guards(duck, 5))

        // Past high cover he moves out and back evenly over the same ticks.
        val high = world(Vec2(29.7, 29.0), CoverKind.BRICK_WALL to Shape.Box(28.0, 28.0, 2.0, 0.4), foe = Vec2(29.7, 10.0)).play(duck)
        fun places(input: Input, ticks: Int) = List(ticks) { high.play(input).soldier.pos.x - 29.7 }
        fun assertNear(want: List<Double>, got: List<Double>) = want.zip(got).forEach { (a, b) -> assertEquals(a, b, 1e-9, "$got") }
        assertNear(listOf(0.1, 0.2, 0.3, 0.4, 0.5, 0.6, 0.6), places(peek, 7))
        assertNear(listOf(0.48, 0.36, 0.24, 0.12, 0.0, 0.0), places(duck, 6))
        assertNear(listOf(0.1, 0.2), places(peek, 2))
        assertEquals(3.0, high.soldier.velocity.x, 1e-9)
        assertNear(listOf(0.08, 0.0), places(duck, 2))
    }

    @Test
    fun `Cover · ducked holds fire, peek shoots`() {
        val world = world(sandbags(4.0), Vec2(30.0, 29.0), foe = Vec2(30.0, 3.0))
        fun shots(input: Input, ticks: Int) = (1..ticks).sumOf { world.play(input).events.count { it is Event.Shot } }

        assertEquals(0, shots(Input(aad = true), 60))
        assertEquals(listOf(9L), world.visible, "He could see to shoot")
        assertEquals(0, shots(Input(), 6 + settleTicks(Weapon.INSAS) - 2), "He steadies himself only once he is up")
        assertTrue(shots(Input(), 30) > 0)

        world.foes[0].hp = 100.0
        world.play(Input(aad = true), ticks = 5)
        assertEquals(Guard.DUCKED, world.soldier.guard)
        assertNull(world.soldier.aim.settledOn, "Ducking spoils his aim")
        assertEquals(0, shots(Input(aad = true), 60))
    }

    @Test
    fun `Cover · on his way down he starts no shot`() {
        val duck = Input(aad = true)
        fun World.shots(input: Input) = play(input).events.count { it is Event.Shot && it.who == soldier.id }
        fun up(kind: CoverKind, weapon: Weapon): World {
            val world = world(Vec2(29.7, 29.0), kind to Shape.Box(28.0, 28.0, 2.0, 0.4), foe = Vec2(29.7, 10.0))
            val slot = if (weapon == Weapon.PISTOL) Slot.SIDE else Slot.LONG0
            world.soldier[slot] = world.newGun(weapon, rounds = 1000)
            world.soldier.hand = slot
            world.foes[0].hp = 1e9
            world.play(duck)
            while (world.shots(Input()) == 0) assertTrue(world.tick < 60, "He never fires")
            return world
        }
        for (kind in listOf(CoverKind.SANDBAG_WALL, CoverKind.STONE_WALL_HIGH)) for (weapon in listOf(Weapon.AK, Weapon.INSAS, Weapon.LMG, Weapon.PISTOL)) {
            repeat(20) { burst ->
                val about = "$kind, ${weapon.id}, $burst ticks into a burst"
                val world = up(kind, weapon).play(Input(), ticks = burst)
                val blind = world.copy()
                val heading = world.soldier.heading
                for (tick in 1..DUCK_TICKS) {
                    assertEquals(0, world.shots(duck), "$about, tick $tick of going down")
                    val down = tick == DUCK_TICKS
                    assertEquals(if (down) Guard.DUCKED else Guard.PEEKING, world.soldier.guard, about)
                    if (!down) assertEquals(heading, world.soldier.heading, 1e-9, about)
                    val rounds = blind.shots(Input(aad = true, blind = true))
                    if (!down) assertEquals(0, rounds, "$about, tick $tick with the blind button")
                }
                assertTrue((1..30).sumOf { blind.shots(Input(aad = true, blind = true)) } > 0, "$about: blind once he is down")
                for (tick in 1 until PEEK_TICKS) assertEquals(0, world.shots(Input()), "$about, tick $tick of rising")
            }
        }
        // Letting go in time: he settles again from the start and then fires.
        for (held in 1 until DUCK_TICKS) {
            val world = up(CoverKind.SANDBAG_WALL, Weapon.AK)
            repeat(held) { assertEquals(0, world.shots(duck)) }
            assertNull(world.soldier.aim.settledOn)
            repeat(settleTicks(Weapon.AK) - 1) { assertEquals(0, world.shots(Input()), "Let go after $held ticks, tick $it") }
            assertTrue(world.shots(Input()) > 0, "Let go after $held ticks")
            assertEquals(Guard.PEEKING, world.soldier.guard)
        }
    }

    @Test
    fun `Cover · on his way down he does not blame the dark`() {
        val world = Scenario(
            id = "dark", size = Size(60.0, 100.0), soldier = Vec2(30.0, 79.0), weather = Weather.NIGHT,
            cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(28.0, 78.0, 4.0, 0.4), id = 1)),
            foes = listOf(ScenarioFoe(9, FoeKind.BANDOOKCHI, Vec2(30.0, 79.0 - 41.0))),
        ).world(seed = 7).play(Input(aad = true)).play(Input(), ticks = 20)
        assertEquals(Holding.TOO_DARK, world.soldier.holding, "Up, it is the dark")
        for (blind in listOf(false, true)) {
            val man = world.copy()
            repeat(DUCK_TICKS - 1) { assertNull(man.play(Input(aad = true, blind = blind)).soldier.holding, "Blind $blind, tick $it") }
            val then = if (blind) Holding.TOO_DARK else null
            assertEquals(then, man.play(Input(aad = true, blind = blind)).soldier.holding, "Blind $blind, down")
        }
    }

    @Test
    fun `Cover · peeking halves enemy hit chance`() {
        fun peeking(kind: CoverKind, wall: Shape, foe: Vec2) = world(Vec2(29.7, 29.0), kind to wall, foe = foe)
            .play(Input(aad = true, holdFire = true)).play(Input(holdFire = true), ticks = 10)
            .also { assertEquals(Guard.PEEKING, it.soldier.guard) }
        fun World.openChance() = copy().also { it.soldier.shelter = null }.chanceOnSoldier()
        val wall = Shape.Box(28.0, 28.0, 2.0, 0.4)

        // Sandbags and stone stop everything while he is ducked. A crate does not. All three halve the chance once he is up.
        for (kind in listOf(CoverKind.SANDBAG_WALL, CoverKind.STONE_WALL_HIGH, CoverKind.CRATE)) {
            val world = peeking(kind, wall, foe = Vec2(29.7, 10.0))
            val open = world.openChance()
            assertTrue(open > 0.2, "$kind")
            assertEquals(open / 2, world.chanceOnSoldier(), 1e-12, "$kind")
            val down = world.copy()
            for (tick in 1 until DUCK_TICKS) {
                down.play(Input(aad = true, holdFire = true))
                assertEquals(Guard.PEEKING, down.soldier.guard)
                // Behind high cover he steps back as well, and once the wall is between them nobody can hit him.
                val seen = lineOfSight(down, down.foes[0], down.soldier)
                assertTrue(seen || kind == CoverKind.STONE_WALL_HIGH && tick > 1, "$kind, tick $tick")
                assertEquals(if (seen) open / 2 else 0.0, down.chanceOnSoldier(), 1e-12, "$kind: on tick $tick of going down he can be hit as before")
            }
            world.soldier.velocity = Vec2(2.0, 0.0)
            assertEquals(open / 2, world.chanceOnSoldier(), 1e-12, "Moving across does not count as well")
        }
        // He leans out, so the corner is farther from him than from his place. A foe just past the wall's near edge is still in front.
        val close = peeking(CoverKind.STONE_WALL_HIGH, wall, foe = Vec2(29.7, 10.0))
        close.foes[0].pos = Vec2(30.6, 28.35)
        assertEquals(close.openChance() / 2, close.chanceOnSoldier(), 1e-12)
        val flanked = peeking(CoverKind.SANDBAG_WALL, wall, foe = Vec2(49.0, 29.0))
        assertEquals(flanked.openChance(), flanked.chanceOnSoldier(), "From the flank he stands in the open")
        assertTrue(flanked.chanceOnSoldier() > 0.2)
        val blind = peeking(CoverKind.BRICK_WALL, Shape.Box(20.0, 28.0, 20.0, 0.4), foe = Vec2(29.7, 10.0))
        assertEquals(0.0, blind.chanceOnSoldier(), "A wall between them still stops everything")
    }

    @Test
    fun `Cover · blind fire shoots at 30 percent`() {
        val blind = Input(aad = true, blind = true)
        val high = Shape.Box(28.0, 28.0, 2.0, 0.4)
        val foeAt = Vec2(29.7, 10.0)
        // The round is worth half as much at a foe who peeks.
        for ((wall, place, posture) in listOf(
            Triple(CoverKind.SANDBAG_WALL, Vec2(29.7, 29.0), Posture.OPEN),
            Triple(CoverKind.STONE_WALL_HIGH, Vec2(30.3, 29.0), Posture.OPEN),
            Triple(CoverKind.SANDBAG_WALL, Vec2(29.7, 29.0), Posture.PEEK),
        )) {
            val world = world(Vec2(29.7, 29.0), wall to high, foe = foeAt).play(Input(aad = true), ticks = 5)
            val foe = world.foes[0]
            foe.posture = posture
            var shots = 0
            var hits = 0
            repeat(1500) {
                foe.hp = foe.kind.hp
                val gun = checkNotNull(world.soldier.gun)
                gun.rounds = 10
                // One round every tick, from a gun that has already fired a little.
                gun.cooldown = 0.0
                gun.bloom = 0.1
                val chance = 0.30 * hitChance(world, Soldier(0, place, 100.0), foe, gun.weapon, gun.bloom)
                val hit = world.rng.copy().next() < chance
                world.play(blind)
                for (shot in world.events.filterIsInstance<Event.Shot>()) {
                    shots++
                    assertTrue(distance(place, shot.from) < 1e-9, "The gun is where he would stand to shoot")
                    // The first draw of the tick decides this shot, so each one checks the chance itself.
                    assertEquals(hit, world.events.any { it is Event.Hit }, "Shot $shots at $chance")
                    if (hit) hits++
                }
                assertEquals(Guard.DUCKED to 0.0, world.soldier.guard to world.chanceOnSoldier())
            }
            assertTrue(shots > 200 && hits > 20, "$shots shots and $hits hits prove little")
        }

        fun shots(input: Input, foe: Vec2 = foeAt, width: Double = 2.0, before: (World) -> Unit = {}): Int {
            val world = world(Vec2(29.7, 29.0), CoverKind.STONE_WALL_HIGH to Shape.Box(28.0, 28.0, width, 0.4), foe = foe)
                .play(Input(aad = true), ticks = 5).also(before)
            return (1..30).sumOf { world.play(input).events.count { it is Event.Shot } }
        }
        assertTrue(shots(blind) > 0)
        assertEquals(0, shots(blind.copy(holdFire = true)), "Hold fire still counts")
        assertEquals(0, shots(blind) { it.soldier.gun?.rounds = 0 }, "The gun is empty")
        assertEquals(0, shots(blind) { it.soldier.action = Action.Swap(Slot.SIDE, 40) }, "His hands are busy")
        assertEquals(0, shots(blind) { it.foes[0].surrendered = true })
        lateinit var waiting: World
        val beside = { world: World ->
            waiting = world
            world.soldier.gun?.bloom = 0.1
            world.civilians += Civilian(90, Vec2(29.7, 20.0))
        }
        assertEquals(0, shots(blind, before = beside), "A civilian stands in the line")
        assertEquals(Holding.CIVILIAN to 0.0, waiting.soldier.holding to waiting.soldier.gun?.bloom, "He says why, and the gun steadies")
        assertEquals(0, shots(blind.copy(holdFire = true), before = beside))
        assertEquals(null, waiting.soldier.holding, "He would not have fired anyway")

        // The line starts at the gun he holds out at 30.3, not at him.
        assertTrue(shots(blind) { it.civilians += Civilian(90, Vec2(28.9, 29.0)) } > 0, "Beside him, but clear of the gun")
        assertEquals(0, shots(blind) { it.civilians += Civilian(90, Vec2(31.2, 28.9)) }, "Beside the gun, and just ahead of it")

        // While he stays down the reason goes as soon as he stops trying, and the gun steadies at its usual pace.
        shots(blind, before = beside)
        assertEquals(Holding.CIVILIAN, waiting.soldier.holding)
        assertEquals(null, waiting.play(Input(aad = true)).soldier.holding)
        fun blooms(input: Input): List<Double?> {
            shots(Input(aad = true), before = beside)
            waiting.soldier.gun?.bloom = 0.1
            return List(20) { waiting.play(input).soldier.gun?.bloom }
        }
        assertEquals(blooms(Input(aad = true)), blooms(blind))
        assertEquals(0, shots(blind, width = 20.0), "He would see nobody from either side")
    }

    private fun World.blindShots(ticks: Int = 30) = eventsOf(Input(aad = true, blind = true), ticks).count { it is Event.Shot }

    @Test
    fun `Cover · blind fire asks for the same good aim as any other shot`() {
        // A foe who peeks is worth a shot, although half of the rounds miss him.
        for (metres in listOf(20.0, 27.0, 34.0)) {
            fun shots(posture: Posture) = world(Vec2(30.0, 50.0), CoverKind.SANDBAG_WALL to Shape.Box(28.0, 49.0, 4.0, 0.4), foe = Vec2(30.0, 50.0 - metres))
                .also { it.foes[0].hp = 1e6; it.foes[0].posture = posture }.play(Input(aad = true)).blindShots()
            assertTrue(shots(Posture.PEEK) > 0, "$metres m")
            assertEquals(shots(Posture.OPEN), shots(Posture.PEEK), "$metres m")
        }

        fun far(metres: Double, weapon: Weapon, weather: Weather = Weather.CLEAR, mark: Long? = null): World {
            val world = Scenario(
                id = "far", size = Size(60.0, 200.0), soldier = Vec2(30.0, 190.0), weather = weather,
                cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(28.0, 189.0, 4.0, 0.4), id = 1)),
                foes = listOf(ScenarioFoe(9, FoeKind.BANDOOKCHI, Vec2(30.0, 190.0 - metres))),
            ).world(seed = 7)
            world.soldier[Slot.LONG0] = world.newGun(weapon)
            world.soldier.shelter = Shelter(cover = 1, heading = 0.0, Guard.DUCKED, mark = mark)
            return world
        }
        fun World.standing() = hitChance(this, Soldier(0, soldier.pos, 100.0), foes[0], checkNotNull(soldier.gun).weapon)
        for (mark in listOf(null, 9L)) {
            val weak = far(79.0, Weapon.INSAS, mark = mark).also { it.soldier.gun?.bloom = 0.4 }
            assertTrue(weak.standing() * 0.6 in 0.02..Weapon.INSAS.fireAt)
            assertEquals(0, weak.blindShots(ticks = 1), "He might hit, but his aim is not good enough")
            fun walking(mx: Double) = far(75.0, Weapon.INSAS, mark = mark).also { it.soldier.gun?.bloom = 0.2 }
                .eventsOf(Input(aad = true, blind = true, mx = mx), ticks = 1).count { it is Event.Shot }
            assertEquals(listOf(1, 0), listOf(0.0, 1.0).map(::walking), "Good enough only while he stays put")

            assertTrue(far(138.0, Weapon.DMR, mark = mark).blindShots() > 0)
            val beyond = far(142.0, Weapon.DMR, mark = mark)
            assertTrue(beyond.standing() >= Weapon.DMR.fireAt)
            assertEquals(0, beyond.blindShots(), "The sight does not reach so far")
            assertEquals(0, far(138.0, Weapon.DMR, Weather.BLIZZARD, mark).blindShots(), "The snow hides him")
        }
    }

    @Test
    fun `Cover · blind fire knows an empty gun, a dead man and a walk`() {
        fun low() = world(Vec2(30.0, 29.0), CoverKind.SANDBAG_WALL to Shape.Box(20.0, 28.0, 30.0, 0.4), foe = Vec2(33.0, 14.0)).play(Input(aad = true))
        val dry = low()
        val gun = checkNotNull(dry.soldier.gun)
        gun.rounds = 0
        gun.weapon.calibre?.let { dry.soldier.ammo.take(it, 999) }
        assertEquals(0 to 0, dry.blindShots() to gun.rounds, "Nothing left at all")
        assertEquals(1, low().blindShots(ticks = 1))
        assertEquals(0, low().also { it.soldier.hp = 0.0 }.blindShots(ticks = 1))

        val walker = low()
        var shots = 0
        repeat(300) {
            val weapon = checkNotNull(walker.soldier.gun).also { gun -> gun.rounds = 10; gun.cooldown = 0.0; gun.bloom = 0.0 }.weapon
            walker.foes[0].hp = 1e6
            val draw = walker.rng.copy().next()
            walker.play(Input(aad = true, blind = true, mx = if (it % 100 < 50) 1.0 else -1.0))
            val standing = hitChance(walker, Soldier(0, walker.soldier.pos, 100.0), walker.foes[0], weapon, gait = Gait.WALK)
            if (walker.events.none { event -> event is Event.Shot }) return@repeat
            shots++
            assertEquals(draw < 0.3 * standing, walker.events.any { event -> event is Event.Hit }, "Shot $shots")
        }
        assertTrue(shots > 250, "$shots shots")
    }

    @Test
    fun `Cover · blind fire holds for a civilian near the line`() {
        fun beside(metres: Double): World {
            val world = world(Vec2(30.0, 29.0), sandbags(4.0), foe = Vec2(30.0, 15.0)).play(Input(aad = true))
            world.foes[0].hp = 1e6
            world.civilians += Civilian(20, Vec2(30.0 + metres, 22.0))
            return world
        }
        val near = beside(0.9)
        assertEquals(0, near.blindShots())
        assertEquals(Holding.CIVILIAN, near.soldier.holding)
        val far = beside(1.1)
        assertTrue(far.blindShots() > 0)
        assertEquals(null, far.soldier.holding)

        // Past high cover the round leaves from where he holds the gun out, so that line counts.
        for ((x, holds) in listOf(28.8 to false, 31.2 to true, 31.4 to false)) {
            val high = world(Vec2(29.7, 29.0), CoverKind.STONE_WALL_HIGH to Shape.Box(28.0, 28.0, 2.0, 0.4), foe = Vec2(29.7, 10.0)).play(Input(aad = true))
            high.civilians += Civilian(20, Vec2(x, 27.0))
            assertEquals(holds, high.blindShots() == 0, "A civilian at $x")
        }
    }

    @Test
    fun `Cover · a man who is up shoots as always with the blind button held`() {
        fun up(blind: Boolean) = world(Vec2(30.0, 29.0), sandbags(4.0), foe = Vec2(30.0, 10.0)).also { it.foes[0].hp = 1e6 }
            .play(Input(aad = true, holdFire = true)).play(Input(holdFire = true), ticks = 6).eventsOf(Input(blind = blind), ticks = 90)
        assertTrue(up(blind = true).count { it is Event.Shot } > 5)
        assertEquals(up(blind = false), up(blind = true))
    }

    @Test
    fun `Cover · blind fire warns once about the magazine and names the gun`() {
        val world = world(Vec2(30.0, 29.0), sandbags(4.0), foe = Vec2(30.0, 10.0)).play(Input(aad = true))
        val gun = checkNotNull(world.soldier.gun)
        world.foes[0].hp = 1e6
        val events = world.eventsOf(Input(aad = true, blind = true), ticks = 600).takeWhile { it !is Event.ReloadStarted }
        assertEquals(gun.weapon.magazine, events.count { it is Event.Shot })
        assertEquals(1, events.count { it is Event.LowMagazine })
        assertEquals(1, events.count { it == Event.Dry(gun.weapon) })
        val hits = events.filterIsInstance<Event.Hit>()
        assertTrue(hits.isNotEmpty())
        assertEquals(setOf<Long?>(gun.serial), hits.map { it.gun }.toSet())

        // A few rounds pushed in by hand are no reason to say it again.
        world.soldier.action = null
        gun.rounds = 10
        assertTrue(gun.warned)
        assertTrue(world.eventsOf(Input(aad = true, blind = true), ticks = 200).takeWhile { it !is Event.ReloadStarted }.none { it is Event.LowMagazine })
    }

    @Test
    fun `Cover · blind fire goes to the last target, then to the nearest`() {
        val world = world(Vec2(30.0, 29.0), sandbags(4.0), foe = Vec2(30.0, 8.0))
        val nearer = world.addFoe(FoeKind.BANDOOKCHI, Vec2(28.0, 18.0))
        val farther = world.addFoe(FoeKind.BANDOOKCHI, Vec2(32.0, 14.0))
        fun targets(mark: Long?): Set<Long> {
            val copy = world.copy()
            copy.soldier.shelter = Shelter(cover = 1, heading = 0.0, Guard.DUCKED, mark = mark)
            return (1..20).flatMap {
                // He sees nobody while he is down.
                copy.soldier.aim.target = null
                copy.play(Input(aad = true, blind = true))
                copy.events.filterIsInstance<Event.Shot>().map { it.target }
            }.toSet()
        }
        assertEquals(setOf(farther), targets(farther))
        assertEquals(setOf(nearer), targets(null))
        world.foe(farther)?.surrendered = true
        assertEquals(setOf(nearer), targets(farther))
    }

    @Test
    fun `Cover · reload and swap work ducked`() {
        val world = world(Vec2(30.0, 29.0), sandbags(4.0), foe = Vec2(30.0, 10.0)).play(Input(aad = true))
        val gun = checkNotNull(world.soldier.gun)
        gun.rounds = 3
        fun stayDown(input: Input, ticks: Int) = (1..ticks).flatMap {
            world.play(input)
            assertEquals(Guard.DUCKED to 0.0, world.soldier.guard to world.chanceOnSoldier(), "Tick $it")
            world.events.toList()
        }
        val reload = stayDown(Input(aad = true, reload = true), 1) + stayDown(Input(aad = true), reloadTicks(gun.weapon))
        assertEquals(listOf<Event>(Event.ReloadStarted(gun.weapon), Event.ReloadMid(gun.weapon), Event.ReloadDone(gun.weapon)), reload)
        assertTrue(gun.rounds >= gun.weapon.magazine)
        assertEquals(emptyList(), stayDown(Input(aad = true, swap = Slot.SIDE), swapTicks(Weapon.PISTOL)))
        assertEquals(Slot.SIDE, world.soldier.hand)

        assertEquals(listOf(Handwork.RELOAD, Handwork.SWAP, Handwork.HEAL), Handwork.entries.filter { it.allowedDucked })
        assertFalse(Handwork.THROW.allowedDucked)
    }

    /** Plays and keeps every event, so a repeated one is seen. */
    private fun World.eventsOf(input: Input, ticks: Int) = (1..ticks).flatMap { play(input).events.toList() }

    @Test
    fun `Cover · walking away leaves cover`() {
        val duck = Input(aad = true, holdFire = true)
        val peek = Input(holdFire = true)
        val foe = Vec2(30.0, 10.0)
        fun behind(at: Vec2 = Vec2(30.0, 29.0)) = world(sandbags(8.0), at, foe)

        val walker = behind().play(duck).play(peek, ticks = 10)
        assertEquals(1, walker.eventsOf(peek.copy(my = 0.5), ticks = 17).count { it == Event.LeftCover })
        assertEquals(Guard.OPEN to Stance.STAND, walker.soldier.guard to walker.soldier.stance)
        assertEquals(walker.copy().also { it.soldier.shelter = null }.chanceOnSoldier(), walker.chanceOnSoldier())
        assertTrue(walker.chanceOnSoldier() > 0.2, "Nothing protects him any more")

        // The held button does not carry the wall with him.
        val held = behind().play(duck)
        assertEquals(0.0, held.chanceOnSoldier())
        val walk = held.eventsOf(duck.copy(my = 1.0), ticks = 180)
        assertTrue(held.soldier.pos.y > 36.8, "He walked ${held.soldier.pos.y - 29} m")
        assertEquals(Guard.OPEN, held.soldier.guard)
        assertEquals(listOf<Event>(Event.LeftCover), walk.filter { it == Event.LeftCover || it == Event.Ducked || it == Event.Peeked })
        assertTrue(held.chanceOnSoldier() > 0.2, "Nothing stops a round from the north")

        // From a crouch he gets up in the usual time, unless that is how he came.
        for ((came, leaves) in listOf(Stance.STAND to Stance.STAND, Stance.CROUCH to Stance.CROUCH, Stance.PRONE to Stance.CROUCH)) {
            val man = behind().also { it.soldier.stance = came }.play(duck)
            while (man.soldier.guard != Guard.OPEN) man.play(duck.copy(my = 1.0))
            assertEquals(Stance.CROUCH, man.soldier.stance)
            man.play(peek, ticks = CROUCH_TICKS - 1)
            assertEquals(Stance.CROUCH, man.soldier.stance)
            assertEquals(leaves, man.play(peek).soldier.stance, "He came $came")
            if (leaves == Stance.STAND) assertTrue(man.chanceOnSoldier() > 0.2)
        }

        val along = behind(Vec2(27.0, 29.0)).play(duck)
        repeat(100) {
            assertEquals(emptyList(), along.play(duck.copy(mx = 1.0)).events.filter { it !is Event.Step && it !is Event.Noise })
            assertEquals(1L to 0.0, along.soldier.shelter?.cover to along.soldier.heading, "He faces the wall while he shuffles along it")
            assertEquals(0.0, along.chanceOnSoldier())
        }
        assertEquals(27.0 + 100 * Player.CROUCH / 30, along.soldier.pos.x, 1e-9)
        assertEquals(Guard.DUCKED, along.play(duck.copy(my = -1.0), ticks = 30).soldier.guard, "The wall stops him and he stays")
    }

    @Test
    fun `Cover · leaning on the stick into a wall does not walk him round it`() {
        val duck = Input(aad = true, holdFire = true)
        val into = Input(holdFire = true, my = -1.0)
        val high = CoverKind.STONE_WALL_HIGH to Shape.Box(28.0, 28.0, 2.0, 0.4)
        val at = Vec2(29.7, 29.0)
        fun ducked() = world(at, high, foe = Vec2(29.7, 10.0)).play(duck, ticks = 5)
        val world = ducked().play(into, ticks = 30)
        assertEquals(Guard.PEEKING to 29.7, world.soldier.guard to world.soldier.pos.x)
        world.play(Input(holdFire = true), ticks = 10)
        assertEquals(30.3, world.soldier.pos.x, 1e-9, "Once the stick rests he steps out")
        world.play(into, ticks = 10)
        assertEquals(Guard.PEEKING, world.soldier.guard)

        val crate = CoverKind.CRATE to Shape.Box(30.0, 28.0, 1.0, 0.4)
        val back = world(at.copy(y = 28.75), high, crate, foe = Vec2(29.7, 10.0)).play(duck, ticks = 5).play(Input(holdFire = true), ticks = 10)
        assertEquals(30.3, back.soldier.pos.x, 1e-9)
        back.play(duck.copy(my = -1.0), ticks = 10)
        assertEquals(29.7, back.soldier.pos.x, 1e-9, "The way home is open while he holds the button")
    }

    @Test
    fun `Cover · a piece that comes down on him pushes him clear of it`() {
        val high = CoverKind.STONE_WALL_HIGH to Shape.Box(28.0, 28.0, 2.0, 0.4)
        val up = Input(holdFire = true)
        val world = world(Vec2(29.7, 29.0), high, foe = Vec2(29.7, 10.0)).play(Input(aad = true)).play(up, ticks = 10)
        world.addCover(CoverKind.CRATE, Shape.Box(29.9, 28.6, 0.8, 0.8))
        val was = world.soldier.pos
        world.play(up)
        val at = world.soldier.pos
        assertTrue(distance(at, Vec2(at.x.coerceIn(29.9, 30.7), at.y.coerceIn(28.6, 29.4))) >= 0.35 - 1e-9, "$at")
        assertTrue(distance(was, at) < 0.85, "It is the nearest free place")
        assertEquals((at - was).x * 30, world.soldier.velocity.x, 1e-9)
        assertNull(world.soldier.shelter, "It pushed him out of reach of his wall")

        val edge = world(Vec2(29.7, 0.5), CoverKind.STONE_WALL_HIGH to Shape.Box(28.0, 1.2, 2.0, 0.4)).play(Input(aad = true))
        edge.addCover(CoverKind.CRATE, Shape.Box(29.3, 0.3, 0.6, 0.6))
        edge.play(Input(aad = true))
        assertTrue(edge.soldier.pos.y >= 0.35 - 1e-9 && abs(edge.soldier.pos.x - 29.7) > 0.5, "The map ends there: ${edge.soldier.pos}")
        val duck = Input(aad = true)
        val ducked = world(Vec2(29.0, 29.0), high).play(duck)
        ducked.addCover(CoverKind.CRATE, Shape.Box(28.7, 28.6, 0.8, 0.8))
        ducked.play(duck)
        assertEquals(Guard.DUCKED, ducked.soldier.guard)
        val rests = ducked.soldier.pos
        assertTrue(rests != Vec2(29.0, 29.0))
        assertEquals(rests, ducked.play(duck, ticks = 20).soldier.pos)
    }

    @Test
    fun `Cover · broken cover exposes him`() {
        val duck = Input(aad = true, holdFire = true)
        fun hidden(vararg more: Pair<CoverKind, Shape>, at: Vec2 = Vec2(30.0, 29.0)) =
            world(at, CoverKind.CRATE to Shape.Box(29.5, 28.0, 1.0, 0.4), *more, foe = Vec2(30.0, 18.0)).play(duck, ticks = 5)
        val hp = CoverKind.CRATE.hp
        // Whoever breaks it, and however late in the tick, he is in the open when the tick ends.
        for (stage in listOf(Stage.AI, Stage.FIRE, Stage.DAMAGE, Stage.OBJECTIVES)) {
            fun World.struck(damage: Double) = apply { Rules.BASE.with(stage) { damageCover(it, 1, damage) }.step(this, duck) }
            val world = hidden().struck(hp - 1)
            assertEquals(Guard.DUCKED to 0.0, world.soldier.guard to world.chanceOnSoldier())
            world.struck(1.0)
            assertEquals(Guard.OPEN to Stance.CROUCH, world.soldier.guard to world.soldier.stance, "$stage: he cannot jump to his feet")
            assertEquals(1, world.events.count { it == Event.LeftCover })
            assertTrue(world.chanceOnSoldier() > 0.2)
            val later = world.eventsOf(duck, ticks = 30)
            assertEquals(Stance.STAND, world.soldier.stance, "He gets up, as whenever he leaves cover")
            assertTrue(later.none { it == Event.LeftCover || it == Event.Ducked })
        }

        val shot = hidden()
        shot.cover[0].hp = 1.0
        repeat(5) { if (shot.cover.isNotEmpty()) shootAt(shot, shot.foes[0], Weapon.INSAS, shot.soldier, 1.0) }
        assertEquals(Guard.OPEN, shot.play(duck).soldier.guard, "A round broke it")

        val up = hidden().play(Input(holdFire = true), ticks = 8).also { it.removeCover(1) }.play(Input(holdFire = true))
        assertEquals(Guard.OPEN to Stance.STAND, up.soldier.guard to up.soldier.stance)

        // He leans out past the wall, and there is another right behind it.
        val leaning = world(Vec2(29.7, 29.0), CoverKind.STONE_WALL_HIGH to Shape.Box(28.0, 28.4, 2.0, 0.2),
            CoverKind.STONE_WALL_HIGH to Shape.Box(28.0, 28.2, 2.0, 0.2), foe = Vec2(29.7, 10.0))
            .play(duck).play(Input(holdFire = true), ticks = 12)
        assertEquals(30.3, leaning.soldier.pos.x, 1e-9)
        leaning.removeCover(1)
        assertFalse(Event.LeftCover in leaning.play(Input(holdFire = true)).events)
        assertEquals(2L to Guard.PEEKING, leaning.soldier.shelter?.cover to leaning.soldier.guard)
        assertEquals(29.7, leaning.play(duck, ticks = 10).soldier.pos.x, 1e-9, "His place is still the same")

        val low = hidden().also { it.soldier.shelter = it.soldier.shelter?.copy(before = Stance.CROUCH); it.removeCover(1) }.play(duck, ticks = 30)
        assertEquals(Guard.OPEN to Stance.CROUCH, low.soldier.guard to low.soldier.stance, "He had chosen to crouch")

        val fell = hidden()
        Rules.BASE.with(Stage.DAMAGE) { it.soldier.hp = 0.0; it.removeCover(1) }.step(fell, duck)
        assertEquals(Guard.DUCKED, fell.soldier.guard, "The end of the run shows how he fell")

        // Another piece takes over only when it stands in the same direction.
        fun taken(other: Shape, at: Vec2 = Vec2(30.0, 29.0)) = hidden(CoverKind.STONE_WALL_LOW to other, at = at).also { it.removeCover(1) }
            .play(Input(holdFire = true)).soldier.shelter?.let { it.cover to it.heading }
        assertEquals(2L to 0.0, taken(Shape.Box(25.0, 27.9, 10.0, 0.4)), "The wall behind the crate")
        assertNull(taken(Shape.Box(30.5, 28.0, 4.0, 0.4), at = Vec2(30.4, 29.0)), "The next piece of the row, beside the gap")
    }

    @Test
    fun `Cover · the scripted fight runs end to end`() {
        val fight = SCENARIOS.getValue("takecover")()
        fun run(scenario: Scenario, seed: Long): Pair<World, List<Event>> {
            val world = scenario.world(seed)
            val states = mutableListOf<Any>()
            val seen = mutableListOf<Event>()
            repeat(180) {
                Rules.BASE.step(world, coverDrill(world))
                val now: Any = if (world.soldier.action is Action.Roll) "rolling" else world.soldier.guard
                if (states.lastOrNull() != now) states += now
                if (now != Guard.PEEKING) assertTrue(world.events.none { it is Event.Shot }, "He fires only when he is up")
                assertNull(world.problem())
                seen += world.events
            }
            assertEquals(listOf<Any>(Guard.DUCKED, Guard.PEEKING, Guard.DUCKED, "rolling", Guard.DUCKED), states)
            assertEquals(2L, world.soldier.shelter?.cover, "He ends behind the crate")
            return world to seen
        }
        for (seed in 1L..5L) {
            val (_, seen) = run(fight, seed)
            assertTrue(seen.any { it is Event.Shot } && seen.any { it is Event.Hit })

            // Someone who only lives there stands before the two in the north, so all his rounds go east.
            val (world, careful) = run(fight.copy(civilians = listOf(ScenarioCivilian(8, Vec2(20.0, 17.0)))), seed)
            assertEquals(setOf(5L), careful.filterIsInstance<Event.Shot>().map { it.target }.toSet())
            assertEquals(listOf(100.0, 100.0), world.foes.filter { it.id < 5 }.map { it.hp / it.kind.hp * 100 })
        }
    }

    @Test
    fun `Cover · new buttons have words`() {
        assertEquals(
            listOf(
                listOf("ctl.aad", "Aad", "आड़", "Cover"),
                listOf("ctl.peek", "Jhaanko", "झाँको", "Peek"),
                listOf("ctl.blind", "Bina dekhe", "बिना देखे", "Blind"),
                listOf("ctl.roll", "Lot", "लोट", "Roll"),
                listOf("ctl.climb", "Chadho", "चढ़ो", "Climb"),
                listOf("cover.blind", "Andhadhundh goli", "अंधाधुंध गोली", "Blind fire"),
                listOf("cover.broken", "Aad toot gayi", "आड़ टूट गई", "Your cover broke"),
            ),
            CoverWord.entries.map { listOf(it.key, it.hinglish, it.hindi, it.english) },
        )
        for (word in CoverWord.entries) {
            val texts = listOf(word.hinglish, word.hindi, word.english)
            if (word.key.startsWith("ctl.")) assertTrue(texts.all { it.length <= 10 }, "$word does not fit on its button")
            assertTrue(texts.all { it.isNotBlank() }, "$word has an empty text")
            assertTrue(word.hindi.all { it in '\u0900'..'\u097F' || it == ' ' }, "$word")
        }
    }

    @Test
    fun `Cover · his eye never goes into or through joined walls`() {
        val rng = Rng(5)
        var stepped = 0
        repeat(900) { round ->
            val thick = rng.between(0.1, 0.5)
            val seam = 30.0 + rng.between(-0.7, 0.7)
            val front = 28.4
            val row = Shape.Box(seam - 2.0, front - thick, 2.0, thick)
            // The next piece carries on the row, stands on its end as an L, or leaves a doorway, plain or with a wall towards him.
            val gap = rng.between(0.3, 1.2)
            val other = when (round % 5) {
                0 -> Shape.Box(seam, front - thick, 0.3, thick)
                1 -> Shape.Box(seam - 0.1, front - 2.0, thick, 2.0)
                2 -> Shape.Box(seam, front - thick, thick, 2.0)
                3 -> Shape.Box(seam + gap, front - thick, 2.0, thick)
                else -> Shape.Box(seam + gap, front - thick, thick, 2.0)
            }
            val at = Vec2(seam - rng.between(0.35, 1.0), front + rng.between(0.35, 0.79))
            val world = world(at, CoverKind.BRICK_WALL to row, CoverKind.BRICK_WALL to other, foe = Vec2(seam + rng.between(-2.0, 2.0), 10.0))
            world.addFoe(FoeKind.BANDOOKCHI, Vec2(seam + rng.between(-15.0, 15.0), 26.0))
            for (tick in 0 until 40) {
                val was = world.soldier.pos
                world.play(Input(aad = tick % 20 < 6, holdFire = true))
                val eye = world.soldier.pos
                for (wall in listOf(row, other)) {
                    assertTrue(distance(eye, wall.nearest(eye)) > 0.3, "At $eye he is in $wall")
                    assertNull(crossing(was, eye, wall), "From $was to $eye he went through $wall")
                    for (foe in world.visible) assertNull(crossing(eye, world.foe(foe)!!.pos, wall), "He sees through $wall")
                }
                if (distance(eye, at) > 0.1) stepped++
            }
        }
        assertTrue(stepped > 5000, "He stepped out for only $stepped ticks")
    }

    @Test
    fun `Cover · a quick leave and return does not leave him crouched`() {
        val duck = Input(aad = true, holdFire = true)
        val world = world(sandbags(4.0), Vec2(30.0, 29.0)).play(duck)
        val back = world.eventsOf(duck.copy(my = 1.0), ticks = 6)
        assertEquals(Event.LeftCover, back.last { it !is Event.Step })
        assertEquals(Guard.DUCKED, world.play(duck.copy(my = -1.0), ticks = 3).soldier.guard)
        while (world.soldier.guard != Guard.OPEN) world.play(duck.copy(my = 1.0))
        assertEquals(Stance.STAND, world.play(Input(holdFire = true), ticks = 60).soldier.stance)
    }

    @Test
    fun `Cover · the front follows him round the piece`() {
        val duck = Input(aad = true, holdFire = true)
        val peek = Input(holdFire = true)
        val boulder = CoverKind.ROCK to Shape.Circle(30.0, 30.0, 1.0)
        val world = world(Vec2(30.0, 31.5), boulder, foe = Vec2(30.0, 10.0)).play(duck)
        assertEquals(0.0, world.chanceOnSoldier())
        // He creeps round to the east side, turning the stick as he goes.
        repeat(200) {
            val out = world.soldier.pos - Vec2(30.0, 30.0)
            if (out.y > 0.0) world.play(duck.copy(mx = out.y - 0.3 * out.x, my = -out.x - 0.3 * out.y))
        }
        assertEquals(Guard.DUCKED, world.soldier.guard)
        assertEquals(-Math.PI / 2, world.soldier.heading, 0.1)
        assertTrue(world.chanceOnSoldier() > 0.2, "The rock no longer stands between them")
        world.foes[0].pos = Vec2(10.0, 30.0)
        assertEquals(0.0, world.chanceOnSoldier())

        // He looks out past the end of a wall, walks round it and ducks on the side of the foe.
        val wall = CoverKind.BRICK_WALL to Shape.Box(28.0, 28.0, 2.0, 0.4)
        val round = world(Vec2(29.7, 29.0), wall, foe = Vec2(29.7, 10.0)).play(duck).play(peek, ticks = 10)
        round.play(peek.copy(mx = 0.3), ticks = 3).play(peek.copy(my = -0.5), ticks = 20).play(duck.copy(mx = -1.0), ticks = 20)
        assertEquals(Guard.DUCKED, round.soldier.guard)
        assertTrue(round.soldier.pos.y < 28.0)
        assertTrue(round.chanceOnSoldier() > 0.2)
    }

    @Test
    fun `Cover · a walk makes a new place to step out from`() {
        val duck = Input(aad = true, holdFire = true)
        val peek = Input(holdFire = true)
        val wall = CoverKind.BRICK_WALL to Shape.Box(26.0, 28.0, 4.0, 0.4)
        val world = world(Vec2(29.7, 29.0), wall, foe = Vec2(29.7, 10.0)).play(duck).play(peek, ticks = 10)
        world.play(peek.copy(mx = -0.5), ticks = 9)
        val home = world.soldier.pos
        assertEquals(30.3 - 9 * Player.WALK / 30, home.x, 1e-9, "Only the stick moves him while he walks")
        world.play(peek, ticks = 10)
        assertEquals(home.x + 0.6, world.soldier.pos.x, 1e-9)
        assertEquals(listOf(9L), world.visible)
        world.play(duck, ticks = 10)
        assertEquals(home.x, world.soldier.pos.x, 1e-9)
    }

    @Test
    fun `Cover · he moves along joined walls without leaving cover`() {
        val duck = Input(aad = true, holdFire = true)
        val left = CoverKind.SANDBAG_WALL to Shape.Box(26.0, 28.0, 4.0, 0.4)
        val right = CoverKind.STONE_WALL_LOW to Shape.Box(30.0, 28.0, 4.0, 0.4)
        val apart = CoverKind.STONE_WALL_LOW to Shape.Box(30.3, 28.0, 4.0, 0.4)
        val foe = Vec2(31.0, 10.0)

        val joined = world(Vec2(29.0, 29.0), left, right, foe = foe).play(duck)
        repeat(50) {
            joined.play(duck.copy(mx = 1.0))
            assertEquals(Guard.DUCKED to 0.0, joined.soldier.guard to joined.chanceOnSoldier(), "Tick $it")
            assertTrue(joined.events.none { event -> event == Event.LeftCover || event == Event.Ducked })
        }
        assertEquals(2, joined.soldier.shelter?.cover)

        fun up(second: Pair<CoverKind, Shape>) = world(Vec2(29.0, 29.0), left, second, foe = foe).play(duck).play(Input(holdFire = true), ticks = 10)
            .also { world -> assertEquals(second == apart, Event.LeftCover in world.eventsOf(Input(holdFire = true, mx = 0.5), ticks = 28)) }
        assertEquals(2, up(right).soldier.shelter?.cover)
        assertNull(up(apart).soldier.shelter, "A gap ends his cover while he is up")

        val rock = CoverKind.ROCK to Shape.Circle(30.5, 28.2, 0.5)
        val pebble = CoverKind.ROCK to Shape.Circle(31.5, 28.2, 0.5)
        val rocky = world(Vec2(29.5, 29.0), left, rock, pebble, foe = foe).play(duck).play(Input(holdFire = true), ticks = 10)
        assertTrue(rocky.eventsOf(Input(holdFire = true, mx = 0.5), ticks = 25).none { it == Event.LeftCover })
        assertEquals(3, rocky.soldier.shelter?.cover)
        assertTrue(rocky.eventsOf(Input(holdFire = true, mx = -0.5), ticks = 25).none { it == Event.LeftCover })
        assertEquals(1, rocky.soldier.shelter?.cover)

        val held = world(Vec2(29.0, 29.0), left, apart, foe = foe).play(duck)
        assertTrue(held.eventsOf(duck.copy(mx = 1.0), ticks = 50).none { it == Event.LeftCover || it == Event.Ducked })
        assertEquals(2, held.soldier.shelter?.cover, "The held button takes the next piece")
    }

    @Test
    fun `Cover · a peek starts and ends at his place`() {
        val duck = Input(aad = true, holdFire = true)
        val peek = Input(holdFire = true)
        val at = Vec2(29.7, 29.0)
        val ahead = Vec2(29.7, 10.0)
        val post = CoverKind.BRICK_WALL to Shape.Box(28.0, 28.0, 2.0, 0.4)
        fun World.out() = soldier.pos.x - at.x

        val half = world(at, post, CoverKind.CRATE to Shape.Box(30.5, 28.5, 1.0, 1.0), foe = ahead).play(duck)
        repeat(3) {
            assertEquals(0.45, half.play(peek, ticks = 10).out(), 1e-9, "The crate stops him")
            assertEquals(0.0, half.play(duck, ticks = 6).out(), 1e-9, "He still comes all the way back")
        }
        val tapped = world(at, post, foe = ahead).play(duck).play(peek, ticks = 10).play(duck)
        assertEquals(0.6, tapped.play(peek, ticks = 2).out(), 1e-9, "He steps out from his place, not from where the tap caught him")

        // A round rock beside him turns his step, so he may touch it on the way back too.
        var turned = 0
        for (x in 0..8) for (y in 0..8) {
            val rock = Shape.Circle(29.9 + x * 0.1, 28.6 + y * 0.1, 0.1)
            if (distance(at, Vec2(rock.x, rock.y)) < rock.r + BODY_RADIUS) continue
            val rocky = world(at, post, CoverKind.ROCK to rock, foe = ahead).play(duck)
            repeat(5) {
                rocky.play(peek, ticks = 10)
                if (abs(rocky.soldier.pos.y - at.y) > 0.01) turned++
                rocky.play(duck, ticks = 10)
            }
            assertEquals(0.0, distance(at, rocky.soldier.pos), 1e-9, "He drifts past $rock")
        }
        assertTrue(turned > 20, "Only $turned steps were turned aside")
    }

    @Test
    fun `Cover · a lean can be broken off at any point`() {
        val duck = Input(aad = true, holdFire = true)
        val peek = Input(holdFire = true)
        val at = Vec2(29.7, 29.0)
        val front = CoverKind.STONE_WALL_HIGH to Shape.Box(28.0, 28.4, 2.0, 0.2)
        val behind = CoverKind.STONE_WALL_HIGH to Shape.Box(28.0, 28.2, 2.0, 0.2)
        fun leaning(ticks: Int) = world(at, front, behind, foe = Vec2(29.7, 10.0)).play(duck).play(peek, ticks = ticks)
        assertTrue(leaning(12).chanceOnSoldier() > 0.0)
        fun assertHome(world: World, what: String) {
            assertEquals(0.0, distance(at, world.soldier.pos), 1e-9, what)
            assertEquals(Guard.DUCKED to 0.0, world.soldier.guard to world.chanceOnSoldier(), what)
        }
        for (ticks in 1..12) {
            assertHome(leaning(ticks).play(duck, ticks = 5), "The button after $ticks ticks")
            assertHome(leaning(ticks).also { it.removeCover(1) }.play(duck, ticks = 5), "The front wall breaks after $ticks ticks")
            // He changes his mind twice.
            assertHome(leaning(ticks).play(duck, ticks = 2).play(peek, ticks = 2).play(duck, ticks = 5), "Again after $ticks ticks")

            val exposed = leaning(ticks).also { it.removeCover(1); it.removeCover(2) }.play(duck)
            assertNull(exposed.soldier.shelter, "Nothing is left to come back to")
            assertEquals(exposed.soldier.pos, exposed.play(peek, ticks = 20).soldier.pos, "So the lean is over")

            val rolls = leaning(ticks).also { startRoll(it, -PI / 2) }
            assertNull(rolls.soldier.shelter)
            rolls.play(duck, ticks = 15)
            assertEquals(Action.Recover(RECOVER_TICKS), rolls.soldier.action)
            assertEquals(Vec2(0.0, 0.0), rolls.soldier.shelter?.lean ?: Vec2(0.0, 0.0), "The roll makes a new place")

            for (input in listOf(duck, peek)) {
                val world = leaning(ticks)
                val copy = world.copy()
                repeat(15) { assertEquals(world.play(input).fingerprint(), copy.play(input).fingerprint(), "Tick $it after $ticks") }
            }
        }
    }

    @Test
    fun `Cover · tapping aad does not keep him safe out in the open`() {
        val world = world(Vec2(29.7, 29.0), CoverKind.BRICK_WALL to Shape.Box(28.0, 28.0, 2.0, 0.4), foe = Vec2(29.7, 10.0))
        world.play(Input(aad = true, holdFire = true))
        fun safeAndWatching(input: Input) = if (world.play(input).visible.isNotEmpty() && world.chanceOnSoldier() == 0.0) 1 else 0
        // One honest rise shows him the foe for its last two ticks. A tap may add the tick in which he goes back, and no more.
        repeat(20) {
            val watched = (1..5).sumOf { safeAndWatching(Input(holdFire = true)) } + safeAndWatching(Input(aad = true, holdFire = true))
            assertTrue(watched <= 3, "Safe and watching for $watched of 6 ticks")
        }
    }

    @Test
    fun `Cover · a crate behind him does not take him from his wall`() {
        val duck = Input(aad = true, holdFire = true)
        val west = CoverKind.STONE_WALL_HIGH to Shape.Box(26.0, 28.0, 3.0, 0.4)
        val east = CoverKind.STONE_WALL_HIGH to Shape.Box(29.0, 28.0, 4.0, 0.4)
        val crate = CoverKind.CRATE to Shape.Box(29.0, 29.65, 2.0, 1.0)
        val man = world(Vec2(28.0, 29.1), west, east, crate, foe = Vec2(33.0, 10.0)).play(duck)
        repeat(60) {
            man.play(duck.copy(mx = 1.0))
            assertEquals(0.0 to 0.0, man.soldier.shelter?.heading to man.chanceOnSoldier(), "Tick $it at ${man.soldier.pos}")
        }
        assertEquals(2, man.soldier.shelter?.cover, "The next piece of the wall is his, although the crate is nearer")
    }

    @Test
    fun `Cover · the piece that takes over changes nothing else`() {
        val rest = Input(holdFire = true)
        // He rolled in without the button, so he still waits for it.
        val rolled = world(
            Vec2(30.0, 30.0), CoverKind.CRATE to Shape.Box(34.0, 29.5, 0.3, 1.0), CoverKind.SANDBAG_WALL to Shape.Box(34.25, 29.0, 0.4, 3.0),
        ).play(Input(mx = 1.0, roll = true)).play(rest, ticks = 20)
        rolled.removeCover(1)
        assertTrue(rolled.play(rest).events.none { it == Event.LeftCover })
        assertEquals(Guard.DUCKED to 2L, rolled.play(rest, ticks = 30).soldier.guard to rolled.soldier.shelter?.cover)
    }

    @Test
    fun `Cover · below high ground the corner of his wall still hides him`() {
        fun chance(ground: Double) = Scenario(
            id = "corner", size = Size(60.0, 60.0), soldier = Vec2(30.0, 29.0),
            cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(28.0, 28.0, 2.2, 0.4), id = 1)),
            foes = listOf(ScenarioFoe(9, FoeKind.BANDOOKCHI, Vec2(40.0, 22.0))),
            zones = listOf(Zone(Shape.Box(36.0, 15.0, 10.0, 10.0), Surface.GROUND, ground)),
        ).world(seed = 7).play(Input(aad = true, holdFire = true)).chanceOnSoldier()
        assertEquals(0.0, chance(2.9))
        assertTrue(chance(3.0) > 0.0)
    }

    private fun settleTicks(weapon: Weapon) = ceil(weapon.settle / DT).toInt()

    private fun World.chanceOnSoldier() = hitChance(this, foes[0], soldier, Weapon.INSAS)

    /** A sandbag wall along y = 28 to 28.4, this wide, and a soldier somewhere south of it. */
    private fun sandbags(width: Double) = CoverKind.SANDBAG_WALL to Shape.Box(30.0 - width / 2, 28.0, width, 0.4)

    private fun world(cover: Pair<CoverKind, Shape>, at: Vec2, foe: Vec2? = null) = world(at, cover, foe = foe)

    private fun world() = world(Vec2(30.0, 30.0))

    private fun World.fingerprintAfter(input: Input): String {
        Rules.EMPTY.step(this, input)
        return fingerprint()
    }
}
