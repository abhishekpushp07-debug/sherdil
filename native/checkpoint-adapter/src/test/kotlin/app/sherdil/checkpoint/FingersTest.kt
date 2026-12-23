package app.sherdil.checkpoint

import app.sherdil.ai.n026.withMorale
import app.sherdil.checkpoint.SmallNight.place
import app.sherdil.checkpoint.SmallNight.play
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.SpotState
import app.sherdil.firstnight.devices
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.save.forgetFingers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The mission is the real one, and only its codec stands in. */
class FingersTest {
    @Test
    fun `Fingers · a device that he was still placing is not placed after loading without his finger`() {
        val live = SmallNight.start()
        live.play(59, Input(take = SmallNight.SPOT))
        val resumed = savedAndOpened(SmallNight.scenario, live).also { it.forgetFingers() }
        resumed.play(100)
        assertEquals(SpotState.EMPTY, Night.of(resumed).spots[0])
        assertEquals(2, resumed.soldier.devices)
    }

    @Test
    fun `Fingers · a finger that was on the radio does not take it after loading, and a new press does`() {
        val live = SmallNight.start()
        for (spot in listOf(SmallNight.SPOT, SmallNight.OTHER_SPOT)) live.place(spot)
        live.play(200)
        assertEquals("collect", Night.of(live).step?.id)
        live.play(5, Input(take = SmallNight.RADIO))

        val resumed = savedAndOpened(SmallNight.scenario, live)
        assertEquals(SmallNight.RADIO, resumed.lastControls.take)
        resumed.forgetFingers()
        assertNull(resumed.lastControls.take)
        resumed.play(5)
        assertFalse(Night.of(resumed).radioHeld)
        resumed.play(1, Input(take = SmallNight.RADIO))
        resumed.play(1)
        assertTrue(Night.of(resumed).radioHeld)
    }

    /** One tick before the end of the two seconds that tying takes. */
    @Test
    fun `Fingers · a prisoner who was nearly tied at the save is not tied by one tick of a new press`() {
        val yard = Scenario("yard", Size(60.0, 60.0), Vec2(30.0, 30.0), foes = listOf(ScenarioFoe(1, FoeKind.BANDOOKCHI, Vec2(30.0, 29.0))))
        val rules = Rules.BASE.withMorale()
        val live = yard.world(seed = 7).also { it.foes.single().surrendered = true }
        repeat(59) { rules.step(live, Input(tie = true)) }
        val resumed = savedAndOpened(yard, live).also { it.forgetFingers() }
        rules.step(resumed, Input(tie = true))
        assertEquals(1, resumed.foes.size, "One tick of a new press tied him")
        repeat(59) { rules.step(resumed, Input(tie = true)) }
        assertEquals(1 to 0, resumed.tied.size to resumed.foes.size, "A whole new press ties him")
        // Without a break the last tick of the old press is enough.
        rules.step(live, Input(tie = true))
        assertEquals(1, live.tied.size)
    }
}
