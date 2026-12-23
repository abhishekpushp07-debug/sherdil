package app.sherdil.firstnight

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Options
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What happens to a careless host in one tick. Rates are chances. */
private data class Habits(val misses: Double, val repeats: Double, val interrupts: Double, val resumes: Double, val skips: Double, val dies: Double)

private val HABITS = listOf(
    Habits(misses = 0.0, repeats = 0.0, interrupts = 0.0, resumes = 0.0, skips = 0.0, dies = 0.0),
    Habits(misses = 0.0, repeats = 1.0, interrupts = 0.0, resumes = 0.0, skips = 0.0, dies = 0.0),
    Habits(misses = 0.33, repeats = 0.0, interrupts = 0.01, resumes = 0.05, skips = 0.0, dies = 0.0),
    Habits(misses = 0.0, repeats = 0.5, interrupts = 0.02, resumes = 0.02, skips = 0.0, dies = 0.005),
    Habits(misses = 0.9, repeats = 0.0, interrupts = 0.005, resumes = 0.1, skips = 0.002, dies = 0.0),
    Habits(misses = 0.2, repeats = 0.3, interrupts = 0.02, resumes = 0.0, skips = 0.002, dies = 0.002),
)

/**
 * One host with its own habits beside a night that somebody plays. It checks every answer against its own book, which knows only
 * the order and the length of the phrases. Time is the tick of the world, and goes on with each step of the ending.
 */
private class CarelessHost(private val attempt: Attempt, private val habits: Habits, private val seed: Long) {
    private val chance = Random(seed)
    private var message = RadioMessage(attempt)
    private var ending = Ending(message)
    private var interrupted = false
    private var skipped = false

    /** The game was closed after the last word and opened again. */
    private var reopened = false
    private var run = 0

    // The book: what he has heard to the end, and what is being said since when.
    private var heard = 0
    private var says: Phrase? = null
    private var since = 0L
    private var afterWin = 0L
    private var ignitions = 0
    private var expected: NightResult? = null
    val counts = sortedMapOf<String, Int>()

    private val won get() = attempt.world.status == Status.WON
    private val over get() = skipped || reopened || expected != null
    private val where get() = "Seed $seed, tick ${attempt.world.tick} + $afterWin, ${attempt.world.status}"
    private fun happens(rate: Double) = chance.nextDouble() < rate
    private fun count(what: String) = counts.merge(what, 1, Int::plus)

    /** Between two ticks. The first call of the ending is the one that he never misses. */
    fun tick() {
        disturb()
        if (won) stepEnding()
        else if (!happens(habits.misses)) {
            stepMessage()
            if (happens(habits.repeats)) stepMessage()
        }
        // Whoever has not won gets nothing from the ending, however often he asks.
        if (!won) {
            if (happens(0.1)) assertEquals(Cues(), ending.step(), where)
            if (happens(0.1)) ending.skip()
            assertNull(ending.result, where)
            assertNull(ending.fire, where)
        } else assertNull(message.step(), "$where: the message still talks after the win")
        check()
    }

    private fun disturb() {
        if (happens(habits.interrupts)) {
            if (says != null) count("cut")
            repeat(chance.nextInt(1, 3)) { message.interrupt() }
            interrupted = true
            says = null
        }
        if (interrupted && happens(habits.resumes)) resume()
        if (won && happens(habits.skips)) skip()
        if (happens(habits.dies)) {
            // The phone closes the game. Only the attempt is left.
            message = RadioMessage(attempt)
            ending = Ending(message)
            interrupted = false
            says = null
            if (won && !over) count("closed in the ending") else count("closed")
            reopened = won && heard == Phrase.entries.size
            // The fire is lit again, and the ending goes on with the first unheard phrase.
            if (!over) {
                afterWin = 0
                ignitions = 0
            }
        }
    }

    fun resume() {
        repeat(chance.nextInt(1, 3)) { message.resume() }
        interrupted = false
    }

    private fun skip() {
        repeat(chance.nextInt(1, 3)) { ending.skip() }
        if (!over) count(if (interrupted) "skipped while interrupted" else "skipped")
        skipped = true
        says = null
        heard = Phrase.entries.size
    }

    private fun stepMessage() {
        val held = Night.of(attempt.world).radioHeld && attempt.world.status == Status.PLAYING
        hear(message.step(), attempt.world.tick, until = if (held) MESSAGE.size else 0)
    }

    private fun stepEnding() {
        if (over) {
            assertEquals(Cues(), ending.step(), "$where: something starts after the end")
            return
        }
        val cues = ending.step()
        if (interrupted) {
            assertEquals(Cues(), cues, "$where: something starts during a call")
            assertEquals(afterWin, ending.ticks, where)
            return
        }
        assertEquals(afterWin == 0L, cues.ignition, "$where: the fire")
        if (cues.ignition) ignitions++
        hear(cues.phrase, attempt.world.tick + afterWin, until = if (afterWin < IGNITION_TICKS) 0 else Phrase.entries.size)
        if (heard == Phrase.entries.size && ending.result != null) expected = attempt.result()
        afterWin++
        assertEquals(afterWin, ending.ticks, where)
    }

    /** The book after one call, and whether the call said the same. */
    private fun hear(starts: Phrase?, now: Long, until: Int) {
        if (run != attempt.run) says = null
        run = attempt.run
        says?.let {
            if (now - since >= it.ticks) {
                heard++
                says = null
            }
        }
        val due = if (interrupted || heard >= until) null else Phrase.entries[heard]
        assertEquals(due.takeIf { says == null }, starts, "$where: after $heard phrases")
        if (due == null) says = null
        else if (starts != null) {
            says = starts
            since = now
        }
    }

    private fun check() {
        assertEquals(says, message.phrase, where)
        assertEquals(heard, message.heard, where)
        assertTrue(says == null || attempt.world.fragment() == null, "$where: two voices at once")
        if (won) assertEquals(attempt.result().takeIf { over }, ending.result, where)
        assertEquals(if (!won || over || interrupted || afterWin == 0L) null else if (says != null) 0.4 else 1.0, ending.fire, where)
    }

    /** Nobody disturbs him any more, so the result has to come. */
    fun finish() {
        if (!over) {
            resume()
            val longest = IGNITION_TICKS + Phrase.entries.sumOf { it.ticks } + LAST_LOOK_TICKS + 1
            repeat(longest) { if (!over) stepEnding().also { check() } }
        }
        assertTrue(over, "$where: the result never comes")
        assertEquals(attempt.result(), assertNotNull(ending.result), where)
        assertNull(message.phrase, where)
        assertEquals(Phrase.entries.size, heard, "$where: a phrase is lost")
        if (!skipped && !reopened) assertEquals(1, ignitions, where)
        repeat(100) { tick() }
        assertTrue(ignitions <= 1, where)
    }
}

/** The radio message and the ending under hosts who miss calls, repeat them, are interrupted, skip and are closed. */
class HostTest {
    private val counts = sortedMapOf<String, Int>()

    /** Everyone goes on by himself from the moment before he takes the radio. */
    private fun play(night: Played, seed: Long) {
        val chance = Random(seed)
        val host = CarelessHost(night.attempt, HABITS[(seed % HABITS.size).toInt()], seed)
        fun call() {
            val look = chance.nextInt(20) == 0
            val before = if (look) night.world.fingerprint() else null
            host.tick()
            if (look) assertEquals(before, night.world.fingerprint(), "A host changes the night")
        }
        fun ticks(count: Int, take: Long? = null) = repeat(count) {
            if (night.world.status == Status.PLAYING) {
                night.hold(take, 1)
                call()
            }
        }
        fun fall() {
            night.man.hp = 0.0
            ticks(1)
            assertEquals(Status.LOST, night.world.status)
            repeat(chance.nextInt(3)) { call() }
            night.attempt.retry()
        }
        // He falls on the tick in which he lets go of the radio.
        ticks(1, ChowkiId.RADIO)
        fall()
        ticks(1)
        ticks(1, ChowkiId.RADIO)
        ticks(1)
        assertTrue(night.night.radioHeld)
        // On the hardest level he would begin before the radio again.
        if (night.world.options.difficulty != Difficulty.SHERDIL) repeat(2) {
            ticks(chance.nextInt(1, 200))
            fall()
        }
        night.stand(STAIR_FOOT)
        night.walk(LANDING, night.night.defend.hut.stair.run { Vec2(x - 1.0, y + h / 2) }, night.night.mark.at)
        ticks(chance.nextInt(200))
        ticks(90, ChowkiId.FIRE)
        assertEquals(Status.WON, night.world.status)
        repeat(chance.nextInt(800)) { call() }
        host.finish()
        host.counts.forEach { (what, number) -> counts.merge(what, number, Int::plus) }
    }

    @Test
    fun `Host · whatever a careless host does, he hears each phrase once, sees one fire and gets one result`() {
        var seed = 1L
        for (difficulty in Difficulty.entries) for (slot in SaveSlot.entries) {
            val start = Played(options = Options(difficulty), slot = slot).collecting()
            repeat(48) { play(start.twin(), seed++) }
        }
        for (what in listOf("cut", "closed", "closed in the ending", "skipped", "skipped while interrupted"))
            assertTrue((counts[what] ?: 0) >= 30, "$what: ${counts[what]}")
    }
}
