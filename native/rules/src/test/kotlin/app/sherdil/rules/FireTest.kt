package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FireTest {
    /** A soldier with one foe ten metres north of him who outlives any burst. */
    private fun lane(weapon: Weapon = Weapon.INSAS): World {
        val scenario = Scenario(
            "lane", Size(60.0, 60.0), soldier = Vec2(20.0, 40.0), foes = listOf(ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(20.0, 30.0))),
        )
        return scenario.world(seed = 7).apply {
            foes[0].hp = 1e9
            if (weapon != Weapon.INSAS) soldier[Slot.LONG0] = newGun(weapon)
        }
    }

    /** Plays on and answers with the ticks at which the soldier fired, counting from 1. */
    private fun World.shots(ticks: Int, controls: (Int) -> Input = { Input() }) = (1..ticks).flatMap { tick ->
        Rules.BASE.step(this, controls(tick))
        List(events.count { it is Event.Shot }) { tick }
    }

    private class Busy(val name: String, val start: (Soldier) -> Unit = {}, val controls: (Int) -> Input = { Input() })

    @Test
    fun `Fire · busy hands cannot fire`() {
        val fresh = checkNotNull(lane().soldier.gun)
        assertEquals(listOf(Weapon.INSAS, FireMode.BURST, 0.0, 0.0, 20), listOf(fresh.weapon, fresh.mode, fresh.bloom, fresh.cooldown, fresh.rounds))

        for (busy in listOf(
            Busy("a sprint") { Input(mx = 1.0, sprint = true) },
            Busy("changing stance") { tick -> Input(stance = if (tick <= PRONE_TICKS) Stance.PRONE else Stance.STAND) },
            Busy("changing guns") { tick -> Input(swap = if (tick <= 12) Slot.SIDE else Slot.LONG0) },
            Busy("a roll", start = { it.action = Action.Roll(0.0, 99) }),
            Busy("a climb", start = { it.action = Action.Climb(99) }),
            Busy("a new magazine", start = { it.gun?.rounds = 9 }) { Input(reload = true) },
        )) {
            val world = lane().apply { busy.start(soldier) }
            assertEquals(emptyList(), world.shots(30, busy.controls), "Shots during ${busy.name}")
            // The same man with free hands fires, so the silence above came from his hands.
            world.soldier.action = null
            world.soldier.change = null
            world.soldier.hand = Slot.LONG0
            assertEquals(11, world.shots(30).firstOrNull(), "First shot after ${busy.name}")
        }
    }

    @Test
    fun `Fire · a steady aim is not ready while his hands are busy`() {
        for (busy in listOf(
            Busy("a sprint", { it.gait = Gait.SPRINT }),
            Busy("a stance", { it.change = StanceChange(Stance.CROUCH, 5) }),
            Busy("a swap", { it.action = Action.Swap(Slot.SIDE, 5) }),
            Busy("a roll", { it.action = Action.Roll(0.0, 5) }),
            Busy("a climb", { it.action = Action.Climb(5) }),
            Busy("a new magazine", { it.action = Action.Reload(ReloadStage.START, 5) }),
            Busy("a khukri", { it.hand = Slot.KHUKRI }),
        )) {
            val world = lane()
            world.shots(11)
            assertTrue(world.soldier.ready, busy.name)
            busy.start(world.soldier)
            assertFalse(world.soldier.ready, busy.name)
        }
    }
}
