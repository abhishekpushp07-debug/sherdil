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

            val filmed = take()
            var pictures = 0
            film(filmed, from = 0.9, until = 1.0) { world, picture ->
                tickLog(world)
                if (picture != null) pictures++
            }
            assertEquals(3, pictures, name)
            assertEquals(alone.world.fingerprint(), filmed.world.fingerprint(), name)
        }
    }
}
