package app.sherdil.game.campaign

import app.sherdil.game.night.ShotLens
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

internal fun operationName(id: Int) = when (id) {
    2 -> "Gaon Ki Talaash"
    3 -> "Rasad Ka Raasta"
    4 -> "Baaz Ki Nazar"
    else -> error("No such operation")
}

internal class ChapterRun(val operation: Int, private val onWin: (ChapterRun) -> Unit = {}) {
    val chapter: Chapter = when (operation) {
        2 -> Gaon()
        3 -> Rasad()
        4 -> Baaz()
        else -> error("No such operation")
    }
    val gait = EscortGait().apply { observe(chapter) }
    val lens = RouteLens().apply { follow(chapter.x, chapter.y) }
    var ticks = 0L
        private set
    private var last = -1L
    // A 30 Hz boundary can fall 2/3 ns after an integer timestamp. Round that
    // sub-nanosecond remainder up so 5-tick frames never owe 6 ticks on the next draw.
    private var debt = 29L

    fun pause() {
        last = -1
        debt = 29L
    }

    /** Read one command per simulation tick. Never consume a tap on a display-only frame. */
    fun frame(now: Long, read: () -> Orders, observe: (Orders) -> Unit): Int {
        if (chapter.result != Result.LIVE || now <= last) return 0
        if (last < 0) {
            last = now
            return 0
        }
        debt += (now - last).coerceAtMost(1_000_000_000L) * 30
        last = now
        var count = 0
        while (debt >= 1_000_000_000L && count < 5 && chapter.result == Result.LIVE) {
            val input = read()
            chapter.tick(input)
            gait.observe(chapter)
            ticks++
            count++
            // A skipped GPU submission or immediate Back must never discard a resolved victory.
            if (chapter.result == Result.WON) onWin(this)
            lens.follow(chapter.x, chapter.y)
            observe(input)
            debt -= 1_000_000_000L
        }
        debt %= 1_000_000_000L
        return count
    }
}

/** One perspective projection for the Filament lens and its inverse touch rays.
 * The walkable strip is level. The two flanks rise outside the playable corridor. */
internal class RouteLens : ShotLens {
    private var cx = 0.0
    private var cy = 0.0
    private var focal = 1.0
    private var east = 0.0
    private var north = 0.0
    val eyeHeight = 2.72
    private val behind = 4.3
    private val pitch = Math.toRadians(14.5)
    private val c = cos(pitch)
    private val s = sin(pitch)
    val fov = 60.0
    override val forwardX get() = .0
    override val forwardY get() = -s
    override val forwardZ get() = -c
    override val eyeY get() = eyeHeight
    override val eyeX get() = 80.0 + east
    override val eyeZ get() = 430.0 - north + behind
    val focusZ get() = eyeZ - eyeHeight / tan(pitch)

    fun follow(x: Double, y: Double) {
        east = x
        north = y
    }

    fun resize(width: Int, height: Int) {
        require(width > 0 && height > 0)
        cx = width * .5
        cy = height * .5
        focal = cy / tan(Math.toRadians(fov / 2))
    }

    private fun depth(y: Double) = (y - north + behind) * c + eyeHeight * s
    fun visible(y: Double) = depth(y) > .15 && screenY(y) in 0f..(cy * 2.1).toFloat()
    fun screenX(x: Double, y: Double) = (cx + (x - east) * focal / maxOf(.15, depth(y))).toFloat()
    fun screenY(y: Double) = (cy + (eyeHeight * c - (y - north + behind) * s) *
        focal / maxOf(.15, depth(y))).toFloat()

    fun groundY(py: Float): Double {
        val slope = (py - cy) / focal
        return north - behind + eyeHeight * (c - slope * s) / maxOf(.001, s + slope * c)
    }

    fun groundX(px: Float, py: Float) = east + (px - cx) * depth(groundY(py)) / focal
}
