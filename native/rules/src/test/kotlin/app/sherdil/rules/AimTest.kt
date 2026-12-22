package app.sherdil.rules

import kotlin.math.nextUp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AimTest {
    @Test
    fun `Aim · range factor falls from r_opt to r_max`() {
        for ((metres, factor) in listOf(
            0.0 to 1.0, 45.0 to 1.0, 77.5 to 0.675, 110.0 to 0.35, 126.0 to 0.35, 126.5 to 0.35, 126.5.nextUp() to 0.0, 127.0 to 0.0,
        )) assertEquals(factor, rangeFactor(Weapon.INSAS, metres), "$metres m")

        for ((metres, factor) in listOf(
            51.0 to 1.0, 51.75 to 1.0, 89.125 to 0.675, 126.5 to 0.35, 145.475 to 0.35, 145.475.nextUp() to 0.0,
        )) assertEquals(factor, rangeFactor(Weapon.INSAS, metres, boost = 1.15), 1e-12, "$metres m from high ground")
    }

    @Test
    fun `Aim · no gun keeps its full chance past its best range or any chance past its reach`() {
        for (weapon in Weapon.entries) for (boost in listOf(1.0, 1.15)) {
            val best = weapon.bestRange * boost
            val most = weapon.maxRange * boost
            fun factor(metres: Double) = rangeFactor(weapon, metres, boost)
            assertEquals(1.0, factor(best - 1e-9), weapon.id)
            assertTrue(factor(best + 0.01) < 1.0, weapon.id)
            assertEquals(0.35, factor(most + 1e-9), weapon.id)
            assertEquals(0.35, factor(most * 1.15 - 1e-9), weapon.id)
            assertEquals(0.0, factor(most * 1.15 + 1e-9), weapon.id)
            // A blade has one range, so there is nothing to fall through.
            if (best < most) assertEquals(0.675, factor((best + most) / 2), 1e-12, weapon.id)
        }
    }
}
