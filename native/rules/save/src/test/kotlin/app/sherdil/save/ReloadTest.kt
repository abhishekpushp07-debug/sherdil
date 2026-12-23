package app.sherdil.save

import app.sherdil.rules.Action
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.ReloadStage
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertEquals

/** A pair of busy hands goes on from the very tick that was saved. */
class ReloadTest {
    /** Saves after every tick of an action, and plays each of those saves to the end. */
    private fun assertEverySaveFinishes(start: World, first: Input): World {
        val rest = Input(holdFire = true)
        val saved = ArrayList<ByteArray>()
        val events = ArrayList<List<Event>>()
        start.waitFor("The end of the action", within = 600, { saved.isNotEmpty() && start.soldier.action == null }) {
            Rules.BASE.step(start, if (saved.isEmpty()) first else rest)
            events += start.events.toList()
            saved += records().save(start)
        }

        saved.forEachIndexed { tick, bytes ->
            val loaded = records().opened(bytes).world
            for (expected in events.drop(tick + 1)) {
                Rules.BASE.step(loaded, rest)
                assertEquals(expected, loaded.events, "Saved after tick ${tick + 1}")
            }
            assertSameWorld(start, loaded)
        }
        return start
    }

    private fun holding(weapon: Weapon, rounds: Int) = range().world(seed = 7).also {
        it.soldier[Slot.LONG0] = it.newGun(weapon, rounds)
        it.soldier.ammo.add(weapon.calibre!!, 60)
    }

    @Test
    fun `Reload · a reload saved at any tick moves the right rounds once`() {
        // A round stays in the chamber, so five rounds and a new magazine make 21.
        assertEquals(21, assertEverySaveFinishes(holding(Weapon.INSAS, rounds = 5), Input(reload = true)).soldier.gun?.rounds)
        assertEquals(5, assertEverySaveFinishes(holding(Weapon.SHOTGUN, rounds = 2), Input(reload = true)).soldier.gun?.rounds)
        assertEquals(97, assertEverySaveFinishes(holding(Weapon.LMG, rounds = 37), Input(reload = true)).soldier.gun?.rounds)
    }

    @Test
    fun `Reload · one tick before a reload ends, the save holds the old rounds and the next tick gives the new ones`() {
        val live = holding(Weapon.INSAS, rounds = 5)
        Rules.BASE.step(live, Input(reload = true, holdFire = true))
        live.waitFor("The last tick of the reload", within = 600, { live.soldier.action?.ticksLeft == 1 }) { Rules.BASE.step(live, Input(holdFire = true)) }
        val loaded = records().opened(records().save(live)).world
        val calibre = Weapon.INSAS.calibre!!

        assertEquals(Action.Reload(loaded.soldier.gun!!.serial, ReloadStage.END, 1), loaded.soldier.action)
        assertEquals(5 to 150, loaded.soldier.gun!!.rounds to loaded.soldier.ammo[calibre])
        Rules.BASE.step(loaded, Input(holdFire = true))
        assertEquals(21 to 134, loaded.soldier.gun!!.rounds to loaded.soldier.ammo[calibre])
        assertEquals(listOf<Event>(Event.ReloadDone(Weapon.INSAS)), loaded.events)
        repeat(100) { Rules.BASE.step(loaded, Input(holdFire = true)) }
        assertEquals(21 to 134, loaded.soldier.gun!!.rounds to loaded.soldier.ammo[calibre])
    }

    @Test
    fun `Reload · a change of gun saved at any tick ends with the pistol in his hand`() {
        assertEquals(Slot.SIDE, assertEverySaveFinishes(range().world(seed = 7), Input(swap = Slot.SIDE, holdFire = true)).soldier.hand)
    }
}
