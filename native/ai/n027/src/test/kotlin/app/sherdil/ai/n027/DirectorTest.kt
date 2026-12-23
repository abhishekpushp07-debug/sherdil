package app.sherdil.ai.n027

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.minds.walkRoutine
import app.sherdil.ai.minds.withMinds
import app.sherdil.ai.pressure.Pressure
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.raise
import app.sherdil.ai.squads.Arrived
import app.sherdil.ai.squads.DueSquad
import app.sherdil.ai.squads.Entry
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.ai.squads.SquadTable
import app.sherdil.ai.squads.Squads
import app.sherdil.ai.squads.Told
import app.sherdil.ai.squads.fairEntry
import app.sherdil.ai.squads.fairPoint
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Options
import app.sherdil.rules.Rng
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.TAPPED_HIDDEN_TICKS
import app.sherdil.rules.Tuned
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.applyHit
import app.sherdil.rules.contains
import app.sherdil.rules.damageAt
import app.sherdil.rules.damageCover
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.forward
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.plus
import app.sherdil.rules.randomPilot
import app.sherdil.rules.times
import app.sherdil.rules.tuned
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DirectorTest {
    @Test
    fun `Director · one function scales reaction skill and damage`() {
        val rifleman = Difficulty.entries.map { tuned(FoeKind.BANDOOKCHI, it) }
        listOf(1.26, 0.9, 0.72, 0.585).zip(rifleman) { react, tuned -> assertEquals(react, tuned.react, 1e-9) }

        val kinds = Design.rows("enemies")
        val levels = Design.rows("difficulty")
        assertEquals(kinds.keys, FoeKind.entries.map { it.id }.toSet())
        assertEquals(levels.keys, Difficulty.entries.map { it.name.lowercase() }.toSet())
        for (kind in FoeKind.entries) for (difficulty in Difficulty.entries) {
            val man = kinds.getValue(kind.id)
            val level = levels.getValue(difficulty.name.lowercase())
            val authored = Tuned(man.number("react") * level.number("reaction"), man.number("skill") * level.number("skill"))
            assertEquals(authored, tuned(kind, difficulty), "$kind on $difficulty")
        }

        // An AK near enough to do its full damage, against a soldier without armour.
        val costs = Difficulty.entries.map { level ->
            val world = field(level = level)
            applyHit(world, Hit(world.soldier.id, damageAt(Weapon.AK, 20.0), Cause.BULLET, from = north(20.0), by = 1, Weapon.AK))
            100.0 - world.soldier.hp
        }
        listOf(11.9, 17.0, 23.8, 30.6).zip(costs) { cost, lost -> assertEquals(cost, lost, 1e-9) }
    }

    /** Men on a grid with a wall beside each and a beat to walk, then an intel man, a radio man and a leader. */
    private fun camp(extras: Int) = Scenario(
        id = "camp",
        size = Size(120.0, 120.0),
        soldier = Vec2(60.0, 110.0),
        cover = List(extras) { ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(it % 10 * 10.0 + 6.0, it / 10 * 10.0 + 3.0, 1.0, 4.0)) },
        foes = List(extras) {
            val at = Vec2(it % 10 * 10.0 + 5.0, it / 10 * 10.0 + 5.0)
            ScenarioFoe(1L + it, FoeKind.BANDOOKCHI, at, Routine.Patrol(listOf(at, Vec2(at.x, at.y + 3.0))))
        } + ScenarioFoe(INTEL, FoeKind.BANDOOKCHI, Vec2(20.0, 80.0), always = true) +
            ScenarioFoe(902, FoeKind.RADIOWALA, Vec2(40.0, 80.0)) + ScenarioFoe(903, FoeKind.SARDAR, Vec2(60.0, 80.0)),
    )

    @Test
    fun `Director · enemy numbers scale by level`() {
        val named = setOf(INTEL, 902L, 903L)
        fun Scenario.at(level: Difficulty, seed: Long = 7) = atLevel(seed, level).world(seed, Options(level))
        fun extras(count: Int) = Difficulty.entries.map { level -> camp(count).at(level).foes.count { it.id !in named } }
        assertEquals(listOf(16, 20, 23, 25), extras(20))
        assertEquals(listOf(8, 10, 12, 13), extras(10))
        // 57.5 is just under a half when it is worked out in doubles.
        assertEquals(58, extras(50)[Difficulty.COMMANDO.ordinal])
        assertEquals(listOf(0, 0, 0, 0), extras(0))

        val camp = camp(20)
        val authored = camp.foes.associateBy { it.id }
        for (level in Difficulty.entries) for (seed in 1L..50L) {
            val world = camp.at(level, seed)
            assertEquals(world.fingerprint(), camp.at(level, seed).fingerprint())
            assertNull(world.problem())
            assertTrue(world.foes.map { it.id }.containsAll(named))
            for (foe in world.foes) assertTrue(world.cover.none { foe.pos in it.shape }, "Foe ${foe.id} stands in cover")
            for (copy in world.foes.filter { it.id !in authored }) {
                val original = camp.foes.single { it.routine == copy.routine && it.kind == copy.kind }
                assertEquals(2.0, distance(original.pos, copy.pos), 1e-9)
                assertTrue(distance(copy.pos, world.soldier.pos) >= distance(original.pos, world.soldier.pos))
                assertTrue(world.foes.none { it !== copy && distance(it.pos, copy.pos) < 0.7 }, "Two men in one place")
            }
        }
        val men = (1L..10L).map { seed -> camp.at(Difficulty.RANGROOT, seed).foes.map { it.id } }
        assertTrue(men.distinct().size > 5, "The seed chooses who stays")
        assertEquals(camp.world(7).fingerprint(), camp.at(Difficulty.JAWAN).fingerprint(), "The standard level changes nothing")

        // Scaling twice would count the copies again, even for the same level.
        for (level in Difficulty.entries) assertFailsWith<IllegalArgumentException> { camp.atLevel(7, Difficulty.JAWAN).atLevel(7, level) }
        assertFailsWith<IllegalArgumentException> { camp.atLevel(7, Difficulty.JAWAN).world(7, Options(Difficulty.SHERDIL)) }
    }

    @Test
    fun `Director · a scaled run replays from its log`() {
        for (level in Difficulty.entries) {
            val scenario = camp(20).atLevel(seed = 7, level)
            val world = scenario.world(7, Options(level))
            val log = InputLog(scenario.id, seed = 7, options = Options(level))
            val pilot = randomPilot(3)
            repeat(300) {
                val input = pilot(world)
                log.record(world, input)
                Rules.BASE.step(world, input)
            }
            // Besides the seed and the level in the log, a replay needs the same authored scenario.
            val again = camp(20).atLevel(log.seed, log.options.difficulty)
            assertEquals(world.fingerprint(), log.play(again, Rules.BASE).fingerprint())
        }
    }

    @Test
    fun `Director · a man without room is not copied`() {
        // The first man fills a closet. Two metres away is already outside its walls.
        val closet = listOf(Shape.Box(8.7, 8.7, 2.6, 0.3), Shape.Box(8.7, 11.0, 2.6, 0.3), Shape.Box(8.7, 8.7, 0.3, 2.6), Shape.Box(11.0, 8.7, 0.3, 2.6))
        fun scenario(vararg men: Vec2) = Scenario(
            "closet", Size(60.0, 60.0), soldier = Vec2(10.0, 50.0),
            cover = closet.map { ScenarioCover(CoverKind.BRICK_WALL, it) },
            foes = men.mapIndexed { index, at -> ScenarioFoe(1L + index, FoeKind.PEHREDAR, at) },
        )
        val boxedIn = Vec2(10.0, 10.0)
        for (seed in 1L..20L) {
            val world = scenario(boxedIn, Vec2(40.0, 30.0)).atLevel(seed, Difficulty.SHERDIL).world(seed, Options(Difficulty.SHERDIL))
            assertEquals(3, world.foes.size)
            assertEquals(2.0, distance(Vec2(40.0, 30.0), world.foes.last().pos), 1e-9)
        }
        val failure = assertFailsWith<IllegalStateException> {
            scenario(boxedIn, boxedIn).atLevel(1, Difficulty.SHERDIL)
        }
        assertTrue("closet" in failure.message.orEmpty())
    }

    /** The soldier stands at 200, 200 on open ground, with whatever cover the test needs. */
    private fun field(vararg cover: Pair<CoverKind, Shape>, weather: Weather = Weather.CLEAR, level: Difficulty = Difficulty.JAWAN) = Scenario(
        "field", Size(400.0, 400.0), soldier = Vec2(200.0, 200.0), cover = cover.map { ScenarioCover(it.first, it.second) }, weather = weather,
    ).world(seed = 7, Options(level))

    private fun north(metres: Double) = Vec2(200.0, 200.0 - metres)

    @Test
    fun `Director · entry needs distance and no sight`() {
        val authored = Design.section("view", "entry")
        assertEquals(authored.number("min_m"), Entry.MIN_METRES)
        assertEquals(authored.number("sight_m"), Entry.SIGHT_METRES)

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
        // Low cover on a bank hides a man from someone a little higher, yet he looks out over it.
        // A bank whose edge is further out hides him by itself.
        fun bank(edge: Double) = Scenario(
            "bank", Size(400.0, 400.0), soldier = Vec2(200.0, 200.0),
            cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(150.0, 175.4, 100.0, 1.0))),
            zones = listOf(
                Zone(Shape.Box(100.0, edge, 200.0, 230.0 - edge), Surface.GROUND, ground = 2.9),
                Zone(Shape.Box(150.0, 175.0, 100.0, 2.0), Surface.GROUND, ground = 0.7),
            ),
        ).world(seed = 7)
        bank(edge = 190.0).let { assertFalse(lineOfSight(it, it.soldier.pos, 1.6, north(26.0), 1.6)) }
        check(bank(edge = 190.0), mapOf(north(26.0) to false))
        check(bank(edge = 180.0), mapOf(north(26.0) to true))
    }

    @Test
    fun `Director · spawns use fair entry points`() {
        val wall = CoverKind.BRICK_WALL to Shape.Box(195.0, 260.0, 10.0, 1.0)
        val seen = north(60.0)
        val hidden = Vec2(200.0, 270.0)
        fun squad(vararg entries: Vec2, men: Int = 1, caller: Vec2 = seen) = DueSquad(id = 1, caller, entries.toList(), men, since = 0)

        assertEquals(listOf(hidden), fairEntry(field(wall), squad(seen, hidden)), "The nearer entry is in plain sight")
        assertNull(fairEntry(field(wall), squad(seen, north(20.0))))
        assertNull(fairEntry(field(wall), squad()))
        assertEquals(listOf(north(160.0)), fairEntry(field(), squad(seen, north(160.0))))
        val farther = north(170.0)
        assertEquals(listOf(farther), fairEntry(field(), squad(north(160.0), farther, caller = north(200.0))), "Nearest the caller, not the soldier")

        val rules = Rules.BASE.withDirector()
        val world = field(wall)
        val due = world.expect(seen, listOf(seen, hidden))
        rules.step(world, Input())
        assertEquals(listOf(hidden), world.foes.map { it.pos })
        assertEquals(listOf(Arrived(due.id, hidden)), world.events.filterIsInstance<Arrived>())
        rules.step(world, Input())
        assertEquals(1, world.foes.size, "He comes only once")
    }

    @Test
    fun `Director · every man of a squad gets his own fair place`() {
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
        repeat(2) { wide.expect(entry, men = 5) }
        Rules.BASE.withDirector().step(wide, Input())
        assertEquals(10, wide.foes.size)
        for (man in wide.foes) {
            assertTrue(fairPoint(wide, man.pos))
            assertTrue(wide.foes.none { it !== man && distance(it.pos, man.pos) < 2 * BODY_RADIUS }, "Nobody arrives on top of another")
        }
    }

    @Test
    fun `Director · a wall that breaks this tick no longer hides an arrival`() {
        val world = field(CoverKind.HUT_WALL to Shape.Box(150.0, 260.0, 100.0, 1.0))
        val entry = Vec2(200.0, 270.0)
        world.expect(entry)
        val breaking = Rules.BASE.with(Stage.DAMAGE) { damageCover(it, it.cover[0].id, 1_000.0) }.withDirector()
        breaking.step(world, Input())
        assertTrue(world.foes.isEmpty() && world.events.none { it is Arrived })
        assertEquals(1, Squads.of(world).due.size, "The squad waits")

        world.addCover(CoverKind.HUT_WALL, Shape.Box(150.0, 260.0, 100.0, 1.0))
        Rules.BASE.withDirector().step(world, Input())
        assertEquals(listOf(entry), world.foes.map { it.pos })
    }

    private fun World.threaten(threat: Threat, count: Int = 1): List<Foe> = List(count) {
        val id = addFoe(FoeKind.BANDOOKCHI, Vec2(180.0 + it * 5.0, 180.0))
        checkNotNull(foe(id))
    }.also { men -> if (threat == Threat.FIGHTING) engage(men) else men.forEach { alarm(it, threat) } }

    private fun hit(target: Long, damage: Double) =
        Event.Hit(99, target, north(0.0), damage, Cause.BULLET, from = north(20.0), Weapon.AK, gun = null, head = false)

    private val World.heat get() = Director.of(this).intensity

    @Test
    fun `Director · intensity rises with damage and fighters`() {
        val world = field()
        val fighters = world.threaten(Threat.FIGHTING, 3)
        world.threaten(Threat.ALERT, 4)
        world.threaten(Threat.OUT, 4)
        feel(world)
        assertEquals(20.0 / 30, world.heat, 1e-9, "It rises by 20 a second")
        repeat(60) { feel(world) }
        assertEquals(36.0, world.heat, 1e-9, "Twelve for each man who fights")

        world.events += listOf(hit(world.soldier.id, 20.0), hit(fighters[0].id, 34.0), Event.Kill(0, fighters[0].id, north(0.0), Cause.BULLET, from = north(20.0), Weapon.INSAS, gun = null, head = false))
        feel(world)
        assertEquals(56.0, world.heat, 1e-9, "Only harm to the soldier counts")
        world.events.clear()
        repeat(30) { feel(world) }
        assertEquals(56.0, world.heat, 1e-9, "Fewer fighters never cool a fight")
        world.events += hit(world.soldier.id, 90.0)
        feel(world)
        assertEquals(100.0, world.heat)

        for (cause in Cause.entries) {
            val hurt = field()
            hurt.events += hit(hurt.soldier.id, 20.0).copy(cause = cause)
            feel(hurt)
            assertEquals(20.0, hurt.heat, 1e-9, "A $cause heats the fight like any other harm")
        }

        val empty = field()
        val gone = empty.threaten(Threat.FIGHTING, 2)
        gone[0].hp = 0.0
        gone[1].surrendered = true
        repeat(60) { feel(empty) }
        assertEquals(0.0, empty.heat, "The dead and those who gave up do not fight")

        val copy = world.copy()
        assertEquals(world.fingerprint(), copy.fingerprint())
        Director.of(copy).intensity = 55.0
        assertEquals(100.0, world.heat, "A copy has a director of its own")
        assertNotEquals(world.fingerprint(), copy.fingerprint())
    }

    /** Only the director's own feeling and the clock, one tick at a time. */
    private fun World.feelFor(seconds: Double) = repeat((seconds * 30).roundToInt()) {
        feel(this)
        Rules.EMPTY.step(this, Input())
    }

    /** His awareness drains in seconds, but he searches for half a minute. */
    @Test
    fun `Director · a man who still searches is not calm`() {
        val minds = Rules.BASE.withMinds()
        val world = field()
        val man = world.threaten(Threat.FIGHTING)[0]
        val sense = Senses.of(world)[man]
        fun faded(): Pair<String?, Threat> {
            sense.aware = 0.0
            return Minds.of(world)[man].state::class.simpleName to threatOf(world, man)
        }
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(150.0, 190.0, 100.0, 1.0))
        repeat(60) { minds.step(world, Input(holdFire = true)) }
        assertEquals("Lost" to Threat.ALERT, faded(), "He no longer fights")
        repeat(300) { minds.step(world, Input(holdFire = true)) }
        assertEquals("Alert" to Threat.ALERT, faded())

        val doubting = field()
        val other = doubting.stand(north(60.0))
        Senses.of(doubting)[other].heard = Heard(north(30.0), tick = 0, radius = 12.0, blur = 0.0)
        raise(doubting, other, Notice.SUSPICIOUS, north(30.0))
        minds.step(doubting, Input(holdFire = true))
        Senses.of(doubting)[other].aware = 0.0
        assertEquals(Threat.SUSPICIOUS, threatOf(doubting, other))
    }

    @Test
    fun `Director · intensity drains after quiet`() {
        val world = field()
        val fighter = world.threaten(Threat.FIGHTING)[0]
        world.feelFor(1.0)
        Director.of(world).intensity = 100.0
        world.alarm(fighter, Threat.OUT)
        world.feelFor(4.9)
        assertEquals(100.0, world.heat)
        world.feelFor(1.1)
        assertEquals(95.0, world.heat, 0.2, "After five seconds it falls by 5 a second")
        val copy = world.copy()
        world.feelFor(15.0)
        assertTrue(world.heat <= 25.0, "Calm by 21 s, not ${world.heat}")
        assertEquals(Mood.CALM, mood(world.heat))
        world.feelFor(20.0)
        assertEquals(0.0, world.heat)

        val again = mindOf(copy, copy.foes[0])
        again.out = false
        val before = copy.heat
        copy.feelFor(1.0)
        again.out = true
        copy.feelFor(4.9)
        assertEquals(before, copy.heat, "A new fight stops the drain and starts the five seconds again")
        copy.feelFor(1.0)
        assertTrue(copy.heat < before)
        copy.events += hit(copy.soldier.id, 1.0)
        val hurt = copy.heat + 1
        copy.feelFor(4.9)
        assertEquals(hurt, copy.heat, 1e-9, "So does harm from someone unseen")

        val (fresh, stale) = listOf(true, false).map { fought ->
            field().also {
                it.feelFor(10.0)
                if (fought) it.events += hit(it.soldier.id, 1.0)
                it.feelFor(1.0)
                Director.of(it).intensity = 50.0
            }.copy()
        }
        assertNotEquals(fresh.fingerprint(), stale.fingerprint())
        fresh.feelFor(3.9)
        assertEquals(50.0, fresh.heat, "A copy knows how long it has been quiet")

        assertEquals(
            listOf(Mood.CALM, Mood.CALM, Mood.TENSE, Mood.TENSE, Mood.HOT, Mood.HOT),
            listOf(0.0, 25.0, 25.1, 59.9, 60.0, 100.0).map(::mood),
        )
    }

    /** Plays the real rules while the heat stays where the test wants it. */
    private fun World.playAt(intensity: Double, seconds: Double) = repeat((seconds * 30).roundToInt()) {
        Director.of(this).intensity = intensity
        Rules.BASE.withDirector().step(this, Input())
    }

    @Test
    fun `Director · optional help waits out the peak`() {
        val hidden = Vec2(200.0, 270.0)
        fun walled() = field(CoverKind.BRICK_WALL to Shape.Box(150.0, 260.0, 100.0, 1.0))

        val optional = walled()
        optional.expect(hidden)
        optional.playAt(70.0, 5.0)
        assertEquals(0, optional.foes.size)
        optional.playAt(59.0, 1.0)
        assertEquals(1, optional.foes.size, "He comes within a second of the drop")

        val story = walled()
        val help = story.expect(hidden)
        story.expect(hidden, optional = false)
        story.playAt(70.0, 1.0)
        assertEquals(listOf(help), Squads.of(story).due, "A story squad does not wait")

        val long = walled()
        long.expect(hidden)
        long.playAt(100.0, 10.0)
        val later = long.expect(hidden)
        long.playAt(100.0, 20.0)
        assertEquals(0, long.foes.size)
        long.playAt(100.0, 0.1)
        assertEquals(listOf(later), Squads.of(long).due, "Each squad waits at most 30 s of its own")
        long.playAt(100.0, 10.0)
        assertEquals(2, long.foes.size)

        val seen = walled()
        seen.expect(north(60.0))
        seen.expect(north(60.0), optional = false)
        seen.playAt(70.0, 40.0)
        assertEquals(0, seen.foes.size, "Nothing makes an entry in sight fair")
    }

    @Test
    fun `Director · low health buys ten seconds`() {
        /** The ticks in which the enemies' own rules find new pushes held back. */
        fun held(level: Difficulty, seconds: Int, health: (Int) -> Double): List<Int> {
            val world = field(level = level)
            return (0 until seconds * 30).filter { tick ->
                val held = Pressure.of(world).hold
                world.soldier.hp = health(tick)
                ease(world)
                Rules.EMPTY.step(world, Input())
                held
            }
        }
        for (level in listOf(Difficulty.RANGROOT, Difficulty.JAWAN)) {
            assertEquals((1..300).toList(), held(level, 30) { 29.0 }, "Ten seconds from the next tick on, on $level")
            assertEquals((1..300) + (901..1200), held(level, 45) { 29.0 }, "The next ease starts 30 s after the last one started")
            assertEquals((1..300).toList(), held(level, 30) { if (it == 0) 29.0 else 100.0 }, "Healing does not cut it short")
            assertEquals(emptyList(), held(level, 10) { 30.0 })
        }
        for (level in listOf(Difficulty.COMMANDO, Difficulty.SHERDIL)) assertEquals(emptyList(), held(level, 40) { 10.0 }, "$level never eases")

        for ((id, row) in Design.rows("difficulty")) {
            val level = Difficulty.valueOf(id.uppercase())
            assertEquals("eases off" in row.get("note").asString, level.row.eases, "$level against the note in the table")
            assertEquals(row.get("numbers").asDouble, level.row.numbers, "$level against the numbers in the table")
        }

        // Afterwards only the memory of the ease tells the two worlds apart.
        val (eased, rested) = listOf(10.0, 100.0).map { health ->
            val world = field()
            world.soldier.hp = health
            ease(world)
            world.soldier.hp = 100.0
            Pressure.of(world).hold = false
            world.copy()
        }
        assertNotEquals(eased.fingerprint(), rested.fingerprint(), "A copy remembers the ease")
    }

    /** Men who fight but never shoot, so that only the test decides what hurts the soldier. */
    private fun Rules.withPeacefulMinds() = withMinds().direct(::walkRoutine)

    @Test
    fun `Director · the step feeds the director`() {
        val world = field(CoverKind.BRICK_WALL to Shape.Box(150.0, 260.0, 100.0, 1.0))
        val fighters = world.threaten(Threat.FIGHTING, 3)
        var harm = 0.0
        // N010 hurts people in the damage stage, before the director looks.
        val rules = Rules.BASE.with(Stage.DAMAGE) {
            if (harm > 0.0) {
                it.soldier.hp -= harm
                it.events += hit(it.soldier.id, harm)
            }
        }.withPeacefulMinds()
        fun play(seconds: Int) = repeat(seconds * 30) { rules.step(world, Input(holdFire = true)) }

        play(3)
        assertEquals(36.0, world.heat, 1e-9)
        world.expect(Vec2(200.0, 270.0))
        harm = 75.0
        rules.step(world, Input(holdFire = true))
        harm = 0.0
        assertEquals(100.0, world.heat, "It counts the harm of the same tick")
        assertTrue(Pressure.of(world).hold, "and eases off in that tick")
        assertEquals(3, world.foes.size, "and holds optional help back in that tick")

        world.soldier.hp = 100.0
        for (man in fighters) world.alarm(man, Threat.OUT)
        play(30)
        assertTrue(world.heat < 25.0, "Relief within thirty seconds, not ${world.heat}")
        assertFalse(Pressure.of(world).hold)
        assertEquals(4, world.foes.size)
    }

    private fun World.stand(at: Vec2, kind: FoeKind = FoeKind.BANDOOKCHI): Foe = checkNotNull(foe(addFoe(kind, at)))

    @Test
    fun `Director · far unseen foes are marked far`() {
        val wall = CoverKind.BRICK_WALL to Shape.Box(150.0, 260.0, 100.0, 1.0)
        fun south(metres: Double) = Vec2(200.0, 200.0 + metres)
        fun far(at: Vec2, gun: Weapon = Weapon.INSAS, threat: Threat = Threat.CALM, kind: FoeKind = FoeKind.BANDOOKCHI, weather: Weather = Weather.CLEAR): Boolean {
            val world = field(wall, weather = weather)
            world.soldier[Slot.LONG0] = world.newGun(gun)
            val foe = world.stand(at, kind)
            world.alarm(foe, threat)
            val answers = (0..3).map {
                world.soldier.heading = it * PI / 2
                sortFoes(world)
                world.isFar(foe)
            }
            return answers.distinct().single()
        }
        assertTrue(far(south(90.0)))
        for (threat in listOf(Threat.SUSPICIOUS, Threat.ALERT)) assertFalse(far(south(90.0), threat = threat), "$threat")
        assertFalse(far(south(70.0)))
        assertFalse(far(south(80.0)))

        assertEquals(220.0, Weapon.SNIPER.sight.limit)
        assertFalse(far(north(150.0), Weapon.SNIPER), "The soldier could shoot him")
        assertTrue(far(north(150.0), Weapon.INSAS))
        assertTrue(far(south(150.0), Weapon.SNIPER))
        assertTrue(far(north(150.0), Weapon.SNIPER, weather = Weather.BLIZZARD), "The storm hides him")

        // Between the two limits he stays as he was.
        val world = field(wall)
        val foe = world.stand(south(81.0))
        fun farAt(metres: Double): Boolean {
            foe.pos = south(metres)
            sortFoes(world)
            return world.isFar(foe)
        }
        assertEquals(listOf(true, true, true, false, false, false, true), listOf(81.0, 79.0, 75.0, 74.9, 76.0, 80.0, 80.1).map(::farAt))
        foe.pos = north(78.0)
        Senses.of(world)[foe].far = true
        sortFoes(world)
        assertFalse(world.isFar(foe), "In sight inside the gun's limit")
    }

    @Test
    fun `Director · a sniper who has the soldier in sight is never far`() {
        val world = field(CoverKind.BRICK_WALL to Shape.Box(150.0, 260.0, 100.0, 1.0))
        val sniper = world.stand(north(150.0), FoeKind.NISHANCHI)
        val behindWall = world.stand(Vec2(200.0, 350.0), FoeKind.NISHANCHI)
        sniper.heading = PI
        sortFoes(world)
        assertFalse(world.isFar(sniper))
        assertTrue(world.isFar(behindWall))
        sniper.heading = 0.0
        sortFoes(world)
        assertTrue(world.isFar(sniper), "He looks the other way")
    }

    /** The phases below skip far foes, and N026 must still move and watch these men. */
    @Test
    fun `Director · whoever left the fight takes no place and is never far`() {
        val world = field()
        val fighters = world.threaten(Threat.ALERT, 30)
        val fleeing = listOf(20.0, 120.0).map { world.stand(north(it)) }
        val surrendered = world.stand(north(122.0))
        val dead = world.stand(north(123.0))
        val left = fleeing + surrendered + dead
        sortFoes(world)
        assertTrue(left.all { world.isFar(it) }, "Until they leave the fight they are far")
        for (man in fleeing) world.alarm(man, Threat.OUT)
        surrendered.surrendered = true
        dead.hp = 0.0
        sortFoes(world)
        assertEquals(emptyList(), left.filter { world.isFar(it) })
        assertEquals(24, fighters.count { !world.isFar(it) })

        surrendered.surrendered = false
        sortFoes(world)
        assertTrue(world.isFar(surrendered), "Back in the fight he is sorted like anyone else")
    }

    @Test
    fun `Director · foes are sorted before anyone looks`() {
        val world = field()
        val foe = world.stand(north(80.05))
        val asSensesFindIt = mutableListOf<Boolean>()
        val rules = Rules.BASE.with(Stage.SENSES) { asSensesFindIt += it.isFar(foe) }.withDirector()
        rules.step(world, Input())
        repeat(60) { rules.step(world, Input(mx = 0.0, my = -1.0)) }
        assertEquals(listOf(true, false), asSensesFindIt.distinct(), "Far at first, then near as the soldier comes closer")
        assertTrue(asSensesFindIt[0])
        assertFalse(asSensesFindIt[1], "A step to 79.9 m shows him inside the gun's limit in the same tick")
    }

    @Test
    fun `Director · full minds are capped at twenty four`() {
        val world = field()
        fun full() = world.foes.filter { !world.isFar(it) && threatOf(world, it) != Threat.OUT }.map { it.id }
        // Sixty men on rays from the soldier, each a little farther off than the one before.
        val men = List(60) { world.stand(Vec2(200.0, 200.0) + forward(it.toDouble()) * (10.0 + it), if (it < 57) FoeKind.BANDOOKCHI else FoeKind.NISHANCHI) }
        fun threaten(threat: Threat, vararg places: Int) = places.forEach { world.alarm(men[it], threat) }
        fun nearest(count: Int) = men.take(count).map { it.id }

        sortFoes(world)
        assertEquals(nearest(24), full())
        world.engage(men.drop(57))
        // His own choice comes first of all, and it has a test of its own.
        world.soldier.aim.target = null
        threaten(Threat.ALERT, 50, 51)
        threaten(Threat.SUSPICIOUS, 40)
        sortFoes(world)
        assertEquals(nearest(18) + listOf(40, 50, 51, 57, 58, 59).map { men[it].id }, full(), "Threat first, then distance")
        val chosen = full()
        repeat(30) { sortFoes(world) }
        assertEquals(chosen, full(), "Nothing moved, so nobody changes")

        threaten(Threat.ALERT, *(20..56).toList().toIntArray())
        sortFoes(world)
        assertEquals(((20..40) + (57..59)).map { men[it].id }, full(), "Whoever fights, then the nearest of the alarmed")
        threaten(Threat.OUT, *(20..39).toList().toIntArray())
        sortFoes(world)
        assertEquals((0..3).map { men[it].id } + (40..59).map { men[it].id }, full(), "Those who gave up take no places")
    }

    @Test
    fun `Director · a rival takes a place only when he is five metres nearer`() {
        val world = field()
        val men = List(24) { world.stand(north(30.0)) }
        val rival = world.stand(north(40.0))
        fun rivalAt(metres: Double): Boolean {
            rival.pos = north(metres)
            sortFoes(world)
            assertEquals(24, world.foes.count { !world.isFar(it) })
            return !world.isFar(rival)
        }
        assertEquals(listOf(false, false, false, true, true, false), listOf(40.0, 29.0, 25.1, 24.9, 34.9, 35.1).map(::rivalAt))

        // The same men listed in another order make the same choice.
        val turned = field()
        repeat(30) { turned.stand(north(30.0)) }
        turned.foes.reverse()
        sortFoes(turned)
        assertEquals(turned.foes.map { it.id }.sorted().take(24), turned.foes.filter { !turned.isFar(it) }.map { it.id }.sorted())
    }

    @Test
    fun `Director · a targeted far man is full`() {
        val world = field(CoverKind.BRICK_WALL to Shape.Box(150.0, 260.0, 100.0, 1.0))
        val hidden = world.stand(Vec2(200.0, 350.0))
        val shown = world.stand(north(150.0))
        val thinks = mutableListOf<List<Long>>()
        val rules = Rules.BASE.with(Stage.AI) { now -> thinks += now.foes.filter { !now.isFar(it) }.map { it.id } }.withDirector()
        fun play(input: Input): List<Long> {
            rules.step(world, input.copy(holdFire = true))
            return thinks.last()
        }
        assertEquals(emptyList(), play(Input()))
        assertEquals(listOf(hidden.id), play(Input(tap = hidden.id)), "He thinks in the tick of the tap")
        assertEquals(emptyList(), play(Input()), "The tap on a man he cannot see did not last")

        assertEquals(listOf(shown.id), play(Input(tap = shown.id)))
        assertEquals(shown.id, world.soldier.aim.tapped)
        assertEquals(listOf(shown.id), play(Input()), "He stays the soldier's choice")
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(150.0, 100.0, 100.0, 1.0))
        repeat(TAPPED_HIDDEN_TICKS + 1) { play(Input()) }
        assertEquals(emptyList(), play(Input()), "The choice ran out")

        // The aim alone counts as well, and a target comes before any number of nearer men who know of him.
        val fighters = world.threaten(Threat.ALERT, 30)
        world.soldier.aim.target = hidden.id
        sortFoes(world)
        assertFalse(world.isFar(hidden))
        assertEquals(23, fighters.count { !world.isFar(it) })
        hidden.surrendered = true
        sortFoes(world)
        assertEquals(24, fighters.count { !world.isFar(it) }, "A prisoner takes no place, even under a tap")
    }

    /** A wall hides everything south of it, so a man who walks there is far. */
    private fun beat(vararg points: Vec2, blocked: Boolean = false): World {
        val walls = listOf(CoverKind.BRICK_WALL to Shape.Box(100.0, 260.0, 200.0, 1.0), CoverKind.CRATE to Shape.Box(205.0, 300.0, 1.0, 20.0))
        val world = field(*walls.take(if (blocked) 2 else 1).toTypedArray())
        world.addFoe(FoeKind.PEHREDAR, points[0], Routine.Patrol(points.toList()))
        return world
    }

    private val open = arrayOf(Vec2(200.0, 310.0), Vec2(208.0, 310.0), Vec2(208.0, 316.0), Vec2(201.0, 317.0))
    private val near = Rules.BASE.withRoutines()
    private val sorted = near.direct(::walkRoutine)

    @Test
    fun `Director · far foes step at five hertz`() {
        var strolls = 0
        val sorted = near.direct { world, foe, ticks ->
            strolls++
            walkRoutine(world, foe, ticks)
        }
        for (blocked in listOf(false, true)) {
            val world = beat(*open, blocked = blocked)
            val full = world.copy()
            val man = world.foes[0]
            strolls = 0
            for (tick in 1..900) {
                sorted.step(world, Input())
                near.step(full, Input())
                assertTrue(world.isFar(man))
                assertTrue(distance(man.pos, full.foes[0].pos) <= 0.3, "Tick $tick: ${man.pos}, a near man is at ${full.foes[0].pos}")
                assertTrue(world.cover.none { man.pos in it.shape })
            }
            assertEquals(150, strolls, "Five steps a second for thirty seconds")
        }
        // They take turns, so the work spreads over the ticks.
        val world = beat(*open)
        repeat(5) { world.addFoe(FoeKind.PEHREDAR, open[1], Routine.Patrol(open.toList())) }
        repeat(6) {
            strolls = 0
            sorted.step(world, Input())
            assertEquals(1, strolls)
        }
    }

    @Test
    fun `Director · no step is lost or doubled when a man wakes`() {
        val world = beat(*open)
        val full = world.copy()
        val man = world.foes[0]
        val rng = Rng(5)
        var awake = 0
        var shown = 0
        var wall: Long? = world.cover[0].id
        repeat(3_000) { tick ->
            if (rng.next() < 0.1) {
                wall?.let(world::removeCover)
                wall = if (wall == null) world.addCover(CoverKind.BRICK_WALL, Shape.Box(100.0, 260.0, 200.0, 1.0)) else null
            }
            // A tap on a man in sight would stay for seconds, so he is tapped only behind the wall.
            sorted.step(world, Input(tap = man.id.takeIf { wall != null && rng.next() < 0.3 }))
            near.step(full, Input())
            val seen = man.id in world.visible
            if (!world.isFar(man)) awake++ else if (seen) shown++
            // Whoever thinks fully or is on the screen is exactly where he would be if he had never been far.
            if (!world.isFar(man) || seen) assertEquals(full.foes[0].pos, man.pos, "Tick $tick")
        }
        assertTrue(awake > 300 && shown > 300, "Awake $awake, far on the screen $shown")

        val copy = world.copy()
        repeat(200) { listOf(world, copy).forEach { sorted.step(it, Input()) } }
        assertEquals(world.fingerprint(), copy.fingerprint())
    }

    @Test
    fun `Director · the coarse step leaves alone whoever has no routine to follow`() {
        fun moved(change: (World, Foe) -> Unit): Boolean {
            val world = beat(*open)
            val man = world.foes[0]
            repeat(100) { sorted.step(world, Input()) }
            assertTrue(world.isFar(man))
            change(world, man)
            val before = man.pos
            repeat(60) { sorted.step(world, Input()) }
            return man.pos != before
        }
        assertTrue(moved { _, _ -> })
        assertFalse(moved { world, man -> world.alarm(man, Threat.OUT) }, "Fleeing")
        assertFalse(moved { _, man -> man.surrendered = true }, "Surrendered")
        assertFalse(moved { _, man -> man.hp = 0.0 }, "Dead")

        // Over the cap a man who knows of the soldier stays far, but he no longer follows his beat.
        val world = beat(*open)
        val man = world.foes[0]
        world.threaten(Threat.ALERT, 24)
        world.alarm(man, Threat.ALERT)
        repeat(200) { sorted.step(world, Input(holdFire = true)) }
        assertTrue(world.isFar(man))
        assertEquals(open[0], man.pos)
    }

    private val real = Rules.BASE.withDirector()

    /** The soldier fires his rifle at a man in front of him until the first round leaves. Every tick before it is quiet. */
    private fun World.fireRifle() {
        repeat(300) {
            real.step(this, Input())
            if (events.any { it is Event.Shot }) return
        }
        error("He never fired")
    }

    @Test
    fun `Director · noise wakes a far foe`() {
        // The INSAS carries 80 m. One man hides just inside that and one just outside it, both beyond the 75 m of the near.
        val world = field(CoverKind.BRICK_WALL to Shape.Box(100.0, 260.0, 200.0, 1.0))
        val inEarshot = world.stand(Vec2(200.0, 279.0))
        val outside = world.stand(Vec2(200.0, 281.0))
        world.stand(north(30.0))
        for (man in listOf(inEarshot, outside)) Senses.of(world)[man].far = true
        world.fireRifle()
        assertFalse(world.isFar(inEarshot), "He is full in the world that the tick of the shot leaves behind")
        assertEquals(world.tick - 1, Senses.of(world)[inEarshot].heard?.tick)
        assertEquals(State.Routine, Minds.of(world)[inEarshot].state)
        assertTrue(world.isFar(outside))
        real.step(world, Input(holdFire = true))
        assertTrue(Minds.of(world)[inEarshot].state is State.Alert, "He makes up his mind in the next tick")
    }

    @Test
    fun `Director · a wound wakes a far foe for one tick`() {
        val world = field(CoverKind.BRICK_WALL to Shape.Box(100.0, 260.0, 200.0, 1.0))
        val man = world.stand(Vec2(200.0, 310.0))
        fun step(damage: Double, world: World) = Rules.BASE.with(Stage.DAMAGE) {
            // Nobody caused it. A round of the soldier would alarm him, and then he stays near (N021).
            if (damage > 0.0) applyHit(it, Hit(man.id, damage, Cause.BULLET, from = north(0.0), by = null, Weapon.INSAS))
        }.withDirector().step(world, Input())
        step(0.0, world)
        assertTrue(world.isFar(man))
        step(20.0, world)
        assertFalse(world.isFar(man))
        for (each in listOf(world, world.copy())) {
            step(0.0, each)
            assertFalse(each.isFar(each.foes[0]), "He thinks in the tick after the hit")
            step(0.0, each)
            assertTrue(each.isFar(each.foes[0]), "Still calm, he is far again")
        }
    }

    /** A man in the open sees the soldier. His squad stands behind a wall beyond the near, some within his shout. */
    @Test
    fun `Director · a shout wakes the far men who hear it`() {
        val scout = ScenarioFoe(1, FoeKind.NISHANCHI, Vec2(200.0, 262.0))
        val near = ScenarioFoe(2, FoeKind.BANDOOKCHI, Vec2(200.0, 262.0 + SquadTable.SHOUT_METRES - 1))
        val beyond = ScenarioFoe(3, FoeKind.BANDOOKCHI, Vec2(200.0, 262.0 + SquadTable.SHOUT_METRES + 1))
        val world = Scenario(
            "shout", Size(400.0, 400.0), soldier = Vec2(200.0, 200.0), foes = listOf(scout, near, beyond),
            cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(100.0, 270.0, 200.0, 1.0))),
            setups = listOf(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2, 3))))),
        ).world(seed = 7)
        fun man(id: Long) = checkNotNull(world.foe(id))
        var told = emptyList<Long>()
        while (told.isEmpty()) {
            check(world.tick < 300) { "Nobody ever shouted" }
            real.step(world, Input(holdFire = true))
            told = world.events.filterIsInstance<Told>().map { it.receiver }
            if (told.isEmpty()) assertTrue(world.isFar(man(2)) && world.isFar(man(3)), "Tick ${world.tick}")
        }
        assertEquals(listOf(2L), told)
        assertFalse(world.isFar(man(2)), "He is full by the end of the tick of the shout")
        assertTrue(world.isFar(man(3)))
    }

    @Test
    fun `Director · a noise that wakes forty keeps the best twenty four`() {
        val world = field(CoverKind.BRICK_WALL to Shape.Box(100.0, 250.0, 200.0, 1.0))
        val men = List(40) { world.stand(Vec2(190.0 + it % 20, 277.0 + it / 20)) }
        for (man in men) Senses.of(world)[man].far = true
        world.stand(north(30.0))
        world.fireRifle()
        // The man he shoots at takes the first of the places.
        val best = men.sortedWith(compareBy({ distance(it.pos, world.soldier.pos) }, { it.id })).take(23)
        assertEquals(best.toSet(), men.filter { !world.isFar(it) }.toSet())
        assertTrue(men.all { Senses.of(world)[it].heard != null }, "The others remember what they heard")
    }

    @Test
    fun `Director · intensity rows are written as csv`() {
        val rows = listOf(Sample(0, 0.0, 0, 100.0), Sample(1, 36.5, 3, 87.25), Sample(2, 100.0, 12, 0.0))
        assertEquals("second,intensity,fighting,health\n0,0.00,0,100.00\n1,36.50,3,87.25\n2,100.00,12,0.00\n", intensityCsv(rows))
        val local = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals("second,intensity,fighting,health\n1,36.50,3,87.25\n", intensityCsv(rows.subList(1, 2)), "A comma always parts two columns")
        } finally {
            Locale.setDefault(local)
        }

        val world = field()
        world.threaten(Threat.FIGHTING, 3)
        world.threaten(Threat.OUT, 2)
        val rules = Rules.BASE.withPeacefulMinds()
        val samples = (0 until 90).mapNotNull {
            rules.step(world, Input(holdFire = true))
            if (it == 60) world.soldier.hp = 40.0
            sample(world)
        }
        assertEquals(listOf(Sample(1, 18.0, 3, 100.0), Sample(2, 36.0, 3, 100.0), Sample(3, 36.0, 3, 40.0)), samples.map { it.copy(intensity = (it.intensity * 100).roundToInt() / 100.0) }, "One row for each second, and the fight began in the first three ticks")
    }

    private companion object {
        const val INTEL = 901L
    }
}
