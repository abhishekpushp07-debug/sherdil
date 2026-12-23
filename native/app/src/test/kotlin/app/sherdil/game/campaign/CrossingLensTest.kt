package app.sherdil.game.campaign

import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

class CrossingLensTest {
    @Test fun theShotLampAndSeveredRopeStayClearOfTextWithoutBlockingMovement() {
        for ((w,h) in listOf(960 to 540, 800 to 800, 700 to 900)) {
            val run = ChapterRun(4)
            val game = run.chapter as Baaz
            val lens = run.lens
            lens.resize(w, h)
            var now = 0L
            fun tick(order: Orders) {
                run.frame(now, { order }) {}
                now += 33_333_334L
            }
            fun walk(x: Double, y: Double) {
                repeat(160) {
                    val d = hypot(x - game.x, y - game.y)
                    if (d < .25) return
                    tick(Orders((x - game.x) / d, (y - game.y) / d))
                }
                error(game.cue)
            }
            tick(Orders())
            walk(.0, 38.0)
            walk(game.goalX, game.goalY)
            tick(Orders(act = true))
            repeat(3) {
                walk(game.goalX, game.goalY)
                repeat(18) { tick(Orders(act = true)) }
            }
            assertEquals(0, game.bridgeTick)
            val start = game.x
            val original = lens.eyeHeight
            repeat(85) { age ->
                assertEquals(age, game.bridgeTick)
                if (age in 14..59) {
                    assertTrue("Camera stayed at normal height", lens.eyeHeight > original + .9)
                    if (age == 16) {
                        assertTrue(lens.elevatedX(LAMP_EAST, LAMP_NORTH, LAMP_HEIGHT) in .075f*w.. .92f*w)
                        assertTrue(lens.elevatedY(LAMP_NORTH, LAMP_HEIGHT) in .34f*h.. .75f*h)
                    }
                    for ((east, north) in listOf(.0 to 57.0, -1.4 to 58.5, 1.4 to 62.5, game.x to game.y)) {
                        val x = lens.screenX(east, north)
                        val y = lens.screenY(north)
                        assertTrue("$age at $east,$north maps to $x,$y on $w x $h",
                            x in .08f*w.. .92f*w && y in .335f*h.. .84f*h)
                        assertEquals(east, lens.groundX(x, y), 1e-4)
                        assertEquals(north, lens.groundY(y), 1e-4)
                    }
                }
                tick(Orders(east = if (age in 44..51) -1.0 else .0))
            }
            assertEquals(original, lens.eyeHeight, .0001)
            assertTrue(game.x < start - 2)
        }
    }
}
