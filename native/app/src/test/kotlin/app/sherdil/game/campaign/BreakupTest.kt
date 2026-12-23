package app.sherdil.game.campaign

import app.sherdil.game.night.PatrolStart
import app.sherdil.game.night.ShotMesh
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.hypot

class BreakupTest {
    @Test fun oneBriefFlashGivesWayToLiftingDustAtTheMarkThenClears() {
        val game = Rasad()
        fun to(east: Double, north: Double) {
            repeat(200) {
                val d = hypot(east - game.x, north - game.y)
                if (d < .14) return
                game.tick(Orders((east - game.x) / d, (north - game.y) / d))
            }
            error(game.cue)
        }
        to(.0, 31.0)
        repeat(240) { if (game.step == 0) game.tick(Orders(low = true)) }
        to(-3.65, 34.75)
        repeat(155) { if (game.grenadeIn == 0) game.tick(Orders(low = true)) }
        assertEquals(58, game.grenadeIn)
        to(-3.65, 29.8)
        val cast = ChapterCast(PatrolStart())
        val low = Orders(low = true)
        while (game.grenadeIn > 0) {
            cast.sync(game, low)
            game.tick(low)
        }
        assertTrue(game.grenadeImpact)
        val lens = RouteLens().apply { resize(960, 540); follow(game.x, game.y) }
        val stream = ByteBuffer.allocate(ShotMesh.QUADS * 4 * ShotMesh.STRIDE).order(ByteOrder.nativeOrder())
        val mesh = ShotMesh()
        val effects = cast.patrol.session.bursts.effects
        var peak = 0f
        repeat(29) { age ->
            cast.sync(game, low)
            val count = mesh.write(effects, lens, stream)
            assertTrue(count in 0..ShotMesh.QUADS)
            var highest = -100f
            repeat(4 * count) { i ->
                val base = i * ShotMesh.STRIDE
                val east = stream.getFloat(base) - 80
                val north = 430 - stream.getFloat(base + 8)
                if (hypot(east - game.grenadeX, north - game.grenadeY) < 3.8) {
                    highest = maxOf(highest, stream.getFloat(base + 4))
                }
            }
            if (age == 0) assertTrue("Impact too small: $highest", highest > .92f)
            if (age in 8..15) peak = maxOf(peak, highest)
            if (age >= 25) assertEquals(-100f, highest, .0001f)
            game.tick(low)
        }
        assertTrue("No rising dust after the flash: $peak", peak > 1.85f)
        assertEquals(100, game.hp)
    }
}
