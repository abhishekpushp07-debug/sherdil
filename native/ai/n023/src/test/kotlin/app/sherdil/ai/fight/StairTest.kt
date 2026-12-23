package app.sherdil.ai.fight

import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Walk
import app.sherdil.ai.minds.mindOf
import app.sherdil.rules.Civilian
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Deck
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Surface
import app.sherdil.rules.Up
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.floorAt
import app.sherdil.rules.onStair
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The hut of the rules' DecksTest: a room with its door in the west, a roof, and a stair along the east wall. */
class StairTest {
    private val stair = Deck.Stair(Shape.Box(87.0, 92.3, 1.3, 5.1), Up.SOUTH, foot = 0.0, head = 3.0, treads = 17)
    private val landing = Deck.Floor(Shape.Box(87.0, 97.4, 1.3, 1.3), height = 3.0, solid = true)
    private val roof = Deck.Floor(Shape.Box(81.0, 93.0, 6.0, 6.0), height = 3.0)
    private val walls = listOf(
        Shape.Box(81.0, 93.0, 6.0, 0.3), Shape.Box(81.0, 98.7, 6.0, 0.3), Shape.Box(81.0, 93.3, 0.3, 2.1), Shape.Box(81.0, 96.9, 0.3, 1.8),
        Shape.Box(86.7, 93.3, 0.3, 4.1),
    )
    private val north = Vec2(87.65, 88.0)
    private val west = Vec2(75.0, 95.0)
    private val east = Vec2(92.0, 95.0)

    /** On the roof or in the room under it. */
    private val inside = Vec2(83.0, 95.0)

    private fun hut(vararg men: Pair<Vec2, Double>) = Scenario(
        "hut", Size(100.0, 110.0), Vec2(5.0, 5.0),
        cover = walls.map { ScenarioCover(CoverKind.BRICK_WALL, it) },
        foes = List(men.size) { ScenarioFoe(100L + it, FoeKind.BANDOOKCHI, Vec2(10.0 + it, 10.0)) },
        zones = listOf(Zone(Shape.Box(0.0, 0.0, 100.0, 110.0), Surface.GROUND, 4.0)),
        decks = listOf(stair, landing, roof),
    ).world(1).also {
        for ((foe, man) in it.foes.zip(men)) {
            foe.pos = man.first
            foe.raised = man.second
        }
    }

    private fun World.go(foe: Foe, to: Vec2, raised: Double?): Walk {
        val before = foe.pos
        val height = foe.raised
        val pace = if (onStair(before, height)) 1.5 else foe.kind.speed
        val walk = followPath(this, foe, to, foe.kind.speed, raised)
        assertEquals(floorAt(foe.pos, foe.raised), foe.raised, "He hangs in the air at ${foe.pos}")
        assertTrue(abs(foe.raised - height) <= stair.step + 1e-9, "From $height to ${foe.raised} at ${foe.pos}")
        assertTrue(distance(before, foe.pos) <= pace * DT + 1e-9, "He runs at $before")
        return walk
    }

    private fun World.search() = Fighting.attach(this).search(this)

    private fun walks(from: Vec2, fromHeight: Double, to: Vec2, toHeight: Double, raised: Double? = toHeight): Int {
        val world = hut(from to fromHeight)
        val foe = world.foes[0]
        repeat(900) { tick ->
            val walk = world.go(foe, to, raised)
            world.search()
            if (walk == Walk.ARRIVED) {
                assertTrue(distance(foe.pos, to) < 0.01 && abs(foe.raised - toHeight) < 0.01, "He says he is there at ${foe.pos}, ${foe.raised} m up")
                return tick
            }
            assertEquals(Walk.WALKING, walk, "Tick $tick at ${foe.pos}, ${foe.raised} m up")
        }
        error("Not there in 30 s: ${foe.pos}, ${foe.raised} m up")
    }

    @Test
    fun `Stair · on the ground he goes round the stair`() {
        walks(west, 0.0, east, 0.0)
        walks(east, 0.0, west, 0.0)
        walks(Vec2(87.65, 100.0), 0.0, north, 0.0)
    }

    @Test
    fun `Stair · he finds the way up to the roof and down again`() {
        for (yard in listOf(north, west, east)) {
            walks(yard, 0.0, inside, 3.0)
            walks(inside, 3.0, yard, 0.0)
            walks(yard, 0.0, Vec2(87.65, 98.0), 3.0)
        }
        // Half way up the stair, and from there both ways.
        val half = Vec2(87.65, 94.85)
        val height = stair.height(half)
        walks(west, 0.0, half, height)
        walks(half, height, inside, 3.0)
        walks(half, height, west, 0.0)
    }

    @Test
    fun `Stair · roof and room are two places`() {
        val room = walks(inside, 3.0, inside, 0.0)
        val roof = walks(inside, 0.0, inside, 3.0)
        assertTrue(room > 200 && roof > 200, "$room and $roof ticks for a way of 25 m")
        // Without a height he takes the floor nearest to his own.
        assertTrue(walks(inside, 3.0, Vec2(85.0, 95.0), 3.0, raised = null) < 60)
        walks(west, 0.0, inside, 0.0, raised = null)
        walks(inside, 3.0, west, 0.0, raised = null)
    }

    @Test
    fun `Stair · from anywhere to anywhere`() {
        val world = hut()
        fun stands(at: Vec2, raised: Double) = world.floorAt(at, raised) == raised && gridOf(world).pieces.none { (raised == 0.0 || it.id >= 0) && it.touches(at, at) }
        val places = buildList {
            for (x in 0..28) for (y in 0..28) {
                val at = Vec2(79.0 + x * 0.37, 90.5 + y * 0.37)
                for (raised in listOf(0.0, 3.0, stair.height(at))) if (stands(at, raised)) add(at to raised)
            }
        }
        val rng = java.util.Random(7)
        var climbs = 0
        repeat(400) {
            val (from, to) = places[rng.nextInt(places.size)] to places[rng.nextInt(places.size)]
            if (from == to) return@repeat
            if (from.second != to.second) climbs++
            walks(from.first, from.second, to.first, to.second)
        }
        assertTrue(climbs > 100, "$climbs ways up or down")
    }

    @Test
    fun `Stair · without a stair there is no way up`() {
        val world = Scenario(
            "stage", Size(40.0, 40.0), Vec2(2.0, 2.0), foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(10.0, 20.0))),
            decks = listOf(Deck.Floor(Shape.Box(18.0, 18.0, 4.0, 4.0), height = 2.0, solid = true)),
        ).world(1)
        val foe = world.foes[0]
        assertEquals(Walk.STUCK, followPath(world, foe, Vec2(20.0, 20.0), 3.0, raised = 2.0))
        assertEquals(Vec2(10.0, 20.0), foe.pos)
    }

    @Test
    fun `Stair · a copy goes on in the same way from every tick`() {
        val world = hut(west to 0.0)
        repeat(700) { tick ->
            val copy = if (tick % 7 == 0) world.copy() else null
            for (one in listOfNotNull(world, copy)) {
                one.go(one.foes[0], inside, 3.0)
                one.search()
            }
            if (copy != null) assertEquals(world.fingerprint(), copy.fingerprint(), "Tick $tick")
        }
        assertEquals(3.0, world.foes[0].raised)
    }

    @Test
    fun `Stair · two men who meet on the stair both get by`() {
        val world = hut(north to 0.0, Vec2(86.0, 98.0) to 3.0)
        val (up, down) = world.foes
        val there = mutableSetOf<Long>()
        repeat(1800) {
            if (world.go(up, inside, 3.0) == Walk.ARRIVED) there += up.id
            if (world.go(down, west, 0.0) == Walk.ARRIVED) there += down.id
            world.search()
        }
        assertEquals(setOf(up.id, down.id), there, "${up.pos} ${up.raised}, ${down.pos} ${down.raised}")
    }

    @Test
    fun `Stair · four go up while four come down`() {
        val men = List(4) { Vec2(86.0 + it, 89.0) to 0.0 } + List(4) { Vec2(82.0 + it, 97.5) to 3.0 }
        val world = hut(*men.toTypedArray())
        val there = mutableSetOf<Long>()
        repeat(2700) {
            for ((index, foe) in world.foes.withIndex()) if (foe.id !in there) {
                val walk = if (index < 4) world.go(foe, Vec2(82.0 + index, 94.0), 3.0) else world.go(foe, Vec2(76.0, 90.0 + index), 0.0)
                if (walk == Walk.ARRIVED) there += foe.id
            }
            world.search()
        }
        assertEquals(8, there.size, world.foes.joinToString { "${it.id} ${it.pos} ${it.raised}" })
    }

    @Test
    fun `Stair · he steps round a dead man on the stair`() {
        val body = Vec2(87.7, 94.8)
        val world = hut(north to 0.0, body to stair.height(body))
        world.foes[1].hp = 0.0
        var aside = 0.0
        repeat(900) {
            val walk = world.go(world.foes[0], inside, 3.0)
            if (world.foes[0].raised in 0.5..2.5) aside = maxOf(aside, abs(world.foes[0].pos.x - 87.65))
            if (walk == Walk.ARRIVED) return assertTrue(aside > 0.1, "He went only $aside m aside")
            world.search()
        }
        error("He is still at ${world.foes[0].pos}")
    }

    @Test
    fun `Stair · whoever stands on another floor is not in his way`() {
        // The soldier stands on the roof, straight above the place in the room, and a civilian in the room under a place on the roof.
        val world = hut(west to 0.0, Vec2(86.0, 95.0) to 3.0)
        world.soldier.pos = inside
        world.soldier.raised = 3.0
        world.civilians += Civilian(900, Vec2(84.5, 97.0))
        val (below, above) = world.foes
        // Only a man in a fight leaves a civilian his place.
        Fighting.attach(world)[above].plan = Plan(Step.RUN, ready = 0)
        val there = mutableSetOf<Long>()
        repeat(600) {
            if (below.id !in there && world.go(below, inside, 0.0) == Walk.ARRIVED) there += below.id
            if (above.id !in there && world.go(above, Vec2(84.5, 97.0), 3.0) == Walk.ARRIVED) there += above.id
            world.search()
        }
        assertEquals(inside, below.pos)
        assertEquals(Vec2(84.5, 97.0), above.pos)
        // On his own floor the soldier keeps his place.
        world.soldier.raised = 0.0
        world.soldier.pos = Vec2(84.0, 96.5)
        repeat(300) {
            world.go(below, Vec2(84.0, 96.5), 0.0)
            world.search()
        }
        assertTrue(distance(below.pos, world.soldier.pos) >= 0.69, "${below.pos}")
    }

    /** Two stairs, and the way to each leads first towards the other. */
    @Test
    fun `Stair · he keeps to the stair he has chosen`() {
        val sheet = CoverKind.BRICK_WALL
        val world = Scenario(
            "yard", Size(40.0, 32.0), Vec2(35.0, 2.0), foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(19.0, 15.0))),
            cover = listOf(ScenarioCover(sheet, Shape.Box(2.0, 10.0, 28.0, 0.3)), ScenarioCover(sheet, Shape.Box(10.0, 20.0, 28.0, 0.3))),
            decks = listOf(
                Deck.Floor(Shape.Box(0.0, 0.0, 2.0, 32.0), 3.0, solid = true), Deck.Floor(Shape.Box(38.0, 0.0, 2.0, 32.0), 3.0, solid = true),
                Deck.Floor(Shape.Box(2.0, 30.0, 36.0, 2.0), 3.0, solid = true),
                Deck.Stair(Shape.Box(2.0, 4.0, 5.0, 2.0), Up.WEST, 0.0, 3.0, 17), Deck.Stair(Shape.Box(33.0, 24.0, 5.0, 2.0), Up.EAST, 0.0, 3.0, 17),
            ),
        ).world(1)
        val foe = world.foes[0]
        repeat(1800) {
            if (world.go(foe, Vec2(7.4, 31.0), 3.0) == Walk.ARRIVED) return
            world.search()
        }
        error("He is still at ${foe.pos}, ${foe.raised} m up")
    }

    @Test
    fun `Stair · a saved man goes on up the stair`() {
        val world = hut(north to 0.0)
        repeat(80) {
            world.go(world.foes[0], inside, 3.0)
            world.search()
        }
        assertTrue(world.foes[0].raised in 0.5..2.9, "${world.foes[0].raised} m up")
        val loaded = world.copy()
        val bytes = SaveWriter().also { FightingCodec.write(Fighting.of(world), it) }.done()
        loaded.parts[PART] = FightingCodec.read(SaveReader(bytes), FightingCodec.version)
        repeat(300) {
            for (one in listOf(world, loaded)) {
                one.go(one.foes[0], inside, 3.0)
                one.search()
            }
            assertEquals(world.fingerprint(), loaded.fingerprint())
        }
        assertEquals(inside, loaded.foes[0].pos)
    }

    /** The soldier stands above the door and a man in the yard sees him. Then he is somewhere else. */
    private fun seenAt(at: Vec2, raised: Double) = hut(Vec2(70.0, 96.15) to 0.0).also { it.sees(at, raised) }

    private fun World.sees(at: Vec2, raised: Double) {
        val world = this
        val rules = Rules.BASE.withFighting()
        world.foes[0].heading = PI / 2
        world.soldier.pos = at
        world.soldier.raised = raised
        repeat(90) {
            world.soldier.hp = 1e6
            rules.step(world, Input(holdFire = true))
        }
        assertEquals(State.Combat(at), mindOf(world, world.foes[0]).state)
        world.foes[0].pos = Vec2(70.0, 96.15)
    }

    private fun World.blindHits(at: Vec2): Int {
        val foe = foes[0]
        val gun = Fighting.of(this).gunOf(this, foe)
        return (1..1500).count {
            events.clear()
            soldier.hp = 1e6
            blindRound(this, foe, gun, at)
            events.any { it is Event.Hit }
        }
    }

    @Test
    fun `Stair · blind fire goes to the height at which he was seen`() {
        val edge = Vec2(81.6, 94.5)
        val world = seenAt(edge, 3.0)
        val foe = world.foes[0]
        val gun = Fighting.of(world).gunOf(world, foe)
        assertTrue(blindChance(world, foe, gun, edge) > 0.0, "He can reach the edge of the roof")
        assertTrue(world.blindHits(edge) > 10)
        // Behind the wall under it, or anywhere else, nobody knows of him.
        world.soldier.pos = Vec2(5.0, 5.0)
        world.soldier.raised = 0.0
        assertTrue(blindChance(world, foe, gun, edge) > 0.0)
        assertEquals(0, world.blindHits(edge))
        assertEquals(0.0, blindChance(world, foe, gun, Vec2(83.0, 94.5)), "Of another place he knows no height, and there the wall is in the way")
    }

    @Test
    fun `Stair · a blind round hits nobody on another floor`() {
        val door = Vec2(81.6, 96.15)
        val room = seenAt(door, 0.0)
        assertTrue(room.blindHits(door) > 10)
        room.soldier.raised = 3.0
        assertEquals(0, room.blindHits(door))
        val roof = seenAt(door, 3.0)
        assertTrue(roof.blindHits(door) > 10)
        roof.soldier.raised = 0.0
        assertEquals(0, roof.blindHits(door))
        // Once he has seen him below, that is what counts.
        roof.sees(door, 0.0)
        assertTrue(roof.blindHits(door) > 10)
    }
}
