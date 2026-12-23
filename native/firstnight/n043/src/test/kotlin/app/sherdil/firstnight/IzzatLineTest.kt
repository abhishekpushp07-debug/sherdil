package app.sherdil.firstnight

import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IzzatLineTest {
    private companion object {
        val onTheRoof by lazy {
            collecting().also {
                it.take(ChowkiId.RADIO)
                it.toTheFire()
            }
        }
    }

    private fun night(slot: SaveSlot = SaveSlot.CAMPAIGN) =
        onTheRoof.run { Attempt(night.mission, Rules.BASE, world.copy(), attempt.sitting.copy(), slot = slot) }

    private fun won(slot: SaveSlot = SaveSlot.CAMPAIGN) = night(slot).also {
        repeat(90) { _ -> it.step(Input(take = ChowkiId.FIRE, holdFire = true)) }
        assertEquals(Status.WON, it.world.status)
    }

    @Test
    fun `Izzat line · after a later win the screen says why nothing was added`() {
        val line = Line("Izzat sirf pehli jeet par milti hai.", "इज़्ज़त सिर्फ़ पहली जीत पर मिलती है।", "Honour counts for the first win only.")
        assertEquals(line, won().izzatLine(counted = false, later = true))
        // Two lines of 32 letters, broken between words.
        for (text in listOf(line.hinglish, line.hindi, line.english)) {
            val first = text.take(33).substringBeforeLast(' ')
            assertEquals(true, text.length - first.length - 1 <= 32, text)
        }
    }

    @Test
    fun `Izzat line · after the first win there is none, also when he has won again since`() {
        for (later in listOf(false, true)) assertNull(won().izzatLine(counted = true, later))
    }

    @Test
    fun `Izzat line · for a night that the profile does not know there is none`() = assertNull(won().izzatLine(counted = false, later = false))

    @Test
    fun `Izzat line · after a loss and while he plays there is none`() {
        val night = night()
        assertNull(night.izzatLine(counted = false, later = true))
        night.world.soldier.hp = 0.0
        night.step(Input())
        assertEquals(Status.LOST, night.world.status)
        assertNull(night.izzatLine(counted = false, later = true))
    }

    @Test
    fun `Izzat line · in practice there is none`() = assertNull(won(SaveSlot.PRACTICE).izzatLine(counted = false, later = true))
}
