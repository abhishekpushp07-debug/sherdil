package app.sherdil.firstnight

import app.sherdil.firstnight.loss.FatalHit
import app.sherdil.firstnight.loss.Loss
import app.sherdil.firstnight.loss.LossCause
import app.sherdil.firstnight.loss.LossReport
import app.sherdil.firstnight.loss.Post
import app.sherdil.firstnight.loss.Reason
import app.sherdil.rules.Cause
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Vec2
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WordsTest {
    private val here = Vec2(0.0, 0.0)

    private fun fell(cause: Cause, reason: Reason?, seen: Boolean = true) =
        LossReport(Loss(1, listOf(LossCause.SoldierFell(here, FatalHit(5, FoeKind.BANDOOKCHI, null, cause, Vec2(9.0, 0.0), 9.0, seen), reason))), 0.0)

    @Test
    fun `Death · every step and cause key`() {
        assertEquals(5, chowki7().steps.map { assertNotNull(it.word, "Step ${it.id} has no words") }.toSet().size)
        assertNull(Step.Planned("later", StepKind.RESCUE).word)

        val hut = LossReport(Loss(1, listOf(LossCause.PostFell(Post(1, "hut", 0.0, 100.0)))), 0.0)
        for (reason in Reason.entries) assertNull(fell(Cause.BULLET, reason).word, "N044 has the advice for $reason")
        val causes = listOf(fell(Cause.BULLET, reason = null).word, hut.word).map { assertNotNull(it) }
        assertEquals(listOf(Word.OUT_SHOT, Word.HUT_BURNT), causes)
        for (cause in causes) for (text in listOf(cause.hinglish, cause.hindi, cause.english)) {
            assertEquals(1, text.count { it == '.' || it == '।' }, "One plain sentence: $text")
        }
    }

    @Test
    fun `Death · a hidden man is not given away, and a drop is not called a gunfight`() {
        assertEquals(Word.OUT_SHOT, fell(Cause.BULLET, Reason.EXPOSED_SIDE, seen = false).word)
        assertNull(fell(Cause.FALL, reason = null).word)
    }

    @Test
    fun `Words · all three languages are filled and written in their own letters`() {
        assertEquals(Word.entries.size, Word.entries.map { it.key }.toSet().size)
        for (word in Word.entries) {
            assertTrue(word.hinglish.isNotBlank() && word.hinglish.all { it.code < 128 }, word.key)
            assertTrue(word.english.isNotBlank() && word.english.all { it.code < 128 }, word.key)
            assertTrue(word.hindi.any { it in '\u0900'..'\u097F' } && word.hindi.none { it in 'a'..'z' || it in 'A'..'Z' }, word.key)
        }
    }
}
