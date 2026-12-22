package app.sherdil.trial

internal class TrialClock {
    private companion object {
        const val SECOND_NANOS = 1_000_000_000L
        const val TICKS_PER_SECOND = 30L
    }

    private var previousFrameNanos = 0L
    var running = false
        private set
    var elapsedNanos = 0L
        private set

    // Split whole seconds out first so long sessions cannot overflow the multiplication.
    val ticks: Long
        get() = elapsedNanos / SECOND_NANOS * TICKS_PER_SECOND +
            elapsedNanos % SECOND_NANOS * TICKS_PER_SECOND / SECOND_NANOS

    fun advance(frameTimeNanos: Long) {
        if (running) {
            if (frameTimeNanos <= previousFrameNanos) return
            elapsedNanos += frameTimeNanos - previousFrameNanos
        }
        previousFrameNanos = frameTimeNanos
        running = true
    }

    fun pause() {
        // Rebase on the next accepted frame, preserving the angle and fractional tick.
        running = false
    }
}
