package app.sherdil.firstnight

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What he has heard is kept with the attempt, so nobody has to carry a number around. */
class RadioNoteTest {
    private val Played.note get() = attempt.sitting.notes["n043.heard"]

    @Test
    fun `Note · it is there before the pickup, counts each phrase he has heard to the end, and survives a retry`() {
        val night = collecting()
        val message = RadioMessage(night.attempt)
        assertEquals(0, night.note, "A save on the very tick of the pickup needs it")
        night.take(ChowkiId.RADIO)
        for (tick in 0..Phrase.POST.ticks) {
            message.step()
            assertEquals(if (tick < Phrase.POST.ticks) 0 else 1, night.note)
            night.step()
        }
        night.man.hp = 0.0
        night.step()
        night.attempt.retry()
        assertEquals(1, night.note)
        night.step()
        assertEquals(Phrase.MEN, message.step())
    }

    @Test
    fun `Note · a night from the beginning tells everything again`() {
        val night = collecting()
        val message = RadioMessage(night.attempt)
        night.take(ChowkiId.RADIO)
        repeat(MESSAGE.sumOf { it.ticks } + 1) {
            message.step()
            night.step()
        }
        assertEquals(MESSAGE.size, night.note)
        val fresh = night.attempt.startOver()
        assertTrue(fresh.sitting.notes.isEmpty())
        assertEquals(0, RadioMessage(fresh).heard)
    }
}
