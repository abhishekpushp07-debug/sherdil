package app.sherdil.save

import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class PickupTest {
    private fun World.serials() = Slot.entries.mapNotNull { soldier[it]?.serial } to items.mapNotNull { it.gun?.serial }

    @Test
    fun `Pickup · a gun taken on the tick that saves is in his hands once and no longer on the ground`() {
        val world = range().world(seed = 7)
        val gun = world.newGun(Weapon.AK, rounds = 12)
        val item = world.addItem("ak", world.soldier.pos, gun = gun)
        val saves = StepSaves(records(), Mode.CAMPAIGN, attempt = 1, step = 1)
        val take = Input(take = item)

        repeat(3) { Rules.BASE.step(world, Input()) }
        Rules.BASE.step(world, take)
        val opened = records().opened(records().write(assertIs<Capture>(saves.afterTick(world, step = 2))))

        assertEquals(4, opened.header.tick)
        assertEquals(4, opened.world.tick)
        assertEquals(listOf(8L, 10L, 9L) to emptyList(), opened.world.serials())
        assertEquals(10, gun.serial)
        assertEquals(12, opened.world.soldier[Slot.LONG1]?.rounds)

        // Whether he still holds the button or presses it again, the same gun cannot be taken twice.
        for (input in listOf(take, Input(), take)) Rules.BASE.step(opened.world, input)
        assertEquals(listOf(8L, 10L, 9L) to emptyList(), opened.world.serials())
    }
}
