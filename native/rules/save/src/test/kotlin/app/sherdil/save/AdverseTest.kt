package app.sherdil.save

import app.sherdil.rules.Deck
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.FireMode
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Moment
import app.sherdil.rules.Options
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.moment
import app.sherdil.rules.randomPilot
import app.sherdil.rules.resumeAt
import app.sherdil.rules.scenarios.SCENARIOS
import app.sherdil.rules.scenarios.crowd
import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Each of these caught a break that every other test let through. */
class AdverseTest {
    private val patch = Zone(Shape.Box(1.0, 1.0, 5.0, 5.0), Surface.SNOW, 2.0)

    @Test
    fun `Header · numbers above 32 bits and another scenario come back whole`() {
        val records = records(scenario = crowd())
        val world = crowd().world(seed = 1).also { it.resumeAt(Moment(5_000_000_007, 1, it.lastControls)) }
        world.controls = world.lastControls
        val header = records.opened(records.save(world, attempt = 6_000_000_011)).header

        assertEquals("crowd", header.scenario)
        assertEquals(6_000_000_011, header.attempt)
        assertEquals(5_000_000_007, header.tick)
    }

    @Test
    fun `Header · any difference between the map and its scenario stops a capture`() {
        val edits = listOf(range().copy(size = Size(60.0, 121.0)), range().copy(zones = listOf(patch)), range().copy(weather = Weather.FOG), range().copy(decks = listOf(Deck.Floor(Shape.Box(1.0, 1.0, 2.0, 2.0), 3.0))))
        for (edit in edits) assertIs<Captured.Refused>(records(scenario = edit).capture(played(ticks = 1), attempt = 1, step = 1))
    }

    @Test
    fun `Header · building the same scenario twice gives the same map`() {
        for (build in SCENARIOS.values) assertEquals(build().map, build().map)
    }

    @Test
    fun `Size · two lengths that wrap round to the right sum claim no memory`() {
        val saved = records().save(played(ticks = 3))
        val rest = saved.size - 20 - Int.MAX_VALUE
        val bytes = saved.withInt(HEADER_SIZE_AT, Int.MAX_VALUE).withInt(PAYLOAD_SIZE_AT, rest).resealed()
        assertContains(assertIs<Reading.Damaged>(records().read(bytes)).reason, "lengths")
    }

    @Test
    fun `Size · a record too large to be read again is never written`() {
        val world = played(ticks = 3).also { world -> world.parts["n021"] = Memory((0L..300_000L).associateWithTo(sortedMapOf()) { 1.0 }) }
        assertFailsWith<IllegalStateException> { records().save(world) }
    }

    @Test
    fun `Playable · a patrol off the map, a mode the gun lacks and a tick before the start are refused`() {
        val broken = listOf<Pair<String, (World) -> Unit>>(
            "patrols" to { it.foes += Foe(it.addItem("bandage", Vec2(1.0, 1.0)), FoeKind.DHAAVA, Vec2(1.0, 1.0), 50.0, Routine.Patrol(listOf(Vec2(-1.0, 1.0)))).also { foe -> it.items.removeAll { item -> item.id == foe.id } } },
            "mode" to { it.soldier.gun!!.mode = FireMode.AUTO },
            "No tick" to { it.resumeAt(it.moment.copy(tick = -1)) },
        )
        for ((why, damage) in broken) {
            val reading = records().read(records().write(bypass(played(ticks = 3).also(damage))))
            assertContains(assertIs<Reading.Unsupported>(reading, "$why was opened").reason, why)
        }
    }

    /** The frozen world has the same answer in several of these, so it cannot see two of them trade places. */
    @Test
    fun `Frozen · every yes or no keeps its own place in the layout`() {
        fun payload(change: (World) -> Unit) = Envelope.open(plain.intAt(0), records().save(fullWorld().also(change))).payload
        fun press(change: (Input) -> Input): (World) -> Unit = {
            it.resumeAt(it.moment.copy(lastControls = change(it.lastControls)))
            it.controls = it.lastControls
        }
        val before = payload {}
        val places = listOf(
            press { it.copy(sprint = false) }, press { it.copy(holdFire = true) }, press { it.copy(reload = false) }, press { it.copy(drop = true) },
            press { it.copy(tie = false) }, press { it.copy(aad = true) }, press { it.copy(blind = false) }, press { it.copy(roll = true) }, press { it.copy(climb = false) }, press { it.copy(heal = false) },
            { it.soldier.sprintArmed = true }, { it.soldier.bumped = false }, { it.soldier.gun!!.warned = false }, { it.items[2].held = false },
            { it.foes[0].aiming = false }, { it.foes[0].leaving = false },
        ).map { change -> payload(change).let { after -> before.indices.single { before[it] != after[it] } } }
        assertEquals(listOf(22, 34, 62, 63, 73, 74, 75, 76, 77, 94, 260, 269, 517, 1451, 1054, 1056), places)
    }

    private val plain = records().save(fullWorld())

    @Test
    fun `Play · saved and opened every few ticks, random runs go on exactly as they would have`() {
        var shots = 0
        for (seed in 1L..16) {
            val pilot = randomPilot(seed)
            val live = range().world(seed, Options(Difficulty.JAWAN, autoReload = seed % 2 == 0L, autoSidearm = seed % 3 == 0L))
            var resumed = live.copy()
            repeat(1_200) { step ->
                val input = pilot(live)
                Rules.BASE.step(live, input)
                Rules.BASE.step(resumed, input)
                assertEquals(live.events, resumed.events, "seed $seed, tick ${live.tick}")
                shots += live.events.count { it is Event.Shot }
                if (step % 7 == 0) resumed = records().opened(records().save(resumed)).world.also { assertSameWorld(live, it) }
            }
        }
        assertNotEquals(0, shots)
        assertTrue(shots > 40, "Only $shots shots")
    }
}
