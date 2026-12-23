package app.sherdil.firstnight

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The message is cut by a call, a headset or another app. Each number is a tick after the pickup. */
class RadioInterruptedTest {
    private val whole = Phrase.entries.sumOf { it.ticks }

    private fun Played.listen(message: RadioMessage, ticks: Int) = (1..ticks).mapNotNull {
        step()
        message.step(attempt)
    }

    /** The radio is his and the first phrase has just begun. */
    private fun begun(): Pair<Played, RadioMessage> {
        val night = collecting()
        val message = RadioMessage(night.attempt)
        night.take(ChowkiId.RADIO)
        assertEquals(Phrase.POST, message.step(night.attempt))
        return night to message
    }

    @Test
    fun `Interrupted · on any tick it falls silent, and the phrase that was cut comes back once from its beginning`() {
        // Around the end of the first phrase, and on the first and last tick of the message.
        for (cut in listOf(0, 1, 50, 98, 99, 100, 101, whole - 1)) {
            val (night, message) = begun()
            val before = listOf(Phrase.POST) + night.listen(message, cut)
            val current = before.last()
            assertEquals(current, message.phrase)
            message.interrupt()
            assertNull(message.phrase)
            message.interrupt()
            assertEquals(emptyList(), night.listen(message, 200), "Cut at $cut")
            message.resume()
            message.resume()
            val after = night.listen(message, whole + 200)
            assertEquals(Phrase.entries.dropWhile { it != current }, after, "Cut at $cut")
            assertTrue(night.night.radioHeld)
        }
    }

    @Test
    fun `Interrupted · a phrase that comes back is said in full`() {
        val (night, message) = begun()
        night.listen(message, 60)
        message.interrupt()
        message.resume()
        assertEquals(listOf(Phrase.POST), night.listen(message, 1))
        assertEquals(emptyList(), night.listen(message, Phrase.POST.ticks - 1))
        assertEquals(listOf(Phrase.TRENCH), night.listen(message, 1))
    }

    @Test
    fun `Interrupted · a pause before the pickup or after the last word starts nothing by itself`() {
        val night = collecting()
        val message = RadioMessage(night.attempt)
        message.interrupt()
        night.take(ChowkiId.RADIO)
        assertEquals(emptyList(), night.listen(message, 10))
        message.resume()
        assertEquals(Phrase.entries.toList(), night.listen(message, whole + 1))
        message.interrupt()
        message.resume()
        assertEquals(emptyList(), night.listen(message, 200))
    }

    @Test
    fun `Interrupted · a saved message goes on where it was cut, and one heard to the end stays silent`() {
        val (night, message) = begun()
        assertEquals(0, message.heard)
        // The phone closes the game in the middle of the first phrase, then of the third.
        val second = RadioMessage(night.attempt, message.heard)
        assertEquals(listOf(Phrase.POST, Phrase.TRENCH, Phrase.SIGNAL), night.listen(second, Phrase.POST.ticks + Phrase.TRENCH.ticks + 5))
        val third = RadioMessage(night.attempt, second.heard)
        assertEquals(listOf(Phrase.SIGNAL, Phrase.INSIDE), night.listen(third, whole))
        assertEquals(emptyList(), night.listen(RadioMessage(night.attempt, third.heard), whole))
    }
}
