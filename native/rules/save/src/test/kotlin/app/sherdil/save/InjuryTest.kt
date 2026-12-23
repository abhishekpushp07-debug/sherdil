package app.sherdil.save

import app.sherdil.rules.Action
import app.sherdil.rules.Armour
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.addToBag
import app.sherdil.rules.applyHit
import app.sherdil.rules.scenarios.range
import app.sherdil.rules.share
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class InjuryTest {
    private val records = Records(RULES, { Place(range()) })

    /** He was hit through his vest, has three bandages and begins to use one. */
    private fun bandaging() = range().copy(foes = emptyList()).world(seed = 7).also { world ->
        val soldier = world.soldier
        addToBag(soldier, "bandage", 3)
        soldier.vest = Armour(ArmourLevel.ONE, left = 100.0)
        applyHit(world, Hit(soldier.id, damage = 80.0, Cause.BLAST, soldier.pos, by = null))
        Rules.BASE.step(world, Input(heal = true))
    }

    @Test
    fun `Injury · saved at any tick of a bandage, he is healed on the same tick, with the same health and one bandage spent`() {
        val live = bandaging()
        val hurt = live.soldier.lowestHp
        for (tick in 1..119) {
            val loaded = records.opened(records.save(live)).world
            assertSameWorld(live, loaded)
            assertEquals(76.0 to hurt, loaded.soldier.vest?.left to loaded.soldier.lowestHp)
            assertEquals(tick / 120.0, assertIs<Action.Heal>(loaded.soldier.action).share, 1e-9, "The ring, right after loading")
            // He goes on with the button still down, and that uses nothing more.
            val stays = live.copy()
            for (rest in tick + 1..125) {
                for (world in listOf(stays, loaded)) Rules.BASE.step(world, Input(heal = true))
                assertEquals(rest == 120, loaded.events.any { it is Event.HealEnded }, "Saved at $tick, tick $rest")
            }
            assertSameWorld(stays, loaded)
            assertEquals(hurt + 15.0, loaded.soldier.hp, 1e-9)
            assertEquals(2, loaded.soldier.bag.single().count)
            Rules.BASE.step(live, Input(heal = true))
        }
        assertNull(live.soldier.action)
    }

    @Test
    fun `Injury · a hit after loading breaks the bandage off as it would have before`() {
        val live = bandaging()
        repeat(60) { Rules.BASE.step(live, Input()) }
        val loaded = records.opened(records.save(live)).world
        val rules = Rules.BASE.with(Stage.DAMAGE) { applyHit(it, Hit(it.soldier.id, damage = 5.0, Cause.FALL, it.soldier.pos, by = null)) }
        for (world in listOf(live, loaded)) rules.step(world, Input())
        assertSameWorld(live, loaded)
        assertEquals(listOf<Event>(Event.HealEnded("bandage", done = false)), loaded.events.filter { it is Event.HealEnded })
    }
}
