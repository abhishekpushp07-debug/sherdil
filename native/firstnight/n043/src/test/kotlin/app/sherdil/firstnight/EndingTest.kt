package app.sherdil.firstnight

import app.sherdil.rules.Status
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class EndingTest {
    private val reply = Phrase.entries - MESSAGE.toSet()
    private val replyTicks = reply.sumOf { it.ticks }

    /** The host of one ending. It writes down what starts on which tick after the win. */
    private class Host(val night: Played, saved: Int) {
        val message = RadioMessage(night.attempt, saved)
        val ending = Ending(message)
        val ignitions = mutableListOf<Int>()
        val phrases = mutableListOf<Pair<Int, Phrase>>()
        var tick = -1

        fun step() {
            message.step()
            val cues = ending.step()
            if (night.world.status == Status.WON) tick++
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
        night.hold(ChowkiId.FIRE, 89)
        // The host steps while he still plays, too.
        return heard.map { Host(night, it) }.onEach { it.step() }
    }

    private fun List<Host>.win() = also {
        for (host in this) assertNull(host.ending.fire)
        first().night.hold(ChowkiId.FIRE, 1)
        assertEquals(Status.WON, first().night.world.status)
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
    fun `Ending · a call that cut the last words, before the win or after it, holds the result back until he has heard them`() {
        val (before, after) = almost(2, 2)
        before.message.interrupt()
        listOf(before, after).win()
        repeat(IGNITION_TICKS + 50) { after.step() }
        assertEquals(Phrase.INSIDE, after.message.phrase)
        after.message.interrupt()
        for (host in listOf(before, after)) {
            repeat(1000) { host.step() }
            assertNull(host.ending.result)
            assertNull(host.message.phrase)
            host.phrases.clear()
            host.message.resume()
            host.toTheResult()
            assertEquals(listOf(Phrase.INSIDE) + reply, host.phrases.map { it.second })
            assertEquals(listOf(0), host.ignitions)
        }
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
    fun `Ending · a game that opens on a won night shows the result at once`() {
        val night = almost(3).win().single().night
        val opened = Host(night, 0)
        assertEquals(night.attempt.result(), opened.ending.result)
        repeat(300) { opened.step() }
        assertEquals(emptyList(), opened.ignitions)
        assertEquals(emptyList(), opened.phrases)
        assertNull(opened.ending.fire)
    }
}
