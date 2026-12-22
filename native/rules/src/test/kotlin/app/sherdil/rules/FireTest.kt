package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FireTest {
    /** A soldier with one foe to the north of him who outlives any burst. */
    private fun lane(metres: Double = 10.0, seed: Long = 7): World {
        val foe = ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(20.0, 100.0 - metres))
        val scenario = Scenario("lane", Size(60.0, 120.0), soldier = Vec2(20.0, 100.0), foes = listOf(foe))
        return scenario.world(seed).apply { foes[0].hp = 1e9 }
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
            Busy("a new magazine", { it.action = Action.Reload(checkNotNull(it.gun).serial, ReloadStage.START, 5) }),
            Busy("a khukri", { it.hand = Slot.KHUKRI }),
        )) {
            val world = lane()
            world.shots(11)
            assertTrue(world.soldier.ready, busy.name)
            busy.start(world.soldier)
            assertFalse(world.soldier.ready, busy.name)
        }
    }

    private fun World.chance() = with(checkNotNull(soldier.gun)) { hitChance(this@chance, soldier, foes[0], weapon, bloom) }

    @Test
    fun `Fire · he answers a man who peeks, at half the chance`() {
        fun peeking(metres: Double, seed: Long = 7) = lane(metres, seed).apply { foes[0].posture = Posture.PEEK }
        assertEquals(0.37, peeking(30.0).chance(), 1e-12)
        var saved = 0
        for (seed in 1L..100L) {
            val world = peeking(30.0, seed)
            assertEquals(listOf(11), world.shots(11), "Seed $seed")
            val draw = Rng(seed).next()
            assertEquals(draw < 0.37, world.events.any { it is Event.Hit }, "Seed $seed drew $draw")
            if (draw in 0.37..0.74) saved++
        }
        assertTrue(saved > 10, "Peeking saved him only $saved times, so the half chance is hardly tested")
    }

    @Test
    fun `Fire · a peeking man too far, too low or too quick gets no shot`() {
        fun shots(metres: Double, hand: Slot = Slot.LONG0, change: (Foe) -> Unit = {}) = lane(metres).apply {
            soldier.hand = hand
            foes[0].posture = Posture.PEEK
            change(foes[0])
        }.shots(30).size
        val prone: (Foe) -> Unit = { it.stance = Stance.PRONE }
        val crossing: (Foe) -> Unit = { it.velocity = Vec2(2.0, 0.0) }

        assertTrue(shots(20.0, Slot.SIDE) > 0, "A pistol reaches 20 m")
        assertEquals(0, shots(25.0, Slot.SIDE), "A pistol has 0.37 at 25 m even in the open")
        assertTrue(shots(78.0) > 0)
        assertTrue(shots(60.0, change = prone) > 0)
        assertEquals(0, shots(70.0, change = prone))
        assertTrue(shots(70.0, change = crossing) > 0)
        assertEquals(0, shots(78.0, change = crossing))
    }

    @Test
    fun `Fire · he watches from behind a wall and fires when he rises`() {
        val world = lane()
        world.addCover(CoverKind.SANDBAG_WALL, Shape.Box(19.0, 99.0, 2.0, 0.4))
        world.soldier.stance = Stance.CROUCH
        assertEquals(emptyList(), world.shots(40))
        assertEquals(listOf(5L), world.visible)
        val shots = world.shots(40) { Input(stance = Stance.STAND) }
        assertEquals(CROUCH_TICKS + 10, shots.firstOrNull())
    }
}
