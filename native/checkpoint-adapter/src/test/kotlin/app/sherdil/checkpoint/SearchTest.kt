package app.sherdil.checkpoint

import app.sherdil.ai.n027.withDirector
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.World
import app.sherdil.rules.damageCover
import app.sherdil.rules.fingerprint
import app.sherdil.rules.scenarios.crowd
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

class SearchTest {
    @Test
    fun `Memory · when cover falls while somebody still looks for a way, the loaded game finds the same way as the one that never stopped`() {
        // He is healed all the time, or he would be dead before anybody searches.
        val rules = Rules.BASE.withDirector().with(Stage.END) { it.soldier.hp = 10_000.0 }
        fun World.playOn() = List(90) {
            // Ten pieces fall at once, and ten more every second.
            if (it % 30 == 0) for (piece in cover.filter { piece -> piece.hp > 0.0 }.take(10)) damageCover(this, piece.id, 10_000.0)
            rules.step(this, Input(mx = 1.0))
            fingerprint()
        }
        var searches = 0
        // One run may have no search at all.
        for (seed in 1L..10L) {
            val world = crowd().world(seed)
            repeat(600) {
                rules.step(world, Input(mx = 1.0))
                if (!searching(world)) return@repeat
                val loaded = savedAndOpened(crowd(), world)
                assertEquals(world.copy().playOn(), loaded.playOn(), "Seed $seed, saved at tick ${world.tick}")
                if (++searches == 6) return
            }
        }
        fail("Only $searches searches in ten runs")
    }
}
