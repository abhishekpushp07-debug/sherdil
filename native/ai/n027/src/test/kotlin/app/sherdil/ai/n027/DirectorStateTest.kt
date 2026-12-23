package app.sherdil.ai.n027

import app.sherdil.ai.fight.FightingCodec
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.n026.MoraleCodec
import app.sherdil.ai.pressure.Pressure
import app.sherdil.ai.pressure.PressureCodec
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.SensesCodec
import app.sherdil.ai.squads.Arrived
import app.sherdil.ai.squads.SquadsCodec
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.save.Captured
import app.sherdil.save.PartCodec
import app.sherdil.save.Place
import app.sherdil.save.Records
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter
import app.sherdil.save.saveAndOpen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** What the director knows, in the fingerprint of the world and in its copies. */
class DirectorStateTest {
    private val rules = Rules.BASE.withDirector()

    /** Two men stand behind a wall, more than 80 m away. */
    private val scenario = Scenario(
        "state", Size(400.0, 400.0), soldier = Vec2(200.0, 200.0),
        cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(100.0, 260.0, 200.0, 1.0))),
        foes = listOf(ScenarioFoe(1, FoeKind.BANDOOKCHI, Vec2(190.0, 300.0)), ScenarioFoe(2, FoeKind.BANDOOKCHI, Vec2(210.0, 300.0))),
    )

    private fun world(level: Difficulty = Difficulty.JAWAN) = scenario.world(seed = 7, Options(level, autoReload = true))

    @Test
    fun `Fingerprint · level director and lod count`() {
        val levels = Difficulty.entries.map { world(it).fingerprint() }
        assertEquals(levels.size, levels.toSet().size, "The level counts")

        // Both men are far by now and owe a few ticks.
        val world = world()
        repeat(34) { rules.step(world, Input()) }
        assertEquals(world.fingerprint(), world.copy().fingerprint())
        val changes = mapOf<String, (World) -> Unit>(
            "heat" to { Director.of(it).intensity = 0.01 },
            "last tick of the fight" to { Director.of(it).lastFight++ },
            "start of the ease" to { Director.of(it).easedAt = 0 },
            "a wounded man" to { Director.of(it).wounded += 1 },
            "a tick a far man owes" to { Director.of(it).lived.apply { put(firstKey(), getValue(firstKey()) - 1) } },
            "who owes them" to { Director.of(it).lived.apply { put(3, remove(lastKey())!!) } },
            "far flag of the first man" to { Senses.of(it)[1L].far = false },
            "far flag of the second man" to { Senses.of(it)[2L].far = false },
        )
        for ((field, change) in changes) {
            val altered = world.copy().also(change)
            assertNotEquals(world.fingerprint(), altered.fingerprint(), field)
            assertEquals(altered.fingerprint(), altered.copy().fingerprint(), "A copy keeps the $field")
        }
    }

    /** The decisions of one tick: whether new pushes are held, which squads came in, and everything else in the fingerprint. */
    private data class Decision(val tick: Long, val holds: Boolean, val arrived: List<Arrived>, val state: String)

    private fun play(world: World, until: Long) = List((until - world.tick).toInt()) {
        val tick = world.tick
        rules.step(world, Input(holdFire = true))
        Decision(tick, Pressure.of(world).hold, world.events.filterIsInstance<Arrived>(), world.fingerprint())
    }

    /** He is badly hurt after a hot fight, and a squad waits for the heat to fall. */
    private fun easing(level: Difficulty) = world(level).also { world ->
        play(world, until = 60)
        Director.of(world).intensity = 100.0
        Director.of(world).lastFight = world.tick
        Director.of(world).wounded += 1
        world.soldier.hp = 20.0
        world.expect(Vec2(200.0, 270.0), men = 3)
    }

    @Test
    fun `Director · a snapshot in the middle of an ease makes the same next decision in the same tick`() {
        for (level in Difficulty.entries) {
            val world = easing(level)
            val snapshots = mutableListOf(world.copy())
            for (tick in listOf(61L, 160L, 359L, 360L, 440L)) {
                play(world, until = tick)
                snapshots += world.copy()
            }
            val rest = snapshots.map { it.copy() }.map { play(it, until = 1_000) }
            // The world that was never copied into goes on too. A field that every copy loses shows only here.
            val original = play(world, until = 1_000)
            assertEquals(original, rest[0].takeLast(original.size), "$level, the original from tick 440")
            for ((snapshot, decisions) in snapshots.zip(rest)) {
                assertEquals(level, snapshot.options.difficulty)
                assertEquals(rest[0].takeLast(decisions.size), decisions, "$level, from tick ${snapshot.tick}")
            }

            // Both decisions were still to come in the middle of the run.
            val eases = level == Difficulty.RANGROOT || level == Difficulty.JAWAN
            assertEquals(if (eases) (60L..359L) + (960L..999L) else emptyList(), rest[0].filter { it.holds }.map { it.tick }, "$level")
            val arrival = rest[0].single { it.arrived.isNotEmpty() }.tick
            assertTrue(arrival in 441..959, "$level: the squad came in at tick $arrival")
        }
    }

    private val codecs = listOf(SensesCodec, FightingCodec, PressureCodec, SquadsCodec, MoraleCodec, DirectorCodec)

    private fun records(codecs: List<PartCodec<*>>) = Records(rules = 1, { Place(scenario) }, codecs)

    /** N022 has no codec yet. This stand-in hands over a copy that never went through the bytes, so it proves nothing about N022. */
    private class MindsByHand : PartCodec<Minds> {
        private val copies = mutableListOf<Minds>()
        override val name = "n022"
        override val version = 1
        override fun write(part: Minds, to: SaveWriter) {
            copies += part.copy()
            to.int(copies.lastIndex)
        }
        override fun read(from: SaveReader, version: Int) = copies[from.int()].copy()
    }

    @Test
    fun `Director · a saved run goes on with the same decisions in the same ticks`() {
        val records = records(codecs + MindsByHand())
        // Sherdil has no checkpoints.
        for (level in Difficulty.entries - Difficulty.SHERDIL) {
            val world = easing(level)
            for (tick in listOf(60L, 61L, 160L, 359L, 440L)) {
                play(world, until = tick)
                val opened = records.saveAndOpen(world)
                assertEquals(world.fingerprint(), opened.fingerprint(), "$level, tick $tick")
                assertEquals(play(world.copy(), until = 1_000), play(opened, until = 1_000), "$level, from tick $tick")
            }
        }
    }

    /** It turns red when N022 gets its codec. Then use that one above, and drop the stand-in and this test. */
    @Test
    fun `Director · only the minds keep a whole run from being saved`() {
        val refused = records(codecs).capture(easing(Difficulty.JAWAN), attempt = 1, step = 1)
        assertEquals(Captured.Refused("Part n022 has no codec"), refused)
    }
}
