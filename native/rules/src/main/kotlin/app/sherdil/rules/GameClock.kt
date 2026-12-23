package app.sherdil.rules

/** What one call to the clock did. The problem is for a log, and play goes on. */
data class Advance(val steps: Int, val problem: String? = null)

/** Turns the display's uneven frames into even steps of the rules. */
class GameClock(private val rules: Rules, val world: World) {
    var paused = false

    /** Time not yet played, counted so that one step is exactly one second's worth. */
    private var owed = 0L

    private val running get() = !paused && world.status == Status.PLAYING

    /** How far the display is into the next step, from 0 up to 1, for blending two finished ticks. */
    val fraction get() = owed.toDouble() / STEP

    /**
     * Plays the time since the last frame. Each finished tick is handed over before the next one begins, so a pause
     * or an end during a slow frame stops play at that tick. Read its events there: the next tick clears them, so a host
     * that looks only after the frame misses shots.
     *
     * It asks for the input once for each tick it really plays, just before that tick, and names the tick. A host that
     * queues its taps and hands out one at a time therefore neither loses a quick tap nor sends it twice.
     */
    fun advance(nanos: Long, input: (Long) -> Input, onTick: (World) -> Unit = {}): Advance {
        if (nanos < 0) return Advance(0, "Time ran backwards by ${nanos.toString().drop(1)} ns")
        if (!running) return Advance(0)
        // A second is already far past the cut, and it keeps the largest frames from overflowing.
        owed += minOf(nanos, STEP) * TICKS_PER_SECOND
        var steps = 0
        while (running && owed >= STEP && steps < MAX_STEPS) {
            owed -= STEP
            rules.step(world, input(world.tick))
            onTick(world)
            steps++
        }
        if (owed < STEP) return Advance(steps)
        owed %= STEP
        return Advance(steps, if (running) "A frame of ${nanos / 1_000_000} ms was cut to $steps steps" else null)
    }

    /** The same controls for every tick of this frame. */
    fun advance(nanos: Long, input: Input, onTick: (World) -> Unit = {}) = advance(nanos, { input }, onTick)

    companion object {
        private const val STEP = 1_000_000_000L

        /** The longest catch-up after a stall. More would freeze a slow phone and jump the fight ahead. */
        const val MAX_STEPS = 5
    }
}
