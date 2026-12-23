package app.sherdil.save

import app.sherdil.rules.Armour
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.Calibre
import app.sherdil.rules.DropPack
import app.sherdil.rules.ITEM_ROWS
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Stack
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.carriedWeight
import app.sherdil.rules.fingerprint
import app.sherdil.rules.offeredItem
import app.sherdil.rules.packCapacity
import app.sherdil.rules.roomFor
import kotlin.test.Test
import kotlin.test.assertEquals

class FullLoadTest {
    /** What he can trade, and every single thing there is, by where it lies. */
    private fun World.trades() = listOf(
        offeredItem(this)?.id, soldier.carriedWeight, nextId, soldier.bag.map { it.itemId to it.count }, Calibre.entries.map { soldier.ammo[it] },
        items.map { listOf(it.id, it.itemId, it.count, it.held, it.left, it.gun?.serial, it.gun?.rounds) },
        Slot.entries.map { slot -> soldier[slot]?.let { listOf(it.serial, it.rounds, it.ammoType, it.attachments) } },
        (ITEM_ROWS.map { it.id } + "intel" + "key").map { id -> listOf(1, 2, 5).map { roomFor(soldier, id, it) } },
    )

    @Test
    fun `Loot · a saved full load opens with the same trades and nothing twice`() {
        val world = played(ticks = 1)
        val soldier = world.soldier
        soldier.pack = 3
        for (calibre in listOf(Calibre.MM556, Calibre.MM762, Calibre.MM9)) soldier.ammo.add(calibre, 150)
        for ((id, count) in listOf("claymore" to 2, "medkit" to 2, "radio" to 1, "bandage" to 5, "frag" to 1, "att_reddot" to 1, "cutter" to 1, "painkiller" to 3, "intel" to 1, "key" to 1)) {
            soldier.bag += Stack(id, count)
        }
        soldier.vest = Armour(ArmourLevel.TWO, 0.5)
        soldier.gun!!.attachments = listOf("att_scope2", "att_foregrip")
        soldier[Slot.LONG1] = world.newGun(Weapon.AK, rounds = 7).also { it.ammoType = "ap" }
        world.addItem("ammo_5.56_ball", soldier.pos, count = 140)
        world.addItem("vest1", soldier.pos, left = 44.5)
        world.addItem("smg", soldier.pos, gun = world.newGun(Weapon.SMG, rounds = 3))
        world.addItem("painkiller", soldier.pos, count = 2)
        world.items.last().held = true
        Rules.BASE.step(world, Input(take = 999))
        assertEquals(packCapacity(3).toDouble(), soldier.carriedWeight, "Full to the last tenth")

        val opened = records().opened(records().save(world)).world
        assertEquals(world.trades(), opened.trades())
        assertEquals(world.fingerprint(), opened.fingerprint())
        val saved = opened.trades()
        // The finger that was down when he saved is still down, so nothing is taken before he lets go.
        for (input in listOf(Input(take = world.items.last().id), Input(), Input(dropPack = DropPack("medkit", 1)), Input(take = 999))) Rules.BASE.step(world, input)
        assertEquals(saved, opened.trades(), "The opened world does not move with the old one")
        for (input in listOf(Input(take = opened.items.last().id), Input(), Input(dropPack = DropPack("medkit", 1)), Input(take = 999))) Rules.BASE.step(opened, input)
        assertEquals(world.fingerprint(), opened.fingerprint(), "Both go on in the same way")
    }
}
