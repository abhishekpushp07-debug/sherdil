package app.sherdil.ai.minds

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Options
import app.sherdil.rules.Routine
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.minus
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Men who share a beat, and everybody's own piece of ground at the start of a scenario. */
class LaneTest {
    private val straight = listOf(Vec2(10.0, 20.0), Vec2(30.0, 20.0))
    private val corner = listOf(Vec2(10.0, 20.0), Vec2(25.0, 20.0), Vec2(25.0, 35.0))
    private val well = Place("well", Vec2(20.0, 20.0))

    private fun man(id: Long, x: Double, y: Double, routine: Routine = Routine.Stand) = ScenarioFoe(id, FoeKind.PEHREDAR, Vec2(x, y), routine)

    /** The soldier is too far away to shoot at anyone. */
    private fun scenario(foes: List<ScenarioFoe>, walls: List<Shape> = emptyList(), roster: Roster? = null) = Scenario(
        "lanes", Size(200.0, 200.0), Vec2(199.0, 199.0), foes = foes, cover = walls.map { ScenarioCover(CoverKind.BRICK_WALL, it) }, setups = listOfNotNull(roster),
    )

    /** One man on a beat and his copies, who start in a row before the first stop. */
    private fun beat(stops: List<Vec2>, copies: Int, walls: List<Shape> = emptyList()): Scenario {
        val places = stops.mapIndexed { index, at -> Place("$index", at) }
        val roster = Roster(places, mapOf(1L to Duty.Patrol(places.map { it.id })))
        val more = (1..copies).associate { 10L + it to 1L }
        val foes = (listOf(1L) + more.keys).mapIndexed { index, id -> man(id, stops[0].x - 2.0 * index, stops[0].y) }
        return scenario(foes, walls, roster.withMen(emptySet(), more))
    }

    /** The ticks in which two of them touch. */
    private fun World.touching(ticks: Int) = (0 until ticks).filter {
        play()
        foes.any { a -> foes.any { b -> a.id < b.id && distance(a.pos, b.pos) < 2 * BODY_RADIUS } }
    }

    @Test
    fun `Lanes · beside a wall every man has a lane of his own`() {
        for (wall in listOf(Shape.Box(5.0, 19.0, 30.0, 0.4), Shape.Box(5.0, 20.6, 30.0, 0.4))) for (copies in 1..2) {
            val scenario = beat(straight, copies, listOf(wall))
            assertEquals(emptyList(), scenario.problems())
            val world = scenario.world(1)
            val touching = world.touching(3000)
            assertTrue(touching.all { it < 60 }, "$wall, $copies copies: they touch at $touching")
            assertTrue(world.foes.all { world.mind(it).duty is Duty.Patrol })
        }
    }

    @Test
    fun `Lanes · on a beat with corners every leg has its own lane`() {
        for (copies in 1..2) {
            val world = beat(corner, copies).world(1)
            val routes = world.foes.map { world.mind(it).route }
            assertEquals(copies + 1, routes.toSet().size)
            for (a in routes) for (b in routes) if (a != b) {
                val apart = b[0] - a[0]
                // The way back from the last stop to the first is a leg too.
                for (leg in listOf(Vec2(1.0, 0.0), Vec2(0.0, 1.0), Vec2(sqrt(0.5), sqrt(0.5)))) {
                    assertTrue(abs(leg.x * apart.y - leg.y * apart.x) >= 0.8 - 1e-9, "$a and $b lie on one line")
                }
            }
            // The lanes cross at a corner, so two men can brush past each other there.
            val touching = world.touching(3000)
            assertTrue(touching.size <= 60, "$copies copies: they touch for ${touching.size} ticks")
        }
    }

    @Test
    fun `Lanes · two men with the same routine walk side by side too`() {
        for (late in listOf(null, 3L, 5L)) {
            val world = scenario(listOf(man(5, 10.0, 20.0, Routine.Patrol(straight)), man(3, 8.0, 20.0, Routine.Patrol(straight.toList())))).world(1)
            if (late != null) {
                // Whoever comes near first, the lanes are the same.
                world.sense(world.foe(late)!!).far = true
                world.play(2)
                world.sense(world.foe(late)!!).far = false
            }
            val touching = world.touching(3000)
            assertTrue(touching.all { it < 60 }, "They touch at $touching")
            assertEquals(straight, world.mind(world.foe(3)!!).route, "The lower number keeps the author's line")
        }
    }

    @Test
    fun `Lanes · in a corridor for one man the second stands where he starts`() {
        val walls = listOf(Shape.Box(9.0, 19.2, 30.0, 0.4), Shape.Box(9.0, 20.4, 30.0, 0.4))
        val copy = beat(straight, 1, walls).copy(level = Difficulty.SHERDIL)
        assertEquals(emptyList(), copy.problems())
        val pair = scenario(listOf(man(3, 10.0, 20.0, Routine.Patrol(straight)), man(5, 8.0, 20.0, Routine.Patrol(straight))), walls)
        for (world in listOf(copy.world(1, Options(difficulty = Difficulty.SHERDIL)), pair.world(1))) {
            world.play(1500)
            assertEquals(Vec2(8.0, 20.0), world.foes[1].pos)
        }
    }

    @Test
    fun `Lanes · a copy goes to the nearest point of his lane and not along the line of the first man`() {
        val scenario = beat(straight, 1).let { it.copy(foes = listOf(it.foes[0], it.foes[1].copy(pos = Vec2(20.0, 20.0)))) }
        val world = scenario.world(1)
        world.play(60)
        assertEquals(0.8, abs(world.foes[1].pos.y - 20.0), 0.01)
        assertTrue(world.foes[1].pos.x in 20.0..23.0)
        assertEquals(emptyList(), world.touching(3000))

        // Far away he walks the same way, and a copy of the world remembers it.
        val young = scenario.world(1)
        young.play(5)
        val twin = young.copy()
        assertEquals(young.play(200), twin.play(200))
        assertEquals(young.fingerprint(), twin.fingerprint())
    }

    private fun talk(a: Long, b: Long) = mapOf(a to Duty.Chat("well", b), b to Duty.Chat("well", a))

    @Test
    fun `Places · without a problem no two men stand in each other`() {
        val names = listOf("Stand", "Fire", "Work", "Sleep", "Post", "Chat", "none")
        fun duty(name: String, id: Long): Map<Long, Duty> = when (name) {
            "Stand" -> mapOf(id to Duty.Stand)
            "Fire" -> mapOf(id to Duty.Fire("well"))
            "Work" -> mapOf(id to Duty.Work("well"))
            "Sleep" -> mapOf(id to Duty.Sleep("well"))
            "Post" -> mapOf(id to Duty.Post("well", 0.0))
            "Chat" -> talk(id, id + 1)
            else -> emptyMap()
        }
        val bad = mutableListOf<String>()
        var played = 0
        for (one in names) for (other in names) for (at in listOf(Vec2(20.0, 18.8), Vec2(20.0, 20.0), Vec2(19.25, 20.0), Vec2(20.0, 19.2))) {
            val fire = "Fire" in listOf(one, other)
            if (fire && at == well.pos) continue
            val men = listOf(man(1, 20.0, 10.0), man(2, 22.0, 10.0), man(3, at.x, at.y), man(4, 40.0, 10.0))
            val plan = scenario(men, roster = Roster(listOf(well), duty(one, 1) + duty(other, 3)))
                .let { if (fire) it.copy(cover = listOf(ScenarioCover(CoverKind.ROCK, Shape.Circle(20.0, 20.0, 0.3)))) else it }
            if (plan.problems().isNotEmpty()) continue
            played++
            val world = plan.world(1)
            world.play(900)
            for (x in world.foes) for (y in world.foes) if (x.id < y.id && distance(x.pos, y.pos) < 2 * BODY_RADIUS) bad += "$one, then $other at $at"
        }
        assertEquals(emptyList(), bad)
        assertTrue(played > 130, "Only $played plans were good")
    }

    @Test
    fun `Places · two pairs at one place are a mistake, and everybody else finds room beside a pair`() {
        val men = (1L..5L).map { man(it, 4.0 * it, 10.0) }
        fun problems(duties: Map<Long, Duty>) = Roster(listOf(well), duties).problems(scenario(men))
        assertEquals(emptyList(), problems(talk(1, 2)))
        assertEquals((3..4).map { "Foe $it has no room to talk at \"well\": another pair stands there" }, problems(talk(1, 2) + talk(3, 4)))
        val crowd = talk(2, 3) + (1L to Duty.Work("well")) + (4L to Duty.Post("well", 0.0)) + (5L to Duty.Sleep("well"))
        assertEquals(emptyList(), problems(crowd))
        val world = scenario(men, roster = Roster(listOf(well), crowd)).world(1)
        world.play(900)
        assertTrue(world.touching(30).isEmpty())
        assertTrue(world.foes.all { a -> world.foes.all { a === it || distance(a.pos, it.pos) >= 0.79 } })
    }

    @Test
    fun `Places · a man who only stands leaves the ground to those who need it`() {
        val bed = Place("bed", Vec2(20.0, 30.0))
        val gate = Place("gate", Vec2(30.0, 20.0))
        val work = talk(1, 2) + (3L to Duty.Sleep("bed")) + (4L to Duty.Post("gate", 0.0))
        val men = listOf(man(1, 20.0, 10.0), man(2, 22.0, 10.0), man(3, 24.0, 10.0), man(4, 26.0, 10.0))
        val needed = listOf(Vec2(19.25, 20.0), Vec2(20.9, 20.3), Vec2(20.0, 30.0), Vec2(30.3, 20.0))
        for (at in needed) {
            val five = men + man(5, at.x, at.y)
            val stands = scenario(five, roster = Roster(listOf(well, bed, gate), work + (5L to Duty.Stand)))
            assertEquals(listOf("Foe 5 is told to stand where another man has to be"), stands.problems())
            val idle = scenario(five, roster = Roster(listOf(well, bed, gate), work))
            assertEquals(listOf("Foe 5 has no duty and starts where another man has to be"), idle.problems())
            // On a harder level he can be a copy, and the author did not put him there. Then he makes room.
            for (plan in listOf(stands, idle).map { it.copy(level = Difficulty.SHERDIL) }) {
                assertEquals(emptyList(), plan.problems())
                val world = plan.world(1, Options(difficulty = Difficulty.SHERDIL))
                world.play(600)
                assertEquals(listOf(Vec2(19.25, 20.0), Vec2(20.75, 20.0), bed.pos, gate.pos), world.foes.take(4).map { it.pos })
                val away = world.foes[4].pos
                assertTrue(world.foes.take(4).all { distance(it.pos, away) >= 0.79 } && distance(away, at) < 1.6, "He stands at $away")
            }
        }
    }

    @Test
    fun `Places · a harder level loads although the fire has no room for all copies`() {
        val copies = (11L..30L).associateWith { 1L }
        val roster = Roster(listOf(well), mapOf(1L to Duty.Work("well"))).withMen(emptySet(), copies)
        val hard = scenario(listOf(man(1, 20.0, 10.0)) + copies.keys.map { man(it, 1.5 * it - 10.0, 40.0) }, roster = roster).copy(level = Difficulty.SHERDIL)
        assertEquals(emptyList(), hard.problems())
        val world = hard.world(1, Options(difficulty = Difficulty.SHERDIL))
        world.play(900)
        assertTrue(world.touching(30).isEmpty())
        val home = world.foes.count { world.mind(it).duty == Duty.Stand && it.pos.y == 40.0 }
        assertTrue(home in 5..15, "$home stay where they start")
    }

    @Test
    fun `Places · the order in which a roster is written changes nothing`() {
        val men = (1L..3L).map { man(it, 8.0 + 2 * it, 20.0) }
        val duties = men.associate { it.id to Duty.Sleep("well") }
        fun print(roster: Roster, foes: List<ScenarioFoe> = men) = scenario(foes, roster = roster).world(1).fingerprint()
        assertEquals(print(Roster(listOf(well), duties)), print(Roster(listOf(well), duties.entries.reversed().associate { it.key to it.value })))

        val copies = mapOf(11L to 1L, 12L to 1L, 13L to 1L)
        val more = men.take(1) + copies.keys.map { man(it, 2.0 * it, 8.0) }
        val one = Roster(listOf(well), duties.filterKeys { it == 1L })
        assertEquals(print(one.withMen(emptySet(), copies), more), print(one.withMen(emptySet(), copies.entries.reversed().associate { it.key to it.value }), more))
    }

    @Test
    fun `Places · a copy of a copy, a copy whose original is gone, and a camp without anyone`() {
        val roster = Roster(listOf(well), talk(1, 2) + (3L to Duty.Sleep("well")) + (4L to Duty.Patrol(listOf("well"))))
        val twice = roster.withMen(emptySet(), mapOf(13L to 3L)).withMen(setOf(3L), mapOf(23L to 13L))
        assertEquals(listOf<Duty?>(null, Duty.Sleep("well"), Duty.Sleep("well")), listOf(twice.duties[3], twice.duties[13], twice.duties[23]))
        assertEquals(Duty.Sleep("well"), roster.withMen(setOf(3L), mapOf(13L to 3L)).duties[13])
        val none = roster.withMen(setOf(1, 2, 3, 4), emptyMap())
        assertEquals(emptyMap(), none.duties)
        scenario(emptyList(), roster = none).world(1).play(30)
    }

    @Test
    fun `Places · a man at work stands 0,8 m from his bench`() {
        val world = scenario(listOf(man(1, 10.0, 20.0)), roster = Roster(listOf(well), mapOf(1L to Duty.Work("well")))).world(1)
        world.play(600)
        assertEquals(0.8, distance(world.foes[0].pos, well.pos), 1e-6)
    }

    @Test
    fun `Lanes · on a beat with one stop each man has a stop of his own`() {
        val world = beat(straight.take(1), 2).world(1)
        val stops = world.foes.map { world.mind(it).route.single() }
        for (a in stops.indices) for (b in 0 until a) assertTrue(distance(stops[a], stops[b]) >= 0.8 - 1e-9, "$stops")
    }

    @Test
    fun `Lanes · orders during the walk send two men to different stops, straight from where they are`() {
        val scenario = beat(straight, 1)
        val world = scenario.world(1)
        world.play(5)
        val roster = Roster(listOf(Place("a", Vec2(10.0, 40.0)), Place("b", Vec2(30.0, 40.0))), listOf(1L, 11L).associateWith { Duty.Patrol(listOf("a", "b")) })
        world.assign(roster)
        assertEquals(listOf(0, 1), world.foes.map { world.mind(it).leg })
        world.play(5)
        assertEquals(listOf(Vec2(10.0, 40.0), null), world.foes.map { world.mind(it).route[0].takeIf { at -> at.y == 40.0 } }, "Only the first one gets the author's line")
        assertEquals(Vec2(10.0, 40.0), world.mind().progress?.to, "The first one goes straight to his first stop")
        assertNull(world.mind().entry)
        // An order without a beat drops the way to the lane.
        world.assign(Roster(listOf(well), mapOf(11L to Duty.Post("well", 0.0))))
        assertNull(world.mind(world.foes[1]).entry)
    }

    @Test
    fun `Lanes · a man who has a duty or comes later does not move the others`() {
        val routine = Routine.Patrol(straight)
        val places = listOf(Place("a", Vec2(10.0, 40.0)), Place("b", Vec2(30.0, 40.0)))
        val roster = Roster(places, mapOf(3L to Duty.Patrol(listOf("a", "b"))))
        val world = scenario(listOf(man(3, 10.0, 38.0, routine), man(5, 8.0, 20.0, routine)), roster = roster).world(1)
        world.play(5)
        assertEquals(straight, world.mind(world.foes[1]).route)
        val late = world.addFoe(FoeKind.PEHREDAR, Vec2(6.0, 20.0), routine)
        world.play(5)
        assertEquals(straight, world.mind(world.foes[1]).route)
        assertEquals(places.map { it.pos }, world.mind(world.foes[0]).route)
        assertTrue(distance(straight[0], world.mind(world.foe(late)!!).route[0]) >= 0.8 - 1e-9)
    }

    @Test
    fun `Places · men who stand close together stay so, and two who make room do not take the same ground`() {
        val near = listOf(Vec2(40.0, 10.0), Vec2(40.7, 10.0))
        val men = listOf(man(1, 20.0, 10.0), man(2, 19.9, 20.0), man(3, 20.1, 20.0)) + near.mapIndexed { index, at -> man(4L + index, at.x, at.y) }
        val duties = mapOf(1L to Duty.Post("well", 0.0)) + (2L..5L).associateWith { Duty.Stand }
        val world = scenario(men, roster = Roster(listOf(well), duties)).copy(level = Difficulty.SHERDIL).world(1, Options(difficulty = Difficulty.SHERDIL))
        world.play(600)
        assertEquals(near, world.foes.drop(3).map { it.pos })
        val three = world.foes.take(3).map { it.pos }
        for (a in 0..2) for (b in 0 until a) assertTrue(distance(three[a], three[b]) >= 0.79, "$three")
    }

    @Test
    fun `Places · a copy without room does not stay on ground that another man has`() {
        val copies = (11L..30L).associateWith { 1L }
        val gate = Place("gate", Vec2(100.0, 40.0))
        val roster = Roster(listOf(well, gate), mapOf(1L to Duty.Work("well"), 2L to Duty.Post("gate", 0.0))).withMen(emptySet(), copies)
        val men = listOf(man(1, 20.0, 10.0), man(2, 100.0, 30.0)) + copies.keys.map { if (it == 30L) man(it, 100.0, 40.0) else man(it, 1.5 * it - 10.0, 40.0) }
        val world = scenario(men, roster = roster).copy(level = Difficulty.SHERDIL).world(1, Options(difficulty = Difficulty.SHERDIL))
        world.play(900)
        assertEquals(gate.pos, world.foe(2)!!.pos)
        assertTrue(distance(world.foe(30)!!.pos, gate.pos) in 0.79..1.6)
    }

    @Test
    fun `Lanes · no lane runs into a crate between two stops`() {
        // Beside the author's line on both sides stands a crate. It leaves room for his line only.
        for (crates in listOf(listOf(Shape.Box(19.0, 20.4, 1.0, 1.0)), listOf(Shape.Box(19.0, 20.4, 1.0, 1.0), Shape.Box(24.0, 18.6, 1.0, 1.0)))) {
            val world = beat(straight, 1, crates).world(1)
            val lane = world.mind(world.foes[1]).route
            for (share in 0..100) {
                val at = between(lane[0], lane[1], share / 100.0)
                assertTrue(crates.all { metres(at, it) >= BODY_RADIUS - 1e-9 }, "$lane runs into $crates at $at")
            }
            assertTrue(world.touching(3000).size <= 60)
        }
        // Where the author's own line needs a way round, the lanes may too.
        val across = beat(straight, 1, listOf(Shape.Box(18.0, 17.0, 1.0, 6.0))).world(1)
        assertTrue(across.foes.all { across.mind(it).duty is Duty.Patrol })
    }

    @Test
    fun `Lanes · the same orders given again leave each man on a line of his own`() {
        for (stops in listOf(straight, corner)) for (copies in 1..3) for (at in listOf(30, 400, 1111)) {
            val scenario = beat(stops, copies)
            val roster = scenario.setups[0] as Roster
            val world = scenario.world(1)
            world.play(at)
            world.assign(roster)
            val case = "$stops, $copies copies, at $at"
            val lines = world.foes.map { world.mind(it).route }
            assertEquals(stops, lines[0], case)
            assertEquals(copies + 1, lines.toSet().size, case)
            // At a corner they may brush past each other, but nobody stays in another man.
            var longest = 0
            var run = 0
            var last = -2
            for (tick in world.touching(4000)) {
                run = if (tick == last + 1) run + 1 else 1
                last = tick
                longest = max(longest, run)
            }
            assertTrue(longest <= 60, "$case: two men are in each other for $longest ticks")

            // The first one alone keeps his line, and so does everybody else.
            world.assign(roster.copy(duties = roster.duties.filterKeys { it == 1L }))
            assertEquals(lines, world.foes.map { world.mind(it).route }, case)
        }
        // Where there is no lane an order never fails, and he walks the author's line behind the other man.
        val narrow = beat(straight, 1, listOf(Shape.Box(9.0, 19.2, 30.0, 0.4), Shape.Box(9.0, 20.4, 30.0, 0.4))).copy(level = Difficulty.SHERDIL)
        val world = narrow.world(1, Options(difficulty = Difficulty.SHERDIL))
        world.assign(narrow.setups[0] as Roster)
        assertEquals(listOf(straight, straight), world.foes.map { world.mind(it).route })
        assertEquals(listOf(0, 1), world.foes.map { world.mind(it).leg })
        // A beat without stops keeps him where he is.
        val at = world.foes[0].pos
        world.assign(Roster(emptyList(), mapOf(1L to Duty.Patrol(emptyList()))))
        world.play(300)
        assertEquals(at, world.foes[0].pos)
    }
}
