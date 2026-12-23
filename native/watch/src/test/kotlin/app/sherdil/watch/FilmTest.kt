package app.sherdil.watch

import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals

class FilmTest {
    @Test
    fun `filming a scene does not change it`() {
        for ((name, take) in TAKES) {
            val alone = take()
            repeat(30) { alone.step() }

            val eyes = alone.world.foes.firstOrNull()?.let { Eyes(it.id) }
            for (view in listOfNotNull(Shoulder(), Player(), Follow(0), eyes, high(take(), emptySet(), 0.9, 1.0))) {
                val filmed = take()
                var pictures = 0
                film(filmed, view, from = 0.9, until = 1.0) { _, picture ->
                    if (picture != null) pictures++
                }
                assertEquals(3 / view.every, pictures, "$name, ${view.name}")
                assertEquals(alone.world.fingerprint(), filmed.world.fingerprint(), "$name, ${view.name}")
            }
        }
    }
}
