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
    fun `Pickup · bandages and a worn vest taken on the tick that saves are his once and gone from the ground`() {
        val world = range().world(seed = 7)
        val worn = world.addItem("vest1", world.soldier.pos, left = 44.5)
        Rules.BASE.step(world, Input(take = 3)) // the bandage that the range puts at his side
        Rules.BASE.step(world, Input())
        val first = records().opened(records().save(world)).world
        Rules.BASE.step(first, Input(take = worn))
        val second = records().opened(records().save(first)).world

        for (opened in listOf(first, second)) assertEquals(listOf("bandage" to 1), opened.soldier.bag.map { it.itemId to it.count })
        assertEquals(44.5, second.soldier.vest?.left)
        assertEquals(listOf(4L), second.items.map { it.id })
        for (input in listOf(Input(take = worn), Input(), Input(take = 3))) Rules.BASE.step(second, input)
        assertEquals(1, second.soldier.bag.sumOf { it.count })
    }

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
