package app.sherdil.rules

import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class MomentTest {
    @Test
    fun `Moment · a new world set to a saved moment has the same tick, held buttons and next draws`() {
        val played = range().world(seed = 7)
        repeat(5) { Rules.BASE.step(played, Input(mx = 1.0, drop = true)) }
        repeat(3) { played.rng.next() }

        val resumed = range().world(seed = 7)
        assertNotEquals(played.moment, resumed.moment)
        resumed.resumeAt(played.moment)

        assertEquals(5L, resumed.tick)
        assertEquals(Input(mx = 1.0, drop = true), resumed.lastControls)
        assertEquals(List(4) { played.rng.next() }, List(4) { resumed.rng.next() })
    }

    @Test
    fun `Moment · it holds the buttons of the last finished tick and not the ones just asked for`() {
        val world = range().world(seed = 7)
        Rules.BASE.step(world, Input(drop = true))
        world.controls = Input(reload = true)
        assertEquals(Input(drop = true), world.moment.lastControls)
    }
}
