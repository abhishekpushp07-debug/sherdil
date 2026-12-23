package app.sherdil.game.campaign

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

internal const val STRIDE_FRAMES = 12

/** Sample before camera culling, once per simulation tick. A turn or a skipped draw must
 * never transfer steps between two walkers. Retire a slot when its actor leaves the route. */
internal class EscortGait : SceneSink {
    private val east = DoubleArray(18)
    private val north = DoubleArray(18)
    private val yaw = DoubleArray(18)
    private val cycle = DoubleArray(18)
    private val drawn = IntArray(18)
    private var previous = 0
    private var visible = 0
    private var lead = 0

    val present get() = visible != 0
    fun active(i: Int) = visible and (1 shl i) != 0
    fun eastAt(i: Int) = east[i]
    fun northAt(i: Int) = north[i]

    var left = .0
        private set
    var right = .0
        private set
    var front = .0
        private set
    var rear = .0
        private set

    private fun slot(kind: Feature, index: Int): Int = when {
        kind == Feature.MULE && index in 0..11 -> index
        kind.ordinal in Feature.FAMILY.ordinal..Feature.FAMILY_F.ordinal && index == 0 ->
            12 + kind.ordinal - Feature.FAMILY.ordinal
        else -> error("No companion for $kind at $index")
    }

    fun frame(kind: Feature, index: Int): Int = drawn[slot(kind, index)]
    fun heading(kind: Feature, index: Int): Double = yaw[slot(kind, index)]

    fun observe(chapter: Chapter) {
        previous = visible
        visible = 0
        lead = 0
        left = chapter.x
        right = chapter.x
        front = chapter.y
        rear = chapter.y
        chapter.companions(this)
        var gone = previous and visible.inv()
        while (gone != 0) {
            val i = gone.countTrailingZeroBits()
            drawn[i] = 0
            yaw[i] = .0
            gone = gone and (gone - 1)
        }
    }

    override fun put(kind: Feature, x: Double, y: Double, scale: Double) {
        val mule = kind == Feature.MULE
        val i = slot(kind, if (mule) lead++ else 0)
        val bit = 1 shl i
        visible = visible or bit
        left = minOf(x, left)
        right = maxOf(x, right)
        front = maxOf(y, front)
        rear = minOf(y, rear)
        val dx = x - east[i]
        val dy = y - north[i]
        east[i] = x
        north[i] = y
        val distance = hypot(dx, dy)
        if (previous and bit == 0 || distance > .40) {
            // Spread the hoof beats throughout the column without touching the mission RNG.
            cycle[i] = (i * 5 % STRIDE_FRAMES).toDouble() / STRIDE_FRAMES
            yaw[i] = .0
            drawn[i] = 0
        } else if (distance < .0001) {
            drawn[i] = 0
        } else {
            val bearing = atan2(dx, dy)
            val turn = Math.IEEEremainder(bearing - yaw[i], 2.0 * PI)
            yaw[i] = if (drawn[i] == 0) bearing else yaw[i] + turn.coerceIn(-.49, .49)
            cycle[i] = (cycle[i] + distance / if (mule) 2.05 else 2.0) % 1.0
            drawn[i] = 1 + ((cycle[i] * STRIDE_FRAMES + .5).toInt() % STRIDE_FRAMES)
        }
    }
}
