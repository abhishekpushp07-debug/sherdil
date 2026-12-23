package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class RngTest {
    @Test
    fun `Random · the draws match the reference generator`() {
        // node -e "import('./src/core/rng.ts')..." at fb23b099: rngNew(seed), then three calls to rnd.
        val reference = mapOf(
            0L to listOf(0.26642920868471265, 0.0003297457005828619, 0.2232720274478197),
            7L to listOf(0.011704753153026104, 0.06195825757458806, 0.97690763277933),
            42L to listOf(0.6011037519201636, 0.44829055899754167, 0.8524657934904099),
            4294967295L to listOf(0.8964226141106337, 0.189478256739676, 0.7156526781618595),
        )
        for ((seed, draws) in reference) {
            val rng = Rng(seed)
            assertEquals(draws, List(3) { rng.next() }, "seed $seed")
        }
        assertNotEquals(Rng(1).next(), Rng(2).next())
    }
}
