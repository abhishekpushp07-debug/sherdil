package app.sherdil.game

internal fun interface SessionSource {
    /** Null until a frame is available. Tick zero is the initial frame. */
    fun frameTick(): Long?
}

internal object NoSession : SessionSource {
    override fun frameTick(): Long? = null
}

internal fun SessionSource.showTitle(): Boolean {
    val tick = frameTick() ?: return true
    require(tick >= 0) { "Negative frame tick: $tick" }
    return false
}
