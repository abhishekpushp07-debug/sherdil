package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class HealTapTest {
    private val frame = 33_333_334L
    private fun Soldier.stock(item: String) = bag.filter { it.itemId == item }.sumOf { it.count }
    private fun injured(hp: Double = 42.0) = NightSession().apply {
        world.soldier.hp = hp
        frame(0L)
    }

    @Test fun healIsWithinReachOnPhoneAndFoldWhenInjured() {
        val game = injured()
        for (w in listOf(720f, 864f, 928f, 1150f, 1280f, 1600f)) with(FieldControls(w, 720f)) {
            for (delta in listOf(-54f, 0f, 54f)) {
                assertEquals("width $w", Control.HEAL, buttonAt(heal.x + delta, heal.y, game))
                assertEquals("width $w", Control.HEAL, buttonAt(heal.x, heal.y + delta, game))
            }
            assertNull(buttonAt(heal.left, heal.top, game))
            assertEquals(Control.SPRINT, buttonAt(sprint.x, sprint.y, game))
            assertNull(buttonAt(stickX, stickY, game))
            assertTrue(heal.right < use.left && heal.bottom < fire.top)
            assertTrue(heal.left > sprint.right && heal.x < w / 2)
            val camera = ChaseCamera()
            val press = FieldTouch(Control.HEAL, heal.x, heal.y, null)
            assertFalse(press.finishHeld(game, 2, 10L, false, true))
            assertFalse(release(press, heal.x + 16f, heal.y, game, camera))
            press.travel(stickX, stickY)
            assertFalse(release(press, heal.x, heal.y, game, camera))
        }
        assertEquals(2, game.world.soldier.stock("bandage"))
    }

    @Test fun aCompletedTapSpendsOneDressingAndAdvancesOncePerTick() {
        val game = injured()
        val controls = FieldControls(720f, 720f)
        val man = game.world.soldier
        val x = controls.heal.x
        val y = controls.heal.y
        val touch = FieldTouch(controls.controlAt(x, y, game)!!, x, y, null)
        assertEquals(Control.HEAL, touch.control)
        assertTrue(controls.release(touch, x, y, game, ChaseCamera()))
        game.move(.4, .0, .0)
        game.heal()
        game.heal()
        assertEquals(2, man.stock("bandage"))
        assertEquals(3, game.frame(3 * frame))
        assertEquals(1, man.stock("bandage"))
        assertEquals(.025f, game.healProgress, .0001f)
        assertEquals(42.375, man.hp, .0001)
        assertTrue(game.world.controls.mx > .39 && game.world.controls.holdFire)
        val saved = game.world.copy()
        val snapshot = saved.fingerprint()
        game.move(.0, .0, .0)
        game.heal()
        for (tick in 4..120) game.frame(tick * frame)
        assertEquals(57.0, man.hp, .0001)
        assertEquals(1, man.stock("bandage"))
        assertEquals(0f, game.healProgress, .0f)
        assertEquals(snapshot, saved.fingerprint())
        game.frame(121 * frame)
        assertFalse(game.world.controls.holdFire)
    }

    @Test fun theButtonHidesAtTheBandageLimitAndDoesNotClaimAnEmptyPack() {
        val game = injured(74.9)
        val man = game.world.soldier
        game.heal()
        game.frame(frame)
        assertEquals(75.0, man.hp, .0)
        assertFalse(game.showHeal)
        game.heal()
        game.frame(2 * frame)
        assertEquals(1, man.stock("bandage"))
        man.hp = 10.0
        man.bag.clear()
        assertFalse(game.showHeal)
        game.heal()
        game.frame(3 * frame)
        assertEquals(10.0, man.hp, .0)
    }

    @Test fun blurDropsPendingTapsAndSprintCancelsOnlyOpenedMedicine() {
        val game = injured()
        val man = game.world.soldier
        game.heal()
        game.pause()
        game.frame(frame)
        game.frame(2 * frame)
        assertEquals(2, man.stock("bandage"))
        game.heal()
        game.frame(3 * frame)
        val before = man.hp
        game.pause()
        game.frame(40 * frame)
        assertEquals(before, man.hp, .0)
        game.toggleSprint()
        game.move(1.0, .0, .0)
        game.frame(41 * frame)
        assertEquals(0f, game.healProgress, .0f)
        assertEquals(before, man.hp, .0)
        assertEquals(1, man.stock("bandage"))
        game.world.status = Status.LOST
        assertFalse(game.showHeal)
        game.retry()
        assertEquals(2, game.world.soldier.stock("bandage"))
        assertEquals(0f, game.healProgress, .0f)
    }

    @Test fun healTapExitsLatchedSprintWithoutSwallowingTheTap() {
        val game = injured()
        game.toggleSprint()
        game.move(.8, .0, .0)
        game.heal()
        game.frame(frame)
        assertFalse(game.sprinting)
        assertFalse(game.world.controls.sprint)
        assertEquals(1, game.world.soldier.stock("bandage"))
        assertTrue(game.healProgress > 0f)
    }

    @Test fun aHitCancelsAnOpenBandageWithoutRefundOrExtraHealingAtTheItemsStage() {
        val game = injured()
        game.heal()
        game.frame(frame)
        val world = game.world
        val man = world.soldier
        assertTrue(game.healProgress > 0f)
        val enemy = world.foes.first()
        applyHit(world, Hit(man.id, 7.0, Cause.BULLET, enemy.pos, enemy.id, Weapon.AK))
        val wounded = man.hp
        assertTrue(wounded < 42.0)
        // Only the dressing travels with the world. A fresh consumer after
        // a checkpoint must honour the damage committed earlier this tick.
        FieldMedicine().run(world)
        assertEquals(.0f, game.healProgress, .0f)
        game.frame(2 * frame)
        assertEquals(wounded, man.hp, .0)
        assertEquals(1, man.stock("bandage"))
    }

    @Test fun majorWoundsUseFirstAidAndOnlyTheKitCanCrossTheCap() {
        val game = injured(45.0)
        val man = game.world.soldier
        addToBag(man, "firstaid", 1)
        addToBag(man, "medkit", 1)
        game.heal()
        for (i in 1..179) game.frame(i * frame)
        assertEquals(45.0, man.hp, .0)
        assertEquals(2, man.stock("bandage"))
        assertEquals(0, man.stock("firstaid"))
        game.frame(180 * frame)
        assertEquals(75.0, man.hp, .0)
        game.heal()
        for (i in 181..420) game.frame(i * frame)
        assertEquals(100.0, man.hp, .0)
        assertEquals(0, man.stock("medkit"))
        assertFalse(game.showHeal)
    }
}
