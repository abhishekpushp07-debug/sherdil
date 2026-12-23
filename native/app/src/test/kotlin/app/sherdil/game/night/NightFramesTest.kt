package app.sherdil.game.night

import org.junit.Assert.*
import org.junit.Test

class NightFramesTest {
    @Test fun duplicatesCanSleepButDragResizeAndRestoredTicksRedraw() {
        val view = NightFrames()
        assertTrue(view.changed(0, 0L, 0L))
        view.presented(0, 0L, 0L)
        assertFalse(view.changed(0, 0L, 0L))
        assertTrue(view.changed(0, 0L, 1L))
        // A skipped swap does not consume that drag.
        assertTrue(view.changed(0, 0L, 1L))
        view.presented(0, 0L, 1L)
        assertTrue(view.changed(0, 1L, 1L))
        assertTrue(view.changed(1, 0L, 1L))
        view.reset()
        assertTrue(view.changed(0, 0L, 1L))
    }

    @Test fun steadyCameraAt120HzOnlyNeedsThirtyNewWorldFramesPerSecond() {
        val game = NightSession()
        val view = NightFrames()
        var draws = 0
        for (frame in 0..120) {
            game.frame(frame * 1_000_000_000L / 120)
            if (view.changed(game.run, game.world.tick, 0L)) {
                view.presented(game.run, game.world.tick, 0L)
                draws++
            }
        }
        assertEquals(31, draws) // Initial frame plus 30 changed ticks.
        assertEquals(30L, game.world.tick)
    }
}
