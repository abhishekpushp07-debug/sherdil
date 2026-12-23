package app.sherdil.firstnight.loss

import app.sherdil.rules.*
import app.sherdil.save.Language
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val BODY = Vec2(30.0, 30.0)

private fun fell(reason: Reason?) = LossReport(
    Loss(1, listOf(LossCause.SoldierFell(BODY, FatalHit(5, FoeKind.BANDOOKCHI, null, Cause.BULLET, Vec2(10.0, 30.0), 20.0, seen = true), reason))), 0.0,
)

private fun night() = Scenario("end", Size(60.0, 60.0), BODY).world(seed = 7)
private fun endingAt(tick: Long, status: Status) = Rules.BASE.with(Stage.OBJECTIVES) { if (it.tick == tick) it.status = status }

class LossEndBreakerTest {
    @Test
    fun `Loss text · every advice names the cause and then what to do, in each language`() {
        for (language in Language.entries) for (reason in Reason.entries) {
            val parts = fell(reason).text(language).advice!!.split(": ")
            assertEquals(2, parts.size, "$language $reason")
            assertTrue(parts.all { it.length >= 3 }, "$language $reason")
        }
    }

    @Test
    fun `Loss view · a camera over his shoulder also loses sight of him`() {
        for (height in listOf(1.2, 4.6)) for (side in listOf(-4.0, 4.0)) {
            val heading = 0.7
            val at = BODY - forward(heading) * 4.0 - forward(heading + PI / 2) * side
            val view = fell(null).viewAfter(10.0, View(at, height, heading, 0.0, 0.8))
            // Only the distance straight ahead decides how high a point stands in the picture.
            val top = maxOf(atan2(1.8 - height, 3.0), atan2(1.8 - height, 5.0))
            assertTrue(view.pitch - view.angle / 2 >= top - 1e-9, "$height m high and $side m to the side")
        }
    }

    @Test
    fun `Loss view · a camera at his feet looks straight up in the end`() {
        assertEquals(PI / 2, fell(null).viewAfter(10.0, View(BODY, 0.5, 0.7, 0.0, 0.8)).pitch, 1e-9)
    }

    @Test
    fun `Loss freeze · the controls of the last tick stay as they were`() {
        val world = night()
        val rules = endingAt(1, Status.LOST)
        repeat(2) { rules.step(world, Input(holdFire = true)) }
        rules.step(world, Input(mx = 1.0, reload = true))
        assertEquals(Input(holdFire = true), world.controls)
    }

    @Test
    fun `Loss freeze · a slow frame hands over the last tick once, whether he won or lost`() {
        for (status in listOf(Status.LOST, Status.WON)) {
            val seen = mutableListOf<Long>()
            GameClock(endingAt(1, status), night()).advance(170_000_000, Input()) { seen += it.tick }
            assertEquals(listOf(1L, 2L), seen, "$status")
        }
    }
}
