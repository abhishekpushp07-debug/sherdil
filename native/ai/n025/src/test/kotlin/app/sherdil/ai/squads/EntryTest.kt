package app.sherdil.ai.squads

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.lineOfSight
import com.google.gson.JsonParser
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EntryTest {
    /** The soldier stands at 200, 200 on open ground, with whatever cover the test needs. */
    private fun field(vararg cover: Pair<CoverKind, Shape>, weather: Weather = Weather.CLEAR, level: Difficulty = Difficulty.JAWAN) = Scenario(
        "field", Size(400.0, 400.0), soldier = Vec2(200.0, 200.0), cover = cover.map { ScenarioCover(it.first, it.second) }, weather = weather,
    ).world(seed = 7, Options(level))

    private fun north(metres: Double) = Vec2(200.0, 200.0 - metres)

    @Test
    fun `Squad · the entry is far and unseen`() {
        val authored = JsonParser.parseString(Path.of(System.getProperty("repo"), "design2/view.json").readText()).asJsonObject.getAsJsonObject("entry")
        assertEquals(authored.get("min_m").asDouble, Entry.MIN_METRES)
        assertEquals(authored.get("sight_m").asDouble, Entry.SIGHT_METRES)

        // Whatever the soldier does and whatever the weather, the answers stay the same.
        fun check(world: World, expected: Map<Vec2, Boolean>) {
            for (heading in 0..3) for (stance in Stance.entries) {
                world.soldier.heading = heading * PI / 2
                world.soldier.stance = stance
                for ((point, fair) in expected) assertEquals(fair, fairPoint(world, point), "$point, heading $heading, $stance")
            }
        }
        for (weather in Weather.entries) {
            check(
                field(weather = weather),
                mapOf(
                    north(0.0) to false, north(24.0) to false, north(60.0) to false, north(149.0) to false,
                    north(150.0) to false, north(151.0) to true, north(200.0) to true, north(200.5) to false,
                    Vec2(200.0, Double.NaN) to false,
                ),
            )
            val behindWall = mapOf(north(24.0) to false, north(25.0) to true, north(26.0) to true, north(60.0) to true, Vec2(200.0, 260.0) to false)
            check(field(CoverKind.STONE_WALL_HIGH to Shape.Box(150.0, 180.0, 100.0, 1.0), weather = weather), behindWall)
        }
        check(field(CoverKind.SANDBAG_WALL to Shape.Box(150.0, 180.0, 100.0, 1.0)), mapOf(north(60.0) to false))

        val boulder = field(CoverKind.BOULDER to Shape.Circle(200.0, 100.0, 5.0), CoverKind.BOULDER to Shape.Circle(200.0, 20.0, 5.0))
        check(boulder, mapOf(north(95.0) to false, north(100.0) to false, north(180.0) to false, north(106.0) to true))
        // He stands at the edge of a bank. Low cover below it hides a man from someone a little higher, yet he looks out over it.
        fun bank(top: Shape) = Scenario(
            "bank", Size(400.0, 400.0), soldier = Vec2(200.0, 200.0),
            cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(150.0, 175.4, 100.0, 1.0))),
            zones = listOf(
                Zone(top, Surface.GROUND, ground = 2.9),
                Zone(Shape.Box(150.0, 175.0, 100.0, 2.0), Surface.GROUND, ground = 0.7),
            ),
        ).world(seed = 7)
        val edge = bank(Shape.Box(100.0, 199.0, 200.0, 31.0))
        assertFalse(lineOfSight(edge, edge.soldier.pos, 1.6, north(26.0), 1.6))
        check(edge, mapOf(north(26.0) to false))
        // When he stands 20 m back from the edge, the hill itself hides the man below.
        check(bank(Shape.Box(100.0, 180.0, 200.0, 50.0)), mapOf(north(26.0) to true))
    }

    @Test
    fun `Squad · a squad comes in once at a fair entry`() {
        val wall = CoverKind.BRICK_WALL to Shape.Box(195.0, 260.0, 10.0, 1.0)
        val seen = north(60.0)
        val hidden = Vec2(200.0, 270.0)
        fun squad(vararg entries: Vec2, men: Int = 1, caller: Vec2 = seen) = DueSquad(id = 40, caller, entries.toList(), men, since = 0)

        assertEquals(listOf(hidden), fairEntry(field(wall), squad(seen, hidden)), "The nearer entry is in plain sight")
        assertNull(fairEntry(field(wall), squad(seen, north(20.0))))
        assertNull(fairEntry(field(wall), squad()))
        assertEquals(listOf(north(160.0)), fairEntry(field(), squad(seen, north(160.0))))
        val farther = north(170.0)
        assertEquals(listOf(farther), fairEntry(field(), squad(north(160.0), farther, caller = north(200.0))), "Nearest the caller, not the soldier")

        // Help that is due waits on the list. Only arrive brings it, and only once.
        val world = field(wall)
        val rules = Rules.BASE.withSquads()
        rules.step(world, Input())
        val kinds = listOf(FoeKind.RADIOWALA, FoeKind.BANDOOKCHI, FoeKind.DHAAVA)
        val first = expectSquad(world, kinds, caller = seen, entries = listOf(seen, hidden))
        val second = expectSquad(world, listOf(FoeKind.SARDAR), caller = seen, entries = listOf(hidden), optional = false)
        assertEquals(DueSquad(first.id, seen, listOf(seen, hidden), men = 3, since = 1, optional = true), first)
        assertEquals(listOf(first, second), Squads.of(world).due)
        rules.step(world, Input())
        assertTrue(world.foes.isEmpty(), "Nobody comes by himself")
        val copy = world.copy()
        assertEquals(world.fingerprint(), copy.fingerprint())

        val spots = assertNotNull(fairEntry(world, first))
        assertFailsWith<IllegalArgumentException> { arrive(world, first, spots.take(2)) }
        assertFailsWith<IllegalArgumentException>("The list counts, not the caller's copy") { arrive(world, first.copy(men = 1), spots.take(1)) }
        assertEquals(listOf(first, second), Squads.of(world).due)
        arrive(world, first, spots)
        arrive(world, first, spots)
        assertEquals(kinds.zip(spots), world.foes.map { it.kind to it.pos })
        assertEquals(hidden, spots.first())
        assertEquals(listOf(Arrived(first.id, hidden)), world.events.filterIsInstance<Arrived>())
        assertEquals(listOf(second), Squads.of(world).due)
        assertNotEquals(world.fingerprint(), copy.fingerprint())
        assertEquals(listOf(first, second), Squads.of(copy).due, "The copy still waits for both")

        // They are one squad with their own jobs, and a newcomer from elsewhere does not get the id that is still waiting.
        val squad = Squads.of(world).all.single()
        assertEquals(first.id, squad.id)
        assertEquals(world.foes.map { it.id }, squad.members.map { it.id })
        assertEquals(kinds.map { it.squad }, squad.members.map { it.job })
        val stranger = world.addFoe(FoeKind.PEHREDAR, Vec2(20.0, 20.0))
        rules.step(world, Input())
        assertEquals(3, Squads.of(world).all.map { it.id }.plus(second.id).distinct().size)
        assertEquals(1, Squads.of(world)[world.foe(stranger)!!]?.members?.size)
        arrive(world, second, assertNotNull(fairEntry(world, second)))
        assertEquals(FoeKind.SARDAR, world.foes.last().kind)
        assertTrue(Squads.of(world).due.isEmpty())
    }

    @Test
    fun `Squad · every man of a squad gets his own fair place`() {
        val entry = Vec2(200.0, 270.0)
        // The wall hides the entry and only some of the ground round it.
        val narrow = field(CoverKind.BRICK_WALL to Shape.Box(199.0, 266.0, 2.0, 1.0))
        assertTrue(fairPoint(narrow, entry) && !fairPoint(narrow, Vec2(202.0, 270.0)))
        val spots = assertNotNull(fairEntry(narrow, DueSquad(1, entry, listOf(entry), men = 3, since = 0)))
        assertEquals(3, spots.size)
        assertTrue(spots.all { fairPoint(narrow, it) })
        val next = fairEntry(narrow, DueSquad(1, entry, listOf(entry, north(180.0)), men = 9, since = 0))
        assertEquals(north(180.0), next?.first(), "Nine do not fit there, so all use the next entry")

        val cut = field(CoverKind.BRICK_WALL to Shape.Box(150.0, 266.0, 100.0, 1.0), CoverKind.FENCE to Shape.Box(150.0, 271.0, 100.0, 0.4))
        assertTrue(assertNotNull(fairEntry(cut, DueSquad(1, entry, listOf(entry), men = 6, since = 0))).all { it.y < 271.0 }, "Nobody lands beyond the fence")

        val wide = field(CoverKind.BRICK_WALL to Shape.Box(150.0, 266.0, 100.0, 1.0))
        repeat(2) { expectSquad(wide, List(5) { FoeKind.BANDOOKCHI }, caller = entry, entries = listOf(entry)) }
        for (due in Squads.of(wide).due) arrive(wide, due, assertNotNull(fairEntry(wide, due)))
        assertEquals(10, wide.foes.size)
        for (man in wide.foes) {
            assertTrue(fairPoint(wide, man.pos))
            assertTrue(wide.foes.none { it !== man && distance(it.pos, man.pos) < 2 * BODY_RADIUS }, "Nobody arrives on top of another")
        }
    }

    @Test
    fun `Squad · a roof shows him places that a wall hides from the ground`() {
        val world = field(CoverKind.HUT_WALL to Shape.Box(170.0, 197.0, 60.0, 0.3))
        assertTrue(fairPoint(world, north(40.0)))
        world.soldier.raised = 3.0
        assertFalse(fairPoint(world, north(40.0)))
    }

    @Test
    fun `Squad · everything about a squad on its way is part of the state`() {
        val here = Vec2(10.0, 10.0)
        val there = Vec2(20.0, 20.0)
        fun print(kind: FoeKind = FoeKind.DHAAVA, caller: Vec2 = here, entry: Vec2 = here, optional: Boolean = true, late: Boolean = false): String {
            val world = field()
            val due = expectSquad(world, listOf(kind), caller, listOf(entry), optional)
            assertEquals(optional, due.optional)
            if (late) Squads.of(world).waiting.replaceAll { it.copy(since = 5) }
            return world.fingerprint()
        }
        val prints = listOf(print(), print(FoeKind.SARDAR), print(caller = there), print(entry = there), print(optional = false), print(late = true))
        assertEquals(prints.size, prints.toSet().size)
    }

    @Test
    fun `Squad · a squad on its way does not change with the lists it was made from`() {
        val world = field()
        val kinds = mutableListOf(FoeKind.SARDAR, FoeKind.DHAAVA)
        val entries = mutableListOf(Vec2(10.0, 20.0))
        val due = expectSquad(world, kinds, caller = Vec2(5.0, 6.0), entries)
        kinds += FoeKind.BANDOOKCHI
        entries += Vec2(30.0, 40.0)
        assertEquals(listOf(Vec2(10.0, 20.0)) to 2, due.entries to Squads.of(world).due.single().men)
        assertEquals(listOf(due), Squads.of(world).due)
    }
}
