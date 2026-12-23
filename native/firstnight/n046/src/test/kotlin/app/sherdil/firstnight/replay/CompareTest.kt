package app.sherdil.firstnight.replay

import app.sherdil.firstnight.FirstNight
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.save.Played
import app.sherdil.save.RunLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CompareTest {
    private val night = FirstNight.mission

    private fun play(log: RunLog, afterTick: (World) -> Unit = {}) = assertIs<Played.Done>(night.play(logs, log, afterTick = afterTick))
    private fun RunLog.with(tick: Long, change: (Input) -> Input) = again { all -> all.mapIndexed { at, input -> if (at.toLong() == tick) change(input) else input } }
    private fun RunLog.first(ticks: Long) = again { it.take(ticks.toInt()) }
    private fun soldierAfter(log: RunLog, ticks: Long): Vec2 = play(log.first(ticks)).world.soldier.pos

    @Test
    fun `Compare · a winning tape reports the end of each of the five steps, in order and always the same`() {
        assertEquals(night.steps.map { it.id }, won.ends.map { it.step })
        assertEquals(won.ends.map { it.tick }.sorted(), won.ends.map { it.tick })
        assertEquals(5, won.ends.map { it.fingerprint }.toSet().size)
        assertEquals(won.world.fingerprint(), won.ends.last().fingerprint)
        // Played for exactly that many ticks, the tape leads to that very world.
        for (end in won.ends) assertEquals(end.fingerprint, play(won.log.first(end.tick)).world.fingerprint(), end.step)
        assertEquals(won.ends, night.stepEnds(logs, won.log))
        // The marks in the tape say the same, and playing it finds none of them wrong.
        assertEquals(won.ends.map { it.fingerprint }, won.log.marks.map { it.fingerprint })
        assertNull(play(won.log).wrong)
    }

    @Test
    fun `Compare · one changed push names the first tick and place that differ, with both values`() {
        assertNull(night.divergence(logs, won.log, won.log))
        // On his way to the yard, and much later in the fight.
        for (tick in listOf(40L, won.ends[1].tick + 5)) {
            val copy = won.log.with(tick) { it.copy(mx = -0.5, my = 0.5) }
            assertEquals(soldierAfter(won.log, tick), soldierAfter(copy, tick))
            val moved = Moved(tick + 1, 0, soldierAfter(won.log, tick + 1), soldierAfter(copy, tick + 1))
            assertNotEquals(moved.here, moved.there)
            assertEquals(Divergence(tick + 1, moved), night.divergence(logs, won.log, copy))
        }
    }

    @Test
    fun `Compare · a change that moves nobody at once is found on its own tick, and the first step it changes later`() {
        val shots = mutableListOf<Long>()
        play(won.log) { world -> if (world.events.any { it is Event.Shot && it.who == world.soldier.id }) shots += world.tick }
        val held = won.log.with(shots.first() - 1) { it.copy(holdFire = true) }
        val found = assertNotNull(night.divergence(logs, won.log, held))
        assertEquals(shots.first(), found.tick)
        val moved = assertNotNull(found.moved)
        fun places(log: RunLog, ticks: Long) = play(log.first(ticks)).world.let { world ->
            (world.foes.map { it.id to it.pos } + (world.soldier.id to world.soldier.pos)).toMap()
        }
        assertTrue(moved.tick > found.tick, "$found")
        assertEquals(places(won.log, moved.tick - 1), places(held, moved.tick - 1), "Nobody stood elsewhere before")
        assertEquals(places(won.log, moved.tick)[moved.who] to places(held, moved.tick)[moved.who], moved.here to moved.there)
        assertNotEquals(moved.here, moved.there)
        // On the last tick nobody has time to move.
        val short = won.log.first(100)
        val last = short.with(99) { it.copy(reload = true) }
        assertEquals(Divergence(100, null), night.divergence(logs, short, last))
    }

    @Test
    fun `Compare · a log that stops early parts where it stops, and another seed at the start`() {
        val short = won.log.first(100)
        val found = assertNotNull(night.divergence(logs, won.log, short))
        assertEquals(101, found.tick)
        // The run that has ended stays where it was, so the first to differ is somebody who walks on.
        val stays = play(short).world
        val moved = assertNotNull(found.moved)
        assertEquals((stays.foes + stays.soldier).first { it.id == moved.who }.pos, moved.there)
        assertEquals(101, night.divergence(logs, short, won.log)?.tick)
        val other = won.log.again(seed = won.log.identity.seed + 1) { it.take(5) }
        assertEquals(0, night.divergence(logs, other, won.log.first(5))?.tick)
    }

    @Test
    fun `Compare · a man who is in one run only is the first that differs, and nobody stands on the other side`() {
        // The other run stops one tick before the first group comes, while everyone who is there stands still.
        val attack = won.ends[1].tick
        val moved = assertNotNull(night.divergence(logs, won.log.first(attack - 1), won.log)?.moved)
        val newcomer = play(won.log.first(attack)).world.foes.first { it.id == moved.who }
        assertTrue(play(won.log.first(attack - 1)).world.foes.none { it.id == moved.who })
        assertEquals(Moved(attack, newcomer.id, null, newcomer.pos), moved)
    }
}
