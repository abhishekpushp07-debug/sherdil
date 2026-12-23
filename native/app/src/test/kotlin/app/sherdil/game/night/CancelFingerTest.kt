package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.Step
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class CancelFingerTest {
    private class Play(val game: NightSession = NightSession(Attempt(chowki7(), Rules.BASE, 7L))) {
        val buttons = FieldControls(864f, 720f)
        val camera = ChaseCamera().apply { resize(864, 720); follow(game.world) }
        val inputs = mutableListOf<Input>()
        var time = 0L
        init {
            game.frame(0)
            game.afterTick = { inputs += it.controls }
        }
        fun step(n: Int = 1) = repeat(n) {
            time += 33_333_334L
            assertEquals(1, game.frame(time))
        }
        fun press(area: ButtonArea): FieldTouch {
            val control = requireNotNull(buttons.buttonAt(area.x, area.y, game))
            if (control == Control.STANCE) game.pressStance(7, 0)
            if (control == Control.USE) game.use(true)
            if (control == Control.COVER) game.cover(true)
            return FieldTouch(control, area.x, area.y, null)
        }
        fun lift(touch: FieldTouch, at: Long = 100L, cancelled: Boolean = true, dx: Float = 0f) {
            val x = touch.x + dx
            val y = touch.y
            val valid = touch.finishHeld(game, 7, at, buttons.crouch.hitsRound(x, y), cancelled)
            if (valid && buttons.release(touch, x, y, game, camera)) when (touch.control) {
                Control.FIRE -> game.toggleAutoFire()
                Control.RELOAD -> game.reload()
                else -> Unit
            }
        }
    }

    @Test fun aNormalStanceReleaseUsesItsOwnDurationWhileTheOtherThumbTurns() {
        for (up in listOf(349L, 350L, 351L)) with(Play()) {
            val held = press(buttons.crouch)
            step(9)
            val second = FieldTouch(Control.LOOK, 490f, 300f, null)
            val before = camera.yawDegrees
            buttons.release(second, 690f, 300f, game, camera)
            assertEquals((before + 50.0) % 360.0, camera.yawDegrees, .0001)
            lift(held, up, cancelled = false, dx = 18f)
            assertEquals(3, game.frame(400_000_000L))
            assertEquals(listOf(if (up < 350) Stance.CROUCH else Stance.PRONE), inputs.mapNotNull { it.stance })
        }
    }

    @Test fun rejectingAPalmAtTheBoundaryCannotCrouchOrGoProneWhileWalking() {
        for (up in listOf(349L, 350L, 351L)) with(Play()) {
            game.move(.6, 0.0, 0.0)
            val held = press(buttons.crouch)
            step(9)
            lift(held, up)
            step(14)
            assertTrue("cancel at $up", inputs.none { it.stance != null })
            assertTrue(inputs.all { it.mx > .59 })
            assertTrue(game.world.soldier.pos.x > 80.0)
        }
    }

    @Test fun aCancelledFireOrReloadFingerOnlyReleasesItsOwnButton() = with(Play()) {
        game.move(.6, 0.0, 0.0)
        game.toggleAutoFire()
        lift(press(buttons.reload))
        lift(press(buttons.fire))
        step(4)
        assertTrue(inputs.all { it.mx > .59 && it.holdFire && !it.reload })
        lift(press(buttons.reload), cancelled = false)
        step(3)
        assertEquals(1, inputs.count { it.reload })
    }

    @Test fun aRejectedLookDoesNotAddAReleaseDeltaOrInterruptTheStick() = with(Play()) {
        game.move(.6, 0.0, 0.0)
        val second = FieldTouch(Control.LOOK, 490f, 300f, null)
        val before = camera.revision
        lift(second, dx = 200f)
        step()
        assertEquals(before, camera.revision)
        assertTrue(game.world.controls.mx > .59)
    }

    @Test fun cancellingUseBeforeATickCannotTakeLoot() = with(compact()) {
        step()
        assertEquals(303L, game.view.button)
        lift(press(buttons.use))
        step(3)
        assertEquals(0, game.view.devices)
        assertEquals(303L, game.view.button)
        lift(press(buttons.use), cancelled = false)
        step(2)
        assertEquals(1, game.view.devices)
    }

    @Test fun cancellingASecondTouchDoesNotDiscardAnEarlierTapQueuedInTheSameFrame() = with(compact()) {
        step()
        lift(press(buttons.use), cancelled = false)
        lift(press(buttons.use))
        step(4)
        assertEquals(1, game.view.devices)
        assertEquals(listOf(303L), inputs.mapNotNull { it.take })
    }

    @Test fun cancellingCoverStopsOnlyThatFingerWhileTheStickKeepsSteering() {
        val post = chowki7()
        val lane = post.scenario.copy(soldier = Vec2(84.0, 116.3))
        with(Play(NightSession(Attempt(post.copy(scenario = lane), Rules.BASE, 7L)))) {
            game.move(.5, 0.0, 0.0)
            game.toggleAutoFire()
            val cover = press(buttons.shelter)
            step()
            assertTrue(game.world.controls.aad)
            lift(cover)
            step()
            assertFalse(game.world.controls.aad)
            assertTrue(game.world.controls.mx > .49 && game.world.controls.holdFire)
        }
    }

    @Test fun aCancelledRadioHoldCannotAdvanceTheMission() = interruptRadio(pause = false)

    @Test fun pausingWithTheRadioPressedCannotCollectItOnResume() = interruptRadio(pause = true)

    private fun interruptRadio(pause: Boolean) = with(compact()) {
        step()
        lift(press(buttons.use), cancelled = false)
        step(2)
        val plant = press(buttons.use)
        step(60)
        lift(plant, cancelled = false)
        step(31)
        assertTrue(game.view.step is Step.Collect)
        val radio = press(buttons.use)
        step(2)
        assertEquals("Release", game.fieldPrompt())
        if (pause) {
            game.pause()
            game.frame(time)
        } else lift(radio)
        step(3)
        assertTrue("cancel during pause=$pause", game.view.step is Step.Collect)
        assertEquals("Take radio", game.fieldPrompt())
        lift(press(buttons.use), cancelled = false)
        step(2)
        assertTrue(game.view.step is Step.Mark)
    }

    private fun compact(): Play {
        val start = Vec2(54.0, 98.6)
        val post = chowki7()
        val compact = post.copy(
            scenario = post.scenario.copy(soldier = start),
            steps = post.steps.map { step ->
                when (step) {
                    is Step.Plant -> step.copy(spots = listOf(step.spots.first().copy(at = start)))
                    is Step.Defend -> step.copy(seconds = 1, probes = step.probes.map { group ->
                        group.copy(men = group.men.map { if (it.id == ChowkiId.SCOUT) it.copy(pos = start) else it })
                    })
                    else -> step
                }
            },
        )
        return Play(NightSession(Attempt(compact, Rules.BASE, 7L)))
    }
}
