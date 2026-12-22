package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.test.Test
import kotlin.test.assertEquals

class StaminaTest {
    private val player = Design.table("player").asJsonObject
    private val open = SCENARIOS.getValue("range")().copy(cover = emptyList(), foes = emptyList())
    private val rules = Rules.BASE
    private val sprint = Input(my = -1.0, sprint = true)

    private fun World.play(input: Input, ticks: Int): Double {
        repeat(ticks) { rules.step(this, input) }
        return soldier.stamina
    }

    @Test
    fun `Stamina · sprint drains and rest refills`() {
        val full = player.number("stamina")
        val refill = player.number("refill")
        val world = open.world(seed = 7)
        assertEquals(full, world.soldier.stamina)
        assertEquals(full - player.number("sprint_cost"), world.play(sprint, 30), 1e-9)
        assertEquals(88.0, world.soldier.stamina, 1e-9)
        assertEquals(95.0, world.play(Input(my = 0.4), 15), 1e-9)
        assertEquals(95.0 + refill / 30 * 10, world.play(Input(), 10), 1e-9)
        assertEquals(full, world.play(Input(), 1), "It never goes above full")
        assertEquals(full, world.play(Input(), 30))

        for (rest in listOf(Input(), Input(my = 0.4), Input(my = 1.0), Input(my = 1.0, stance = Stance.CROUCH), Input(my = 0.4, sprint = true))) {
            world.soldier.stamina = 50.0
            assertEquals(50.0 + refill, world.play(rest, 30), 1e-9, "$rest")
        }
    }
}
