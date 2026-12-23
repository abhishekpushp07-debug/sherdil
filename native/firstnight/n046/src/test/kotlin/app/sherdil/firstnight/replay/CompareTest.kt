package app.sherdil.firstnight.replay

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.Mission
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.STAIR_FOOT
import app.sherdil.firstnight.Step
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.hostile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val YARD = Vec2(60.0, 112.0)

/**
 * The night without the door and the guards, and with one man in the attack. He goes to the yard and never comes near the
 * hut, so nobody burns it, and these tests do not depend on how hard the night is.
 */
private val EASY: Mission = chowki7().let { night ->
    night.copy(
        scenario = night.scenario.copy(foes = emptyList(), setups = emptyList()),
        steps = night.steps.map { step ->
            if (step !is Step.Defend) return@map step
            val scout = step.probes.single { probe -> probe.men.any { it.id == ChowkiId.SCOUT } }
            step.copy(probes = listOf(scout.copy(men = scout.men.filter { it.id == ChowkiId.SCOUT }, wait = YARD, goal = YARD, hide = YARD, advances = 0)))
        },
    )
}

class CompareTest {
    /** The tick of his first shot is kept too. */
    private class Run(val attempt: Attempt, val log: InputLog, val ends: List<StepEnd>, val shot: Long)

    /** He changes the world only through his input. */
    private suspend fun SequenceScope<Input>.go(night: Attempt, to: Vec2) {
        val soldier = night.world.soldier
        for (corner in findPath(gridOf(night.world), soldier.pos, to)?.points.orEmpty().drop(1) + to) {
            var left = 900
            while (distance(soldier.pos, corner) > 0.15 && left-- > 0) {
                val far = distance(soldier.pos, corner)
                val push = minOf(1.0, far * 5) / far
                yield(Input(mx = (corner.x - soldier.pos.x) * push, my = (corner.y - soldier.pos.y) * push))
            }
        }
    }

    private suspend fun SequenceScope<Input>.hold(button: Long, ticks: Int = 1) {
        yield(Input())
        repeat(ticks) { yield(Input(take = button)) }
        yield(Input())
    }

    private fun plan(night: Attempt) = sequence {
        val steps = EASY.steps
        go(night, (steps[0] as Step.Reach).at)
        for (device in listOf(303L, 304L)) {
            go(night, night.world.items.first { it.id == device }.pos)
            hold(device)
        }
        for (spot in (steps[1] as Step.Plant).spots) {
            go(night, spot.at)
            hold(spot.id, ticks = 4 * TICKS_PER_SECOND)
        }
        while (night.view().step is Step.Defend) {
            val man = night.world.foes.find { it.hostile }
            if (man == null || distance(man.pos, night.world.soldier.pos) < 15) yield(Input()) else go(night, man.pos)
        }
        go(night, assertNotNull(night.view().target))
        hold(ChowkiId.RADIO)
        for (corner in listOf(STAIR_FOOT, Vec2(85.5, 98.0), (steps[4] as Step.Mark).at)) go(night, corner)
        hold(ChowkiId.FIRE, ticks = 10 * TICKS_PER_SECOND)
    }

    /** The first seed on which he wins. */
    private val won: Run by lazy {
        assertNotNull((1L..10L).firstNotNullOfOrNull { seed ->
            val attempt = Attempt(EASY, NIGHT_RULES, seed)
            val log = InputLog(EASY.scenario.id, seed)
            val ends = mutableListOf<StepEnd>()
            val shots = mutableListOf<Long>()
            for (input in plan(attempt)) {
                if (attempt.world.status != Status.PLAYING) break
                log.record(attempt.world, input)
                attempt.step(input)
                attempt.world.stepEnd()?.let { ends += it }
                if (attempt.world.events.any { it is Event.Shot && it.who == attempt.world.soldier.id }) shots += log.end - 1
            }
            if (attempt.world.status == Status.WON) Run(attempt, log, ends, shots.first()) else null
        }, "He never wins")
    }

    @Test
    fun `Compare · a winning tape reports the end of each of the five steps, in order and always the same`() {
        assertEquals(EASY.steps.map { it.id }, won.ends.map { it.step })
        assertEquals(won.ends.map { it.tick }.sorted(), won.ends.map { it.tick })
        assertEquals(5, won.ends.map { it.fingerprint }.toSet().size)
        assertEquals(won.attempt.world.fingerprint(), won.ends.last().fingerprint)
        // Played for exactly that many ticks, the log leads to that very world.
        for (end in won.ends) assertEquals(end.fingerprint, EASY.replay(won.log.first(end.tick), NIGHT_RULES).fingerprint(), end.step)
        repeat(2) { assertEquals(won.ends, EASY.stepEnds(won.log, NIGHT_RULES)) }
    }

    /** The log with another input on this one tick. */
    private fun InputLog.with(tick: Long, change: (Input) -> Input): InputLog {
        fun at(tick: Long) = entries.lastOrNull { it.first <= tick }?.second ?: Input()
        val changes = entries.filter { it.first != tick && it.first != tick + 1 } + (tick to change(at(tick))) + (tick + 1 to at(tick + 1))
        return InputLog(scenario, seed, changes.filter { it.first < end }.sortedBy { it.first }, end, options, start)
    }

    private fun InputLog.first(ticks: Long) = InputLog(scenario, seed, entries.filter { it.first < ticks }, ticks, options, start)

    private fun soldierAfter(log: InputLog, ticks: Long) = EASY.replay(log.first(ticks), NIGHT_RULES).soldier.pos

    @Test
    fun `Compare · one changed push names the first tick and place that differ, with both values`() {
        assertNull(EASY.divergence(won.log, won.log, NIGHT_RULES))
        // On his way to the armoury, and much later in the fight.
        for (tick in listOf(40L, won.ends[1].tick + 5)) {
            val copy = won.log.with(tick) { it.copy(mx = -0.5, my = 0.5) }
            assertEquals(soldierAfter(won.log, tick), soldierAfter(copy, tick))
            val moved = Moved(tick + 1, 0, soldierAfter(won.log, tick + 1), soldierAfter(copy, tick + 1))
            assertNotEquals(moved.here, moved.there)
            assertEquals(Divergence(tick + 1, moved), EASY.divergence(won.log, copy, NIGHT_RULES))
        }
    }

    @Test
    fun `Compare · a change that moves nobody at once is found on its own tick, and the first step it changes later`() {
        val held = won.log.with(won.shot) { it.copy(holdFire = true) }
        val found = assertNotNull(EASY.divergence(won.log, held, NIGHT_RULES))
        assertEquals(won.shot + 1, found.tick)
        val moved = assertNotNull(found.moved)
        fun places(log: InputLog, ticks: Long) = EASY.replay(log.first(ticks), NIGHT_RULES).let { world ->
            (world.foes.map { it.id to it.pos } + (world.soldier.id to world.soldier.pos)).toMap()
        }
        assertTrue(moved.tick > found.tick, "$found")
        assertEquals(places(won.log, moved.tick - 1), places(held, moved.tick - 1), "Nobody stood elsewhere before")
        assertEquals(places(won.log, moved.tick)[moved.who] to places(held, moved.tick)[moved.who], moved.here to moved.there)
        assertNotEquals(moved.here, moved.there)
        // On the last tick nobody has time to move.
        val last = won.log.with(won.log.end - 1) { it.copy(reload = true) }
        assertEquals(Divergence(won.log.end, null), EASY.divergence(won.log, last, NIGHT_RULES))
    }

    @Test
    fun `Compare · a log that stops early parts where it stops, and another seed at the start`() {
        val short = won.log.first(100)
        assertEquals(101, EASY.divergence(won.log, short, NIGHT_RULES)?.tick)
        assertEquals(101, EASY.divergence(short, won.log, NIGHT_RULES)?.tick)
        val other = InputLog(won.log.scenario, won.log.seed + 1, end = 5)
        assertEquals(0, EASY.divergence(other, won.log.first(5), NIGHT_RULES)?.tick)
    }
}
