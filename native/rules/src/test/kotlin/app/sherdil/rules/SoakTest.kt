package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SoakTest {
    @Test
    fun `Soak · an hour of random input never breaks the world`() {
        val range = SCENARIOS.getValue("range")()
        var seed = 0L
        var ticks = 0
        while (ticks < 60 * 60 * TICKS_PER_SECOND) {
            val world = range.world(++seed)
            val pilot = randomPilot(seed)
            // A fresh start every ten minutes covers more than one opening.
            while (world.tick < 18_000 && world.status == Status.PLAYING) {
                Rules.BASE.step(world, pilot(world))
                ticks++
                if (ticks % 30 == 0) assertNull(world.problem(), "Seed $seed at tick ${world.tick}")
            }
            assertNull(world.problem(), "Seed $seed at its end")
        }
        assertEquals(108_000, ticks)
    }
}
