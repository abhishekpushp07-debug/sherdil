package app.sherdil.ai.n027

import app.sherdil.ai.squads.withSquads
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind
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
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.randomPilot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Scaled scenarios as other code uses them: built again elsewhere, logged and replayed. */
class AdverseReplayDirectorTest {
    private fun men(count: Int) = Scenario(
        "men", Size(200.0, 200.0), soldier = Vec2(100.0, 150.0),
        cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(60.0, 100.0, 80.0, 1.0))),
        foes = List(count) { ScenarioFoe(1L + it, FoeKind.BANDOOKCHI, Vec2(20.0 + it % 10 * 15.0, 120.0 + it / 10 * 10.0), Routine.Stand) },
    )

    /** Squads come due at fixed ticks, so the log needs nothing else. */
    private val rules = Rules.BASE.withSquads().with(Stage.AI) {
        if (it.tick % 60 == 5L) it.expect(Vec2(100.0, 60.0), listOf(Vec2(100.0, 130.0), Vec2(100.0, 80.0)), men = 3)
    }.withDirector(FakeBelow)

    @Test
    fun `Director · a log rebuilt from its entries replays on every level, arrivals and all`() {
        for (level in Difficulty.entries) for (seed in 1L..5L) {
            val named = setOf(3L, 11L)
            val scenario = men(20).atLevel(seed, level, named)
            val world = scenario.world(seed, Options(level))
            val log = InputLog(scenario.id, seed, options = Options(level))
            val pilot = randomPilot(seed + 50)
            val prints = mutableListOf<String>()
            repeat(400) {
                val input = pilot(world)
                log.record(world, input)
                rules.step(world, input)
                if (it % 50 == 49) prints += world.fingerprint()
            }
            assertTrue(world.foes.size > scenario.foes.size, "Squads arrived")
            val rebuilt = InputLog(log.scenario, log.seed, log.entries.map { it.first to it.second.copy() }, log.end, log.options.copy())
            val again = men(20).atLevel(rebuilt.seed, rebuilt.options.difficulty, named)
            assertEquals(scenario, again)
            assertEquals(prints.last(), rebuilt.play(again, rules).fingerprint(), "$level, seed $seed")
            // A log cut short ends at the same place on the way.
            val half = InputLog(log.scenario, log.seed, log.entries.filter { it.first < 200 }, 200, log.options)
            assertEquals(prints[3], half.play(again, rules).fingerprint())
        }
    }

    @Test
    fun `Director · choosing men says nothing about the run's first chances`() {
        val same = (1L..500L).count { seed ->
            val scaled = men(5).atLevel(seed, Difficulty.SHERDIL)
            val copy = scaled.foes.last()
            val original = men(5).foes.minBy { distance(it.pos, copy.pos) }
            original.id - 1 == Rng(seed).below(5).toLong()
        }
        assertTrue(same in 50..150, "The run's first draw names the copied man in $same of 500 seeds")
    }

    @Test
    fun `Director · scaling leaves the authored scenario as it was and gives a sound one`() {
        val authored = men(20)
        for (level in Difficulty.entries) for (seed in listOf(0L, -1L, 0x5ca1ab1eL, Long.MAX_VALUE, Long.MIN_VALUE)) {
            val scaled = authored.atLevel(seed, level)
            assertEquals(emptyList(), scaled.problems())
            assertEquals(men(20), authored)
            assertEquals(authored.copy(foes = emptyList()), scaled.copy(foes = emptyList()), "Only the men change")
            assertEquals(listOf(16, 20, 23, 25)[level.ordinal], scaled.foes.size)
            assertEquals(authored.foes.filter { it in scaled.foes }, scaled.foes.filter { it in authored.foes }, "In the authored order")
            assertEquals(null, scaled.world(seed, Options(level)).problem())
        }
    }
}
