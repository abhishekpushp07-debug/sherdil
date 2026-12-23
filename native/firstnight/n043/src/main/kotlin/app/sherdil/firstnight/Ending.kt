package app.sherdil.firstnight

import app.sherdil.rules.Status

/** What starts now. */
data class Cues(val ignition: Boolean = false, val phrase: Phrase? = null)

/** The fire burns alone for a second before anyone speaks, and for a moment after the last word. */
internal const val IGNITION_TICKS = 30
internal const val LAST_LOOK_TICKS = 45

/** How loud the fire is while someone speaks. */
private const val FIRE_UNDER_VOICE = 0.4

/**
 * From the win to the result screen: the fire is lit, he hears what is left of the message, Guru answers, and then the
 * result comes. The world stands still by then, so the host calls [step] 30 times a second. Make it before the night is
 * won, and begin on the winning tick, because the fire starts with the first step. After a loss it does nothing.
 */
class Ending(private val message: RadioMessage) {
    private val attempt = message.attempt
    private val won get() = attempt.world.status == Status.WON

    /** A game that opens on a won night has shown this already. */
    private var over = won
    private var spokenAt: Long? = null

    /** The ticks since the win, for the camera. They stop with the result, and a skip does not move them. */
    var ticks = 0L
        private set

    /** The loudness of the burning fire, a loop that starts with the ignition. Null is silence. */
    val fire get() = if (over || ticks == 0L) null else if (message.phrase != null) FIRE_UNDER_VOICE else 1.0

    /** Null until it is time for the result screen. */
    val result get() = if (over) attempt.result() else null

    fun step(): Cues {
        if (over || !won) return Cues()
        val now = ticks++
        val phrase = message.speak(attempt.world.tick + now, until = if (now < IGNITION_TICKS) 0 else Phrase.entries.size)
        if (message.heard == Phrase.entries.size) {
            val since = spokenAt ?: now.also { spokenAt = it }
            if (now - since >= LAST_LOOK_TICKS) over = true
        }
        return Cues(ignition = now == 0L, phrase)
    }

    /** Goes to the result at once. Nothing starts again. */
    fun skip() {
        if (!won) return
        over = true
        message.interrupt()
    }
}
