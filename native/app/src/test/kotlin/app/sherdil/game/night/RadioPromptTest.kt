package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.Floor
import app.sherdil.firstnight.NightEvent
import app.sherdil.firstnight.Step
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2
import org.junit.Assert.*
import org.junit.Test

class RadioPromptTest {
    // One placement and a short defence. The mission still dispatches the named scout.
    private val game = run {
        val post = chowki7()
        val start = Vec2(54.0, 98.6)
        val compact = post.copy(
            scenario = post.scenario.copy(soldier = start),
            steps = post.steps.map {
                when (it) {
                    is Step.Plant -> it.copy(spots = listOf(it.spots.first().copy(at = start)))
                    is Step.Defend -> it.copy(seconds = 1)
                    else -> it
                }
            },
        )
        NightSession(Attempt(compact, Rules.BASE, 7L))
    }
    private var time = 0L
    private fun tick(count: Int = 1) = repeat(count) {
        time += 33_333_334L
        assertEquals(1, game.frame(time))
    }

    private fun nearScout() {
        game.frame(time)
        tick()
        game.use(true)
        tick()
        game.use(false)
        tick()
        game.use(true)
        tick(60)
        game.use(false)
        assertTrue(game.view.step is Step.Defend)
        val scout = requireNotNull(game.world.foe(ChowkiId.SCOUT))
        scout.hp = 0.0
        game.world.soldier.pos = Vec2(scout.pos.x + 2.1, scout.pos.y)
        tick()
        assertNull(game.fieldPrompt())
        game.move(-.4, 0.0, 0.0)
        tick(2)
        game.move(0.0, 0.0, 0.0)
        assertEquals(ChowkiId.RADIO, game.view.button)
    }

    @Test fun inspectingDuringDefenceDoesNotRevealOrCollectTheRadioEarly() {
        nearScout()
        assertEquals("Inspect", game.fieldPrompt())
        val goal = fieldObjective(game.view, Floor.OUTSIDE, 0.0)
        assertEquals("Hold the signal hut", goal.title)
        assertNull(goal.at)
        game.use(true)
        tick()
        assertTrue(NightEvent.ClueSeen in game.world.events)
        game.use(false)
        tick()
        assertNull(game.fieldPrompt())
        assertEquals(goal, fieldObjective(game.view, Floor.OUTSIDE, 0.0))
        tick(30)
        assertTrue(game.view.step is Step.Collect)
        assertEquals("Take radio", game.fieldPrompt())
    }

    @Test fun theRealPickupWaitsForReleaseAndWalkingAwayDoesNotConsumeIt() {
        nearScout()
        tick(30)
        assertTrue(game.view.step is Step.Collect)
        assertEquals("Take radio", game.fieldPrompt())
        game.use(true)
        tick()
        assertEquals("Release", game.fieldPrompt())
        game.move(.9, 0.0, 0.0)
        tick()
        assertNull(game.fieldPrompt())
        game.use(false)
        game.move(-.9, 0.0, 0.0)
        tick()
        game.move(0.0, 0.0, 0.0)
        assertEquals("Take radio", game.fieldPrompt())
        game.use(true)
        tick()
        game.use(false)
        tick()
        assertTrue(game.view.step is Step.Mark)
        assertNull(game.fieldPrompt())
        assertEquals("Reach the roof", fieldObjective(game.view, Floor.OUTSIDE, 0.0).title)
    }
}
