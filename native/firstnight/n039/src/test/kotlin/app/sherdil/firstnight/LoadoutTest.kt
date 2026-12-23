package app.sherdil.firstnight

import app.sherdil.rules.Calibre
import app.sherdil.rules.Difficulty
import app.sherdil.rules.DropPack
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.addToBag
import app.sherdil.rules.carriedWeight
import app.sherdil.rules.packCapacity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LoadoutTest {
    private fun Attempt.assertStartKit(name: String) = with(world.soldier) {
        assertEquals(20 to 40, gun?.rounds to ammo[Calibre.MM556], name)
        assertEquals(0, devices, name)
        assertEquals(0, view().devices, name)
        assertEquals(listOf("bandage" to 2), bag.map { it.itemId to it.count }, name)
    }

    @Test
    fun `Loadout · a new night starts with 20 rounds loaded, 40 in reserve and no device`() {
        for (difficulty in Difficulty.entries) for (seed in 1L..3L) {
            val attempt = Attempt(chowki7(), Rules.BASE, seed, Options(difficulty))
            attempt.assertStartKit("$difficulty, seed $seed")
            repeat(60) { attempt.step(Input(holdFire = true)) }
            attempt.assertStartKit("$difficulty, seed $seed, before he has searched")
        }
    }

    @Test
    fun `Loadout · a Sherdil who starts over has nothing left of what he had found`() {
        val attempt = Attempt(chowki7(), Rules.BASE, seed = 1, options = Options(Difficulty.SHERDIL))
        val device = attempt.world.items.first { it.itemId == DEVICE }
        attempt.world.soldier.pos = device.pos
        attempt.step(Input(take = device.id, holdFire = true))
        assertEquals(1, attempt.world.soldier.devices)
        attempt.world.soldier.hp = 0.0
        attempt.step(Input())
        attempt.retry()
        attempt.assertStartKit("after starting over")
        assertEquals(2, attempt.world.items.count { it.itemId == DEVICE })
    }

    /** One press of the button beside a thing, then a tick to let go. */
    private fun Attempt.take(id: Long): Boolean {
        world.soldier.pos = world.items.first { it.id == id }.pos
        step(Input(take = id, holdFire = true))
        val fitted = world.events.none { it is Event.PackRefused }
        step(Input(holdFire = true))
        assertTrue(world.soldier.carriedWeight <= packCapacity(world.soldier.pack))
        return fitted
    }

    /** He has picked up grenades on the way until no device fits any more. */
    private fun overloaded() = Attempt(chowki7(), Rules.BASE, seed = 1).apply {
        world.foes.clear()
        while (world.soldier.carriedWeight + 10.0 <= packCapacity(0)) addToBag(world.soldier, "frag", 1)
        assertFalse(take(303), "The first device should not fit")
        assertEquals(0, world.soldier.devices)
    }

    @Test
    fun `Loadout · the pack from the trench makes room for both devices`() {
        val attempt = overloaded()
        assertTrue(attempt.take(300))
        assertEquals(1, attempt.world.soldier.pack)
        assertTrue(attempt.take(303) && attempt.take(304))
        assertEquals(2, attempt.world.soldier.devices)
    }

    @Test
    fun `Loadout · without the pack he puts something down and both devices fit`() {
        val attempt = overloaded()
        for (device in listOf(303L, 304L)) {
            for (tries in 1..10) {
                if (attempt.take(device)) break
                attempt.step(Input(dropPack = DropPack("frag", 1), holdFire = true))
            }
        }
        assertEquals(2, attempt.world.soldier.devices)
        assertEquals(0, attempt.world.soldier.pack)
        assertTrue(attempt.world.soldier.bag.any { it.itemId == "bandage" }, "He keeps his bandages")
        assertTrue(attempt.world.items.any { it.itemId == "frag" && it.id > 325 }, "What he put down lies there")
    }
}
