package app.sherdil.save

import app.sherdil.rules.Action
import app.sherdil.rules.FireMode
import app.sherdil.rules.Input
import app.sherdil.rules.ReloadStage
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Stack
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.randomPilot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** A save from older rules must open, play on and be saved again. */
class OlderPlayTest {
    private fun opened(change: (World) -> Unit): World = records().opened(records(RULES - 1).write(bypass(played(ticks = 3).also(change)))).world

    @Test
    fun `Older rules · a reload into a gun that holds more than today's magazine ends without a crash`() {
        for (weapon in listOf(Weapon.SHOTGUN, Weapon.SNIPER, Weapon.INSAS, Weapon.LMG)) {
            val world = opened {
                it.soldier[Slot.LONG0] = it.newGun(weapon, rounds = weapon.magazine + 2)
                it.soldier.ammo.add(weapon.calibre!!, 5)
                it.soldier.action = Action.Reload(it.soldier.gun!!.serial, ReloadStage.END, 2)
            }
            val before = world.soldier.gun!!.rounds + world.soldier.ammo[weapon.calibre!!]
            repeat(300) { Rules.BASE.step(world, Input(holdFire = true)) }
            assertNull(world.soldier.action, "$weapon")
            assertEquals(before, world.soldier.gun!!.rounds + world.soldier.ammo[weapon.calibre!!], "$weapon")
        }
    }

    @Test
    fun `Older rules · worn armour on the ground that the game no longer knows does not keep a save shut`() {
        // Another thing that is gone, without wear, opens already. So does a thing that is gone from the bag.
        for (left in listOf(null, 40.0)) {
            val world = opened { it.addItem("vest9", it.soldier.pos, left = left) }
            Rules.BASE.step(world, Input())
            assertSameWorld(world, records().opened(records().save(world)).world)
        }
    }

    @Test
    fun `Older rules · a gun on the ground takes its first mode too, and stays whole`() {
        val world = opened { it.addItem("insas", it.soldier.pos, gun = it.newGun(Weapon.INSAS, rounds = 7).also { gun -> gun.mode = FireMode.AUTO }) }
        assertEquals(FireMode.BURST to 7, world.items.last().gun!!.run { mode to rounds })
        assertSameWorld(world, records().opened(records().save(world)).world)
    }

    @Test
    fun `Older rules · what a bag no longer holds is gone, and he keeps the rest`() {
        val world = opened {
            it.soldier.bag.clear()
            for (id in listOf("ak", "ammo_9mm_ball", "gone", "bandage")) it.soldier.bag += Stack(id, 1)
        }
        assertEquals(listOf("bandage"), world.soldier.bag.map { it.itemId })
    }

    @Test
    fun `Older rules · with all of it at once, he plays on and every tick can be saved`() {
        val world = opened {
            it.soldier[Slot.LONG0] = it.newGun(Weapon.SHOTGUN, rounds = Weapon.SHOTGUN.magazine + 3)
            it.soldier.action = Action.Reload(it.soldier.gun!!.serial, ReloadStage.MID, 9)
            it.soldier.bag += Stack("ak", 1)
            it.addItem("vest9", it.soldier.pos, left = 40.0)
            it.addItem("insas", it.soldier.pos, gun = it.newGun(Weapon.INSAS, rounds = 40).also { gun -> gun.mode = FireMode.AUTO })
        }
        val pilot = randomPilot(seed = 7)
        repeat(600) {
            Rules.BASE.step(world, pilot(world))
            assertIs<Capture>(records().capture(world, attempt = 1, step = 1), "Tick ${world.tick}")
        }
    }
}
