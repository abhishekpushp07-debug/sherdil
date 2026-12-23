package app.sherdil.firstnight

import app.sherdil.ai.squads.HelpCall
import app.sherdil.ai.squads.Radio
import app.sherdil.ai.squads.Shout
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RadioMessageTest {
    private val languages = listOf(Line::hinglish, Line::hindi, Line::english)
    private val whole = MESSAGE.sumOf { it.ticks }

    /** What a host hears: the tick after the pickup on which each phrase starts. */
    private fun Played.listen(message: RadioMessage, ticks: Int): List<Pair<Int, Phrase>> = (1..ticks).mapNotNull { tick ->
        step()
        message.step()?.let { tick to it }
    }

    /** The caption on the screen, broken where a line is full. */
    private fun lines(text: String) = text.split(" ").fold(listOf("")) { lines, word ->
        val longer = "${lines.last()} $word".trim()
        if (longer.length <= 32) lines.dropLast(1) + longer else lines + word
    }

    @Test
    fun `Radio message · it starts on the tick he takes the radio and says each phrase once`() {
        val night = collecting()
        val message = RadioMessage(night.attempt)
        assertEquals(emptyList(), night.listen(message, 100), "The radio still lies there")

        night.step(Input(take = ChowkiId.RADIO))
        assertFalse(night.night.radioHeld)
        assertNull(message.step())
        night.step()
        assertTrue(night.night.radioHeld)
        assertEquals(Phrase.POST, message.step())
        assertNull(message.step(), "The host asked twice for the same tick")
        assertEquals(Phrase.POST, message.phrase)

        val starts = MESSAGE.drop(1).map { phrase -> MESSAGE.takeWhile { it != phrase }.sumOf { it.ticks } to phrase }
        assertEquals(starts, night.listen(message, whole - 1))
        assertEquals(Phrase.INSIDE, message.phrase)
        assertEquals(emptyList(), night.listen(message, 600))
        assertNull(message.phrase)
    }

    @Test
    fun `Radio message · a game that opens with the radio already taken does not start it again`() {
        val night = collecting()
        night.take(ChowkiId.RADIO)
        assertEquals(emptyList(), night.listen(RadioMessage(night.attempt), whole))
    }

    @Test
    fun `Radio message · after a retry he hears only what he has not heard yet`() {
        val night = collecting()
        val message = RadioMessage(night.attempt)
        night.take(ChowkiId.RADIO)
        message.step()
        assertEquals(listOf(Phrase.MEN), night.listen(message, Phrase.POST.ticks + 5).map { it.second })

        night.man.hp = 0.0
        assertEquals(emptyList(), night.listen(message, 1))
        assertEquals(Status.LOST, night.world.status)
        assertNull(message.phrase, "A lost night is silent")
        night.attempt.retry()
        assertTrue(night.night.radioHeld)
        assertEquals(listOf(Phrase.MEN, Phrase.INSIDE), night.listen(message, whole).map { it.second })
    }

    @Test
    fun `Radio message · a man who falls right after the pickup hears it from the first tick of the retry`() {
        val night = collecting()
        val message = RadioMessage(night.attempt)
        night.take(ChowkiId.RADIO)
        message.step()
        night.man.hp = 0.0
        night.listen(message, 1)
        assertEquals(Status.LOST, night.world.status)
        night.attempt.retry()
        assertEquals(listOf(1 to Phrase.POST), night.listen(message, 1))
    }

    @Test
    fun `Radio message · a host that misses ticks does not slow it down`() {
        for (every in listOf(2, 3, 7)) {
            val night = collecting()
            val message = RadioMessage(night.attempt)
            night.take(ChowkiId.RADIO)
            message.step()
            val starts = (1..whole + 30).mapNotNull { tick ->
                night.step()
                if (tick % every == 0) message.step()?.let { tick to it } else null
            }
            assertEquals(MESSAGE.drop(1), starts.map { it.second })
            for ((index, start) in starts.withIndex()) {
                val due = MESSAGE.take(index + 1).sumOf { it.ticks }
                assertTrue(start.first - due in 0..(index + 1) * every, "$start is due at $due")
            }
            assertNull(message.phrase)
        }
    }

    @Test
    fun `Radio message · Sargana speaks, and Guru answers the fire`() {
        assertEquals(Line("Sargana", "सरगना", "Sargana"), Speaker.SARGANA.line)
        assertEquals(Line("Guru", "गुरु", "Guru"), Speaker.GURU.line)
        assertEquals(listOf(Phrase.FIRE_SEEN, Phrase.DAWN), Phrase.entries - MESSAGE.toSet())
        assertTrue((Phrase.entries - MESSAGE.toSet()).all { it.speaker == Speaker.GURU })
    }

    @Test
    fun `Radio message · a host that misses the losing tick still says the cut phrase again after the retry`() {
        val night = collecting()
        val message = RadioMessage(night.attempt)
        night.take(ChowkiId.RADIO)
        message.step()
        assertEquals(listOf(Phrase.MEN), night.listen(message, Phrase.POST.ticks + 5).map { it.second })
        night.man.hp = 0.0
        night.step()
        night.attempt.retry()
        assertEquals(1 to Phrase.MEN, night.listen(message, whole).first())
    }

    @Test
    fun `Radio message · it stops on the tick the fire is lit`() {
        val night = collecting()
        val message = RadioMessage(night.attempt)
        night.take(ChowkiId.RADIO)
        night.toTheFire()
        message.step()
        val ending = Ending(message)
        for (tick in 1..90) {
            night.hold(ChowkiId.FIRE, 1)
            message.step()
            ending.step()
            assertEquals(night.world.status == Status.PLAYING, message.phrase != null)
        }
        assertEquals(Status.WON, night.world.status)
    }

    @Test
    fun `Radio message · a man who goes straight to the fire still hears the last word`() {
        val night = collecting()
        night.take(ChowkiId.RADIO)
        val before = night.world.tick
        night.toTheFire()
        night.hold(ChowkiId.FIRE, 90)
        assertEquals(Status.WON, night.world.status)
        val ticks = night.world.tick - before
        assertTrue(whole < ticks, "The message takes $whole ticks and the way to the fire $ticks")
    }

    @Test
    fun `Radio message · every caption names the speaker and fits two lines of 32 letters`() {
        for (phrase in Phrase.entries) for (language in languages) {
            val caption = lines("${language(phrase.speaker.line)}: ${language(phrase.line)}")
            assertTrue(caption.size <= 2 && caption.all { it.length <= 32 }, "$caption")
        }
    }

    @Test
    fun `Radio message · Sargana calls the hut what the game calls it`() {
        val line = Phrase.MEN.line
        assertTrue(Word.HUT.hinglish in line.hinglish && Word.HUT.hindi in line.hindi && Word.HUT.english in line.english, "$line")
    }

    @Test
    fun `Radio message · every phrase stays long enough to be read and said slowly`() {
        for (phrase in Phrase.entries) for (language in languages) {
            val text = language(phrase.line)
            val seconds = phrase.ticks / TICKS_PER_SECOND.toDouble()
            assertTrue(text.length / seconds <= 14.0, "Too fast to read: $text")
            assertTrue(text.split(" ").size / seconds <= 2.2, "Too fast to say: $text")
        }
    }

    @Test
    fun `Radio message · the last words are held longest and stand clearest above the static`() {
        val last = MESSAGE.last()
        for (other in MESSAGE - last) {
            assertTrue(other.ticks < last.ticks)
            assertTrue(last.static < other.static && other.static <= 0.5)
        }
    }

    @Test
    fun `Radio message · all three languages are filled, and only Bhola and the call sign of the player are on the list`() {
        for (line in Phrase.entries.map { it.line } + Speaker.entries.map { it.line }) {
            assertTrue(line.hinglish.isNotBlank() && line.hinglish.all { it.code < 128 }, "$line")
            assertTrue(line.english.isNotBlank() && line.english.all { it.code < 128 }, "$line")
            assertTrue(line.hindi.any { it in '\u0900'..'\u097F' } && line.hindi.none { it in 'a'..'z' || it in 'A'..'Z' }, "$line")
        }
        val names = Phrase.entries.flatMap { Regex(": (\\w+)").findAll(it.line.english) }.map { it.groupValues[1] }
        assertEquals(listOf("Bhola", "Sherdil"), names)
    }

    /** The defence is over before it begins: every man but the scout falls as soon as he comes. */
    private class Quiet { var over = false }

    private fun safePost(): Played {
        val quiet = Quiet()
        val rules = NIGHT_RULES.with(Stage.INPUT) { world -> if (!quiet.over) world.foes.filter { it.id != ChowkiId.SCOUT }.forEach { it.hp = 0.0 } }
        return collecting(rules).also { quiet.over = true }
    }

    @Test
    fun `Radio message · the enemy does not hear it, call for help or send anyone`() {
        val (heard, silent) = List(2) {
            safePost().apply { world.addFoe(FoeKind.BANDOOKCHI, Vec2(man.pos.x, man.pos.y - 12.0)) }
        }
        val message = RadioMessage(heard.attempt)
        val men = heard.world.foes.size
        val events = mutableListOf<Event>()
        val said = mutableListOf<Phrase>()
        fun both(input: Input = Input()) {
            for (night in listOf(heard, silent)) night.step(input)
            message.step()?.let { said += it }
            assertEquals(silent.world.fingerprint(), heard.world.fingerprint(), "Tick ${heard.world.tick}")
            assertEquals(silent.world.events, heard.world.events)
            events += heard.world.events
        }
        both(Input(take = ChowkiId.RADIO))
        repeat(whole + 1) { both() }
        assertEquals(MESSAGE, said)
        assertNull(message.phrase)
        assertEquals(emptyList<Event>(), events.filter { it is HelpCall || it is Shout || it is Radio || it is NightEvent.Entered })
        assertEquals(men, heard.world.foes.size)
    }
}
