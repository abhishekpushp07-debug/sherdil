package app.sherdil.save

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Part
import app.sherdil.rules.World
import java.util.concurrent.atomic.AtomicLong

sealed interface Captured {
    /** This world could not be played on, so it must not replace a save. The reason is for developers. */
    data class Refused(val reason: String) : Captured
}

/** A world frozen after a completed tick. The live world plays on without touching it, so any thread may write it. */
class Capture internal constructor(
    internal val world: World, internal val map: Long, val attempt: Long, val step: Int, internal val sitting: Part? = null,
) : Captured {
    /** Later captures have a higher number. It counts within this start of the game only, so it is never saved. */
    val order = MADE.incrementAndGet()

    private companion object {
        val MADE = AtomicLong()
    }
}

enum class Mode { CAMPAIGN, PRACTICE, ROYALE }

/**
 * Decides when one attempt saves: once at every change of step, and only in the campaign below Sherdil.
 * A host saves only through this, because Records.capture does not know the mode. Make one for a new attempt, or from the header
 * of the save that was opened.
 */
class StepSaves private constructor(
    private val records: Records, private val mode: Mode, private val attempt: Long, private var step: Int,
    /** The mission that is being played, once it has a checkpoint of this attempt. */
    private var saved: String?,
) {
    /** A new attempt has no checkpoint yet. The step is the one that it begins with. */
    constructor(records: Records, mode: Mode, attempt: Long, step: Int) : this(records, mode, attempt, step, saved = null)

    /** An opened save is the checkpoint of the attempt that goes on. */
    constructor(records: Records, mode: Mode, opened: Header) : this(records, mode, opened.attempt, opened.step, opened.scenario)

    /** Call it from the clock's onTick, after every tick. Null means that this tick has nothing to save. */
    fun afterTick(world: World, step: Int, sitting: Part? = null): Captured? {
        if (world.scenarioId != saved) saved = null
        return if (step == this.step) null else save(world, step, sitting)
    }

    /**
     * Saves the checkpoint once more with what the sitting is now, so ending the game does not undo a loss. The world is the
     * checkpoint that the running game kept in memory, before forgetFingers(), and step is the checkpoint's. Null means only
     * that nothing was saved, also when this attempt has no checkpoint in this mission yet. The mission decides where he goes on.
     */
    fun afterRetry(world: World, step: Int, sitting: Part): Captured? = if (saved == world.scenarioId) save(world, step, sitting) else null

    private fun save(world: World, step: Int, sitting: Part?): Captured? {
        if (mode != Mode.CAMPAIGN || world.options.difficulty == Difficulty.SHERDIL) return null
        val captured = records.capture(world, attempt, step, sitting)
        // A refused step has no save yet, so the next tick tries again.
        if (captured is Capture) {
            this.step = step
            saved = world.scenarioId
        }
        return captured
    }
}
