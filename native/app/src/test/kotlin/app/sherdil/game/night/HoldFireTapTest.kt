package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class HoldFireTapTest {
    private class Lane(width: Float) {
        val layout = FieldControls(width, 720f)
        val panel = layout.fire
        val game: NightSession
        var time = 0L
        init {
            val post = chowki7().withArmouryDoor()
            val lane = post.scenario.copy(soldier = Vec2(15.0, 183.0), foes = listOf(
                ScenarioFoe(101L, FoeKind.PEHREDAR, Vec2(15.0, 157.0))))
            game = NightSession(Attempt(post.copy(scenario = lane), NIGHT_RULES.withArmouryDoor().withSignalStair(), 7L))
            game.frame(time)
            tick()
            assertTrue(101L in game.world.visible)
        }
        fun tick(count: Int = 1) = repeat(count) {
            time += 33_333_334L
            assertEquals(1, game.frame(time))
        }
        fun press(): FieldTouch {
            val area = requireNotNull(layout.controlAt(panel.x, panel.y, game))
            assertEquals(Control.FIRE, area)
            val control = requireNotNull(pressControl(area, busy = false, warning = null))
            return FieldTouch(control, panel.x, panel.y, null)
        }
        fun release(touch: FieldTouch, x: Float = panel.x, y: Float = panel.y) {
            if (touch.releasesOn(layout.controlAt(x, y, game), x, y)) game.toggleAutoFire()
        }
    }

    @Test fun aDragOutAndBackCannotResumeAutomaticFireAtALiveGuard() {
        for (width in listOf(720f, 864f, 1280f)) with(Lane(width)) {
            val rounds = requireNotNull(game.world.soldier.gun).rounds
            release(press())
            tick()
            assertTrue(game.world.controls.holdFire)
            val drag = press()
            drag.travel(panel.x, panel.top - 70f)
            drag.travel(panel.x, panel.y)
            release(drag)
            tick(30)
            assertEquals("rounds spent at width $width", 0, game.playerShots)
            assertEquals(rounds, game.world.soldier.gun?.rounds)
            assertTrue(game.world.controls.holdFire)
            release(press())
            tick(35)
            assertFalse(game.world.controls.holdFire)
            assertTrue(game.playerShots > 0)
            assertEquals(rounds - game.playerShots, game.world.soldier.gun?.rounds)
        }
    }

    @Test fun aFastSwipeWithinTheWidePanelIsNotATapEvenWithoutAMoveEvent() = with(Lane(864f)) {
        release(press(), panel.right - 4f)
        tick()
        assertTrue(game.autoFire)
        assertFalse(game.world.controls.holdFire)
    }

    @Test fun cancellationDropsAPressWithoutChangingEitherFirePreference() {
        for (auto in listOf(false, true)) with(Lane(864f)) {
            if (!auto) release(press())
            tick()
            // ACTION_CANCEL discards the touch without forwarding a release and pauses input.
            val cancelled = press()
            cancelled.travel(panel.x - 8f, panel.y)
            game.pause()
            game.frame(time)
            tick(5)
            assertEquals(auto, game.autoFire)
            assertEquals(!auto, game.world.controls.holdFire)
            release(press())
            tick()
            assertEquals(auto, game.world.controls.holdFire)
        }
    }

    @Test fun aShortTapWithSomeDriftPersistsThroughPauseAndASecondTapResumes() = with(Lane(1280f)) {
        val hold = press()
        assertNull(pressControl(Control.FIRE, busy = true, warning = null))
        hold.travel(panel.x + 9f, panel.y - 3f)
        release(hold, panel.x + 12f)
        tick(8)
        assertTrue(game.world.controls.holdFire)
        game.pause()
        game.frame(time)
        tick(8)
        assertTrue(game.world.controls.holdFire)
        release(press(), panel.x, panel.bottom + 10f)
        tick()
        assertTrue(game.world.controls.holdFire)
        release(press())
        tick()
        assertFalse(game.world.controls.holdFire)
    }
}
