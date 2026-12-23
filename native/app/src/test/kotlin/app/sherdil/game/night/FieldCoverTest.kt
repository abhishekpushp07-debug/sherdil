package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class FieldCoverTest {
    private val tick = 33_333_334L

    private fun atSandbags(): NightSession {
        val post = chowki7().withArmouryDoor()
        val lane = post.scenario.copy(
            soldier = Vec2(84.0, 116.3),
            foes = listOf(ScenarioFoe(101L, FoeKind.PEHREDAR, Vec2(84.0, 104.0))),
        )
        val rules = NIGHT_RULES.withArmouryDoor().withSignalStair()
        return NightSession(Attempt(post.copy(scenario = lane), rules, 7L)).apply { frame(0L) }
    }

    @Test fun aDestroyedSandbagCannotKeepOfferingAPeekUnderTheHeldFinger() {
        val game = atSandbags()
        val world = game.world
        val man = world.soldier
        assertEquals(CoverCue.READY, game.coverCue(false))
        game.cover(true)
        game.frame(tick)
        assertEquals(201L, man.shelter?.cover)
        assertEquals(CoverCue.HOLDING, game.coverCue(true))
        assertEquals("In cover", world.stanceIcon.title)
        world.removeCover(201L)
        game.frame(2 * tick)
        assertTrue(Event.LeftCover in world.events)
        assertTrue(world.controls.aad)
        assertFalse(game.canCover)
        assertNotEquals("In cover", world.stanceIcon.title)
        assertNull(game.coverCue(true))
    }

    @Test fun diagonalMissesStayOutsideTheCircleAndACoverSlideCannotToggleFire() {
        for (side in listOf(-1f, 1f)) {
            assertTrue(hitCover(36f * side, -40f, 56f))
            assertFalse(hitCover(48f * side, -48f, 56f))
        }
        assertFalse(Control.COVER.releasesOn(Control.FIRE))
        assertFalse(Control.FIRE.releasesOn(Control.COVER))
    }

    @Test fun anObliqueHoldCanWalkButNeverFiresOrPromisesProtectionDuringTheDuck() {
        val game = atSandbags()
        val man = game.world.soldier
        val start = man.pos
        val rounds = requireNotNull(man.gun).rounds
        assertTrue(game.autoFire)
        game.cover(true)
        game.move(.85, .3, 0.0)
        for (i in 1..16) {
            game.frame(i * tick)
            assertEquals(Guard.DUCKED, man.guard)
            assertFalse(game.world.controls.blind)
        }
        assertTrue(man.pos.x > start.x)
        assertEquals(0, game.playerShots)
        assertEquals(rounds, man.gun?.rounds)
        game.move(0.0, 0.0, 0.0)
        game.cover(false)
        for (i in 1..PEEK_TICKS) game.frame((16 + i) * tick)
        assertEquals("Peeking", game.world.stanceIcon.title)
        game.cover(true)
        game.frame((17 + PEEK_TICKS) * tick)
        assertEquals(Guard.PEEKING, man.guard)
        assertEquals(CoverCue.READY, game.coverCue(true))
    }

    @Test fun anOpenSoldierCanBeProneOrRollingAsWellAsStandingAndCrouched() {
        val world = NightSession().world
        val man = world.soldier
        assertEquals("Standing", world.stanceIcon.title)
        man.stance = Stance.CROUCH
        assertEquals("Crouched", world.stanceIcon.title)
        man.stance = Stance.PRONE
        assertEquals("Prone", world.stanceIcon.title)
        man.action = Action.Roll(0.0, 4)
        assertEquals("Rolling", world.stanceIcon.title)
    }

    @Test fun anUpwardSlideFiresFromCoverWhileTheOtherThumbWalksAndReturningStopsIt() {
        val game = atSandbags()
        val world = game.world
        val rounds = requireNotNull(world.soldier.gun).rounds
        game.cover(true)
        game.move(.5, 0.0, 0.0)
        game.frame(tick)
        game.slideCover(0f, -59f)
        game.frame(2 * tick)
        assertFalse(world.controls.blind)
        game.slideCover(100f, -70f)
        game.frame(3 * tick)
        assertFalse(world.controls.blind)
        assertEquals(0, game.playerShots)
        game.slideCover(8f, -60f)
        for (i in 4..9) {
            game.frame(i * tick)
            assertTrue(world.controls.aad && world.controls.blind && world.controls.mx > 0.0)
            assertEquals(Guard.DUCKED, world.soldier.guard)
        }
        val shots = game.playerShots
        assertTrue(shots > 0)
        assertEquals(rounds - shots, world.soldier.gun?.rounds)
        game.slideCover(0f, 0f)
        for (i in 10..22) {
            game.frame(i * tick)
            assertFalse(world.controls.blind)
            assertTrue(world.controls.aad)
        }
        assertEquals(shots, game.playerShots)
        game.cover(false)
        game.frame(23 * tick)
        assertFalse(world.controls.aad || world.controls.blind)
        assertTrue(world.controls.mx > 0.0)
    }

    @Test fun returningToCoverCancelsAShotThatWasAboutToSettle() {
        val game = atSandbags()
        val man = game.world.soldier
        game.cover(true)
        game.frame(tick)
        game.cover(false)
        var i = 1
        while (i < 26 && man.aim.settle != 1) game.frame(++i * tick)
        assertEquals(Guard.PEEKING, man.guard)
        assertEquals(1, man.aim.settle)
        assertEquals(0, game.playerShots)
        game.cover(true)
        repeat(DUCK_TICKS) { game.frame(++i * tick) }
        assertEquals(Guard.DUCKED, man.guard)
        assertEquals(0, game.playerShots)
        assertTrue(game.autoFire)
    }

    @Test fun holdFireAndCancellationPreventAQueuedBlindShot() {
        val game = atSandbags()
        game.toggleAutoFire()
        game.cover(true)
        game.frame(tick)
        game.slideCover(0f, -85f)
        for (i in 2..6) game.frame(i * tick)
        assertTrue(game.world.controls.holdFire)
        assertEquals(0, game.playerShots)
        game.toggleAutoFire()
        game.slideCover(0f, -85f)
        game.frame(7 * tick)
        assertFalse(game.world.controls.blind)
        assertEquals(0, game.playerShots)
        game.slideCover(0f, 0f)
        game.slideCover(0f, -85f)
        game.pause()
        game.frame(8 * tick)
        game.frame(9 * tick)
        assertFalse(game.world.controls.blind || game.world.controls.aad)
        game.cover(true)
        game.frame(10 * tick)
        assertFalse(game.world.controls.blind)
        assertEquals(0, game.playerShots)
    }
}
