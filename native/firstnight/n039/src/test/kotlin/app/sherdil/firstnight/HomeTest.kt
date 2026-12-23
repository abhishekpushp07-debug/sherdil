package app.sherdil.firstnight

import app.sherdil.ai.n026.Harmed
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class HomeTest {
    private val harming = Rules.BASE.with(Stage.DAMAGE) { world ->
        world.events += Harmed(101)
        world.soldier.hp = 0.0
    }

    private fun lost(slot: SaveSlot) = Attempt(MISSIONS.first(), harming, seed = 7, slot = slot).also {
        it.step(Input())
        assertEquals(Status.LOST, it.world.status)
    }

    @Test
    fun `Home · missions gives chowki7`() {
        assertEquals("chowki7", MISSIONS.first().scenario.id)
        assertEquals("chowki7", Attempt(MISSIONS.first(), Rules.BASE, seed = 7).world.scenarioId)
    }

    @Test
    fun `Home · practice changes nothing that the campaign keeps`() {
        assertNotEquals(SaveSlot.CAMPAIGN.folder, SaveSlot.PRACTICE.folder, "Each slot has its own saves")
        assertEquals(75, lost(SaveSlot.CAMPAIGN).settleDeeds(izzat = 100))
        assertEquals(100, lost(SaveSlot.PRACTICE).settleDeeds(izzat = 100))
    }

    @Test
    fun `Home · a practice night beside a campaign night leaves it alone`() {
        val campaign = Attempt(MISSIONS.first(), Rules.BASE, seed = 7)
        campaign.step(Input())
        val before = campaign.world.fingerprint()
        lost(SaveSlot.PRACTICE).retry()
        assertEquals(before, campaign.world.fingerprint())
    }
}
