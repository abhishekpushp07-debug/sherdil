package app.sherdil.checkpoint

import app.sherdil.ai.n027.withDirector
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.World
import app.sherdil.rules.damageCover
import app.sherdil.rules.fingerprint
import app.sherdil.rules.scenarios.crowd
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SearchTest {
    @Test
    fun `Memory · when cover falls while somebody still looks for a way, the loaded game finds the same way as the one that never stopped`() {
        val rules = Rules.BASE.withDirector()
        val world = crowd().world(seed = 2)
        fun World.playOn() = List(90) {
            // Ten pieces fall at once, and ten more every second.
            if (it % 30 == 0) for (piece in cover.filter { piece -> piece.hp > 0.0 }.take(10)) damageCover(this, piece.id, 10_000.0)
            rules.step(this, Input(mx = 1.0))
            fingerprint()
        }
        var searches = 0
        while (searches < 6) {
            assertTrue(world.tick < 3_000, "Only $searches searches")
            rules.step(world, Input(mx = 1.0))
            if (!searching(world)) continue
            searches++
            val loaded = savedAndOpened(crowd(), world)
            assertEquals(world.copy().playOn(), loaded.playOn(), "Saved at tick ${world.tick}")
        }
    }
}
