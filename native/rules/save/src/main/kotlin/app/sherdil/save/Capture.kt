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
 * A host saves only through this, because Records.capture does not know the mode.
 */
class StepSaves(private val records: Records, private val mode: Mode, private val attempt: Long, private var step: Int) {
    /** The mission that is being played, and the last one that has a checkpoint. */
    private var played: String? = null
    private var saved: String? = null

    /** Call it from the clock's onTick, after every tick. Null means that this tick has nothing to save. */
    fun afterTick(world: World, step: Int, sitting: Part? = null): Captured? {
        played = world.scenarioId
        return if (step == this.step) null else save(world, step, sitting)
    }

    /**
     * Saves the checkpoint once more with what the sitting is now, so ending the game does not undo a loss. The world is the
     * checkpoint that this run kept in memory, before forgetFingers(), and step is the checkpoint's. Null also when this run has
     * no checkpoint yet. Then the mission begins again.
     */
    fun afterRetry(world: World, step: Int, sitting: Part): Captured? = if (saved == world.scenarioId && isPlayed(world)) save(world, step, sitting) else null

    /** The same with a checkpoint from the disk. Null also when it is of another run. Then the mission begins again. */
    fun afterRetry(from: Header, world: World, sitting: Part): Captured? = if (from.attempt == attempt && isPlayed(world)) save(world, from.step, sitting) else null

    private fun isPlayed(world: World) = played == null || played == world.scenarioId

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
