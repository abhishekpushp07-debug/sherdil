package app.sherdil.ai.minds

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Rules
import app.sherdil.rules.Options
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DutiesTest {
    private val yard = Scenario(
        "yard", Size(40.0, 40.0), soldier = Vec2(38.0, 38.0),
        cover = listOf(
            ScenarioCover(CoverKind.CRATE, Shape.Box(20.0, 20.0, 2.0, 2.0)),
            ScenarioCover(CoverKind.TREE, Shape.Circle(30.0, 30.0, 0.5)),
        ),
        foes = listOf(3L, 4L, 5L).map { ScenarioFoe(it, FoeKind.PEHREDAR, Vec2(it * 2.0, 5.0)) },
    )
    private val gate = Place("gate", Vec2(5.0, 10.0))
    private val well = Place("well", Vec2(5.0, 30.0))
    private val crate = Place("crate", Vec2(21.0, 21.0))

    private fun problems(vararg duties: Pair<Long, Duty>, places: List<Place> = listOf(gate, well, crate)) =
        Roster(places, duties.toMap()).problems(yard)

    @Test
    fun `States · a routine must name real places`() {
        assertEquals(emptyList(), problems(3L to Duty.Patrol(listOf("gate", "well"))))
        assertEquals(listOf("Foe 3 is sent to \"tower\", which is not a place"), problems(3L to Duty.Patrol(listOf("gate", "tower"))))
        for (duty in listOf(Duty.Post("tower", 0.0), Duty.Fire("tower"), Duty.Sleep("tower"), Duty.Work("tower"))) {
            assertEquals(listOf("Foe 4 is sent to \"tower\", which is not a place"), problems(4L to duty))
        }
        assertEquals(
            listOf("Foe 3 is sent to \"tower\", which is not a place", "Foe 4 is sent to \"tower\", which is not a place"),
            problems(3L to Duty.Chat("tower", 4), 4L to Duty.Chat("tower", 3)),
        )
    }

    @Test
    fun `Duties · every way to talk needs two men at one place`() {
        assertEquals(emptyList(), problems(3L to Duty.Chat("gate", 4), 4L to Duty.Chat("gate", 3)))
        assertEquals(listOf("Foe 3 talks to himself"), problems(3L to Duty.Chat("gate", 3)))
        assertEquals(listOf("Foe 3 talks to foe 9, who is not in the scenario"), problems(3L to Duty.Chat("gate", 9)))
        assertEquals(listOf("Foe 3 talks to foe 4, who does not talk back at \"gate\""), problems(3L to Duty.Chat("gate", 4), 4L to Duty.Sleep("gate")))
        assertEquals(
            listOf("Foe 3 talks to foe 4, who does not talk back at \"gate\"", "Foe 5 talks to foe 3, who does not talk back at \"gate\""),
            problems(3L to Duty.Chat("gate", 4), 5L to Duty.Chat("gate", 3)),
        )
        assertEquals(2, problems(3L to Duty.Chat("gate", 4), 4L to Duty.Chat("well", 3)).size)
    }

    @Test
    fun `Duties · an order in a running world names the exact spot`() {
        val world = yard.world(1)
        val near = Place("near", gate.pos + Vec2(0.5, 0.0))
        // A mission moves a group man by man, so one man's old post can lie close to the next man's new one.
        world.assign(Roster(listOf(gate, near), mapOf(3L to Duty.Post("gate", 0.0), 4L to Duty.Post("near", 0.0), 5L to Duty.Sleep("gate"))))
        assertEquals(listOf(listOf(gate.pos), listOf(near.pos), listOf(gate.pos)), world.foes.map { mindOf(world, it).route })
    }

    @Test
    fun `Duties · a fire with no free ground beside it is reported`() {
        val spot = Place("spot", Vec2(1.0, 1.0))
        val yard = yard.copy(cover = listOf(ScenarioCover(CoverKind.LOG_PILE, Shape.Box(0.5, 0.5, 3.0, 3.0))))
        assertEquals(
            listOf("Foe 3 finds no free ground within 1.5 m of \"spot\""),
            Roster(listOf(spot), mapOf(3L to Duty.Fire("spot"))).problems(yard),
        )
        // Between this crate and the edge of the map there is room for one man only.
        val corner = Place("corner", Vec2(0.5, 0.5))
        val stones = ScenarioCover(CoverKind.ROCK, Shape.Circle(0.5, 0.5, 0.4))
        val tight = yard.copy(cover = listOf(stones, ScenarioCover(CoverKind.CRATE, Shape.Box(1.3, 0.0, 3.0, 3.0))))
        assertEquals(
            listOf("Foe 4 finds no free ground within 1.5 m of \"corner\""),
            Roster(listOf(corner), mapOf(3L to Duty.Fire("corner"), 4L to Duty.Fire("corner"))).problems(tight),
        )
    }

    @Test
    fun `Duties · a fire needs stones that keep men out of the flames`() {
        val fires = Roster(listOf(gate), mapOf(3L to Duty.Fire("gate"), 4L to Duty.Fire("gate")))
        fun with(kind: CoverKind, x: Double) = fires.problems(yard.copy(cover = listOf(ScenarioCover(kind, Shape.Circle(x, 10.0, 0.4)))))
        val bare = listOf("Fire \"gate\" has no stones: put a low piece of cover on it, or men will walk through it")
        assertEquals(bare, fires.problems(yard), "Said once for each fire, not for each man")
        assertEquals(bare, with(CoverKind.ROCK, 6.0), "Beside the fire")
        assertEquals(bare, with(CoverKind.TREE, 5.0), "Nobody warms himself at a tree")
        assertEquals(emptyList(), with(CoverKind.ROCK, 5.0))
    }

    @Test
    fun `Duties · nobody is sent where no body can stand`() {
        fun stand(x: Double, y: Double, duty: (String) -> Duty = { Duty.Post(it, 0.0) }) =
            problems(3L to duty("spot"), places = listOf(Place("spot", Vec2(x, y))))
        val blocked = listOf("Foe 3 has no room at \"spot\": keep 0.35 m from cover and the map edge")
        assertEquals(blocked, stand(21.0, 21.0), "Inside the crate")
        assertEquals(blocked, stand(19.7, 21.0), "Too close to the crate")
        assertEquals(emptyList(), stand(19.65, 21.0))
        assertEquals(blocked, stand(30.0, 29.2), "Too close to the tree")
        assertEquals(emptyList(), stand(30.0, 29.1))
        assertEquals(blocked, stand(0.3, 10.0), "Too close to the edge")
        assertEquals(emptyList(), stand(0.35, 10.0))
        assertEquals(blocked, stand(39.7, 10.0), "Too close to the far edge")
        assertEquals(blocked, stand(10.0, 39.7), "Too close to the lower edge")
        assertEquals(blocked, stand(21.0, 21.0) { Duty.Sleep(it) })
        assertEquals(blocked, stand(21.0, 21.0) { Duty.Patrol(listOf(it)) })
        assertEquals(emptyList(), stand(21.0, 21.0) { Duty.Fire(it) }, "He sits beside the fire")
        assertEquals(emptyList(), stand(21.0, 21.0) { Duty.Work(it) }, "He works beside the bench")
        val pair = arrayOf(3L to Duty.Chat("spot", 4), 4L to Duty.Chat("spot", 3))
        val aside = "keep 0.35 m from cover and the map edge, and each man stands 0.75 m to one side of the place"
        assertEquals(
            listOf("Foe 3 has no room at \"spot\": $aside", "Foe 4 has no room at \"spot\": $aside"),
            problems(*pair, places = listOf(Place("spot", Vec2(1.0, 10.0)))),
        )
        assertEquals(emptyList(), problems(*pair, places = listOf(Place("spot", Vec2(1.1, 10.0)))))
    }

    @Test
    fun `Duties · an impossible roster is explained`() {
        assertEquals(listOf("Foe 9 has a duty but is not in the scenario"), problems(9L to Duty.Stand))
        assertEquals(listOf("Place \"gate\" is named twice"), problems(places = listOf(gate, well, gate)))
        assertEquals(listOf("Place \"moon\" is outside the map"), problems(places = listOf(Place("moon", Vec2(41.0, 1.0)))))
        assertEquals(listOf("Foe 3 patrols nowhere"), problems(3L to Duty.Patrol(emptyList())))
        assertEquals(listOf("Foe 3 has an impossible pause"), problems(3L to Duty.Patrol(listOf("gate"), pause = -1.0)))
        assertEquals(listOf("Foe 3 has an impossible pause"), problems(3L to Duty.Patrol(listOf("gate"), pause = Double.NaN)))
        assertEquals(listOf("Foe 3 has an impossible pause"), problems(3L to Duty.Patrol(listOf("gate"), pause = Double.POSITIVE_INFINITY)))
        assertEquals(listOf("Foe 3 watches an impossible heading"), problems(3L to Duty.Post("gate", Double.NaN)))
    }

    @Test
    fun `Duties · every man of a new world knows his own duty`() {
        val patrol = Duty.Patrol(listOf("gate", "well"), pause = 3.0)
        val roster = Roster(listOf(gate, well), mapOf(3L to patrol, 4L to Duty.Sleep("well")))
        val world = yard.world(seed = 1)
        val plain = world.copy()
        world.assign(roster)
        assertEquals(patrol to listOf(gate.pos, well.pos), world.mind(world.foes[0]).let { it.duty to it.route })
        assertEquals(Duty.Sleep("well") to listOf(well.pos), world.mind(world.foes[1]).let { it.duty to it.route })
        assertEquals(null, world.mind(world.foes[2]).duty)
        assertNotEquals(plain.fingerprint(), world.fingerprint())
        assertEquals(world.fingerprint(), world.copy().fingerprint())
        assertFailsWith<IllegalArgumentException> { yard.world(seed = 1).assign(Roster(listOf(gate), mapOf(3L to Duty.Fire("tower")))) }
        assertFailsWith<IllegalArgumentException> { yard.world(seed = 1).assign(Roster(listOf(gate), mapOf(9L to Duty.Fire("gate")))) }
    }

    @Test
    fun `Duties · a roster without problems can be given again and again`() {
        for (men in 1..6) {
            val foes = List(men) { ScenarioFoe(it + 1L, FoeKind.PEHREDAR, Vec2(5.0 + 4 * it, 5.0)) }
            val stones = ScenarioCover(CoverKind.ROCK, Shape.Circle(20.0, 20.0, 0.4))
            val scenario = Scenario("fire", Size(40.0, 40.0), Vec2(39.0, 39.0), foes = foes, cover = listOf(stones))
            val roster = Roster(listOf(Place("fire", Vec2(20.0, 20.0))), foes.associate { it.id to Duty.Fire("fire") })
            assertEquals(emptyList(), roster.problems(scenario))
            val world = scenario.world(seed = 1)
            repeat(3) {
                world.assign(roster)
                world.play(700)
                for (a in world.foes) for (b in world.foes) assertTrue(a === b || distance(a.pos, b.pos) > 0.7, "$men men")
            }
        }
    }

    private val hearth = Scenario(
        "hearth", Size(120.0, 120.0), Vec2(119.0, 119.0), foes = List(7) { ScenarioFoe(it + 1L, FoeKind.PEHREDAR, Vec2(4.0 + 4 * it, 5.0)) },
        cover = listOf(ScenarioCover(CoverKind.ROCK, Shape.Circle(20.0, 20.0, 0.4))),
    )
    private val jobs = Roster(
        listOf(gate, well, Place("fire", Vec2(20.0, 20.0)), Place("bench", Vec2(30.0, 20.0)), Place("bed", Vec2(30.0, 30.0)), Place("yard", Vec2(12.0, 20.0))),
        mapOf(
            1L to Duty.Fire("fire"), 2L to Duty.Work("bench"), 3L to Duty.Sleep("bed"), 4L to Duty.Post("gate", 0.0),
            5L to Duty.Chat("yard", 6), 6L to Duty.Chat("yard", 5), 7L to Duty.Patrol(listOf("gate", "well")),
        ),
    )

    @Test
    fun `Duties · a scenario brings the duties, and a log refuses other duties`() {
        val rules = Rules.BASE.withMinds()
        val scenario = hearth.copy(setups = listOf(jobs))
        assertEquals(emptyList(), scenario.problems())
        val live = scenario.world(3)
        assertEquals(jobs.duties, live.foes.associate { it.id to live.mind(it).duty })
        val log = InputLog("hearth", seed = 3)
        repeat(200) {
            log.record(live, Input())
            rules.step(live, Input())
        }
        assertEquals(live.fingerprint(), log.play(scenario, rules).fingerprint())
        val others = listOf(emptyList(), listOf(jobs.copy(duties = jobs.duties + (4L to Duty.Post("gate", 0.1)))))
        for (setups in others) assertFailsWith<IllegalArgumentException> { log.play(hearth.copy(setups = setups), rules) }

        val wrong = hearth.copy(setups = listOf(jobs.copy(duties = mapOf(9L to Duty.Stand))))
        assertEquals(listOf("Foe 9 has a duty but is not in the scenario"), wrong.problems())
    }

    @Test
    fun `Duties · a copy does the work of his original on free ground beside him`() {
        val copies = (1L..7L).associateBy { it + 10 }
        val more = hearth.copy(
            foes = hearth.foes + copies.map { (id, first) -> hearth.foes.first { it.id == first }.let { it.copy(id = id, pos = it.pos + Vec2(0.0, 1.5)) } },
            setups = listOf(jobs.withMen(emptySet(), copies)),
        )
        assertEquals(emptyList(), more.problems())
        val world = more.world(1)
        val duties = world.foes.associate { it.id to world.mind(it).duty }
        assertEquals(jobs.duties, duties.filterKeys { it < 10 })
        for ((id, first) in copies) if (first !in 5L..6L) assertEquals(duties[first], duties[id])
        // Two men talk. A third has nobody to answer him, so he stands near them where he began.
        assertEquals(listOf<Duty?>(Duty.Stand, Duty.Stand), listOf(duties[15L], duties[16L]))
        assertEquals(emptyList(), world.play(900).filterIsInstance<Changed>(), "Nobody disturbs them")
        for (a in world.foes) for (b in world.foes) assertTrue(a === b || distance(a.pos, b.pos) > 0.7, "${a.id} and ${b.id} stand in each other")
        assertEquals(gate.pos, world.foes.first { it.id == 4L }.pos, "The author's own man keeps the place itself")
    }

    @Test
    fun `Duties · a patrol that passes by takes nobody's place`() {
        // There is room for one man between these walls.
        val walls = listOf(Shape.Box(29.0, 29.0, 0.6, 2.0), Shape.Box(30.4, 29.0, 0.6, 2.0), Shape.Box(29.6, 29.0, 0.8, 0.6), Shape.Box(29.6, 30.4, 0.8, 0.6))
        val closet = hearth.copy(cover = walls.map { ScenarioCover(CoverKind.BRICK_WALL, it) })
        val bed = Place("bed", Vec2(30.0, 30.0))
        val passes = Roster(listOf(gate, bed), mapOf(1L to Duty.Patrol(listOf("bed", "gate")), 2L to Duty.Sleep("bed")))
        val world = closet.copy(setups = listOf(passes)).world(1)
        assertEquals(listOf(bed.pos), world.mind(world.foes[1]).route)
        val two = passes.copy(duties = passes.duties + (3L to Duty.Sleep("bed")))
        assertEquals(listOf("Foe 3 finds no free ground within 1.5 m of \"bed\""), two.problems(closet))
    }

    @Test
    fun `Duties · a level with too many copies is explained`() {
        val copies = (11L..30L).associateWith { 1L }
        val more = hearth.copy(
            foes = hearth.foes + copies.keys.map { ScenarioFoe(it, FoeKind.PEHREDAR, Vec2(it.toDouble(), 10.0)) },
            setups = listOf(jobs.withMen(emptySet(), copies)),
        )
        val problems = more.problems()
        assertTrue(problems.isNotEmpty() && problems.all { it.endsWith("finds no free ground within 1.5 m of \"fire\"") }, "$problems")
    }

    @Test
    fun `Duties · a man who is taken out leaves no duty behind`() {
        for (gone in listOf(setOf(5L), setOf(6L), setOf(5L, 6L), setOf(1L, 7L))) {
            val fewer = hearth.copy(foes = hearth.foes.filter { it.id !in gone }, setups = listOf(jobs.withMen(gone, emptyMap())))
            assertEquals(emptyList(), fewer.problems())
            val world = fewer.world(1)
            for (foe in world.foes) {
                val alone = foe.id in 5L..6L && gone.any { it in 5L..6L }
                assertEquals(if (alone) Duty.Stand else jobs.duties[foe.id], world.mind(foe).duty)
            }
        }
    }

    @Test
    fun `Duties · a copy without a lane of his own stands where he starts`() {
        val walls = listOf(Shape.Box(3.0, 9.0, 1.6, 2.0), Shape.Box(5.4, 9.0, 1.6, 2.0), Shape.Box(4.6, 9.0, 0.8, 0.6), Shape.Box(4.6, 10.4, 0.8, 0.6))
        val narrow = hearth.copy(cover = walls.map { ScenarioCover(CoverKind.BRICK_WALL, it) })
        val beat = Duty.Patrol(listOf("gate", "well"))
        val alone = Roster(listOf(gate, well), mapOf(1L to beat))
        assertEquals(emptyList(), alone.problems(narrow))
        // The author did not place the copy, so a harder level with him loads all the same.
        val two = narrow.copy(setups = listOf(alone.withMen(emptySet(), mapOf(2L to 1L))))
        assertEquals(listOf("Foe 2 has no lane of his own beside \"gate\" and \"well\""), two.problems(), "The author's own second man")
        val hard = two.copy(level = Difficulty.SHERDIL)
        assertEquals(emptyList(), hard.problems())
        val world = hard.world(1, Options(difficulty = Difficulty.SHERDIL))
        world.play(900)
        assertEquals(hearth.foes[1].pos, world.foes[1].pos)
    }

    @Test
    fun `Duties · orders in the middle of a walk are exact and never fail`() {
        val copies = mapOf(12L to 7L, 13L to 7L, 14L to 4L)
        val more = hearth.copy(foes = hearth.foes + copies.keys.map { ScenarioFoe(it, FoeKind.PEHREDAR, Vec2(it.toDouble(), 9.0)) })
        val roster = jobs.withMen(emptySet(), copies)
        val world = more.copy(setups = listOf(roster)).world(1)
        fun lanes() = world.foes.filter { world.mind(it).duty is Duty.Patrol }.map { world.mind(it).route }
        assertEquals(3, lanes().toSet().size)
        for (ticks in listOf(50, 333)) {
            world.play(ticks)
            world.assign(roster)
            // The first man has the author's line, and the others keep out of his way.
            val line = (roster.duties.getValue(7) as Duty.Patrol).points.map { stop -> roster.places.first { it.id == stop }.pos }
            assertEquals(line, world.mind(world.foe(7)!!).route)
            assertEquals(3, lanes().toSet().size)
        }
        // Even where nobody has room beside the fire, they get their orders.
        val closet = listOf(Shape.Box(3.0, 9.0, 1.6, 2.0), Shape.Box(5.4, 9.0, 1.6, 2.0), Shape.Box(4.6, 9.0, 0.8, 0.6), Shape.Box(4.6, 10.4, 0.8, 0.6))
        for (wall in closet) world.addCover(CoverKind.BRICK_WALL, wall)
        for (id in listOf(1L, 2L)) world.assign(Roster(listOf(gate), mapOf(id to Duty.Work("gate"))))
        assertEquals(gate.pos, world.mind(world.foe(2)!!).route.single())
    }
}
