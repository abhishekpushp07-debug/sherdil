package app.sherdil.firstnight.replay

import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.NightEvent
import app.sherdil.firstnight.hutHealth
import app.sherdil.firstnight.loss.LossCause
import app.sherdil.firstnight.loss.loss
import app.sherdil.rules.Cause
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.Hit
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.fingerprint
import app.sherdil.save.Played
import app.sherdil.save.RunLog
import app.sherdil.save.assertSameWorld
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Two defeats of the real night, one by the hut and one by his fall. */
class DefeatTest {
    private val night = FirstNight.mission
    private val fall by lazy { lost(plan = stands) }
    private val collapse by lazy { lost(plan = leaves) }

    private fun play(log: RunLog, rules: Rules = FirstNight.rules) = assertIs<Played.Done>(night.play(logs, log, rules = rules))

    @Test
    fun `Defeat · a burnt hut and a fall are played again to the same tick, cause and checkpoint`() {
        for (level in listOf(Difficulty.JAWAN, Difficulty.SHERDIL)) for ((plan, cause) in listOf(stands to LossCause.SoldierFell::class, leaves to LossCause.PostFell::class)) {
            val (attempt, taped) = lost(Options(level), plan)
            val log = taped.sent()
            val first = attempt.world
            assertEquals(Status.LOST, first.status)
            assertEquals(cause, assertNotNull(first.loss).primary::class)
            assertEquals(first.tick - 1, first.loss?.tick)
            if (cause == LossCause.PostFell::class) {
                assertEquals(0.0, Night.of(first).hutHealth)
                assertTrue(NightEvent.HutBurnt in first.events && first.soldier.hp > 0.0)
            } else assertEquals(first.soldier.id, first.events.filterIsInstance<Event.Kill>().single { it.target == first.soldier.id }.target)

            val played = play(log)
            assertNull(played.wrong)
            assertSameWorld(first, played.world)
            assertEquals(first.loss, played.world.loss)

            // The tape in the hands of a host: the same defeat, and the same place to try again from.
            val again = FirstNight.attempt(log.identity.seed, log.identity.options)
            log.touches.forEach(again::step)
            assertEquals(first.loss, again.world.loss)
            for (each in listOf(attempt, again)) each.retry()
            val from = if (level == Difficulty.SHERDIL) 0L else night.stepEnds(logs, log).last().tick
            assertEquals(listOf(from, from), listOf(attempt, again).map { it.world.tick })
            assertEquals(if (level == Difficulty.SHERDIL) "chowki7_reach" else "chowki7_defend", Night.of(attempt.world).step?.id)
            assertEquals(attempt.world.fingerprint(), again.world.fingerprint())
        }
    }

    /** What decides, and never a fingerprint: that one knows the order of the men. */
    private fun World.outcome() = listOf(status, tick, loss?.primary?.let { it::class }, soldier.hp > 0.0, Night.of(this).hutHealth <= 0.0, Night.of(this).step?.id)

    private fun reversed(before: Long, end: Long, rules: Rules = FirstNight.rules) = rules.with(Stage.INPUT) {
        if (it.tick == end - before) {
            check(it.foes.size > 1) { "One man has no order" }
            it.foes.reverse()
        }
    }

    /**
     * Only near the end. Men who act one after the other draw their luck one after the other, so a night that is played with
     * another order from its beginning is another night, and that is allowed.
     */
    @Test
    fun `Defeat · with the men stored the other way round near the end, the end stays what it was`() {
        for (log in listOf(fall.second, collapse.second, won.log)) for (before in listOf(1L, 10L, 60L)) {
            val told = play(log).world
            val other = play(log, reversed(before, log.end)).world
            assertEquals(told.outcome(), other.outcome(), "Reversed $before ticks before tick ${log.end}")
        }
    }

    /** He falls on the very tick on which the hut burns or the signal is lit. */
    @Test
    fun `Defeat · two ends on one tick have the same winner in both orders of the men`() {
        for (log in listOf(collapse.second, won.log)) {
            val both = FirstNight.rules.with(Stage.DAMAGE) { world ->
                if (world.tick == log.end - 1) for (man in world.foes.take(2)) applyHit(world, Hit(world.soldier.id, 1000.0, Cause.BLAST, man.pos, man.id))
            }
            val told = play(log, both).world
            assertNotEquals(play(log).world.outcome(), told.outcome(), "He did not fall")
            assertEquals(told.outcome(), play(log, reversed(1, log.end, both)).world.outcome())
        }
    }
}
