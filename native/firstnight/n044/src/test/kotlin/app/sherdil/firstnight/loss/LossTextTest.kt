package app.sherdil.firstnight.loss

import app.sherdil.rules.Cause
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Vec2
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal fun lostPost(name: String, maxHp: Double, hp: Double = 0.0) =
    LossReport(Loss(3, listOf(LossCause.PostFell(Post(90, name, hp, maxHp)))), viewHeading = 0.0)

/** Shot from the west while the camera looked north-east. */
private fun fallen(kind: FoeKind, cause: Cause, distance: Double, reason: Reason?, seen: Boolean = true) = LossReport(
    Loss(3, listOf(LossCause.SoldierFell(Vec2(0.0, 0.0), FatalHit(5, kind, null, cause, Vec2(-distance, 0.0), distance, seen), reason))),
    viewHeading = PI / 4,
)

/** Both losses on one tick. */
private fun LossReport.with(other: LossReport) = copy(loss = loss.copy(causes = loss.causes + other.loss.causes))

class LossTextTest {
    @Test
    fun `Loss text · a lost post is named with its final health in every language`() {
        fun facts(language: Language, name: String, maxHp: Double) = lostPost(name, maxHp).text(language).facts
        assertEquals(listOf("Signal hut: health 0 / 250"), facts(Language.ENGLISH, "Signal hut", 250.0))
        assertEquals(listOf("Signal jhopdi: haalat 0 / 250"), facts(Language.HINGLISH, "Signal jhopdi", 250.0))
        assertEquals(listOf("पानी की टंकी: हालत 0 / 90"), facts(Language.HINDI, "पानी की टंकी", 90.0))
    }

    @Test
    fun `Loss text · a lost post blames no shooter and claims no injury`() {
        val report = lostPost("Signal hut", 250.0)
        assertNull(report.shooter)
        assertNull(report.cause)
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

    @Test
    fun `Loss text · a fall gives the facts and one line with the cause and what to do`() {
        val advice = mapOf(
            Reason.BLAST to "Blast too close: keep away.",
            Reason.EXPOSED_SIDE to "Shot past your cover: move.",
            Reason.RELOADING_IN_THE_OPEN to "Reload in the open: use cover.",
            Reason.OPEN_GROUND to "In the open: get to cover.",
            Reason.WENT_TOO_CLOSE to "Went too close: keep away.",
            Reason.STOOD_UNDER_FIRE to "Stayed put under fire: move.",
        )
        for (reason in Reason.entries) {
            val text = fallen(FoeKind.BANDOOKCHI, Cause.BULLET, 20.4, reason).text(Language.ENGLISH)
            assertEquals(LossText("Not this time", listOf("Rifleman · bullet · 20 m"), advice.getValue(reason)), text)
        }
    }

    @Test
    fun `Loss text · without a reason only the facts are told, and without facts only the title`() {
        val plain = fallen(FoeKind.PEHREDAR, Cause.BULLET, 12.0, reason = null).text(Language.HINGLISH)
        assertEquals(LossText("Is baar yahin tak", listOf("Pehredar · goli · 12 m"), advice = null), plain)

        val unknown = LossReport(Loss(3, listOf(LossCause.SoldierFell(Vec2(0.0, 0.0), hit = null, reason = null))), 0.0)
        assertEquals(LossText("Is baar yahin tak", emptyList(), advice = null), unknown.text(Language.HINGLISH))
    }

    @Test
    fun `Loss text · a hidden man leaves only the kind of harm`() {
        val report = fallen(FoeKind.NISHANCHI, Cause.BULLET, 180.0, Reason.EXPOSED_SIDE, seen = false)
        assertEquals(LossText("Not this time", listOf("Bullet"), advice = null), report.text(Language.ENGLISH))
    }

    @Test
    fun `Loss text · a hut lost on the same tick is told after his fall`() {
        val both = fallen(FoeKind.BANDOOKCHI, Cause.BULLET, 20.0, reason = null).with(lostPost("Signal hut", 250.0)).text(Language.ENGLISH)
        assertEquals("Not this time", both.title)
        assertEquals(listOf("Rifleman · bullet · 20 m", "Signal hut: health 0 / 250"), both.facts)
    }

    @Test
    fun `Loss text · no two kinds of man or harm share a word`() {
        for (language in Language.entries) {
            val men = FoeKind.entries.map { fallen(it, Cause.BULLET, 20.0, reason = null).text(language).facts }
            val harms = Cause.entries.map { fallen(FoeKind.BHAARI, it, 20.0, reason = null, seen = false).text(language).facts }
            assertEquals(men.size, men.toSet().size)
            assertEquals(harms.size, harms.toSet().size)
        }
    }

    @Test
    fun `Loss text · the man who leads the others is never called Sardar`() {
        for (language in Language.entries) for (kind in FoeKind.entries) for (cause in Cause.entries) for (reason in Reason.entries + null) {
            val said = fallen(kind, cause, 20.0, reason).with(lostPost("Signal hut", 250.0)).text(language).toString()
            assertFalse("sardar" in said.lowercase() || "सरदार" in said, said)
        }
        val leader = fallen(FoeKind.SARDAR, Cause.BULLET, 20.0, reason = null)
        assertEquals(listOf("Mukhiya · goli · 20 m", "मुखिया · गोली · 20 मी", "Leader · bullet · 20 m"), Language.entries.map { leader.text(it).facts.single() })
    }

    @Test
    fun `Loss text · everything it can say fits a small phone at the largest text`() {
        // Names of about 35 letters, longer than any post has today.
        val names = mapOf(
            Language.HINGLISH to "Purani chowki ki uttari signal jhopdi",
            Language.HINDI to "पुरानी चौकी की उत्तरी सिग्नल झोपड़ी",
            Language.ENGLISH to "Northern signal hut of the old post",
        )
        for ((language, name) in names) {
            val post = lostPost(name, 1250.0)
            assertFits(post, language)
            for (kind in FoeKind.entries) for (cause in Cause.entries) for (reason in Reason.entries + null) {
                assertFits(fallen(kind, cause, 320.0, reason), language)
                assertFits(fallen(kind, cause, 320.0, reason).with(post), language)
            }
        }
    }

    private fun assertFits(report: LossReport, language: Language) {
        val layout = LossPicture.layout(report, language)
        assertTrue(layout.bottom <= LossPicture.textBottom, "${report.text(language)} ends at ${layout.bottom} of ${LossPicture.textBottom}")
        assertTrue(layout.left + layout.widest <= LossPicture.textRight, "${report.text(language)} is too wide")
        assertTrue(layout.adviceLines <= 1, "${report.text(language)} needs ${layout.adviceLines} lines of advice")
    }

    @Test
    fun `Loss text · the arrow points to where the shot came from`() {
        /** How far right and down of the dial's middle the arrow's tip is, in dp. */
        fun tip(lookingAt: Double): Pair<Double, Double> {
            // The shot comes from the west.
            val report = fallen(FoeKind.BANDOOKCHI, Cause.BULLET, 20.0, reason = null).copy(viewHeading = lookingAt * PI / 180)
            val image = LossPicture.draw(report, Language.ENGLISH)
            val reach = (LossPicture.ARROW / 2 * LossPicture.PIXELS).toInt()
            val (x, y) = LossPicture.dial.run { (this.x * LossPicture.PIXELS).toInt() to (this.y * LossPicture.PIXELS).toInt() }
            val arrow = (-reach..reach).flatMap { dx -> (-reach..reach).map { dx to it } }
                .filter { (dx, dy) -> image.getRGB(x + dx, y + dy) == LossPicture.yellow.rgb }
            val (dx, dy) = arrow.maxBy { (dx, dy) -> dx * dx + dy * dy }
            return dx / LossPicture.PIXELS to dy / LossPicture.PIXELS
        }
        // Looking north-west, he was shot from ahead on the left. Looking south-east, from behind on the right.
        for ((heading, x, y) in listOf(Triple(315.0, -24.0, -24.0), Triple(135.0, 24.0, 24.0))) {
            val (right, down) = tip(heading)
            assertEquals(x, right, 2.0, "looking at $heading")
            assertEquals(y, down, 2.0, "looking at $heading")
        }
    }

    @Test
    fun `Loss text · pictures of a fall are drawn for inspection`() {
        for (language in Language.entries) {
            fun save(name: String, report: LossReport) = LossPicture.save("fall-$name-${language.name.lowercase()}", report, language)
            save("reload", fallen(FoeKind.BANDOOKCHI, Cause.BULLET, 20.0, Reason.RELOADING_IN_THE_OPEN))
            save("side", fallen(FoeKind.MACHINEGUN, Cause.BULLET, 120.0, Reason.EXPOSED_SIDE))
            save("open", fallen(FoeKind.NISHANCHI, Cause.BULLET, 180.0, Reason.OPEN_GROUND))
            save("blast", fallen(FoeKind.GOLABAAZ, Cause.BLAST, 3.0, Reason.BLAST))
            save("hidden", fallen(FoeKind.NISHANCHI, Cause.BULLET, 180.0, Reason.EXPOSED_SIDE, seen = false))
            save("both", fallen(FoeKind.DRONEWALA, Cause.BULLET, 45.0, Reason.OPEN_GROUND).with(lostPost("Signal", 250.0)))
        }
    }
}
