package app.sherdil.ai.senses

import app.sherdil.rules.Action
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.headingOf
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.slide
import app.sherdil.rules.times
import java.lang.reflect.Modifier
import kotlin.math.PI
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SensesTest {
    @Test
    fun `Senses · table holds the design numbers`() {
        val design = repoText("docs/v2/SENSES.md")
        fun numbers(pattern: String) =
            checkNotNull(Regex(pattern).find(design)) { "The design no longer says: $pattern" }.groupValues.drop(1).map { it.toDouble() }

        assertEquals(
            numbers("""([\d.]+) s at (\d+) m, ([\d.]+) s at (\d+) m, ([\d.]+) s at 45 m \(his range\)"""),
            listOf(Detect.NEAR_SECONDS, Detect.NEAR_METRES, Detect.FAR_SECONDS, Detect.FAR_METRES, Detect.LIMIT_SECONDS),
        )
        assertEquals(
            numbers("""walking x([\d.]+) time, running x([\d.]+), sprinting x([\d.]+)"""),
            listOf(Gait.WALK, Gait.RUN, Gait.SPRINT).map { it.notice },
        )
        assertEquals(numbers("""unseen beyond (\d+) m"""), listOf(Detect.CONCEALED_METRES))

        // These come from the S011 cards, because the design page has no number for them.
        assertEquals(1.0, Gait.STILL.notice)
        assertEquals(0.2, Detect.TOUCHING_SECONDS)
        assertEquals(listOf(35.0, 70.0, 100.0), Notice.entries.map { it.aware })
    }

    @Test
    fun `Senses · detect time follows the distance curve`() {
        fun check(range: Double, vararg points: Pair<Double, Double>) {
            for ((metres, seconds) in points) assertEquals(seconds, detectSeconds(metres, range), 1e-12, "$metres m of $range m")
        }
        check(45.0, 0.0 to 0.2, 5.0 to 0.3, 10.0 to 0.4, 20.0 to 0.8, 30.0 to 1.2, 37.5 to 2.1, 45.0 to 3.0)
        // The last line always ends at the foe's own range.
        check(35.0, 30.0 to 1.2, 32.5 to 2.1, 35.0 to 3.0)
        check(220.0, 30.0 to 1.2, 125.0 to 2.1, 220.0 to 3.0)
        for (range in listOf(35.0, 45.0, 220.0)) assertEquals(Double.POSITIVE_INFINITY, detectSeconds(range + 0.001, range))
    }

    @Test
    fun `Senses · stance and movement scale the time`() {
        fun check(seconds: Double, stance: Stance, gait: Gait) =
            assertEquals(seconds, noticeSeconds(10.0, 45.0, stance, gait), 1e-12, "$stance $gait")
        check(0.4, Stance.STAND, Gait.STILL)
        check(0.8, Stance.CROUCH, Gait.STILL)
        check(1.6, Stance.PRONE, Gait.STILL)
        check(0.32, Stance.STAND, Gait.WALK)
        check(0.2, Stance.STAND, Gait.RUN)
        check(0.12, Stance.STAND, Gait.SPRINT)
        // Both factors count for a man who creeps.
        check(0.64, Stance.CROUCH, Gait.WALK)
        assertEquals(Double.POSITIVE_INFINITY, noticeSeconds(45.1, 45.0, Stance.STAND, Gait.SPRINT))
    }

    @Test
    fun `Senses · walls cone and night stop the fill`() {
        fun check(seconds: Double, world: World, case: String) =
            assertEquals(seconds, noticeTime(world, world.foes[0]), 1e-12, case)
        fun behind(kind: CoverKind) = listOf(Cover(50, kind, Shape.Box(45.0, 249.0, 10.0, 0.4), kind.hp))
        fun looking(degreesOff: Double) = duel(20.0).also { it.foes[0].heading += degreesOff * PI / 180 }
        val never = Double.POSITIVE_INFINITY

        check(0.8, duel(20.0), "in the open")
        check(never, duel(20.0, cover = behind(CoverKind.HUT_WALL)), "behind a wall")
        check(never, duel(20.0, cover = behind(CoverKind.STONE_WALL_HIGH)), "behind high cover")
        check(0.8, duel(20.0, cover = behind(CoverKind.SANDBAG_WALL)), "standing behind low cover")
        check(never, duel(20.0, cover = behind(CoverKind.SANDBAG_WALL)).also { it.soldier.stance = Stance.CROUCH }, "crouched behind low cover")
        check(0.8, looking(50.0), "at the edge of his view")
        check(never, looking(60.0), "outside his view")
        check(never, looking(-60.0), "outside his view on the other side")
        check(1.2, duel(30.0), "30 m by day")
        check(never, duel(30.0, weather = Weather.NIGHT), "30 m by night")
        check(1.2, duel(30.0, weather = Weather.NIGHT, lamps = listOf(Vec2(55.0, 250.0))), "beside a lamp at night")
        check(never, duel(30.0, weather = Weather.NIGHT, lamps = listOf(Vec2(50.0, 220.0))), "the lamp is beside the foe")

        check(2.1, duel(32.5, FoeKind.PEHREDAR), "near the end of a sentry's own range")
        check(2.1, duel(125.0, FoeKind.NISHANCHI), "halfway along a marksman's last line")
        check(1.56, duel(33.0, weather = Weather.DUSK), "dusk shortens how far he sees, not how fast he notices")
        check(1.6, duel(20.0).also { it.soldier.stance = Stance.CROUCH }, "crouched in the open")
        check(1.28, duel(20.0).also { it.soldier.stance = Stance.CROUCH; it.soldier.gait = Gait.WALK }, "creeping in the open")

        val slow = duel(20.0)
        slow.sense.noticeFactor = 2.0
        check(1.6, slow, "a foe who needs twice as long")
        slow.sense.noticeFactor = never
        check(never, slow, "a foe who sees nothing")
    }

    @Test
    fun `Senses · the soldier gait changes the notice time`() {
        val times = mapOf(Gait.STILL to 1.2, Gait.WALK to 0.96, Gait.RUN to 0.6, Gait.SPRINT to 0.36)
        for ((gait, seconds) in times) {
            val world = duel(30.0).also { it.soldier.gait = gait }
            assertEquals(seconds, noticeTime(world, world.foes[0]), 1e-12, "$gait")
        }

        // The gait comes from the player's own stick. One step sideways hardly changes the distance.
        val world = duel(30.0)
        val sticks = listOf(Input(mx = 0.4) to 0.96, Input(mx = 0.8) to 0.6, Input(mx = 1.0, sprint = true) to 0.36, Input() to 1.2)
        for ((input, seconds) in sticks) {
            Rules.BASE.step(world, input)
            assertEquals(seconds, noticeTime(world, world.foes[0]), 0.001, "$input")
        }
    }

    @Test
    fun `Senses · awareness fills in the table time`() {
        val world = duel(30.0)
        GAME.play(world, 33)
        assertTrue(world.sense.seesNow)
        assertEquals(100.0 * 33 / 36, world.sense.aware, 1e-9)
        GAME.play(world, 2)
        assertTrue(world.sense.aware < 100.0)
        GAME.play(world, 1)
        assertEquals(100.0, world.sense.aware)
        GAME.play(world, 30)
        assertEquals(100.0, world.sense.aware)
        assertEquals(listOf(SOLDIER_AT, world.soldier.heading, 65L), with(world.sense) { listOf(lastSeen, lastSeenHeading, lastSeenTick) })

        // What he saw last follows a man who walks on in plain view.
        GAME.play(world, 30, Input(mx = 0.4))
        assertNotEquals(SOLDIER_AT, world.soldier.pos)
        assertEquals(listOf(world.soldier.pos, PI / 2, 95L), with(world.sense) { listOf(lastSeen, lastSeenHeading, lastSeenTick) })
    }

    @Test
    fun `Senses · awareness drains after he breaks view`() {
        fun turnedAway(aware: Double, base: Double = 0.0) = duel(20.0).also {
            it.foes[0].heading = 0.0
            it.sense.aware = aware
            it.sense.base = base
        }
        val world = turnedAway(80.0)
        GAME.play(world, 45)
        assertEquals(80.0, world.sense.aware)
        GAME.play(world, 1)
        assertEquals(79.5, world.sense.aware)
        fun fadeQuietly(ticks: Int) = repeat(ticks) {
            GAME.step(world, Input())
            assertEquals(emptyList(), world.events.filterIsInstance<Noticed>(), "He told a level on the way down")
        }
        fadeQuietly(59)
        assertEquals(50.0, world.sense.aware, 1e-9)
        fadeQuietly(300)
        assertEquals(0.0, world.sense.aware)
        assertEquals(45, world.sense.unseenTicks)

        // The last step down is shorter than the others.
        val wary = turnedAway(80.0, base = 20.2)
        GAME.play(wary, 300)
        assertEquals(20.2, wary.sense.aware)

        // A foe who never noticed anything stays as good as new, so he is left out of the fingerprint.
        val idle = turnedAway(0.0)
        GAME.play(idle, 60)
        assertEquals(Sense().mark, idle.sense.mark)

        // A base that is set above his awareness does not lift it.
        val calm = turnedAway(10.0, base = 20.0)
        GAME.play(calm, 300)
        assertEquals(10.0, calm.sense.aware)
    }

    @Test
    fun `Senses · one glimpse starts the wait again`() {
        val world = duel(30.0)
        val foe = world.foes[0]
        GAME.play(world, 20)
        foe.heading = 0.0
        GAME.play(world, 40)
        foe.heading = PI
        while (!world.sense.seesNow) GAME.play(world, 1)
        foe.heading = 0.0
        val aware = world.sense.aware
        GAME.play(world, 45)
        assertEquals(aware, world.sense.aware)
        GAME.play(world, 1)
        assertTrue(world.sense.aware < aware)
    }

    @Test
    fun `Senses · each threshold speaks once`() {
        val world = duel(30.0)
        val told = mutableListOf<Pair<Long, Noticed>>()
        fun play(ticks: Int) = repeat(ticks) {
            GAME.step(world, Input())
            world.events.filterIsInstance<Noticed>().mapTo(told) { world.tick to it }
        }
        play(80)
        fun noticed(level: Notice) = Noticed(3, level, SOLDIER_AT)
        // A share of 100 in 36 ticks passes 35 on tick 13 and 70 on tick 26.
        assertEquals(listOf(13L to noticed(Notice.SUSPICIOUS), 26L to noticed(Notice.ALERT), 36L to noticed(Notice.SEEN)), told)

        // He may say it again when his awareness has faded and comes back.
        world.foes[0].heading = 0.0
        play(45 + 10)
        world.foes[0].heading = PI
        play(10)
        assertEquals(noticed(Notice.SEEN), told[3].second)
        assertEquals(4, told.size)
    }

    @Test
    fun `Senses · a warning lifts a foe and tells every level it passes`() {
        val world = duel(30.0)
        val foe = world.foes[0]
        val place = Vec2(7.0, 8.0)
        world.sense.unseenTicks = 30
        raise(world, foe, Notice.ALERT, place)
        assertEquals(70.0, world.sense.aware)
        assertEquals(0, world.sense.unseenTicks)
        assertEquals(listOf<Event>(Noticed(3, Notice.SUSPICIOUS, place), Noticed(3, Notice.ALERT, place)), world.events)

        world.events.clear()
        world.sense.unseenTicks = 30
        raise(world, foe, Notice.SUSPICIOUS, place)
        assertEquals(70.0, world.sense.aware)
        assertEquals(0, world.sense.unseenTicks)
        assertEquals(emptyList(), world.events)
    }

    @Test
    fun `Senses · detection is never instant beyond six metres`() {
        val seen = mutableSetOf<FoeKind>()
        for (kind in FoeKind.entries) for (half in 13..90) for (weather in Weather.entries) for (keen in listOf(1.0, 0.1)) {
            val world = duel(half / 2.0, kind, weather = weather)
            world.sense.noticeFactor = keen
            for (stance in Stance.entries) for (gait in Gait.entries) {
                world.soldier.stance = stance
                world.soldier.gait = gait
                val seconds = noticeTime(world, world.foes[0])
                assertTrue(seconds >= 0.2, "$kind took $seconds s at ${half / 2.0} m, $weather $stance $gait")
                if (seconds.isFinite()) seen += kind
            }
        }
        assertEquals(FoeKind.entries.toSet(), seen)

        // A sprinting man 10 m away would take 0.12 s. The foe needs all six looks of 0.2 s.
        val world = duel(10.0, FoeKind.SARDAR, weather = Weather.DUSK)
        GAME.play(world, 5, Input(mx = 1.0, sprint = true))
        assertTrue(world.sense.aware < 100.0)
        GAME.play(world, 1, Input(mx = 1.0, sprint = true))
        assertEquals(100.0, world.sense.aware)

        // Close up there is no such limit.
        val close = duel(6.0).also { it.soldier.gait = Gait.SPRINT }
        assertEquals(0.32 * 0.3, noticeTime(close, close.foes[0]), 1e-12)
    }

    @Test
    fun `Senses · prone and concealed is unseen past eight metres`() {
        fun lying(metres: Double, kind: FoeKind = FoeKind.BANDOOKCHI, surface: Surface = Surface.GRASS, stance: Stance = Stance.PRONE, weather: Weather = Weather.CLEAR) =
            duel(metres, kind, surface = surface, weather = weather).also { it.soldier.stance = stance }
        fun aware(world: World, input: Input = Input()): Double {
            GAME.play(world, 90, input)
            return world.sense.aware
        }

        for (kind in FoeKind.entries) {
            assertEquals(0.0, aware(lying(8.1, kind)), "$kind found him in the grass at 8.1 m")
            assertEquals(100.0, aware(lying(8.0, kind)), "$kind missed him at 8 m")
        }
        assertEquals(0.0, aware(lying(100.0, FoeKind.NISHANCHI)))
        assertEquals(0.0, aware(lying(9.0, weather = Weather.DUSK)))

        // Without grass, or as soon as he crawls or rises, he can be noticed as usual.
        assertEquals(100.0, aware(lying(9.0, surface = Surface.GROUND)))
        assertEquals(100.0, aware(lying(9.0, surface = Surface.SNOW)))
        assertEquals(100.0, aware(lying(9.0), Input(mx = 1.0)))
        assertEquals(100.0, aware(lying(9.0, stance = Stance.CROUCH)))
        assertEquals(100.0, aware(lying(9.0, stance = Stance.STAND)))
        // On a roof he lies above the grass, not in it.
        assertEquals(100.0, aware(lying(9.0).also { it.soldier.raised = 3.0 }))
    }

    @Test
    fun `Senses · stepping the world fills a watching foe`() {
        val world = duel(20.0, FoeKind.SARDAR, weather = Weather.DUSK)
        world.soldier.stance = Stance.CROUCH
        val watching = world.foes[0]
        fun another(change: Foe.(Sense) -> Unit): Foe {
            val foe = checkNotNull(world.foe(world.addFoe(FoeKind.SARDAR, watching.pos)))
            foe.heading = PI
            foe.change(Senses.of(world)[foe])
            return foe
        }
        val blind = mapOf(
            "faces away" to another { heading = 0.0 },
            "is dead" to another { hp = 0.0 },
            "gave up" to another { surrendered = true },
            "is far from the action" to another { it.far = true },
            "sleeps" to another { it.asleep = true },
        )
        GAME.play(world, 60)
        assertEquals(100.0, Senses.of(world)[watching].aware)
        for ((why, foe) in blind) assertEquals(0.0, Senses.of(world)[foe].aware, "A foe who $why noticed him")

        // The same happens to a foe who was looking, and what he knew fades.
        for (change in listOf<Foe.(Sense) -> Unit>({ hp = 0.0 }, { surrendered = true }, { it.far = true }, { it.asleep = true })) {
            val later = world.copy()
            later.foes[0].change(later.sense)
            GAME.play(later, 47)
            assertFalse(later.sense.seesNow)
            assertEquals(99.0, later.sense.aware)
            assertEquals(59, later.sense.lastSeenTick)
        }
    }

    @Test
    fun `Senses · foes take turns to look, so noticing starts at most two ticks late`() {
        val world = duel(30.0)
        for (id in 100L..104L) checkNotNull(world.foe(world.addFoe(FoeKind.BANDOOKCHI, world.foes[0].pos))).heading = PI
        val seen = mutableMapOf<Long, Long>()
        repeat(40) {
            GAME.step(world, Input())
            for (event in world.events) if (event is Noticed && event.level == Notice.SEEN) seen[event.foe] = world.tick
        }
        assertEquals(mapOf(3L to 36L, 100L to 38L, 101L to 37L, 102L to 36L, 103L to 38L, 104L to 37L), seen.toSortedMap())
    }

    @Test
    fun `Senses · a warning never reaches the dead or those who gave up`() {
        for (change in listOf<Foe.() -> Unit>({ hp = 0.0 }, { surrendered = true })) {
            val world = duel(30.0)
            world.foes[0].change()
            raise(world, world.foes[0], Notice.ALERT, SOLDIER_AT)
            assertEquals(0.0, world.sense.aware)
            assertEquals(emptyList(), world.events)
        }
    }

    @Test
    fun `Senses · the newest clue wins unless he sees the soldier now`() {
        val seen = Vec2(1.0, 1.0)
        val sound = Vec2(9.0, 9.0)
        fun clue(seenTick: Long?, heardTick: Long?, seesNow: Boolean = false) = Sense().also {
            it.seesNow = seesNow
            it.lastSeen = seenTick?.let { seen }
            it.lastSeenTick = seenTick
            it.heard = heardTick?.let { tick -> Heard(sound, tick, 14.0, 0.0) }
        }.clue
        assertEquals(null, clue(seenTick = null, heardTick = null))
        assertEquals(seen, clue(seenTick = 5, heardTick = null))
        assertEquals(sound, clue(seenTick = null, heardTick = 5))
        assertEquals(seen, clue(seenTick = 5, heardTick = 5))
        assertEquals(sound, clue(seenTick = 5, heardTick = 6))
        assertEquals(seen, clue(seenTick = 5, heardTick = 6, seesNow = true))
    }

    @Test
    fun `Senses · every field of a foe's memory is copied and fingerprinted`() {
        val examples = mapOf(
            "aware" to 40.0, "base" to 10.0, "noticeFactor" to 2.0, "asleep" to true, "far" to true, "seesNow" to true,
            "lastSeen" to Vec2(3.0, 4.0), "lastSeenHeading" to 1.0, "lastSeenTick" to 5L, "unseenTicks" to 6,
            "heard" to Heard(Vec2(1.0, 2.0), 3, 14.0, 0.0),
        )
        val fields = Sense::class.java.declaredFields.filter { !Modifier.isStatic(it.modifiers) }
        assertEquals(examples.keys, fields.map { it.name }.toSet())
        for (field in fields) {
            field.isAccessible = true
            val world = duel(30.0)
            Senses.of(world)
            val before = world.fingerprint()
            field.set(world.sense, examples[field.name])
            assertNotEquals(before, world.fingerprint(), "${field.name} is missing from the fingerprint")
            val copy = world.copy()
            assertEquals(world.fingerprint(), copy.fingerprint(), "${field.name} is missing from the copy")
            copy.sense.aware = 99.0
            assertNotEquals(world.fingerprint(), copy.fingerprint(), "The copy shares its memory with the original")
        }
    }

    @Test
    fun `Senses · asking after a step changes nothing`() {
        val world = duel(30.0)
        GAME.step(world, Input())
        world.addFoe(FoeKind.PEHREDAR, Vec2(10.0, 10.0))
        val before = world.fingerprint()
        for (foe in world.foes) Senses.of(world)[foe].aware
        assertEquals(before, world.fingerprint())
    }

    @Test
    fun `Senses · a pursuer first checks where he last saw him`() {
        val walls = listOf(Shape.Box(52.0, 240.0, 20.0, 0.4), Shape.Box(5.0, 270.0, 12.0, 0.4), Shape.Box(84.0, 270.0, 12.0, 0.4))
            .mapIndexed { index, shape -> Cover(50L + index, CoverKind.STONE_WALL_HIGH, shape, CoverKind.STONE_WALL_HIGH.hp) }
        // Nobody hunts in the rules yet, so this one walks to his clue and stops there.
        val hunt = GAME.with(Stage.AI) { world ->
            val foe = world.foes[0]
            val sense = Senses.of(world)[foe]
            val way = (sense.clue ?: foe.pos) - foe.pos
            if (!sense.seesNow && way.length > 0.2) {
                foe.heading = headingOf(way)
                foe.pos = slide(world, foe.pos, way * (0.1 / way.length)).end
            }
        }
        class Chase(val lastSeen: Vec2, val path: List<Vec2>)

        /** He runs behind the first wall in plain view and hides somewhere else without a sound. */
        fun chase(kind: FoeKind, light: Weather, stance: Stance, hideout: Vec2, noise: Event? = null): Chase {
            val world = duel(20.0, kind, walls, light)
            hunt.play(world, 3)
            assertTrue(world.sense.seesNow)
            while (world.sense.seesNow) hunt.step(world, Input(mx = 0.8))
            val lastSeen = checkNotNull(world.sense.lastSeen)
            world.soldier.pos = hideout
            world.soldier.stance = stance
            val path = (1..600).map { tick ->
                val rules = if (tick == 60 && noise != null) hunt.with(Stage.NOISE) { it.events += noise } else hunt
                rules.step(world, Input())
                assertFalse(world.sense.seesNow, "$kind saw him in his hideout")
                world.foes[0].pos
            }
            assertEquals(lastSeen, world.sense.lastSeen)
            return Chase(lastSeen, path)
        }

        val west = Vec2(10.0, 272.0)
        val east = Vec2(90.0, 272.0)
        for ((kind, light, stance) in listOf(
            Triple(FoeKind.BANDOOKCHI, Weather.CLEAR, Stance.STAND),
            Triple(FoeKind.PEHREDAR, Weather.FOG, Stance.CROUCH),
            Triple(FoeKind.DHAAVA, Weather.CLEAR, Stance.PRONE),
        )) {
            val chase = chase(kind, light, stance, west)
            assertTrue(distance(chase.path.last(), chase.lastSeen) <= 0.2, "$kind stopped at ${chase.path.last()}")
            assertTrue(distance(chase.lastSeen, SOLDIER_AT) in 3.0..8.0, "${chase.lastSeen}")
            assertEquals(chase.path, chase(kind, light, stance, east).path, "$kind knew where he went")

            // A stone that lands later is a newer clue, wherever the soldier is.
            val stone = Vec2(44.0, 238.0)
            val lured = chase(kind, light, stance, west, Event.Noise(0, stone, 12.0))
            assertTrue(distance(lured.path.last(), stone) <= 0.2, "$kind stopped at ${lured.path.last()}")
        }
    }

    @Test
    fun `Senses · a forgotten opponent leaves the warnings once`() {
        val senses = { world: World -> Senses.of(world) }
        fun World.forgot() = events.filterIsInstance<Forgot>().map { it.foe }

        /** Foes 3, 100 and 101 look away. The first two know something, and the list is not in order of number. */
        fun alarmed(light: Weather) = duel(30.0, FoeKind.NISHANCHI, weather = light).also { world ->
            world.addFoe(FoeKind.PEHREDAR, Vec2(20.0, 220.0))
            world.addFoe(FoeKind.BHAARI, Vec2(80.0, 220.0))
            world.foes.reverse()
            for (foe in world.foes) foe.heading = 0.0
            for (id in listOf(3L, 100L)) raise(world, world.foe(id)!!, Notice.ALERT, SOLDIER_AT)
            GAME.step(world, Input())
            assertEquals(listOf(3L, 100L), senses(world).threats)
            assertEquals(emptyList(), world.forgot())
        }

        // He calms down. The warning ends on the tick he falls below suspicious, and he still remembers where to look.
        for (light in listOf(Weather.CLEAR, Weather.NIGHT)) {
            val world = alarmed(light)
            val calm = world.foe(3)!!
            val sound = Heard(Vec2(50.0, 230.0), 0, 14.0, 0.0)
            senses(world)[calm].heard = sound
            senses(world)[calm].aware = 40.0
            senses(world)[100].base = 40.0
            var told = 0
            repeat(300) {
                GAME.step(world, Input())
                assertEquals(senses(world)[calm].aware >= 35.0, 3L in senses(world).threats)
                if (world.forgot().isNotEmpty()) {
                    assertEquals(listOf(3L), world.forgot())
                    assertEquals(34.5, senses(world)[calm].aware)
                    told++
                }
            }
            assertEquals(1, told)
            assertEquals(sound, senses(world)[calm].heard)
            // The other one never calms down so far.
            assertEquals(listOf(100L), senses(world).threats)

            // A new alarm warns again, and its end is told again.
            raise(world, calm, Notice.SUSPICIOUS, SOLDIER_AT)
            GAME.step(world, Input())
            assertEquals(listOf(3L, 100L), senses(world).threats)
            calm.surrendered = true
            GAME.step(world, Input())
            assertEquals(listOf(3L), world.forgot())
        }

        // Someone who dies, gives up or is taken from the world is no threat from that tick on.
        val ends = listOf<World.() -> Unit>({ foe(3)!!.hp = 0.0 }, { foe(3)!!.surrendered = true }, { foes.removeAll { it.id == 3L } })
        for ((index, end) in ends.withIndex()) {
            val world = alarmed(Weather.FOG)
            GAME.with(Stage.DAMAGE) { it.end() }.step(world, Input())
            assertEquals(listOf(3L), world.forgot(), "Way $index")
            assertEquals(listOf(100L), senses(world).threats)
            GAME.step(world, Input())
            assertEquals(emptyList(), world.forgot())
            // Only a man who is gone takes his memory with him.
            assertEquals(if (index == 2) 0.0 else 70.0, senses(world)[3].aware, "Way $index")
        }
    }

    @Test
    fun `Senses · the warnings are copied and fingerprinted`() {
        /** Two worlds that know the same, but one must still tell that its foe is no threat any more. */
        fun calmed(aware: Double) = duel(30.0, FoeKind.RADIOWALA).also {
            it.foes[0].heading = 0.0
            it.sense.aware = aware
            GAME.step(it, Input())
            it.sense.aware = 0.0
            it.sense.unseenTicks = 0
        }
        val told = calmed(aware = 0.0)
        val waiting = calmed(aware = 50.0)
        assertNotEquals(told.fingerprint(), waiting.fingerprint())
        val copy = waiting.copy()
        assertEquals(waiting.fingerprint(), copy.fingerprint())
        GAME.step(copy, Input())
        assertEquals(listOf<Event>(Forgot(3)), copy.events.filterIsInstance<Forgot>())
        assertEquals(listOf(3L), Senses.of(waiting).threats)
    }

    @Test
    fun `Senses · a shot makes a threat on the same tick`() {
        for ((kind, light) in listOf(FoeKind.BANDOOKCHI to Weather.CLEAR, FoeKind.NISHANCHI to Weather.NIGHT, FoeKind.BHAARI to Weather.FOG)) {
            val world = duel(30.0, kind, weather = light)
            world.foes[0].heading = 0.0
            GAME.step(world, Input())
            assertEquals(emptyList(), Senses.of(world).threats)
            GAME.with(Stage.NOISE) { it.events += Event.Noise(0, SOLDIER_AT, 80.0) }.step(world, Input())
            assertFalse(world.sense.seesNow)
            assertEquals(listOf(3L), Senses.of(world).threats, "$kind")
        }
    }

    @Test
    fun `Senses · a rolling man is noticed like a sprinting one`() {
        // He is low while he rolls, so he counts as a crouched man who sprints.
        for ((kind, light, metres) in listOf(
            Triple(FoeKind.BANDOOKCHI, Weather.CLEAR, 30.0),
            Triple(FoeKind.NISHANCHI, Weather.NIGHT, 20.0),
            Triple(FoeKind.BHAARI, Weather.FOG, 10.0),
        )) {
            val world = duel(metres, kind, weather = light)
            fun still() = detectSeconds(distance(world.foes[0].pos, world.soldier.pos), kind.sight)
            GAME.step(world, Input(mx = 1.0, roll = true))
            while (world.soldier.action is Action.Roll) {
                assertEquals(max(0.2, still() * 2 * 0.3), noticeTime(world, world.foes[0]), 1e-12, "$kind")
                GAME.step(world, Input())
            }
            // The roll took 15 ticks. Afterwards he is a still man again, first low and then upright.
            assertEquals(15L, world.tick)
            assertEquals(still() * 2, noticeTime(world, world.foes[0]), 1e-12, "$kind")
        }

        // Real awareness fills that fast too: at 20 m in 0.48 s for a roll, and in 1.6 s for a man who stays low and still.
        fun aware(input: Input) = duel(20.0).also {
            it.soldier.stance = Stance.CROUCH
            GAME.play(it, 14, input)
        }.sense.aware
        assertTrue(aware(Input(mx = 1.0, roll = true)) > 90.0)
        assertTrue(aware(Input()) < 35.0)
    }
}
