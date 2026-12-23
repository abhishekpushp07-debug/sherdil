package app.sherdil.ai.minds

import app.sherdil.ai.senses.Heard
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How long each state lasts. The men stand where the test puts them, unless it says otherwise. */
class WaitsTest {
    private val spot = Vec2(20.0, 20.0)

    /** A man who has just grown suspicious of the spot. */
    private fun suspicious(at: Vec2 = Vec2(21.0, 20.0), seed: Long = 7, blur: Double = 0.0): World {
        val world = field(at, seed = seed)
        world.sense().aware = 35.0
        world.sense().heard = Heard(spot, 0, 6.0, blur)
        world.play()
        assertEquals(State.Suspicious(spot, blur), world.mind().state)
        return world
    }

    /** Another phase holds his feet, so only the test moves him. */
    private val held = RULES.with(Stage.AI) { world -> world.mind().taken = true }

    /** Ticks until his next change, and the change itself. */
    private fun World.nextChange(limit: Int = 1800, rules: Rules = RULES): Pair<Int, Changed>? {
        repeat(limit) { index -> play(1, rules).firstNotNullOfOrNull { it as? Changed }?.let { return index + 1 to it } }
        return null
    }

    @Test
    fun `States · suspicion ends after the look`() {
        val ticks = (1L..200L).map { seed ->
            val world = suspicious(seed = seed)
            world.sense().aware = 0.0
            val (tick, change) = checkNotNull(world.nextChange(), { "He looks for ever" })
            assertEquals(Changed(1, State.Suspicious(spot), State.Routine, Why.NOTHING_THERE), change)
            assertEquals(0.0, world.sense().base, "A false alarm leaves him as he was")
            tick
        }
        assertTrue(ticks.min() in 240..255 && ticks.max() in 345..361, "The looks took from ${ticks.min()} to ${ticks.max()} ticks")
        assertEquals(ticks[6], suspicious(seed = 7).nextChange()?.first, "The same seed gives the same look")
    }

    @Test
    fun `States · the look begins only at the spot, or where the sound may have been`() {
        fun looks(x: Double, blur: Double = 0.0) = suspicious(Vec2(x, 20.0), blur = blur).nextChange(rules = held) != null
        assertTrue(looks(21.49))
        assertTrue(!looks(21.51))
        assertTrue(!looks(27.5, blur = 7.0))
        assertTrue(looks(26.9, blur = 7.0))
    }

    @Test
    fun `States · a new noise moves the spot and starts the look again`() {
        val world = suspicious()
        world.play(150)
        val other = Vec2(21.0, 21.0)
        world.sense().hear(world, other)
        assertEquals(emptyList(), world.play(1 + 239))
        assertEquals(State.Suspicious(other), world.mind().state)
        val (tick, change) = checkNotNull(world.nextChange())
        assertEquals(State.Routine, change.to)
        assertTrue(tick <= 122)
    }

    @Test
    fun `States · what is left of his awareness does not start a second look`() {
        val world = suspicious()
        world.sense().aware = 60.0
        assertTrue(world.nextChange() != null)
        assertEquals(null, world.nextChange(), "Nothing new happened")
        world.sense().hear(world, spot)
        assertEquals(Changed(1, State.Routine, State.Suspicious(spot), Why.HEARD), world.play().single())
    }

    @Test
    fun `States · a look waits while he is far and until he is back at the spot`() {
        val world = suspicious()
        val whole = checkNotNull(world.copy().nextChange()).first
        world.play(90)
        world.sense().far = true
        world.play(3600)
        world.foes[0].pos = Vec2(40.0, 40.0)
        world.sense().far = false
        world.play(1)
        assertEquals(State.Suspicious(spot), world.mind().state)
        world.foes[0].pos = Vec2(21.0, 20.0)
        assertEquals(whole - 90, world.nextChange()?.first)
    }

    /** A man in a fight who saw the soldier at the spot on his last tick and has lost sight of him now. */
    private fun fighting(at: Vec2 = Vec2(20.0, 30.0)): World {
        val world = field(at)
        world.sense().aware = 100.0
        world.sense().see(world, spot, now = true)
        world.play()
        assertEquals(State.Combat(spot), world.mind().state)
        world.sense().see(world, spot, tick = 0, now = false)
        return world
    }

    @Test
    fun `States · a lost foe keeps the old position`() {
        val world = fighting()
        // The soldier slips away and shoots from somewhere else, but only sight tells a fighting man where he is.
        world.sense().hear(world, Vec2(40.0, 20.0), loud = 80.0)
        assertEquals(emptyList(), world.play(29))
        assertEquals(listOf<Event>(Changed(1, State.Combat(spot), State.Lost(spot), Why.LOST_SIGHT)), world.play())
        world.sense().hear(world, Vec2(40.0, 20.0), loud = 80.0)

        val seen = world.copy()
        assertEquals(emptyList(), world.play(179))
        assertEquals(listOf<Event>(Changed(1, State.Lost(spot), State.Alert(spot), Why.SLIPPED_AWAY)), world.play())

        val new = Vec2(22.0, 20.0)
        seen.play(177)
        seen.sense().see(seen, new, now = true)
        assertEquals(listOf<Event>(Changed(1, State.Lost(spot), State.Combat(new), Why.SAW)), seen.play())
        seen.sense().see(seen, spot, now = true)
        assertEquals(emptyList(), seen.play())
        assertEquals(State.Combat(spot), seen.mind().state, "While he sees him he knows where he is")
    }

    @Test
    fun `States · short gaps in sight do not add up`() {
        val world = fighting()
        repeat(20) {
            assertEquals(emptyList(), world.play(27))
            world.sense().see(world, spot, now = true)
            assertEquals(emptyList(), world.play())
            world.sense().see(world, spot, now = false)
        }
    }

    @Test
    fun `States · time far away does not count as time without sight`() {
        val world = fighting()
        world.play(30 + 150)
        world.sense().far = true
        world.play(900)
        world.sense().far = false
        assertEquals(emptyList(), world.play(29))
        assertEquals(State.Alert(spot), world.play().filterIsInstance<Changed>().single().to)
    }

    @Test
    fun `States · he turns to the man he fights and walks to where he lost him`() {
        val world = fighting(at = Vec2(20.0, 10.0))
        val foe = world.foes[0]
        val start = foe.pos
        world.play()
        assertEquals(8 * PI / 180, abs(foe.heading), 1e-9, "Nobody turns at once")
        world.play(19)
        assertEquals(160 * PI / 180, abs(foe.heading), 1e-9)
        world.play(10)
        assertEquals(start, foe.pos, "In a fight his feet belong to the fighting rules")
        world.play(60)
        assertEquals(1.8 * 2, distance(start, foe.pos), 0.1)
        assertEquals(Pose.AIM, world.mind().pose)
    }

    @Test
    fun `States · he does not push against a wall that hides the place`() {
        val world = fighting(at = Vec2(20.0, 10.0))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(15.0, 10.6, 10.0, 0.4))
        world.play(30 + 100)
        val tick = List(60) { world.play(); world.mind().progress }
        assertEquals(1, tick.toSet().size, "He goes on trying")
    }

    @Test
    fun `States · a man who was far away gets a fresh try at a wall`() {
        val world = fighting(at = Vec2(20.0, 10.0))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(15.0, 10.6, 10.0, 0.4))
        world.play(30)
        world.play(80)
        world.sense().far = true
        world.play(100)
        world.sense().far = false
        world.play(1 + 60)
        assertTrue(!world.mind().there, "He gave up at once")
        world.play(35)
        assertTrue(world.mind().there)
    }

    @Test
    fun `States · with real eyes he follows a man who hides to where he saw him last`() {
        val world = field(Vec2(20.0, 30.0), soldier = spot)
        val rules = Rules.BASE.withMinds()
        world.play(60, rules)
        assertEquals(State.Combat(spot), world.mind().state)
        world.soldier.pos = Vec2(50.0, 55.0)
        val changes = world.play(300, rules).filterIsInstance<Changed>()
        assertEquals(listOf(State.Lost(spot) to Why.LOST_SIGHT, State.Alert(spot) to Why.SLIPPED_AWAY), changes.map { it.to to it.why })
        assertTrue(distance(world.foes[0].pos, spot) < 1.0)
    }

    /** A man who has just been alarmed by a shot at the spot. */
    private fun alarmed(seed: Long = 7, base: Double = 0.0): World {
        val world = field(Vec2(20.0, 30.0), seed = seed)
        world.sense().base = base
        world.sense().aware = 70.0
        world.sense().hear(world, spot, loud = 80.0)
        world.play()
        assertEquals(State.Alert(spot), world.mind().state)
        world.sense().aware = base
        return world
    }

    @Test
    fun `States · search ends wary after thirty to forty five seconds`() {
        val ticks = (1L..200L).map { seed ->
            val world = alarmed(seed)
            val (tick, change) = checkNotNull(world.nextChange()) { "He searches for ever" }
            assertEquals(State.Routine to Why.GAVE_UP, change.to to change.why)
            assertEquals(20.0 to 20.0, world.sense().base to world.sense().aware)
            tick
        }
        assertTrue(ticks.min() in 900..930 && ticks.max() in 1320..1351, "The searches took from ${ticks.min()} to ${ticks.max()} ticks")
        assertEquals(ticks[6], alarmed(seed = 7).nextChange()?.first, "The same seed gives the same search")
    }

    @Test
    fun `States · every search leaves him warier up to a limit`() {
        val after = listOf(0.0, 20.0, 25.0, 30.0, 34.0).associateWith { base -> alarmed(base = base).also { it.nextChange() }.sense().base }
        assertEquals(mapOf(0.0 to 20.0, 20.0 to 30.0, 25.0 to 30.0, 30.0 to 30.0, 34.0 to 34.0), after)
    }

    @Test
    fun `States · a new sight or noise moves the search and starts its time again`() {
        val new = Vec2(30.0, 20.0)
        for (tell in listOf<(World) -> Unit>({ it.sense().hear(it, new) }, { it.sense().see(it, new) })) {
            val world = alarmed()
            world.play(750)
            tell(world)
            assertEquals(emptyList(), world.play(1 + 899))
            assertEquals(new, (world.mind().state as State.Alert).lastKnown)
            assertEquals(State.Routine, world.nextChange()?.second?.to)
            assertEquals(null, world.nextChange(), "Old news does not start another search")
        }
    }

    @Test
    fun `States · old reports told again by turns do not keep a search alive`() {
        val newer = Heard(spot, 100, 25.0, 0.0)
        val older = Heard(spot, 50, 25.0, 0.0)
        for (from in listOf(State.Alert(spot), State.Suspicious(spot))) {
            val world = field(spot)
            world.play(200)
            world.mind().enter(from)
            val changes = List(1500) { tick ->
                world.sense().heard = if (tick % 2 == 0) newer else older
                world.play()
            }.flatten()
            assertEquals(1, changes.size, "$from")
        }
    }

    @Test
    fun `States · a wait takes the same ticks however often he is far away`() {
        for (from in listOf(State.Alert(spot), State.Suspicious(spot), State.Combat(spot), State.Lost(spot))) for (seed in 1L..10L) {
            fun ticks(gaps: Boolean): Int {
                val chance = Random(seed)
                val world = field(spot, seed = seed)
                world.play()
                world.mind().enter(from)
                for (tick in 1..2000) {
                    if (gaps && chance.nextInt(20) == 0) {
                        world.sense().far = true
                        assertEquals(emptyList(), world.play(1 + chance.nextInt(60)))
                        world.sense().far = false
                    }
                    if (world.play().isNotEmpty()) return tick
                }
                error("$from never ends")
            }
            assertEquals(ticks(gaps = false), ticks(gaps = true), "$from, seed $seed")
        }
    }

    @Test
    fun `States · a noise he missed while far begins the look and the search again`() {
        for ((from, least) in listOf(State.Alert(spot) to 899, State.Suspicious(spot) to 239)) {
            val world = field(spot)
            world.play()
            world.mind().enter(from)
            world.play(least - 10)
            world.sense().far = true
            world.play(5)
            world.sense().hear(world, Vec2(20.5, 20.0))
            world.play(99)
            world.sense().far = false
            assertEquals(emptyList(), world.play(least), "$from")
            assertEquals(1, world.play(460).size, "$from")
        }
    }

    @Test
    fun `States · a noise far off in the middle of a look waits for him to get there`() {
        val world = field(spot)
        world.mind().enter(State.Suspicious(spot))
        world.play(100, held)
        world.sense().hear(world, Vec2(30.0, 20.0))
        assertEquals(emptyList(), world.play(600, held))
        world.foes[0].pos = Vec2(29.0, 20.0)
        assertEquals(1, world.play(400, held).size)
    }

    @Test
    fun `States · with real eyes one fight ends in one loss, one search and one return`() {
        val rules = Rules.BASE.withMinds()
        for (seed in 1L..20L) {
            val world = field(Vec2(20.0, 30.0), seed = seed, soldier = spot)
            world.addCover(CoverKind.BRICK_WALL, Shape.Box(40.0, 40.0, 16.0, 0.5))
            while (world.mind().state !is State.Combat) world.play(1, rules)
            // He is gone at once, while awareness is still full.
            world.soldier.pos = Vec2(48.0, 41.5)
            val changes = List(3600) { tick -> world.play(1, rules).filterIsInstance<Changed>().map { tick + 1 to it.why } }.flatten()
            assertEquals(listOf(Why.LOST_SIGHT, Why.SLIPPED_AWAY, Why.GAVE_UP), changes.map { it.second }, "Seed $seed")
            assertEquals(listOf(30, 210), changes.take(2).map { it.first })
            assertTrue(changes[2].first - 210 in 900..1350)
            assertEquals(20.0 to 20.0, world.sense().base to world.sense().aware)
        }
    }

    @Test
    fun `States · a wary man notices sooner`() {
        fun ticksToFight(world: World): Int {
            var ticks = 0
            while (world.mind().state !is State.Combat && ticks < 300) {
                world.play(1, Rules.BASE.withMinds())
                if (world.sense().seesNow) ticks++
            }
            return ticks
        }
        val wary = alarmed()
        wary.nextChange()
        wary.soldier.pos = Vec2(20.0, 1.0)
        wary.foes[0].pos = Vec2(20.0, 30.0)
        wary.foes[0].heading = 0.0
        val calm = field(Vec2(20.0, 30.0), soldier = Vec2(20.0, 1.0))
        assertTrue(ticksToFight(wary) < ticksToFight(calm) - 5)
    }
}
