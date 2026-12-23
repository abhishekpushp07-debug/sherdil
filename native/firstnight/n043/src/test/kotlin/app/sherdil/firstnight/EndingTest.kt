package app.sherdil.firstnight

import app.sherdil.rules.Status
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class EndingTest {
    private val reply = Phrase.entries - MESSAGE.toSet()
    private val replyTicks = reply.sumOf { it.ticks }

    /** The host of one ending. It writes down what starts on which tick after the win, by the clock of the ending. */
    private class Host(val night: Played, saved: Int?) {
        init {
            with(night.attempt.sitting.notes) { if (saved == null) remove("n043.heard") else put("n043.heard", saved) }
        }

        val message = RadioMessage(night.attempt)
        val ending = Ending(message)
        val ignitions = mutableListOf<Int>()
        val phrases = mutableListOf<Pair<Int, Phrase>>()
        var tick = -1

        fun step() {
            message.step()
            val cues = ending.step()
            tick = ending.ticks.toInt() - 1
            if (cues.ignition) ignitions += tick
            cues.phrase?.let { phrases += tick to it }
        }

        /** The tick on which the result comes. */
        fun toTheResult(): Int {
            repeat(5000) { if (ending.result == null) step() }
            assertNotNull(ending.result)
            return tick
        }
    }

    /** He is on the roof with the radio, one tick before the win. Each host has heard this many phrases. */
    private fun almost(vararg heard: Int): List<Host> {
        val night = collecting()
        night.take(ChowkiId.RADIO)
        night.toTheFire()
        // Each plays on by himself from here. A copied night starts its holds again, so each holds alone. The host steps while he still plays, too.
        return heard.map { Host(night.twin().apply { hold(ChowkiId.FIRE, 89) }, it) }.onEach { it.step() }
    }

    private fun List<Host>.win() = also {
        for (host in this) {
            assertNull(host.ending.fire)
            host.night.hold(ChowkiId.FIRE, 1)
            assertEquals(Status.WON, host.night.world.status)
        }
    }

    private fun starts(phrases: List<Phrase>) = phrases.indices.map { index -> IGNITION_TICKS + phrases.take(index).sumOf { it.ticks } to phrases[index] }

    @Test
    fun `Ending · the fire is lit on the winning tick, Guru answers, and then the result comes once`() {
        val host = almost(3).win().single()
        assertEquals(IGNITION_TICKS + replyTicks + LAST_LOOK_TICKS, host.toTheResult())
        assertEquals(listOf(0), host.ignitions)
        assertEquals(starts(reply), host.phrases)
        assertEquals(host.night.attempt.result(), host.ending.result)
        repeat(500) { host.step() }
        assertEquals(listOf(0), host.ignitions)
        assertEquals(reply, host.phrases.map { it.second })
        assertNull(host.message.phrase)
        assertEquals(host.night.attempt.result(), host.ending.result)
    }

    @Test
    fun `Ending · it first tells what he has not heard, and is longer by exactly that`() {
        val hosts = almost(3, 2, 1, 0).win()
        for (host in hosts) host.phrases.clear()
        val usual = hosts[0].toTheResult()
        for ((missing, host) in hosts.withIndex()) {
            val unheard = MESSAGE.takeLast(missing)
            assertEquals(usual + unheard.sumOf { it.ticks }, host.toTheResult())
            assertEquals(starts(unheard + reply), host.phrases)
            assertEquals(listOf(0), host.ignitions)
        }
    }

    @Test
    fun `Ending · a man who lights the fire while Sargana still speaks hears that phrase again in full`() {
        val night = collecting()
        night.take(ChowkiId.RADIO)
        night.toTheFire()
        // As if the scout had fallen beside the stair: the message begins only with the hold.
        val host = Host(night, 0)
        repeat(90) {
            host.step()
            night.hold(ChowkiId.FIRE, 1)
        }
        assertEquals(Phrase.MEN, host.message.phrase)
        host.phrases.clear()
        host.step()
        assertNull(host.message.phrase, "The fire has a moment for itself")
        host.toTheResult()
        assertEquals(starts(listOf(Phrase.MEN, Phrase.INSIDE) + reply), host.phrases)
    }

    @Test
    fun `Ending · a call stops everything, and after it the ending goes on where it was`() {
        val length = IGNITION_TICKS + Phrase.INSIDE.ticks + replyTicks + LAST_LOOK_TICKS
        // Before the fire, alone with it, in the middle of the last words, and in the last look.
        for (steps in listOf(0, 1, IGNITION_TICKS + 50, length - 5)) {
            val host = almost(2).win().single()
            host.phrases.clear()
            repeat(steps) { host.step() }
            val current = host.message.phrase.takeIf { steps > 0 }
            val said = host.phrases.toList()
            host.message.interrupt()
            repeat(1000) {
                host.step()
                assertNull(host.ending.fire)
                assertNull(host.message.phrase)
                assertEquals(steps.toLong(), host.ending.ticks)
            }
            assertNull(host.ending.result)
            assertEquals(said, host.phrases)
            host.message.resume()
            host.step()
            assertEquals(listOf(0), host.ignitions, "After $steps ticks")
            assertEquals(current, host.message.phrase)
            // The phrase that was cut is said again in full.
            assertEquals(length + if (current == null) 0 else 50, host.toTheResult())
            assertEquals(listOfNotNull(current) + (listOf(Phrase.INSIDE) + reply).drop(said.size), host.phrases.drop(said.size).map { it.second })
        }
    }

    @Test
    fun `Ending · a skip during a call gives the result at once`() {
        val host = almost(2).win().single()
        repeat(IGNITION_TICKS + 50) { host.step() }
        host.message.interrupt()
        host.ending.skip()
        assertEquals(host.night.attempt.result(), host.ending.result)
    }

    @Test
    fun `Ending · the fire burns from the ignition to the result and is lower under every voice`() {
        val host = almost(2).win().single()
        host.step()
        repeat(IGNITION_TICKS + Phrase.INSIDE.ticks + replyTicks + LAST_LOOK_TICKS) {
            val fire = assertNotNull(host.ending.fire)
            assertEquals(if (host.message.phrase == null) 1.0 else 0.4, fire)
            host.step()
        }
        assertNotNull(host.ending.result)
        assertNull(host.ending.fire)
    }

    @Test
    fun `Ending · a skip on any tick, once or twice, gives the same result and starts nothing more`() {
        val length = IGNITION_TICKS + Phrase.INSIDE.ticks + replyTicks + LAST_LOOK_TICKS
        // One host for each tick, one that skips before its first and one after the last.
        val hosts = almost(*IntArray(length + 2) { 2 }).win()
        val expected = checkNotNull(hosts[0].night.attempt.result())
        for ((steps, host) in hosts.withIndex()) {
            repeat(steps) { host.step() }
            val ticks = host.ending.ticks
            val cues = host.ignitions.size to host.phrases.size
            repeat(2) {
                host.ending.skip()
                assertEquals(expected, host.ending.result, "Skipped after $steps ticks")
                assertNull(host.message.phrase)
                assertNull(host.ending.fire)
                host.step()
            }
            assertEquals(cues, host.ignitions.size to host.phrases.size)
            assertEquals(ticks, host.ending.ticks, "The camera goes back or jumps")
        }
    }

    @Test
    fun `Ending · the clock of the camera counts every tick once`() {
        val host = almost(3).win().single()
        for (tick in 0L until 100) {
            assertEquals(tick, host.ending.ticks)
            host.step()
        }
    }

    @Test
    fun `Ending · a loss has none, a skip there does nothing, and the retry still has its own`() {
        val night = collecting()
        night.take(ChowkiId.RADIO)
        val host = Host(night, 3)
        night.man.hp = 0.0
        night.step()
        assertEquals(Status.LOST, night.world.status)
        repeat(300) {
            host.ending.skip()
            host.step()
        }
        assertNull(host.ending.result)
        assertNull(host.ending.fire)
        assertEquals(0, host.ending.ticks)

        night.attempt.retry()
        host.ending.skip()
        night.toTheFire()
        night.hold(ChowkiId.FIRE, 90)
        assertEquals(IGNITION_TICKS + replyTicks + LAST_LOOK_TICKS, host.toTheResult())
        assertEquals(listOf(0), host.ignitions)
        assertEquals(1, host.ending.result?.retries)
    }

    @Test
    fun `Ending · closed before all is heard, it lights the fire again and goes on with the first unheard phrase`() {
        val all = listOf(Phrase.INSIDE) + reply
        val ends = IGNITION_TICKS + Phrase.INSIDE.ticks + replyTicks
        for (steps in listOf(0, 1, IGNITION_TICKS + 5, IGNITION_TICKS + Phrase.INSIDE.ticks, IGNITION_TICKS + Phrase.INSIDE.ticks + 1, ends)) {
            val closed = almost(2).win().single()
            repeat(steps) { closed.step() }
            val heard = closed.message.heard
            val opened = Host(closed.night, heard)
            assertNull(opened.ending.result, "Closed after $steps ticks")
            opened.toTheResult()
            assertEquals(listOf(0), opened.ignitions)
            assertEquals(starts(all.drop(heard - 2)), opened.phrases)
        }
    }

    @Test
    fun `Ending · a game that opens on a finished or skipped night shows the result at once, and so does one without a saved number`() {
        val (finished, skipped) = almost(3, 0).win()
        finished.toTheResult()
        skipped.ending.skip()
        for (saved in listOf(finished.message.heard, skipped.message.heard, null)) {
            val opened = Host(finished.night, saved)
            assertEquals(finished.night.attempt.result(), opened.ending.result)
            repeat(300) { opened.step() }
            assertEquals(emptyList(), opened.ignitions)
            assertEquals(emptyList(), opened.phrases)
            assertNull(opened.ending.fire)
        }
    }

    @Test
    fun `Ending · a saved number that cannot be right still leads to the result`() {
        val night = almost(3).win().single().night
        assertEquals(night.attempt.result(), Host(night, 99).ending.result)
        val low = Host(night, -7)
        low.toTheResult()
        assertEquals(Phrase.entries.toList(), low.phrases.map { it.second })
    }
}
