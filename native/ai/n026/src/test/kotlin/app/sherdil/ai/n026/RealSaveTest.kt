package app.sherdil.ai.n026

import app.sherdil.ai.fight.FightingCodec
import app.sherdil.ai.minds.MindsCodec
import app.sherdil.ai.n026.tools.LAST_MAN
import app.sherdil.ai.n026.tools.stagedPlayer
import app.sherdil.ai.n026.tools.stagedScene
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
import app.sherdil.save.forgetFingers
import app.sherdil.save.saveAndOpen
import kotlin.test.Test
import kotlin.test.assertEquals

/** The whole real chain, saved as the game saves it. */
class RealSaveTest {
    private val person = 80L
    private val scene = stagedScene().copy(civilians = listOf(ScenarioCivilian(person, Vec2(20.0, 50.0))))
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
            "a prisoner's count".takeIf { prisoners[LAST_MAN].let { it != null && it.alone >= 30 } },
            "a tie".takeIf { tying.let { it != null && it.ticks >= 30 } },
        )
    }

    private val run = mutableListOf<Tick>()
    private val saved = linkedMapOf<String, World>()

    /** Plays the fight until the man near him is tied. It is saved once in the middle of everything. */
    private fun play() {
        val world = scene.world(1)
        val pilot = tyingPilot(stagedPlayer())
        while (Morale.of(world).tied.isEmpty() && run.size < 120 * 30) {
            val input = pilot(world)
            rules.step(world, input)
            run += Tick(input, world.events.toList(), world.fingerprint())
            for (middle in world.middle()) saved.getOrPut(middle) { records.saveAndOpen(world) }
        }
        assertEquals(setOf("a flight", "a walk to shelter", "a prisoner's count", "a tie"), saved.keys, "The run ended at tick ${run.size}")
        assertEquals(listOf(LAST_MAN), Morale.of(world).tied.keys.toList())
    }

    /** How each of them ends, and in which of these ticks, counted from the first. */
    private fun ends(ticks: List<List<Event>>) = ticks.flatMapIndexed { tick, events ->
        events.filter { it is Escaped || it is Surrendered || it is Sheltered || it is Tied }.map { tick to it }
    }

    @Test
    fun `Save · a real fight goes on as if nobody had saved it`() {
        play()
        fun after(middle: String) = ends(run.drop(saved.getValue(middle).tick.toInt()).map { it.events }).map { (_, event) -> event }
        assertEquals(true, after("a flight").any { it is Escaped }, "He gets away after the save")
        assertEquals(true, Sheltered(person) in after("a walk to shelter"))
        assertEquals(listOf<Event>(Tied(LAST_MAN)), after("a tie"))

        for ((middle, opened) in saved) {
            assertEquals(run[opened.tick.toInt() - 1].fingerprint, opened.fingerprint(), "Opened in the middle of $middle")
            for (tick in run.drop(opened.tick.toInt())) {
                rules.step(opened, tick.input)
                assertEquals(tick.events, opened.events.toList(), "Saved in the middle of $middle, tick ${opened.tick}")
                assertEquals(tick.fingerprint, opened.fingerprint(), "Saved in the middle of $middle, tick ${opened.tick}")
            }
        }
    }

    @Test
    fun `Save · when the player comes back, only the tie begins again`() {
        play()
        for ((middle, opened) in saved) {
            val rest = run.drop(opened.tick.toInt())
            opened.forgetFingers()
            // His finger comes back to the button and stays there.
            val events = (rest.map { it.input } + List(TIE_TICKS) { Input(tie = true) }).map { input ->
                rules.step(opened, input)
                opened.events.toList()
            }
            val expected = if (middle == "a tie") listOf(TIE_TICKS - 1 to Tied(LAST_MAN)) else ends(rest.map { it.events })
            assertEquals(expected, ends(events), "Saved in the middle of $middle")
        }
    }
}
