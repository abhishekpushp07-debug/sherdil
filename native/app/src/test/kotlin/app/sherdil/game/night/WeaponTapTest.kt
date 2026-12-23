package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class WeaponTapTest {
    private class Lane(width: Int, height: Int, val control: Control) {
        val scale = minOf(width, height) / 720f
        val buttons = FieldControls(width / scale, height / scale)
        val area = if (control == Control.RELOAD) buttons.reload else buttons.swap
        val camera = ChaseCamera().apply { resize(width, height) }
        val inputs = mutableListOf<Input>()
        val game: NightSession
        val tick = 33_333_334L
        init {
            val post = chowki7().withArmouryDoor()
            val lane = post.scenario.copy(soldier = Vec2(102.0, 103.8))
            game = NightSession(Attempt(post.copy(scenario = lane), NIGHT_RULES.withArmouryDoor().withSignalStair(), 7L))
            game.toggleAutoFire()
            game.frame(0L)
            game.use(true)
            game.use(false)
            game.frame(2 * tick)
            assertEquals(Slot.LONG1, game.nextWeapon)
            checkNotNull(game.world.soldier.gun).rounds = 7
            game.move(.6, .0, .0)
            game.afterTick = { inputs += it.controls }
        }

        fun press(): FieldTouch {
            val button = checkNotNull(buttons.buttonAt(area.x, area.y, game))
            assertEquals(control, button)
            return FieldTouch(button, area.x, area.y, null, scale)
        }

        fun lift(touch: FieldTouch, dx: Float = 0f) {
            val before = camera.revision
            if (buttons.release(touch, touch.x + dx, touch.y, game, camera)) {
                if (control == Control.RELOAD) game.reload() else game.switchWeapon()
            }
            assertEquals(before, camera.revision)
            assertEquals(3, game.frame(5 * tick))
            assertTrue(inputs.all { it.mx > .59 && it.holdFire })
        }
    }

    private fun both(check: Lane.() -> Unit) {
        for ((w, h) in listOf(568 to 320, 1280 to 720, 720 to 720, 2176 to 1812))
            for (control in listOf(Control.RELOAD, Control.SWAP)) Lane(w, h, control).check()
    }

    @Test fun aSwipeAcrossTheStickAndBackCannotStartAWeaponAction() = both {
        val touch = press()
        touch.travel(buttons.stickX, buttons.stickY)
        touch.travel(area.x, area.y)
        lift(touch)
        assertTrue("unexpected $control", inputs.all { !it.reload && it.swap == null })
        assertNull(game.world.soldier.action)
    }

    @Test fun evenAReleaseOnlySwipeThatEndsInsideTheButtonIsNotATap() = both {
        assertEquals(control, buttons.buttonAt(area.x + 40f, area.y, game))
        lift(press(), 40f)
        assertTrue("unexpected $control", inputs.all { !it.reload && it.swap == null })
        assertNull(game.world.soldier.action)
    }

    @Test fun aShortTapWithNormalThumbDriftActsOnOnlyTheFirstTick() = both {
        val touch = press()
        touch.travel(area.x + 8f, area.y + 3f)
        lift(touch, 12f)
        assertEquals(control == Control.RELOAD, inputs.first().reload)
        assertEquals(if (control == Control.SWAP) Slot.LONG1 else null, inputs.first().swap)
        assertTrue(inputs.drop(1).all { !it.reload && it.swap == null })
        val action = game.world.soldier.action
        assertTrue(if (control == Control.RELOAD) action is Action.Reload else action is Action.Swap)
    }
}
