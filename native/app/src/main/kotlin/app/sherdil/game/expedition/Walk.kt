package app.sherdil.game.expedition

import kotlin.math.*

/** Two metres between samples, same NE to SW diagonal as the offline mesh. */
internal class WalkSurface(private val heights: FloatArray) {
    init {
        require(heights.size == 81 * 111 && heights.all { it.isFinite() })
    }

    fun height(east: Double, south: Double): Double {
        val x = east * 0.5
        val z = south * 0.5
        val col = x.toInt().coerceAtMost(79)
        val row = z.toInt().coerceAtMost(109)
        val i = 81 * row + col
        val u = x - col
        val v = z - row
        val nw = heights[i]
        val se = heights[i + 82]
        val ne = heights[i + 1]
        val sw = heights[i + 81]
        return if (u + v <= 1.0) nw + u * (ne - nw) + v * (sw - nw)
        else se + (1 - u) * (sw - se) + (1 - v) * (ne - se)
    }
}

/** Camera exploration is independent of the simulation and never consumes game ticks. */
internal class Walk {
    // Face the pass from the bend in the upper trail. The start remains on the packed tread.
    var x = 79.1
        private set
    var z = 53.0
        private set
    var yaw = 316.0
        private set
    var pitch = 7.0
        private set
    private var east = 0.0
    private var forward = 0.0
    val moving get() = east != 0.0 || forward != 0.0

    fun turn(horizontal: Double, vertical: Double) {
        yaw = ((yaw + horizontal) % 360 + 360) % 360
        pitch = (pitch + vertical).coerceIn(-62.0, 67.0)
    }

    fun input(dx: Float, dy: Float) {
        val magnitude = hypot(dx, dy)
        if (magnitude < 0.09f) return cancel()
        val scale = 1.0 / max(1f, magnitude)
        east = dx * scale
        forward = -dy * scale
    }

    fun cancel() {
        east = 0.0
        forward = 0.0
    }

    fun step(seconds: Double) {
        if (!moving) return
        val distance = seconds.coerceIn(0.0, 0.1) * 4.0
        val angle = Math.toRadians(yaw)
        val s = sin(angle)
        val c = cos(angle)
        x = (x + distance * (east * c + forward * s)).coerceIn(1.0, 159.0)
        z = (z + distance * (east * s - forward * c)).coerceIn(1.0, 219.0)
    }
}
