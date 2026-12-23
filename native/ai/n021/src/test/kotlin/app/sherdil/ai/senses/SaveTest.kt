package app.sherdil.ai.senses

import app.sherdil.rules.Vec2
import app.sherdil.save.assertPartIsSaved
import kotlin.test.Test

class SaveTest {
    @Test
    fun `Senses save · everything a foe knows comes back`() = assertPartIsSaved(SensesCodec, senses())

    /** Two foes who know different things, and nothing at its starting value. */
    private fun senses() = Senses().apply {
        rolling = true
        threats = listOf(5, 6)
        for (id in 5L..6L) with(this[id]) {
            aware = 40.5 + id
            base = 20.25 + id
            noticeFactor = 0.5 + id
            asleep = true
            far = true
            seesNow = true
            lastSeen = Vec2(3.5 + id, 4.5)
            lastSeenHeading = 1.25 + id
            lastSeenTick = 70 + id
            unseenTicks = 9 + id.toInt()
            heard = Heard(Vec2(7.5 + id, 8.5), tick = 60 + id, radius = 25.0 + id, blur = 4.25 + id)
        }
    }
}
