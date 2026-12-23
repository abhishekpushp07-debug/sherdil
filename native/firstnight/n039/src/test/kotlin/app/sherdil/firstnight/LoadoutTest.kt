package app.sherdil.firstnight

import app.sherdil.rules.Calibre
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
