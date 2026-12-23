package app.sherdil.rules

import app.sherdil.rules.scenarios.crowd
import app.sherdil.rules.scenarios.takeCover
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** A hut with a room, a roof and a stair along its east wall. */
class DecksTest {
    private val stair = Deck.Stair(Shape.Box(87.0, 92.3, 1.3, 5.1), Up.SOUTH, foot = 0.0, head = 3.0, treads = 17)
    private val landing = Deck.Floor(Shape.Box(87.0, 97.4, 1.3, 1.3), height = 3.0, solid = true)
    private val roof = Deck.Floor(Shape.Box(81.0, 93.0, 6.0, 6.0), height = 3.0)

    /** North, west and south wall, and the east wall with its gap. The door is in the west. */
    private val walls = listOf(
        Shape.Box(81.0, 93.0, 6.0, 0.3), Shape.Box(81.0, 98.7, 6.0, 0.3), Shape.Box(81.0, 93.3, 0.3, 2.1), Shape.Box(81.0, 96.9, 0.3, 1.8),
        Shape.Box(86.7, 93.3, 0.3, 4.1),
    )
    private val hut = Scenario(
        "hut", Size(100.0, 110.0), Vec2(87.65, 91.9),
        cover = walls.map { ScenarioCover(CoverKind.BRICK_WALL, it) },
        zones = listOf(Zone(Shape.Box(0.0, 0.0, 100.0, 110.0), Surface.GROUND, 4.0)),
        decks = listOf(stair, landing, roof),
    )
    private val north = Input(my = -1.0)
    private val south = Input(my = 1.0)
    private val west = Input(mx = -1.0)
    private val east = Input(mx = 1.0)

    private fun world(at: Vec2 = hut.soldier, raised: Double = 0.0) = hut.world(1).also {
        it.soldier.pos = at
        it.soldier.raised = raised
    }

    /** Holds the stick, and no tick may take him higher or lower than one tread. */
    private fun World.hold(input: Input, ticks: Int, until: (Soldier) -> Boolean = { false }) {
        repeat(ticks) {
            if (until(soldier)) return
            val before = soldier.raised
            Rules.BASE.step(this, input)
            assertTrue(abs(soldier.raised - before) <= stair.step + HAIR, "From $before to ${soldier.raised} at ${soldier.pos}")
        }
    }

    @Test
    fun `Stair · he walks up and down it, and no tick takes him farther than one tread`() {
        val world = world()
        world.hold(south, 200) { it.pos.y >= 94.85 }
        assertEquals(1.5, world.soldier.raised, 0.06)
        world.hold(south, 200) { it.pos.y >= 98.0 }
        assertEquals(3.0, world.soldier.raised)
        world.hold(west, 200) { it.pos.x <= 84.0 }
        assertTrue(world.soldier.pos.x <= 84.0, "He stands at ${world.soldier.pos}")
        assertEquals(3.0, world.soldier.raised)
        world.hold(east, 200) { it.pos.x >= 87.65 }
        world.hold(north, 300) { it.pos.y <= 91.9 }
        assertTrue(world.soldier.pos.y <= 91.9)
        assertEquals(0.0, world.soldier.raised)
    }

    /** Whether they see each other, and whether a round goes from the soldier to the foe and back. Always the same answer. */
    private fun World.open(me: Vec2, raised: Double, him: Vec2, hisRaised: Double, mine: Stance = Stance.STAND, his: Stance = Stance.STAND): Boolean {
        soldier.pos = me
        soldier.raised = raised
        soldier.stance = mine
        val foe = foes.firstOrNull() ?: foe(addFoe(FoeKind.PEHREDAR, hut.soldier))!!
        foe.pos = him
        foe.raised = hisRaised
        foe.stance = his
        val answers = listOf(
            lineOfSight(this, soldier, foe), lineOfSight(this, foe, soldier),
            !bulletPath(this, soldier, foe, penetration = 0).blocked, !bulletPath(this, foe, soldier, penetration = 0).blocked,
        )
        assertEquals(1, answers.toSet().size, "$answers from $me at $raised to $him at $hisRaised, $mine and $his")
        return answers.first()
    }

    @Test
    fun `Floor · nobody sees or shoots through the ceiling between room and roof`() {
        val world = world()
        val places = listOf(Vec2(82.0, 94.0), Vec2(84.0, 96.0), Vec2(84.0, 96.5), Vec2(86.0, 98.0))
        for (room in places) for (above in places) for (mine in Stance.entries) for (his in Stance.entries) {
            assertEquals(false, world.open(room, 0.0, above, 3.0, mine, his))
            assertEquals(false, world.open(above, 3.0, room, 0.0, mine, his))
        }
        assertEquals(true, world.open(places[0], 0.0, places[3], 0.0), "Across the room")
        assertEquals(true, world.open(places[0], 3.0, places[3], 3.0), "Across the roof")
        assertEquals(true, world.open(Vec2(84.0, 96.0), 0.0, Vec2(75.0, 96.2), 0.0), "Out of the door")
    }

    @Test
    fun `Floor · the roof is defended as if it were not there`() {
        val world = world()
        val bare = hut.copy(decks = emptyList()).world(1)
        var open = 0
        for (x in 60..80 step 2) for (y in 88..104 step 4) for (edge in listOf(81.5, 82.0, 84.0)) for (stance in Stance.entries) {
            val sees = bare.open(Vec2(edge, 96.0), 3.0, Vec2(x.toDouble(), y.toDouble()), 0.0, stance)
            assertEquals(sees, world.open(Vec2(edge, 96.0), 3.0, Vec2(x.toDouble(), y.toDouble()), 0.0, stance))
            if (sees) open++
        }
        assertTrue(open > 100, "Only $open lines were open")
    }

    private val ways = List(16) { forward(it * PI / 8).let { way -> Input(mx = way.x, my = way.y) } }

    /** Places all along the stair, in the middle and near both edges, with the height of the slope there. */
    private val onStair = (0..stair.treads * 2).flatMap { half ->
        listOf(87.36, 87.65, 88.29).map { x -> Vec2(x, stair.box.y + half * 0.15) }
    }

    /** He stands on something, at its height, and in nothing. */
    private fun World.assertSound(body: Body, name: String = "He") {
        assertEquals(body.raised, floorAt(body.pos, body.raised), "$name hangs at ${body.raised} at ${body.pos}")
        assertTrue(cover.all { it.shape.gap(body.pos) >= BODY_RADIUS - 1e-6 }, "$name is in a wall at ${body.pos}")
    }

    @Test
    fun `Stair · pushed any way for two seconds he never leaves it over the side`() {
        for (at in onStair) for (way in ways) {
            val world = world(at, stair.height(at))
            var before = at
            repeat(60) {
                val raised = world.soldier.raised
                world.hold(way.copy(sprint = true), 1)
                world.assertSound(world.soldier)
                // The first tread is as low as a step, so there he may walk off to the side as well.
                if (!landing.covers(before) && world.floorAt(world.soldier.pos, world.soldier.raised) == 0.0) assertTrue(raised <= stair.step + HAIR)
                before = world.soldier.pos
            }
        }
    }

    @Test
    fun `Stair · from below it is a wall on every side but the foot`() {
        val starts = (0..12).flatMap { listOf(Vec2(89.0, 92.5 + it * 0.5), Vec2(86.0 + it * 0.25, 99.4)) }
        for (at in starts) for (way in ways) for (roll in listOf(false, true)) {
            val world = world(at)
            repeat(40) { tick ->
                val from = world.soldier.pos
                world.hold(way.copy(sprint = true, roll = roll && tick == 3), 1)
                world.assertSound(world.soldier)
                val now = world.soldier
                if (world.onStair(now.pos, now.raised)) assertTrue(from.y < 92.3 + stair.length / stair.treads, "He came on at $from")
                else if (now.pos.y > 92.6) assertTrue(stair.box.gap(now.pos) >= BODY_RADIUS - 1e-6 && landing.box.gap(now.pos) >= BODY_RADIUS - 1e-6, "${now.pos}")
            }
        }
    }

    @Test
    fun `Floor · the gap leads only from the landing to the roof`() {
        val room = world(Vec2(86.0, 98.0))
        val below = world(Vec2(89.5, 98.0))
        val roof = world(Vec2(86.0, 98.0), 3.0)
        repeat(300) {
            for ((world, way) in listOf(room to east, below to west, roof to east)) {
                world.hold(way, 1)
                world.assertSound(world.soldier)
            }
            assertEquals(0.0, room.soldier.raised)
            assertEquals(0.0, below.soldier.raised)
            assertEquals(3.0, roof.soldier.raised)
        }
        assertTrue(room.soldier.pos.x < 86.7 && below.soldier.pos.x > 88.3, "${room.soldier.pos} ${below.soldier.pos}")
        assertTrue(landing.covers(roof.soldier.pos), "He walks out onto the landing and no farther")
        val door = world(Vec2(82.0, 96.15), 3.0)
        door.hold(west, 300)
        assertEquals(3.0, door.soldier.raised)
        assertTrue(roof(door), "He does not step off above the door")
    }

    private fun roof(world: World) = this.roof.covers(world.soldier.pos)

    @Test
    fun `Stair · on it he only walks, and a roll, a climb or a sprint is refused and costs nothing`() {
        for (at in onStair) for (way in listOf(north, south)) {
            val world = world(at, stair.height(at))
            Rules.BASE.step(world, way.copy(sprint = true, roll = true, climb = true))
            assertEquals(null, world.soldier.action)
            assertTrue(world.soldier.gait == Gait.WALK || at.y == 92.3 && way == north)
            assertEquals(Player.STAMINA, world.soldier.stamina)
            assertTrue(distance(at, world.soldier.pos) <= STAIR_SPEED * DT + HAIR)
        }
    }

    @Test
    fun `Stair · he needs 3,4 s for it, up and down, and the step after it has his usual speed again`() {
        for ((start, raised, way) in listOf(Triple(Vec2(87.65, 91.0), 0.0, south), Triple(Vec2(87.65, 98.0), 3.0, north))) {
            for ((input, usual) in listOf(way to Player.RUN, way.copy(my = way.my / 2) to Player.WALK)) {
                val world = world(start, raised)
                val steps = List(160) {
                    val from = world.soldier.pos
                    val on = world.onStair(from, world.soldier.raised)
                    Rules.BASE.step(world, input)
                    on to distance(from, world.soldier.pos) * TICKS_PER_SECOND
                }.dropWhile { !it.first }
                val climb = steps.takeWhile { it.first }
                assertTrue(climb.size in 101..103, "${climb.size} ticks")
                for ((_, speed) in climb) assertEquals(STAIR_SPEED, speed, 1e-6)
                assertEquals(usual, steps[climb.size].second, 1e-6)
            }
            val prone = world(stair.footAt, stair.foot).also { it.soldier.stance = Stance.PRONE }
            assertEquals(Stance.PRONE.row.speed, prone.pace(prone.soldier, Stance.PRONE.row.speed), "Whoever is slower stays slower")
        }
    }

    @Test
    fun `Stair · no roll ends on it or crosses it, wherever it begins`() {
        for (raised in listOf(0.0, 3.0)) for (x in 0..30) for (y in 0..40) {
            val at = Vec2(85.6 + x * 0.13, 90.6 + y * 0.23)
            val spot = world(at, raised)
            if (spot.floorAt(at, raised) != raised || spot.cover.any { it.shape.gap(at) < BODY_RADIUS } || spot.onStair(at, raised)) continue
            for (way in ways) {
                val world = world(at, raised)
                assertTrue(startRoll(world, headingOf(Vec2(way.mx, way.my))))
                while (world.soldier.action is Action.Roll) {
                    world.hold(Input(), 1)
                    world.assertSound(world.soldier)
                    assertTrue(!world.onStair(world.soldier.pos, world.soldier.raised), "From $at to ${world.soldier.pos}")
                    assertEquals(raised, world.soldier.raised)
                }
            }
        }
    }

    @Test
    fun `Stair · the hut wall beside it is no cover, and he may lie down and load there`() {
        val at = Vec2(87.36, 95.0)
        val world = world(at, stair.height(at))
        world.soldier.gun!!.rounds = 1
        repeat(60) { world.hold(Input(aad = true, reload = it == 0, stance = Stance.PRONE), 1) }
        assertEquals(null, world.soldier.shelter)
        assertEquals(Stance.PRONE to at, world.soldier.stance to world.soldier.pos)
        repeat(100) { world.hold(Input(), 1) }
        assertTrue(world.soldier.gun!!.rounds >= Weapon.INSAS.magazine)

        // Whoever comes from cover at the foot lets go of it.
        val below = world(Vec2(87.4, 92.29))
        below.addCover(CoverKind.STONE_WALL_HIGH, Shape.Box(86.0, 91.0, 0.9, 1.3))
        below.hold(Input(aad = true), 10)
        assertTrue(below.soldier.shelter != null)
        below.hold(south.copy(aad = true), 60)
        assertTrue(below.soldier.raised > 0.5 && below.soldier.shelter == null, "${below.soldier.pos}")
    }

    @Test
    fun `Stair · what falls on it lies at its height`() {
        val at = Vec2(87.65, 95.0)
        val world = world(at, stair.height(at))
        world.soldier.ammo.add(Calibre.MM556, 30)
        world.hold(Input(dropPack = DropPack(plainRounds(Calibre.MM556).id, 5)), 1)
        assertEquals(at to stair.height(at), world.items.last().let { it.pos to it.raised })
        world.soldier.hp = 0.0
        world.hold(south, 5)
        assertEquals(Status.LOST to stair.height(world.soldier.pos), world.status to world.soldier.raised)
    }

    @Test
    fun `Stair · two men meet on it and nobody is pushed off or through`() {
        for (mine in listOf(87.36, 87.65, 88.0, 88.29)) for (his in listOf(87.36, 87.65, 88.0, 88.29)) for (way in ways) {
            val world = world(Vec2(mine, 93.0), stair.height(Vec2(mine, 93.0)))
            val top = Vec2(his, 96.5)
            val foe = world.addMan(top, stair.height(top))
            repeat(90) {
                val before = foe.raised
                val moved = slide(world, foe.pos, Vec2(0.0, -STAIR_SPEED * DT), foe.raised)
                foe.pos = moved.end
                foe.raised = moved.raised
                assertTrue(abs(before - foe.raised) <= stair.step)
                val apart = distance(foe.pos, world.soldier.pos)
                world.hold(Input(mx = way.mx, my = 1.0, holdFire = true), 1)
                world.assertSound(world.soldier)
                world.assertSound(foe, "The foe")
                if (world.onStair(world.soldier.pos, world.soldier.raised)) {
                    assertTrue(distance(foe.pos, world.soldier.pos) >= min(apart, 2 * BODY_RADIUS) - 1e-6, "They stand in each other")
                }
            }
        }
    }

    @Test
    fun `Stair · on it he is seen and hit at his height, and nothing goes through the masonry`() {
        val world = world()
        val on = Vec2(87.65, 95.5)
        val height = stair.height(on)
        assertEquals(true, world.open(on, height, Vec2(87.65, 85.0), 0.0), "From below")
        assertEquals(true, world.open(on, height, Vec2(87.65, 98.0), 3.0), "From the landing")
        assertEquals(true, world.open(on, height, Vec2(92.0, 95.5), 0.0), "From the side")
        assertEquals(true, world.open(Vec2(88.2, 98.0), 3.0, Vec2(90.0, 98.0), 0.0), "Down over the edge")
        assertEquals(false, world.open(Vec2(87.65, 90.0), 0.0, Vec2(87.65, 101.0), 0.0), "Through stair and landing")
        assertEquals(false, world.open(Vec2(87.6, 99.6), 0.0, Vec2(90.0, 96.5), 0.0), "Round the back")
        assertEquals(true, world.open(Vec2(86.0, 92.0), 0.0, Vec2(90.0, 93.5), 0.0), "Over the low treads")
        assertEquals(false, world.open(Vec2(86.0, 92.0), 0.0, Vec2(90.0, 93.5), 0.0, Stance.PRONE, Stance.PRONE))
        assertEquals(false, world.open(Vec2(84.0, 98.0), 0.0, Vec2(90.0, 98.0), 0.0), "Out of the room through the landing")
    }

    @Test
    fun `Stair · nobody sees or shoots through the slope under him`() {
        val world = world()
        fun high(x: Double, y: Double) = Vec2(x, y).let { it to stair.height(it) }
        val (low, lowHeight) = high(87.1, 93.0)
        for (mine in Stance.entries) for (his in Stance.entries) {
            assertEquals(false, world.open(low, lowHeight, Vec2(88.65, 97.0), 0.0, mine, his), "$mine and $his")
        }
        val (ninth, height) = high(87.65, 94.85)
        for (stance in Stance.entries) {
            for ((at, raised) in listOf(high(87.65, 92.4), high(87.65, 97.3), Vec2(87.65, 98.0) to 3.0, Vec2(87.65, 91.9) to 0.0)) {
                assertEquals(true, world.open(ninth, height, at, raised, stance, stance), "Along the slope to $at, $stance")
            }
            assertEquals(true, world.open(Vec2(87.65, 98.0), 3.0, Vec2(87.65, 91.9), 0.0, stance, stance), "From the landing to the foot, $stance")
        }
        assertEquals(true, world.open(ninth, height, Vec2(89.0, 94.85), 0.0), "Over the edge")
        assertEquals(true, world.open(Vec2(87.4, 98.0), 3.0, Vec2(90.0, 98.0), 0.0, Stance.PRONE), "He leans over the edge of the landing")
    }

    @Test
    fun `Stair · he slides along its edge and along its side`() {
        val on = world(Vec2(88.25, 93.0), stair.height(Vec2(88.25, 93.0)))
        on.hold(Input(mx = 0.7, my = 0.7), 45)
        assertTrue(on.soldier.pos.y > 94.5, "On it he came to ${on.soldier.pos}")
        val beside = world(Vec2(88.66, 93.5))
        beside.hold(Input(mx = -0.7, my = 0.7), 45)
        assertTrue(beside.soldier.pos.y > 95.5, "Beside it he came to ${beside.soldier.pos}")
    }

    @Test
    fun `Stair · what lands on him moves him along the slope, not off it`() {
        val at = Vec2(87.65, 95.0)
        val world = world(at, stair.height(at))
        world.addCover(CoverKind.SANDBAG_WALL, Shape.Box(87.0, 94.3, 1.3, 0.5))
        assertTrue(comeClear(world))
        assertTrue(world.soldier.raised > stair.height(at))
        world.assertSound(world.soldier)
    }

    @Test
    fun `Stair · he does not climb onto it or against its side`() {
        val bags = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(88.9, 94.0, 0.5, 2.0)))
        fun climbs(vararg decks: Deck): Boolean {
            val world = Scenario("yard", hut.size, Vec2(89.76, 95.0), cover = bags, decks = decks.toList()).world(1)
            Rules.BASE.step(world, Input(mx = -0.1, climb = true))
            return world.soldier.action is Action.Climb
        }
        fun stairAt(x: Double) = stair.copy(box = stair.box.copy(x = x))
        assertEquals(listOf(true, true, false, false), listOf(climbs(), climbs(stairAt(85.0)), climbs(stair), climbs(stairAt(87.5))))
        assertTrue(climbs(roof.copy(box = Shape.Box(85.0, 90.0, 8.0, 10.0))), "In a room he may")
    }

    @Test
    fun `Stair · whatever he does for minutes, he stands on something and in nothing`() {
        val starts = listOf(Vec2(87.65, 91.9) to 0.0, Vec2(84.0, 96.0) to 0.0, Vec2(84.0, 96.0) to 3.0, Vec2(87.65, 98.0) to 3.0, Vec2(87.65, 95.0) to stair.height(Vec2(87.65, 95.0)))
        val seen = hashSetOf<String>()
        for (seed in 1L..40L) {
            val (at, raised) = starts[(seed % starts.size).toInt()]
            val world = world(at, raised)
            val pilot = randomPilot(seed)
            repeat(3000) {
                world.hold(pilot(world), 1)
                world.assertSound(world.soldier)
                val now = world.soldier
                seen += if (world.onStair(now.pos, now.raised)) "stair" else if (now.raised == 3.0) "above" else if (now.pos in roof.box) "room" else "outside"
            }
        }
        assertEquals(setOf("stair", "above", "room", "outside"), seen)
    }

    @Test
    fun `Tread · the picture has flat treads never more than one step from the slope`() {
        val world = world()
        fun top(x: Double, y: Double, near: Double) = world.treadTop(Vec2(x, y), near)
        for (tread in 0 until stair.treads) {
            val y = 92.3 + tread * 0.3
            for (share in listOf(0.0, 0.1, 0.29)) assertEquals((tread + 1) * stair.step, top(87.6, y + share, stair.height(Vec2(87.6, y))), 1e-9, "Tread $tread")
        }
        for (step in 0..5100) {
            val at = Vec2(87.6, 92.3 + step / 1000.0)
            val slope = stair.height(at)
            assertTrue(abs(world.treadTop(at, slope) - slope) <= stair.step + 1e-9, "$at")
        }
        for (step in 0..4000) assertEquals(3.0, top(84.65 + step / 1000.0 * 0.9, 97.4 + step / 4000.0 * 1.3, 2.9), "From roof to landing")
        assertEquals(listOf(0.0, 0.0, 3.0, 0.0), listOf(top(87.6, 92.2, 0.0), top(88.4, 95.0, 1.6), top(84.0, 96.0, 3.0), top(84.0, 96.0, 0.0)))
        assertEquals(3.0, top(87.6, 97.5, 2.5), "The landing, seen from the stair")
        assertEquals(3.0, hut.copy(decks = listOf(stair)).world(1).treadTop(stair.headAt, 2.9), "Its end is the floor, even before anybody builds one")
    }

    @Test
    fun `Stair · it goes up whichever way it is told to`() {
        val box = Shape.Box(20.0, 20.0, 6.0, 6.0)
        for (up in Up.entries) {
            val one = Deck.Stair(box, up, foot = 0.0, head = 3.0, treads = 17)
            val world = Scenario("one", Size(60.0, 60.0), Vec2(1.0, 1.0), decks = listOf(one)).world(1)
            world.soldier.pos = one.footAt
            val way = one.headAt - one.footAt
            assertEquals(6.0, way.length, 1e-9)
            world.hold(Input(mx = way.x / 6, my = way.y / 6), 200)
            // He stops where the next small piece of a step would take him past the end.
            assertEquals(3.0, world.soldier.raised, 0.05)
            assertEquals(0.0, distance(one.headAt, world.soldier.pos), 0.1)
        }
    }

    @Test
    fun `Floor · nobody on a hill sees into the room through the roof`() {
        val hill = Zone(Shape.Box(60.0, 80.0, 18.0, 30.0), Surface.GROUND, 9.0)
        val world = hut.copy(zones = listOf(hill) + hut.zones).world(1)
        assertEquals(true, world.open(Vec2(77.0, 96.2), 0.0, Vec2(84.0, 96.0), 3.0), "The man on the roof")
        assertEquals(false, world.open(Vec2(77.0, 96.2), 0.0, Vec2(84.0, 96.0), 0.0), "The man in the room")
        assertEquals(false, world.open(Vec2(84.0, 96.0), 0.0, Vec2(77.0, 96.2), 0.0), "The man on the hill")
    }

    @Test
    fun `Stair · looking round the corner beside its foot does not cost him his cover`() {
        val world = world(Vec2(86.5, 92.4))
        world.addFoe(FoeKind.BANDOOKCHI, Vec2(91.0, 100.0))
        repeat(20) { Rules.BASE.step(world, Input(aad = true, holdFire = true)) }
        assertEquals(Guard.DUCKED, world.soldier.guard)
        Rules.BASE.step(world, Input(aad = true, blind = true, holdFire = true))
        val blind = blindShooter(world)!!
        assertTrue(blind.pos.x > 86.5 && !world.onStair(blind.pos, blind.raised), "Nor does he fire blind from the stair, but he is at ${blind.pos}")
        repeat(20) { Rules.BASE.step(world, Input(holdFire = true)) }
        assertEquals(Guard.PEEKING, world.soldier.guard, "He looks from ${world.soldier.pos}")
        repeat(20) { Rules.BASE.step(world, Input(aad = true, holdFire = true)) }
        assertEquals(Guard.DUCKED, world.soldier.guard, "He stands at ${world.soldier.pos}")
    }

    @Test
    fun `Deck · a deck far away changes nothing`() {
        for (build in listOf(::takeCover, ::crowd)) for (seed in 1L..6L) {
            val plain = build().world(seed)
            val far = build().copy(decks = listOf(Deck.Stair(Shape.Box(1.0, 1.0, 1.3, 5.1), Up.SOUTH, 0.0, 3.0, 17))).world(seed)
            val pilots = listOf(randomPilot(seed), randomPilot(seed))
            repeat(900) {
                Rules.BASE.step(plain, pilots[0](plain))
                Rules.BASE.step(far, pilots[1](far))
                fun World.men() = Digest().also { digest -> soldier.digest(digest); foes.forEach { it.digest(digest) } }.value
                assertEquals(plain.men(), far.men(), "Seed $seed, tick $it")
            }
        }
    }

    @Test
    fun `Deck · an author is told what is wrong`() {
        fun problems(deck: Deck, scenario: Scenario = hut) = scenario.copy(decks = listOf(deck)).problems()
        assertEquals(emptyList(), hut.problems())
        val wrong = mapOf(
            stair.copy(box = stair.box.copy(y = 108.0)) to "Deck #1 does not fit the map",
            stair.copy(head = 0.0) to "Deck #1 needs a head above its foot",
            stair.copy(foot = -1.0) to "Deck #1 needs a head above its foot",
            stair.copy(head = Double.POSITIVE_INFINITY) to "Deck #1 needs a head above its foot",
            stair.copy(treads = 10) to "Deck #1 needs more treads",
            stair.copy(treads = 60) to "Deck #1 has treads too short for a foot",
            stair.copy(box = stair.box.copy(w = 0.6)) to "Deck #1 is narrower than a man",
            landing.copy(height = 0.0) to "Deck #1 needs a height above the ground",
        )
        for ((deck, words) in wrong) assertEquals(listOf(words), problems(deck))
        val slope = hut.copy(zones = listOf(Zone(Shape.Box(0.0, 0.0, 100.0, 95.0), Surface.SNOW, 2.0)))
        assertEquals(listOf("Deck #1 needs level ground below it"), problems(stair, slope))
        val inside = Vec2(87.65, 95.0)
        val full = hut.copy(
            soldier = inside, foes = listOf(ScenarioFoe(5, FoeKind.PEHREDAR, inside)), items = listOf(ScenarioItem(6, "bandage", inside)),
            civilians = listOf(ScenarioCivilian(7, inside)),
        )
        val names = listOf("Soldier starts", "Foe 5 starts", "Civilian 7 starts", "Item 6 lies")
        assertEquals(names.map { "$it inside deck #1" }, problems(stair, full))
        assertEquals(emptyList(), problems(roof, full.copy(soldier = Vec2(84.0, 96.0))), "A room is below a roof")
    }

    private fun World.addMan(at: Vec2, raised: Double) = foe(addFoe(FoeKind.BANDOOKCHI, hut.soldier))!!.also {
        it.pos = at
        it.raised = raised
    }

    @Test
    fun `Stair · it leads up in all four directions, and from a foot above the ground`() {
        for (up in Up.entries) for (foot in listOf(0.0, 0.8)) {
            val across = up == Up.EAST || up == Up.WEST
            val slope = Deck.Stair(if (across) Shape.Box(20.0, 20.0, 5.1, 1.3) else Shape.Box(20.0, 20.0, 1.3, 5.1), up, foot, foot + 3.0, 17)
            val way = when (up) { Up.NORTH -> Vec2(0.0, -1.0); Up.EAST -> Vec2(1.0, 0.0); Up.SOUTH -> Vec2(0.0, 1.0); Up.WEST -> Vec2(-1.0, 0.0) }
            fun pad(at: Vec2, height: Double) = Deck.Floor(Shape.Box(at.x - 0.65, at.y - 0.65, 1.3, 1.3), height, solid = true)
            val decks = listOf(slope, pad(slope.headAt + way * 0.65, foot + 3.0)) + if (foot > 0.0) listOf(pad(slope.footAt - way * 0.65, foot)) else emptyList()
            val world = Scenario("turned", Size(50.0, 50.0), Vec2(5.0, 5.0), decks = decks).world(1)
            world.soldier.pos = slope.footAt - way * 0.6
            world.soldier.raised = foot
            world.hold(Input(mx = way.x, my = way.y, sprint = true), 30)
            val from = world.soldier.pos
            world.hold(Input(mx = way.x, my = way.y, sprint = true), 30)
            assertEquals(foot + slope.height(world.soldier.pos) - slope.foot, world.soldier.raised, 1e-6)
            assertEquals(STAIR_SPEED, distance(from, world.soldier.pos), 1e-6, "$up")
            world.hold(Input(mx = way.x, my = way.y, sprint = true), 200)
            assertEquals(foot + 3.0, world.soldier.raised, "$up from $foot")
            assertTrue(distance(world.soldier.pos, slope.headAt) <= 1.3 + 1e-6, "$up: he fell off the landing at ${world.soldier.pos}")
        }
    }

    @Test
    fun `Stair · a living man in the middle holds him, and a dead man or one on the ground beside it does not`() {
        fun climbs(foe: Vec2, raised: Double, dead: Boolean = false, x: Double = 87.65): Double {
            val world = world(Vec2(x, 93.0), stair.height(Vec2(x, 93.0)))
            world.addMan(foe, raised).also { if (dead) it.hp = 0.0 }
            world.hold(south.copy(holdFire = true), 150)
            return world.soldier.pos.y
        }
        val tread = Vec2(87.65, 94.85)
        assertEquals(tread.y - 2 * BODY_RADIUS, climbs(tread, stair.height(tread)), 0.06)
        assertTrue(climbs(tread, stair.height(tread), dead = true) > 98.0)
        assertTrue(climbs(Vec2(88.65, 95.5), 0.0, x = 88.2) > 98.0)
        val foe = world().addMan(tread, stair.height(tread))
        assertEquals(STAIR_SPEED, world().pace(foe, 5.0))
    }

    @Test
    fun `Deck · a line ends where it meets the deck, and nowhere beside it`() {
        val world = hut.copy(cover = emptyList()).world(1)
        fun stop(me: Vec2, raised: Double, him: Vec2, hisRaised: Double): Double? {
            world.open(me, raised, him, hisRaised)
            return bulletPath(world, world.soldier, world.foes.single(), penetration = 0).stoppedAt
        }
        // His eyes are 1.6 m up, and so high is the slope 2.72 m from its foot.
        assertEquals((2.3 + 1.6 * 5.1 / 3) / 11, stop(Vec2(87.65, 90.0), 0.0, Vec2(87.65, 101.0), 0.0)!!, 1e-6)
        assertEquals(1.4 / 3, stop(Vec2(84.0, 96.0), 0.0, Vec2(84.0, 96.5), 3.0)!!, 1e-6)
        assertEquals(null, stop(Vec2(81.3, 96.0), 0.0, Vec2(74.0, 96.0), 3.0), "The line is outside before it is above the roof")
        assertEquals(false, world.open(Vec2(87.1, 98.0), 3.0, Vec2(90.0, 98.0), 0.0, Stance.PRONE), "The edge is 1.2 m away, farther than he leans")
        assertEquals(false, world.open(Vec2(88.65, 98.3), 0.0, Vec2(87.0, 99.5), 0.0), "On the ground he leans over nothing, not even a corner so near")
    }

    @Test
    fun `Deck · somebody whom something else has lifted walks on at his height`() {
        val world = world(Vec2(20.0, 20.0), 3.0)
        world.hold(east, 60)
        assertTrue(world.soldier.pos.x > 24.0, "${world.soldier.pos}")
        assertEquals(3.0, world.soldier.raised)
    }

    @Test
    fun `Deck · a roll off a low floor ends on the ground`() {
        val floor = Deck.Floor(Shape.Box(18.0, 18.0, 4.0, 4.0), 0.15)
        val world = hut.copy(cover = emptyList(), decks = listOf(stair, floor)).world(1)
        world.soldier.pos = Vec2(21.0, 20.0)
        world.soldier.raised = 0.15
        world.hold(Input(mx = 1.0, roll = true), 1)
        world.hold(Input(), ROLL_TICKS)
        assertTrue(world.soldier.pos.x > 22.0, "${world.soldier.pos}")
        assertEquals(0.0, world.soldier.raised)
    }

    @Test
    fun `Deck · who climbs over a wall below a floor as high as the wall comes down below the floor`() {
        val wall = ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(20.5, 18.0, 0.5, 4.0))
        val floor = Deck.Floor(Shape.Box(20.0, 18.0, 4.0, 4.0), CoverHeight.LOW.metres)
        val world = Scenario("low", Size(50.0, 50.0), Vec2(20.1, 20.0), listOf(wall), decks = listOf(floor)).world(1)
        Rules.BASE.step(world, Input(mx = 1.0, climb = true))
        repeat(CLIMB_TICKS) { Rules.BASE.step(world, Input()) }
        assertTrue(world.soldier.pos.x > 21.0, "${world.soldier.pos}")
        assertEquals(0.0, world.soldier.raised)
    }

    /** Who looks for a place to put somebody or something asks this, and addFoe throws where there is none. */
    @Test
    fun `Deck · there is no floor inside masonry, and otherwise the one nearest to the feet`() {
        val world = world()
        val slope = Vec2(87.65, 96.0)
        val room = Vec2(84.0, 96.0)
        assertEquals(listOf(null, null), listOf(slope, Vec2(87.65, 98.0)).map { world.floorAt(it, 0.0) }, "Inside the slope and the landing")
        assertEquals(stair.height(slope), world.floorAt(slope, stair.height(slope)))
        assertEquals(listOf(0.0, 0.0, 3.0), listOf(world.floorAt(Vec2(88.65, 96.0), 0.0), world.floorAt(room, 0.0), world.floorAt(room, 3.0)))
    }

    @Test
    fun `Deck · nobody is put inside masonry while the game runs`() {
        val world = world()
        val refusal = assertFailsWith<IllegalArgumentException> { world.addFoe(FoeKind.BANDOOKCHI, Vec2(87.65, 98.0)) }
        assertEquals("Foe ${world.nextId} starts inside deck #2", refusal.message)
        assertEquals(emptyList(), world.foes)
        world.addFoe(FoeKind.BANDOOKCHI, Vec2(84.0, 96.0))
        assertEquals(1, world.foes.size, "The room below the roof is free")
    }

    @Test
    fun `Deck · a rise anywhere below a deck is refused, unless a zone on top of it hides it`() {
        fun problems(vararg zones: Zone) = hut.copy(zones = zones.toList()).problems()
        val rise = Zone(Shape.Box(83.0, 95.0, 1.0, 1.0), Surface.GROUND, 1.0)
        val yard = Zone(Shape.Box(70.0, 80.0, 30.0, 25.0), Surface.GROUND, 4.0)
        assertEquals(listOf("Deck #3 needs level ground below it"), problems(rise))
        assertEquals(listOf("Deck #3 needs level ground below it"), problems(rise, yard))
        assertEquals(emptyList(), problems(yard, rise))
    }
}
