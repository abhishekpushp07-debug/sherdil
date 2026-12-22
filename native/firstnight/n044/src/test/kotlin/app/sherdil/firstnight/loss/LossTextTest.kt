package app.sherdil.firstnight.loss

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

internal fun lostPost(name: String, maxHp: Double, hp: Double = 0.0) =
    LossReport(Loss(3, listOf(LossCause.PostFell(Post(90, name, hp, maxHp)))), viewHeading = 0.0)

class LossTextTest {
    @Test
    fun `Loss text · a lost post is named with its final health in every language`() {
        fun facts(language: Language, name: String, maxHp: Double) = lostPost(name, maxHp).text(language).facts
        assertEquals(listOf("Signal hut: 0 / 250"), facts(Language.ENGLISH, "Signal hut", 250.0))
        assertEquals(listOf("Signal jhopdi: 0 / 250"), facts(Language.HINGLISH, "Signal jhopdi", 250.0))
        assertEquals(listOf("पानी की टंकी: 0 / 90"), facts(Language.HINDI, "पानी की टंकी", 90.0))
    }

    @Test
    fun `Loss text · a lost post blames no shooter and claims no injury`() {
        val report = lostPost("Signal hut", 250.0)
        assertNull(report.shooter)
        assertNull(report.cause)
        assertNull(report.bearing)
        assertEquals("The post is lost", report.text(Language.ENGLISH).title)
        for (language in Language.entries) {
            val text = report.text(language)
            assertNull(text.advice)
            assertFalse(text.title.isBlank())
        }
    }

    @Test
    fun `Loss text · pictures of a lost post are drawn for inspection`() {
        val names = mapOf(Language.HINGLISH to "Signal jhopdi", Language.HINDI to "सिग्नल झोपड़ी", Language.ENGLISH to "Signal hut")
        for ((language, name) in names) LossPicture.save("post-${language.name.lowercase()}", lostPost(name, 250.0), language)
    }
}
