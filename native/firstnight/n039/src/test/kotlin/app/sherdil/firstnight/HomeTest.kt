package app.sherdil.firstnight

import app.sherdil.ai.n026.Harmed
import app.sherdil.firstnight.loss.LossCause
import app.sherdil.firstnight.loss.lossReport
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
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
        for ((slot, deeds) in listOf(SaveSlot.CAMPAIGN to 1, SaveSlot.PRACTICE to 0)) {
            val attempt = Attempt(MISSIONS.first(), Rules.BASE.with(Stage.DAMAGE) { it.events += Harmed(101) }, seed = 7, slot = slot)
            with(Night.of(attempt.world)) {
                arrived = 0
                pressure = 0
                postHeld = true
                radioHeld = true
                floor = Floor.ROOF
                attempt.world.soldier.pos = mark.at
            }
            repeat(90) { attempt.step(Input(take = ChowkiId.FIRE, holdFire = true)) }
            assertEquals(Status.WON, attempt.world.status)
            assertEquals(deeds, attempt.deeds.size, slot.name)
        }
    }

    @Test
    fun `Home · starting over begins the same night afresh and carries nothing over`() {
        val attempt = Attempt(MISSIONS.first(), harming, seed = 7, Options(Difficulty.COMMANDO), hut = "Signal hut", slot = SaveSlot.PRACTICE)
        val first = attempt.world.fingerprint()
        attempt.step(Input())
        attempt.retry()
        attempt.step(Input())
        val again = attempt.startOver()
        assertEquals(first, again.world.fingerprint())
        assertEquals(Difficulty.COMMANDO, again.world.options.difficulty)
        assertEquals(SaveSlot.PRACTICE, again.slot)
        assertEquals(0, again.run)
        again.step(Input())
        assertEquals(1, again.result()?.ticks)
        assertEquals(1, attempt.run, "The old night stays as it is")
    }

    @Test
    fun `Home · starting over keeps the name of the hut in his language`() {
        val again = Attempt(MISSIONS.first(), Rules.BASE, seed = 7, hut = "Signal hut").startOver()
        with(Night.of(again.world)) {
            arrived = 0
            pressure = 0
            hutLoss = 100_000
        }
        again.step(Input())
        val cause = again.world.lossReport(0.0)?.loss?.causes?.single() as LossCause.PostFell
        assertEquals("Signal hut", cause.post.name)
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
