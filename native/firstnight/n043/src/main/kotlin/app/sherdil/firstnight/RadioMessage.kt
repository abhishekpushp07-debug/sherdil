package app.sherdil.firstnight

import app.sherdil.rules.Status

/** A few words of one speaker, for the voice and for the screen. */
data class Line(val hinglish: String, val hindi: String, val english: String)

/** The enemy leader. The owner has not chosen his name for the screen yet. */
val LEADER = Line("Mukhiya", "मुखिया", "Leader")

/**
 * What the leader reads out on the captured radio: tonight's duty list of the player's own post, and how he got it.
 * A man who goes straight from the scout to the fire still hears it all. A phrase stays on the screen for [ticks], long enough to say it slowly and to read it.
 * [static] is the loudness of the hiss under the voice, where the voice is 1. It drops for the words that matter most.
 */
enum class Phrase(val key: String, val line: Line, val ticks: Int, val static: Double) {
    POST("radio.post", Line("Chowki Saat, raat ki duty.", "चौकी सात, रात की ड्यूटी।", "Post Seven, night duty."), 70, 0.35),
    MEN("radio.men", Line("Khandak: Bhola. Signal kamra: Toofan.", "खंदक: भोला। सिग्नल कमरा: तूफ़ान।", "Trench: Bhola. Signal hut: Toofan."), 80, 0.35),
    INSIDE("radio.inside", Line("Yeh list andar ke aadmi ne di.", "यह लिस्ट अंदर के आदमी ने दी।", "A man inside gave us this list."), 110, 0.15),
}

/**
 * Plays the message on the radio he carries. It only reads the night, so the enemy never hears it.
 * Call [step] after every tick of the attempt. Save [heard] with the game and give it back as saved.
 */
class RadioMessage(attempt: Attempt, saved: Int? = null) {
    /** How many phrases he has heard to the end. Without a saved number, a radio he carries already has said it all. */
    var heard = saved ?: if (Night.of(attempt.world).radioHeld) Phrase.entries.size else 0
        private set

    /** What the voice says and the screen shows now. */
    var phrase: Phrase? = null
        private set
    private var played = 0
    private var interrupted = false
    private var last: Pair<Int, Long>? = null

    /** The phrase that starts on this tick. A second call for the same tick does nothing. */
    fun step(attempt: Attempt): Phrase? {
        val world = attempt.world
        // A retry turns the tick back, so the tick alone does not tell.
        val now = attempt.run to world.tick
        if (now == last) return null
        last = now

        if (phrase != null && ++played == phrase?.ticks) {
            heard++
            phrase = null
        }
        // A phrase that is cut here has not been heard.
        if (interrupted || !Night.of(world).radioHeld || world.status != Status.PLAYING) phrase = null
        else if (phrase == null) {
            played = 0
            phrase = Phrase.entries.getOrNull(heard)
            return phrase
        }
        return null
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
