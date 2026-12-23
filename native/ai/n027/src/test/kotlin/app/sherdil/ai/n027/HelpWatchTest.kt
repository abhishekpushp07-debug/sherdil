package app.sherdil.ai.n027

import app.sherdil.ai.pressure.careful
import app.sherdil.ai.squads.CallStage
import app.sherdil.ai.squads.HelpCall
import app.sherdil.ai.squads.Reinforcements
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The watch beside the runs must notice help that fails, and must never send any itself. */
class HelpWatchTest {
    private val men = listOf(FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.BANDOOKCHI, FoeKind.RADIOWALA, FoeKind.RADIOWALA, FoeKind.BANDOOKCHI)
    private val game = Rules.BASE.withDirector()

    /** On seed 2 the call goes out at 14 s and help comes at about 66 s. */
    private fun play(rules: Rules, watch: (Rules) -> Rules = { it }): Pair<Int, String> {
        val world = camp(men, Reinforcements(listOf(listOf(FoeKind.BANDOOKCHI)), cap = 1)).world(2)
        val pilot = careful(hunter)
        val watched = watch(rules)
        var calls = 0
        repeat(70 * TICKS_PER_SECOND) {
            watched.step(world, pilot(world))
            calls += world.events.count { it is HelpCall && it.stage == CallStage.SENT }
        }
        return calls to world.fingerprint()
    }

    private fun changed(change: (HelpCall) -> HelpCall?) = game.with(Stage.DAMAGE) { world ->
        val events = world.events.mapNotNull { if (it is HelpCall && it.stage == CallStage.SENT) change(it) else it }
        world.events.clear()
        world.events += events
    }

    @Test
    fun `Watch · it changes nothing in the world`() {
        val alone = play(game)
        assertTrue(alone.first > 0, "Nobody called")
        assertEquals(alone, play(game) { HeatByHand("Watched").beside(it) })
    }

    @Test
    fun `Watch · a call that nobody answers fails the run`() {
        val error = assertFailsWith<IllegalStateException> { play(changed { it.copy(eta = null) }) { HeatByHand("Unanswered").beside(it) } }
        assertContains(error.message!!, "a call went out and nobody answers it")
    }

    @Test
    fun `Watch · help that was promised and does not come fails the run`() {
        val error = assertFailsWith<AssertionError> {
            play(changed { it.copy(contact = it.contact.copy(message = 999)) }) { HeatByHand("Broken promise").beside(it) }
        }
        assertContains(error.message!!, "nobody came for call 999")
    }
}
