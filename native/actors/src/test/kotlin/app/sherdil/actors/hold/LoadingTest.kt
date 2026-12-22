package app.sherdil.actors.hold

import app.sherdil.rules.Action
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.ReloadStage
import app.sherdil.rules.ReloadStage.*
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val RELOAD = Input(reload = true)

/** Tick numbers here count completed ticks. Tick 1 is the one that carries the request. */
class LoadingTest {
    /** What the hands do after each tick of one reload, up to the tick that brings the rounds. */
    private fun World.reload(): List<Loading?> {
        val before = soldier.gun!!.rounds
        return buildList {
            stepUntil(RELOAD) {
                add(loading(soldier))
                soldier.gun!!.rounds > before
            }
        }
    }

    private fun List<Loading?>.firstTick(stage: ReloadStage) = indexOfFirst { it?.stage == stage } + 1

    @Test
    fun `Loading · the rifle hands reach mid on tick 22, end on 58 and the rounds on 72`() {
        for ((waited, left) in listOf(0 to 0, 10 to 5)) {
            val world = alone()
            repeat(waited) { Rules.BASE.step(world, Input()) }
            world.soldier.gun!!.rounds = left
            val hands = world.reload()
            assertEquals(72, hands.size)
            assertEquals(listOf(1, 22, 58), listOf(START, MID, END).map { hands.firstTick(it) })
            assertNull(hands.last(), "The hands are free once the rounds are in")
            assertEquals(if (left == 0) 20 else 21, world.soldier.gun!!.rounds, "A round left inside stays in the chamber")
        }
    }

    @Test
    fun `Loading · the pistol goes through the same stages on its own ticks`() {
        val world = alone()
        world.soldier.hand = Slot.SIDE
        world.soldier.gun!!.rounds = 0
        val hands = world.reload()
        assertEquals(listOf(15, 39, 48), listOf(hands.firstTick(MID), hands.firstTick(END), hands.size))
    }

    @Test
    fun `Loading · each stage opens at nothing and always moves on`() {
        for (weapon in listOf(Weapon.INSAS, Weapon.PISTOL, Weapon.SHOTGUN, Weapon.SNIPER, Weapon.LMG)) {
            val world = alone()
            world.arm(weapon, rounds = 0)
            val hands = world.reload().dropLast(1).map { assertNotNull(it) }
            assertTrue(hands.all { it.share in 0.0..<1.0 })
            for ((before, after) in hands.zipWithNext()) {
                if (after.stage == before.stage) assertTrue(after.share > before.share, "$weapon")
                else assertEquals(0.0, after.share, "$weapon")
            }
        }
    }

    @Test
    fun `Loading · a second shell starts from the beginning on the tick the first one seats`() {
        val world = alone()
        world.arm(Weapon.SHOTGUN, rounds = 0)
        assertEquals(17, world.reload().size)
        assertEquals(Loading(START, 0.0), loading(world.soldier))
        assertEquals(17, world.reload().size)
    }

    @Test
    fun `Loading · a rifle reload given up on tick 57 never reaches the end contact`() {
        val world = alone()
        world.soldier.gun!!.rounds = 5
        val hands = buildList {
            for (tick in 1..80) {
                Rules.BASE.step(world, if (tick == 57) Input(swap = Slot.SIDE) else Input(reload = tick == 1))
                add(loading(world.soldier))
            }
        }
        assertEquals(MID, hands[55]?.stage)
        assertEquals(List(24) { null }, hands.drop(56))
        assertEquals(0, hands.firstTick(END))
        assertEquals(5, world.soldier[Slot.LONG0]!!.rounds)
    }

    @Test
    fun `Loading · a paused world holds the hands still`() {
        val world = alone()
        world.soldier.gun!!.rounds = 5
        world.stepUntil(RELOAD) { events.any { it is Event.ReloadMid } }
        assertIs<Action.Reload>(world.soldier.action)
        assertEquals(List(5) { Loading(MID, 0.0) }, List(5) { loading(world.soldier) })
    }
}
