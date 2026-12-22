package app.sherdil.trial

internal class TrialTouch(private val sink: Sink) {
    enum class Action { DOWN, MOVE, UP, CANCEL }

    fun interface Sink {
        // Pixels start at the drawable's top left. A cancellation has no position.
        fun touch(action: Action, pointerId: Int, x: Int, y: Int)
    }

    private var width = 0
    private var height = 0
    private var active = 0

    fun resize(width: Int, height: Int) {
        if (this.width == width && this.height == height) return
        cancelAll()
        this.width = width
        this.height = height
    }

    fun send(action: Action, id: Int, x: Float, y: Float, viewWidth: Int, viewHeight: Int): Boolean {
        // Android tracks pointer IDs 0..31 independently of their changing event indices.
        if (id !in 0 until Int.SIZE_BITS) return false
        val bit = 1 shl id
        if (action != Action.DOWN && active and bit == 0) return false
        val pixelX = pixel(x, viewWidth, width)
        val pixelY = pixel(y, viewHeight, height)
        if (action == Action.CANCEL || pixelX < 0 || pixelY < 0) {
            if (active and bit != 0) cancel(id)
            return false
        }
        if (action == Action.DOWN) active = active or bit
        if (action == Action.UP) active = active and bit.inv()
        sink.touch(action, id, pixelX, pixelY)
        return true
    }

    private fun pixel(local: Float, viewSize: Int, drawableSize: Int): Int {
        if (viewSize <= 0 || drawableSize <= 0 || !local.isFinite() || local < 0 || local >= viewSize) return -1
        return (local.toDouble() * drawableSize / viewSize).toInt()
    }

    private fun cancel(id: Int) {
        active = active and (1 shl id).inv()
        sink.touch(Action.CANCEL, id, -1, -1)
    }

    fun cancelAll() {
        while (active != 0) cancel(active.countTrailingZeroBits())
    }
}
