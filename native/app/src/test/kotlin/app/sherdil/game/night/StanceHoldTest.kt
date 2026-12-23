package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class StanceHoldTest {
    private class Run {
        val game = NightSession(Attempt(chowki7(), Rules.BASE, 7L))
        val inputs = mutableListOf<Input>()
        val stanceEdges get() = inputs.mapNotNull { it.stance }
        init {
            game.afterTick = { inputs += it.controls }
            frame(0)
        }
        fun frame(ms: Long) = game.frame(ms * 1_000_000L)
        fun advance(first: Long, last: Long) {
            for (t in first..last step 20L) frame(t)
            frame(last)
        }
    }

    @Test fun releaseAt349TogglesCrouchAndASecondTapStands() = with(Run()) {
        game.pressStance(2, 0)
        advance(20, 349)
        assertTrue(stanceEdges.isEmpty())
        game.releaseStance(2, 349, true)
        advance(360, 1100)
        assertEquals(listOf(Stance.CROUCH), stanceEdges)
        assertEquals(Stance.CROUCH, game.world.soldier.stance)
        game.pressStance(2, 1100)
        game.releaseStance(2, 1140, true)
        advance(1140, 1600)
        assertEquals(listOf(Stance.CROUCH, Stance.STAND), stanceEdges)
        assertEquals(Stance.STAND, game.world.soldier.stance)
    }

    @Test fun releaseAt350And351GoesProneEvenBetweenFrames() {
        for (elapsed in listOf(350L, 351L)) with(Run()) {
            game.pressStance(7, 19)
            advance(20, 360)
            assertTrue(stanceEdges.isEmpty())
            game.releaseStance(7, 19 + elapsed, true)
            advance(380, 1100)
            assertEquals("elapsed $elapsed", listOf(Stance.PRONE), stanceEdges)
            assertEquals(Stance.PRONE, game.world.soldier.stance)
            assertEquals(StanceIcon.PRONE, game.world.stanceIcon)
        }
    }

    @Test fun aHeldFingerActsOnceDuringMovementWithoutWaitingForRelease() = with(Run()) {
        val start = game.world.soldier.pos
        game.move(.8, 0.0, 0.0)
        game.toggleSprint()
        game.pressStance(4, 50)
        advance(20, 399)
        assertTrue(stanceEdges.isEmpty())
        frame(400)
        assertEquals(listOf(Stance.PRONE), stanceEdges)
        assertFalse(inputs.last().sprint)
        advance(420, 1220)
        assertEquals(Stance.PRONE, game.world.soldier.stance)
        assertTrue(game.world.soldier.pos.x > start.x)
        assertTrue(inputs.all { it.mx > .79 })
        game.releaseStance(4, 1220, true)
        advance(1240, 1560)
        assertEquals(listOf(Stance.PRONE), stanceEdges)
    }

    @Test fun anExtraFingerCannotStealOrReleaseAnExistingHold() = with(Run()) {
        game.pressStance(4, 50)
        advance(20, 280)
        game.pressStance(9, 280)
        game.releaseStance(9, 300, true)
        advance(300, 399)
        assertTrue(stanceEdges.isEmpty())
        frame(400)
        assertEquals(listOf(Stance.PRONE), stanceEdges)
        game.pressStance(9, 420)
        game.releaseStance(9, 460, true)
        game.releaseStance(4, 470, true)
        advance(480, 1000)
        assertEquals(listOf(Stance.PRONE), stanceEdges)
    }

    @Test fun leavingTheButtonAt349CancelsTheEntirePressEvenWhenTheFingerReturns() = with(Run()) {
        game.pressStance(3, 0)
        advance(20, 349)
        game.releaseStance(3, 349, false)
        game.releaseStance(3, 351, true)
        advance(360, 1100)
        assertTrue(stanceEdges.isEmpty())
    }

    @Test fun cancellingOrPausingClearsPendingAndUnconsumedRequests() {
        for (elapsed in listOf(349L, 350L, 351L)) with(Run()) {
            game.pressStance(1, 0)
            advance(20, 340)
            if (elapsed >= 350) game.releaseStance(1, elapsed, true)
            game.pause()
            game.releaseStance(1, elapsed + 1, true)
            game.pressStance(8, 480)
            frame(1100)
            game.releaseStance(8, 1150, true)
            advance(1160, 1800)
            assertTrue("pause at $elapsed", stanceEdges.isEmpty())
            game.pressStance(1, 1820)
            game.releaseStance(1, 1890, true)
            advance(1900, 2300)
            assertEquals(listOf(Stance.CROUCH), stanceEdges)
        }
    }

    @Test fun aReleaseOnASlowFrameStillWaitsForTheThresholdTick() = with(Run()) {
        game.pressStance(2, 50)
        advance(20, 300)
        val start = inputs.size
        game.releaseStance(2, 400, true)
        assertEquals(3, frame(400))
        assertEquals(listOf(null, null, Stance.PRONE), inputs.drop(start).map { it.stance })
    }

    @Test fun aSlowFrameNeverBackdatesTheHoldIntoEarlierTicks() = with(Run()) {
        game.pressStance(2, 50)
        advance(20, 300)
        val start = inputs.size
        assertEquals(3, frame(400))
        assertEquals(listOf(null, null, Stance.PRONE), inputs.drop(start).map { it.stance })
    }
}
