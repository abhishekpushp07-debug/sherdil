package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.Step
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class BrokenCoverTest {
    @Test fun theWestFenceStopsOfferingProtectionAndBlindFireOnTheTickTheFlareDies() {
        // Start beside the fence and shorten preparation. The mission itself drops the fence.
        val post = chowki7()
        val start = Vec2(6.4, 118.0)
        val mission = post.copy(
            scenario = post.scenario.copy(soldier = start),
            steps = post.steps.map {
                when (it) {
                    is Step.Reach -> it.copy(at = start)
                    is Step.Plant -> it.copy(seconds = 1)
                    else -> it
                }
            },
        )
        val game = NightSession(Attempt(mission, Rules.BASE, 7L))
        val world = game.world
        var time = 0L
        game.frame(time)
        fun tick(count: Int = 1) = repeat(count) {
            time += 33_333_334L
            assertEquals(1, game.frame(time))
        }
        game.cover(true)
        tick(1 + TICKS_PER_SECOND)
        assertTrue(game.view.step is Step.Defend)
        assertEquals(20 * TICKS_PER_SECOND, game.view.flareTicks)
        tick(game.view.flareTicks - 1)
        assertEquals(ChowkiId.WEST_FENCE, world.soldier.shelter?.cover)
        assertEquals(CoverCue.HOLDING, game.coverCue(true))
        assertEquals(StanceIcon.DUCKED, world.stanceIcon)
        assertEquals(1, game.view.flareTicks)
        tick()
        assertTrue(Event.CoverBroken(ChowkiId.WEST_FENCE) in world.events)
        assertFalse(world.cover.any { it.id == ChowkiId.WEST_FENCE })
        val before = world.fingerprint()
        assertNull(game.coverCue(true))
        assertFalse(game.canCover)
        assertEquals(StanceIcon.CROUCHED, world.stanceIcon)
        assertEquals("Crouched", world.stanceIcon.title)
        assertEquals(before, world.fingerprint())

        game.slideCover(0f, -90f)
        tick()
        assertFalse(world.controls.blind)
        assertTrue(world.controls.aad && world.controls.holdFire)
        assertEquals(0, game.playerShots)
    }

    @Test fun aWallInReachStaysAvailableButCannotInheritTheBrokenFencesSlide() {
        val post = chowki7()
        // Half a metre from the fence, seven tenths from the north wall.
        val mission = post.copy(scenario = post.scenario.copy(soldier = Vec2(6.4, 117.2)))
        val game = NightSession(Attempt(mission, Rules.BASE, 7L))
        val world = game.world
        val tick = 33_333_334L
        game.frame(0L)
        game.cover(true)
        game.frame(tick)
        assertEquals(ChowkiId.WEST_FENCE, world.soldier.shelter?.cover)
        game.slideCover(0f, -90f)
        world.removeCover(ChowkiId.WEST_FENCE)
        assertTrue(game.canCover)
        assertEquals(CoverCue.READY, game.coverCue(true))
        assertEquals(StanceIcon.CROUCHED, world.stanceIcon)
        for (i in 2..4) {
            game.frame(i * tick)
            assertFalse(world.controls.blind)
            assertTrue(world.controls.holdFire)
        }
        assertEquals(204L, world.soldier.shelter?.cover)
        assertEquals(CoverCue.HOLDING, game.coverCue(true))
        game.slideCover(0f, 0f)
        game.slideCover(0f, -90f)
        game.frame(5 * tick)
        assertTrue(world.controls.blind)

        game.cover(false)
        for (i in 1..PEEK_TICKS) game.frame((5 + i) * tick)
        assertEquals(StanceIcon.PEEKING, world.stanceIcon)
        world.removeCover(204L)
        assertEquals(StanceIcon.STANDING, world.stanceIcon)
        assertNull(game.coverCue(false))
    }
}
