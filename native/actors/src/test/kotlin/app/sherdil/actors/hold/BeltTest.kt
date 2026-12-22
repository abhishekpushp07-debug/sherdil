package app.sherdil.actors.hold

import app.sherdil.actors.hold.UpperPose.*
import app.sherdil.rules.Action
import app.sherdil.rules.Calibre
import app.sherdil.rules.Input
import app.sherdil.rules.ReloadStage
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.reloadTicks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** A belt takes 180 ticks, so halfway means 90 completed ticks and tick 91 is the last that can give it up. */
class BeltTest {
    /** Asks for a belt on tick 1 and for the pistol on the tick after the given number of completed ones. */
    private fun swapAfter(completed: Int): World {
        val world = alone()
        world.arm(Weapon.LMG, rounds = 0)
        repeat(completed) { Rules.BASE.step(world, Input(reload = it == 0)) }
        assertEquals(LOADING, upperPose(world.soldier, sinceShot = null, sinceHurt = null))
        Rules.BASE.step(world, Input(swap = Slot.SIDE))
        return world
    }

    @Test
    fun `Belt · a swap asked for exactly halfway gives the belt up and frees the hands for the draw`() {
        assertEquals(180, reloadTicks(Weapon.LMG))
        val world = swapAfter(completed = 90)
        assertIs<Action.Swap>(world.soldier.action)
        assertNull(loading(world.soldier))
        assertEquals(SWAPPING, upperPose(world.soldier, sinceShot = null, sinceHurt = null))
        assertEquals(0 to 100, world.soldier.gun!!.rounds to world.soldier.ammo[Calibre.MM762])
    }

    @Test
    fun `Belt · one tick later the belt stays and the hands finish it`() {
        val world = swapAfter(completed = 91)
        val hands = loading(world.soldier)
        assertEquals(88, assertIs<Action.Reload>(world.soldier.action).ticksLeft)
        assertEquals(ReloadStage.MID, hands?.stage)
        assertEquals(LOADING, upperPose(world.soldier, sinceShot = null, sinceHurt = null))

        assertEquals(88, world.stepUntil { soldier.action == null }, "The refused wish cost no time and is not kept")
        assertEquals(100, world.soldier.gun!!.rounds)
        assertNull(loading(world.soldier))
        assertEquals(IDLE, upperPose(world.soldier, sinceShot = null, sinceHurt = null))
        assertEquals(Slot.LONG0, world.soldier.hand)
    }
}
