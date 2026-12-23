package app.sherdil.ai.n026

import app.sherdil.ai.fight.FightingCodec
import app.sherdil.ai.minds.MindsCodec
import app.sherdil.ai.n026.tools.NEAR
import app.sherdil.ai.n026.tools.breakingScene
import app.sherdil.ai.n026.tools.steadyPlayer
import app.sherdil.ai.pressure.PressureCodec
import app.sherdil.ai.senses.SensesCodec
import app.sherdil.ai.squads.SquadsCodec
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioCivilian
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.save.Place
import app.sherdil.save.Records
import app.sherdil.save.saveAndOpen
import kotlin.test.Test
import kotlin.test.assertEquals

/** The whole real chain, saved as the game saves it. */
class RealSaveTest {
    private val person = 80L
    private val scene = breakingScene().copy(civilians = listOf(ScenarioCivilian(person, Vec2(20.0, 50.0))))
    private val records = Records(rules = 1, { Place(scene) }, listOf(SensesCodec, MindsCodec, FightingCodec, PressureCodec, SquadsCodec, MoraleCodec))

    /** Someone is freed as the squad breaks. */
    private val rules = Rules.BASE.withMorale().with(Stage.OBJECTIVES) { world ->
        if (NerveLost(1, NerveLevel.BROKEN) in world.events) free(world, person, shelter = Vec2(20.0, 90.0))
    }

    private class Tick(val input: Input, val events: List<Event>, val fingerprint: String)

    /** What this world is in the middle of. */
    private fun World.middle(): List<String> = with(Morale.of(this)) {
        listOfNotNull(
            "a flight".takeIf { fleeing.values.any { it.place != null } },
            "a walk to shelter".takeIf { freed[person]?.corners?.isNotEmpty() == true },
            "a prisoner's count".takeIf { prisoners[NEAR].let { it != null && it.alone >= 30 } },
            "a tie".takeIf { tying.let { it != null && it.ticks >= 30 } },
        )
    }

    @Test
    fun `Save · a real fight goes on as if nobody had saved it`() {
        val world = scene.world(1)
        val pilot = tyingPilot(steadyPlayer())
        val saved = linkedMapOf<String, World>()
        val run = mutableListOf<Tick>()
        while (Morale.of(world).tied.isEmpty() && run.size < 120 * 30) {
            val input = pilot(world)
            rules.step(world, input)
            run += Tick(input, world.events.toList(), world.fingerprint())
            for (middle in world.middle()) saved.getOrPut(middle) { records.saveAndOpen(world) }
        }
        assertEquals(setOf("a flight", "a walk to shelter", "a prisoner's count", "a tie"), saved.keys, "The run ended at tick ${run.size}")
        assertEquals(listOf(NEAR), Morale.of(world).tied.keys.toList())

        for ((middle, opened) in saved) {
            assertEquals(run[opened.tick.toInt() - 1].fingerprint, opened.fingerprint(), "Opened in the middle of $middle")
            for (tick in run.drop(opened.tick.toInt())) {
                rules.step(opened, tick.input)
                assertEquals(tick.events, opened.events.toList(), "Saved in the middle of $middle, tick ${opened.tick}")
                assertEquals(tick.fingerprint, opened.fingerprint(), "Saved in the middle of $middle, tick ${opened.tick}")
            }
        }
    }
}
