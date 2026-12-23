package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class RollTouchTest {
    private val step = 33_333_334L

    @Test fun aTapAboveReloadCanBeUsedWithALiveStickAndRejectsDrags() {
        for ((w,h) in listOf(720f to 864f, 720f to 720f, 864f to 720f, 1280f to 720f, 1600f to 720f)) {
            val controls = FieldControls(w,h)
            val game = NightSession()
            val x = controls.reload.x
            val y = controls.reload.y - 137f
            assertEquals(Control.ROLL, controls.buttonAt(x, y, game))
            for (delta in listOf(-54f,54f)) {
                assertEquals(Control.ROLL, controls.buttonAt(x + delta, y, game))
                assertEquals(Control.ROLL, controls.buttonAt(x, y + delta, game))
            }
            assertEquals(Control.RELOAD, controls.buttonAt(x,controls.reload.top,game))
            val press = FieldTouch(Control.ROLL, x, y, null)
            val camera = ChaseCamera()
            assertTrue(controls.release(press, x + 4f, y, game, camera))
            assertFalse(controls.release(press, x + 38f, y, game, camera))
            press.travel(x, y + 35f)
            assertFalse(controls.release(press, x, y, game, camera))
            game.world.status = Status.LOST
            assertNull(controls.buttonAt(x,y,game))
        }
    }

    @Test fun oneRollEdgeOnACatchUpFrameUsesTheStickAndEntersRecoveryOnce() {
        val game = NightSession()
        val world = game.world
        val player = world.soldier
        val start = player.pos
        val seen = mutableListOf<Long>()
        game.afterTick = { if (it.controls.roll) seen += it.tick }
        game.frame(0)
        game.move(1.0, .0, .0)
        game.roll()
        game.roll()
        assertEquals(3, game.frame(step * 3))
        assertTrue(player.action is Action.Roll)
        game.move(.0, .0, .0)
        for (t in 4..ROLL_TICKS) game.frame(step * t)
        assertEquals(listOf(1L), seen)
        assertTrue(player.action is Action.Recover)
        assertEquals(start.x + Player.ROLL_METRES, player.pos.x, .00001)
        assertEquals(start.y, player.pos.y, .00001)
        for (t in ROLL_TICKS + 1..ROLL_TICKS + RECOVER_TICKS + 1) game.frame(step * t)
        assertNull(player.action)
        assertEquals(listOf(1L), seen)
    }

    @Test fun aPausedTapDoesNotStartARollAfterResume() {
        val game = NightSession()
        game.frame(0)
        game.roll()
        game.pause()
        game.frame(step)
        game.frame(2 * step)
        assertFalse(game.world.controls.roll)
        assertNull(game.world.soldier.action)
    }
}
