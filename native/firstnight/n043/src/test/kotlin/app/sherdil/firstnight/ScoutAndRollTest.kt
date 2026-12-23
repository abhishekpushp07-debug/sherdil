package app.sherdil.firstnight

import app.sherdil.ai.minds.mindOf
import app.sherdil.rules.Action
import app.sherdil.rules.Input
import app.sherdil.rules.Vec2
import app.sherdil.rules.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScoutAndRollTest {
    private val enemy = RealEnemy()
    private fun night() = Played(rules = enemy.rules)

    @Test
    fun `Scout · a scout who is tied leaves the radio where he was tied`() {
        val night = night().collecting(scout = {
            it.pos = beside
            it.surrendered = true
        }) { early ->
            repeat(70) { early.step(Input(tie = true)) }
            assertNull(early.world.foe(ChowkiId.SCOUT), "He is tied")
        }
        night.step()
        assertEquals(beside, night.night.radioAt)
    }

    @Test
    fun `Scout · a scout who got away leaves the radio where he began to run`() {
        var began: Vec2? = null
        val night = night().collecting(scout = { it.pos = beside }) { early ->
            val scout = early.world.foe(ChowkiId.SCOUT)!!
            scout.pos = beside
            early.step()
            began = scout.pos
            mindOf(early.world, scout).out = true
            scout.pos = beside + Vec2(-20.0, 0.0)
            early.step()
            // What happens to a man who reaches a way out.
            early.world.foes -= scout
        }
        night.step()
        assertEquals(began, night.night.radioAt)
    }

    @Test
    fun `Fire · a roll against the edge of the roof is no still hold`() {
        val night = night().collecting().onTheRoof()
        val edge = night.night.defend.hut.floor.y
        night.stand(Vec2(night.night.mark.at.x, edge))
        night.step(Input(take = ChowkiId.FIRE, my = -1.0, roll = true))
        assertTrue(night.man.action is Action.Roll)
        var counted = 0
        while (night.man.action is Action.Roll) {
            night.hold(ChowkiId.FIRE, 1)
            if (night.man.action is Action.Roll) counted = maxOf(counted, night.night.heldTicks)
        }
        assertEquals(0, counted, "Ticks counted while he rolls")
    }
}
