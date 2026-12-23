package app.sherdil.firstnight

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.times
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The state of seed 1999 after 1800 ticks of the walk below. It changes only when a rule or the map changes on purpose. */
private const val RECORDED = "43c056c90cfe06a3"

class SeedTest {
    /** A place to run to, and what to use there for how long. */
    private class Leg(val to: Vec2, val take: Long? = null, val ticks: Int = 1)

    /** The pack, the armoury with both devices, then both spots. The attack begins on the way. */
    private val walk = listOf(
        Leg(Vec2(78.7, 119.0)), Leg(Vec2(78.7, 113.8)), Leg(Vec2(75.5, 113.8), take = 300), Leg(Vec2(77.5, 105.0)), Leg(Vec2(77.5, 102.0)),
        Leg(Vec2(59.5, 101.5)), Leg(Vec2(59.5, 91.0)), Leg(Vec2(54.3, 91.0)), Leg(Vec2(54.3, 97.5), take = 303), Leg(Vec2(55.5, 97.5), take = 304),
        Leg(Vec2(54.3, 96.0)), Leg(Vec2(54.3, 91.0)), Leg(Vec2(59.5, 91.0)), Leg(Vec2(59.5, 101.5)), Leg(Vec2(78.7, 102.0)),
        Leg(Vec2(78.7, 117.5), take = ChowkiId.SOUTH_SPOT, ticks = 62), Leg(Vec2(89.2, 117.5)), Leg(Vec2(89.2, 113.0)),
        Leg(Vec2(97.0, 107.0), take = ChowkiId.EAST_SPOT, ticks = 62), Leg(Vec2(89.2, 113.5)),
    )

    /** Plays the walk and records every input. It loses once on purpose when asked to, and goes on from the retry. */
    private fun record(seed: Long, loseAt: Long? = null): Pair<Attempt, InputLog> {
        val attempt = Attempt(chowki7(), Rules.BASE, seed)
        var log = InputLog("chowki7", seed)
        val legs = mutableMapOf(0L to (0 to 0))
        var leg = 0
        var used = 0
        while (attempt.world.tick < 1800) {
            if (attempt.world.tick == loseAt && attempt.run == 0) {
                attempt.world.soldier.hp = 0.0
                attempt.step(Input())
                assertEquals(Status.LOST, attempt.world.status)
                attempt.retry()
                val tick = attempt.world.tick
                log = InputLog(log.scenario, seed, log.entries.filter { it.first < tick }, tick)
                legs.getValue(tick).let { leg = it.first; used = it.second }
            }
            val goal = walk.getOrNull(leg)
            val way = goal?.let { it.to - attempt.world.soldier.pos }
            val input = when {
                goal == null || way == null -> Input()
                way.length > 0.15 && used == 0 -> (way * (1 / way.length)).let { Input(mx = it.x, my = it.y) }
                used < goal.ticks -> Input(take = goal.take).also { used++ }
                else -> Input().also { leg++; used = 0 }
            }
            log.record(attempt.world, input)
            attempt.step(input)
            legs[attempt.world.tick] = leg to used
        }
        return attempt to log
    }

    @Test
    fun `Chowki7 · seed 1999 repeats`() {
        val (attempt, log) = record(1999)
        val night = Night.of(attempt.world)
        assertEquals("chowki7_defend", night.step?.id)
        assertTrue(night.ready, "Both devices stand")
        val played = attempt.world.fingerprint()
        assertEquals(played, chowki7().replay(log, Rules.BASE).fingerprint())
        assertEquals(RECORDED, played)

        val late = InputLog(log.scenario, log.seed, log.entries + (1799L to Input(mx = 0.5)), log.end)
        assertNotEquals(played, chowki7().replay(late, Rules.BASE).fingerprint())
        assertNotEquals(played, record(2000).first.world.fingerprint())
    }

    @Test
    fun `Chowki7 · a night with a retry ends like the same night without one`() {
        val (attempt, log) = record(1999, loseAt = 1700)
        assertEquals(1, attempt.run)
        assertEquals(RECORDED, attempt.world.fingerprint())
        assertEquals(RECORDED, chowki7().replay(log, Rules.BASE).fingerprint(), "The log is one straight line")
    }

    @Test
    fun `Chowki7 · a log of another map is refused`() {
        assertFailsWith<IllegalArgumentException> { chowki7().replay(InputLog("yard", 1), Rules.BASE) }
        val hard = Options(Difficulty.SHERDIL)
        assertEquals(hard, chowki7().replay(InputLog("chowki7", 1, end = 3, options = hard), Rules.BASE).options)
    }
}
