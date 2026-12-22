package app.sherdil.ai.n026

import kotlin.test.Test
import kotlin.test.assertEquals

class IzzatTest {
    private fun harm(who: Long) = Deed(who, DeedKind.HARM)
    private fun tie(who: Long) = Deed(who, DeedKind.TIE)

    @Test
    fun `Izzat · harm costs and tying repays`() {
        assertEquals(listOf(100, 25, 2), with(Izzat) { listOf(START, HARM, TIE) })
        assertEquals(75, izzatAfter(100, listOf(harm(1))))
        assertEquals(77, izzatAfter(75, listOf(tie(1))))
        assertEquals(100, izzatAfter(100, listOf(tie(1))), "Never above a hundred")
        assertEquals(0, izzatAfter(10, listOf(harm(1))), "Never below nothing")
        assertEquals(40, izzatAfter(40, emptyList()))

        assertEquals(77, izzatAfter(100, listOf(harm(1), tie(2))))
        assertEquals(75, izzatAfter(100, listOf(tie(2), harm(1))), "The order counts, because nobody has more than a hundred")
        assertEquals(75, izzatAfter(100, listOf(harm(1), harm(1))), "The same deed twice is one deed")
        assertEquals(50, izzatAfter(100, listOf(harm(1), harm(2))))
        assertEquals(77, izzatAfter(100, listOf(harm(1), tie(1))), "Harming a man and tying him are two deeds")
    }
}
