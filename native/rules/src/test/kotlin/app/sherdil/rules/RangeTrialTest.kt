package app.sherdil.rules

import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val METERED = 10_000

class RangeTrialTest {
    /** One man on the range with only this gun, who can reload if the rules let him. The target takes a whole magazine of hits, so an ordinary one always runs dry. */
    private fun trial(weapon: Weapon, metres: Double, seed: Long): World {
        val soldier = Vec2(30.0, 110.0)
        val target = ScenarioFoe(1, FoeKind.BANDOOKCHI, soldier + Vec2(0.0, -metres))
        val world = Scenario("trial", Size(60.0, 120.0), soldier, foes = listOf(target)).world(seed, Options(autoReload = false))
        for (slot in listOf(Slot.LONG0, Slot.SIDE)) world.soldier[slot] = null
        check(putGun(world.soldier, world.newGun(weapon, METERED)))
        world.soldier.hand = Slot.entries.first { world.soldier[it] != null }
        world.soldier.ammo.add(weapon.calibre!!, weapon.magazine)
        world.foes[0].hp = weapon.magazine * weapon.damage
        return world
    }

    @Test
    fun `Range · a metered magazine never runs dry`() {
        for (weapon in listOf(Weapon.LMG, Weapon.PISTOL)) {
            // The longest distance the range measures. He never fires past his sights, which stop the LMG at 80 m instead of 90 m.
            val metres = min((weapon.bestRange + weapon.maxRange) / 2, weapon.sight.limit)
            for (seed in 1L..8L) {
                val world = trial(weapon, metres, seed)
                val events = mutableListOf<Event>()
                while (events.none { it is Event.Kill } && world.tick < 60 * TICKS_PER_SECOND) events += world.play()

                val name = "$weapon at $metres m, seed $seed"
                val shots = events.count { it is Event.Shot }
                assertTrue(events.none { it is Event.Dry }, "$name ran dry after $shots shots")
                assertEquals(1, events.count { it is Event.Kill }, "$name timed out")
                assertTrue(events.count { it is Event.Hit } in weapon.magazine / 2..shots, name)
                assertTrue(shots > weapon.magazine, "$name was too short to need the metered magazine")
                assertTrue(
                    events.none { it is Event.ReloadStarted || it is Event.ReloadMid || it is Event.ReloadDone || it is Event.ReloadCancelled },
                    "$name reloaded",
                )
                assertEquals(shots, METERED - world.soldier.gun!!.rounds, "$name lost count of its rounds")
            }
        }
    }
}
