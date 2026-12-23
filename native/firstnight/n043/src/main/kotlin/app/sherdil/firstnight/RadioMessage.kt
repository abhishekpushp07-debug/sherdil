package app.sherdil.firstnight

import app.sherdil.rules.Status

/** A few words of one speaker, for the voice and for the screen. */
data class Line(val hinglish: String, val hindi: String, val english: String)

/** The names as the screen shows them. The squad leader called Mukhiya is another man than Sargana. */
enum class Speaker(val line: Line) {
    SARGANA(Line("Sargana", "सरगना", "Sargana")),
    GURU(Line("Guru", "गुरु", "Guru")),
}

/**
 * All that is said on the captured radio, in this order. Sargana reads tonight's duty list of the player's own post, and tells how he got it.
 * A man who goes straight from the scout to the fire still hears that. Guru answers the fire.
 * A phrase stays on the screen for [ticks], long enough to say it slowly and to read it.
 * [static] is the loudness of the hiss under the voice, where the voice is 1. It drops for the words that matter most.
 */
enum class Phrase(val key: String, val speaker: Speaker, val line: Line, val ticks: Int, val static: Double) {
    POST("radio.post", Speaker.SARGANA, Line("Chowki Saat, raat ki duty.", "चौकी सात, रात की ड्यूटी।", "Post Seven, night duty."), 70, 0.35),
    MEN("radio.men", Speaker.SARGANA, Line("Khandak: Bhola. Signal jhopdi: Sherdil.", "खंदक: भोला। सिग्नल झोपड़ी: शेरदिल।", "Trench: Bhola. Signal hut: Sherdil."), 84, 0.35),
    INSIDE("radio.inside", Speaker.SARGANA, Line("Yeh list humein andar ke aadmi ne di.", "यह लिस्ट हमें अंदर के आदमी ने दी।", "A man inside gave us this list."), 110, 0.15),
    FIRE_SEEN("radio.fire_seen", Speaker.GURU, Line("Aag dikh gayi, puttar. Shabash.", "आग दिख गई, पुत्तर। शाबाश।", "I see the fire, puttar. Well done."), 100, 0.2),
    DAWN("radio.dawn", Speaker.GURU, Line("Chowki khadi hai. Subah baat karenge.", "चौकी खड़ी है। सुबह बात करेंगे।", "The post stands. We talk at dawn."), 100, 0.2),
}

/** What Sargana says. */
val MESSAGE = Phrase.entries.filter { it.speaker == Speaker.SARGANA }

private const val HEARD = "n043.heard"

/**
 * Plays the message on the radio he carries. It only reads the night, so the enemy never hears it.
 * Call [step] after every tick of the attempt. After a win the [Ending] takes over.
 */
class RadioMessage(internal val attempt: Attempt) {
    private val notes = attempt.sitting.notes

    /** How many phrases he has heard to the end. It is saved with the attempt and kept through a retry. */
    var heard: Int
        get() = notes.getValue(HEARD)
        private set(value) {
            notes[HEARD] = value
        }

    init {
        // It is written at once, because the night is saved on the very tick he takes the radio.
        // Without a number, a radio he carries already has said all it can by now.
        heard = notes[HEARD]?.coerceIn(0, Phrase.entries.size) ?: when {
            attempt.world.status == Status.WON -> Phrase.entries.size
            Night.of(attempt.world).radioHeld -> MESSAGE.size
            else -> 0
        }
    }

    /** What the voice says and the screen shows now. */
    var phrase: Phrase? = null
        private set
    private var began = 0L
    private var run = attempt.run
    internal var interrupted = false
        private set

    /** The phrase that starts now. A second call for the same tick does nothing. */
    fun step(): Phrase? {
        val world = attempt.world
        // From the win on the ending talks.
        if (world.status == Status.WON) return null
        return speak(world.tick, until = if (Night.of(world).radioHeld && world.status == Status.PLAYING) MESSAGE.size else 0)
    }

    /** Talks up to this many phrases in all. The ending goes on from here, so there is only ever one voice. */
    internal fun speak(now: Long, until: Int): Phrase? {
        // The host may have missed the loss. A retry turns the tick back, so the old phrase would never end.
        if (attempt.run != run) phrase = null
        run = attempt.run
        val length = phrase?.ticks
        if (length != null && now - began >= length) {
            heard++
            phrase = null
        }
        // A phrase that is cut here has not been heard.
        if (interrupted || heard >= until) phrase = null
        else if (phrase == null) {
            began = now
            phrase = Phrase.entries[heard]
            return phrase
        }
        return null
    }

    /** Nothing more is to be said, now or when the game opens again. */
    internal fun finish() {
        heard = Phrase.entries.size
        phrase = null
    }

    /** A call comes in, the headset is pulled out or the game goes to the background. */
    fun interrupt() {
        interrupted = true
        phrase = null
    }

    /** The next step starts the phrase that was cut. */
    fun resume() {
        interrupted = false
    }
}
