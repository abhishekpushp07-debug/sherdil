package app.sherdil.save

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Options
import app.sherdil.rules.Vec2
import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs

class HeaderTest {
    private val saved = records().save(played(ticks = 12, Options(Difficulty.COMMANDO)), attempt = 41, step = 3)

    @Test
    fun `Header · a save says which run, step and rules it came from`() {
        val header = records().opened(saved).header

        assertEquals(2, header.format)
        assertEquals(9, header.rules)
        assertEquals("range", header.scenario)
        assertEquals(41, header.attempt)
        assertEquals(3, header.step)
        assertEquals(Difficulty.COMMANDO, header.difficulty)
        assertEquals(7_000_000_001, header.seed)
        assertEquals(12, header.tick)
    }

    @Test
    fun `Header · a scenario this game does not have is reported by its name`() {
        val reading = records().read(saved.withText("range", "rangx").resealed())
        assertContains(assertIs<Reading.Unsupported>(reading).reason, "rangx")
    }

    @Test
    fun `Header · an unknown difficulty is damage and not a crash`() {
        val reading = records().read(saved.withText("COMMANDO", "COMMANDX").resealed())
        assertContains(assertIs<Reading.Damaged>(reading).reason, "COMMANDX")
    }

    @Test
    fun `Header · a save from newer rules waits for a newer game, and one from older rules opens`() {
        assertIs<Reading.TooNew>(records(rules = 8).read(saved))
        assertEquals(9, records(rules = 10).opened(saved).header.rules)
    }

    @Test
    fun `Header · newer rules may name a difficulty this game has never heard of`() {
        assertIs<Reading.TooNew>(records(rules = 8).read(saved.withText("COMMANDO", "COMMANDX").resealed()))
    }

    @Test
    fun `Header · a save from before the scenario was edited never opens in the new one`() {
        val moved = range().let { it.copy(foes = listOf(it.foes[0].copy(pos = Vec2(30.0, 94.0))) + it.foes.drop(1)) }
        assertIs<Reading.ScenarioChanged>(records(scenario = moved).read(saved))
    }

    @Test
    fun `Header · a world that differs from its scenario is not captured`() {
        val smaller = range().copy(lamps = listOf(Vec2(1.0, 1.0)))
        assertIs<Captured.Refused>(records(scenario = smaller).capture(played(ticks = 1), attempt = 1, step = 1))
        assertIs<Captured.Refused>(records(scenario = range().copy(id = "other")).capture(played(ticks = 1), attempt = 1, step = 1))
    }
}
