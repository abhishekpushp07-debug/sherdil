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
    val canCheckEscort get() = chapter.result == Result.LIVE && gait.present &&
        gait.front - gait.rear <= 37.0 && when (chapter) {
            is Gaon -> chapter.step == 1 || chapter.step == 2 || chapter.step == 4
            is Rasad -> chapter.step == 0 || chapter.step == 4
            else -> false
        }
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
            if (chapter is Baaz && chapter.crossingInView) {
                lens.crossing(chapter.x, chapter.y, chapter.bridgeTick)
            } else if (chapter is Rasad && chapter.throwView >= 0) {
                lens.ledge(chapter.x, chapter.y, chapter.grenadeX, chapter.throwView)
            } else lens.frame(chapter.x, chapter.y, gait, input.escort && canCheckEscort)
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
    var eyeHeight = 2.72
        private set
    private var behind = 4.3
    private var pitch = Math.toRadians(14.5)
    private var c = cos(pitch)
    private var s = sin(pitch)
    private var retreat = 0
    private var groupEast = .0
    private var groupCameraNorth = .0
    private var groupHeight = .0
    val overview get() = retreat > 0
    val rearCull get() = if (overview) 430.0 - eyeZ else north - 10.0
    val dressingNorth get() = if (overview) minOf(north, groundY((2 * cy).toFloat())) else north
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

    /** Let the thrower's hand, flight and burst stay visible during the dodge.
     * The fixed landing mark anchors the composition, never the moving projectile. */
    fun ledge(x: Double, y: Double, mark: Double, age: Int) {
        val t = minOf(age / 18.0, (LedgeGrenade.VIEW_END - age) / 21.0).coerceIn(.0, 1.0)
        val blend = t * t * (3.0 - 2.0 * t)
        val aspect = if (cy > 0) cx / cy else 1.0
        val offset = (.52 * (mark - x) + 1.65).coerceIn(-2.9, 2.9)
        val back = maxOf(8.3, (9 - x - offset) * 1.64 / aspect - (44.0 - y)).coerceAtMost(12.5)
        east = x + offset * blend
        north = y
        behind = 4.3 + (back - 4.3) * blend
        eyeHeight = 2.72 + (2.87 + .20 * (back - 8.3)) * blend
        pitch = Math.toRadians(14.5 - 1.0 * blend)
        c = cos(pitch)
        s = sin(pitch)
    }

    /** Keep the hero and the crossing in the same north-facing view. On a
     * square screen a little more distance leaves both banks inside the frame. */
    fun crossing(x: Double, y: Double, age: Int) {
        val t = minOf(age / 14.0, (79 - age) / 20.0).coerceIn(.0, 1.0)
        val blend = t * t * (3.0 - 2.0 * t)
        val aspect = if (cy > 0) cx / cy else 1.0
        val back = maxOf(7.9, 10.6 / aspect, kotlin.math.abs(x) * 1.06 / aspect)
        east = x * (1.0 - .40 * blend)
        north = y
        behind = 4.3 + (back - 4.3) * blend
        eyeHeight = 2.72 + (2.78 + .19 * (back - 7.9)) * blend
        pitch = Math.toRadians(14.5 + 1.35 * blend)
        c = cos(pitch)
        s = sin(pitch)
    }

    /** Pull back over the actual formation. The view stays aligned with the stick
     * and uses the same camera rays for touch, effects, drawing and projection. */
    fun frame(x: Double, y: Double, group: EscortGait, held: Boolean) {
        if (!held && !overview) return follow(x, y)
        val opening = !overview
        retreat = (retreat + if (held) 1 else -1).coerceIn(0, 15)
        val t = retreat / 15.0
        val blend = t * t * (3.0 - 2.0 * t)
        val aspect = if (cy > 0) cx / cy else 1.0
        val length = group.front - group.rear
        val width = group.right - group.left
        // Include the hero even when the leading animal is ahead on the depot road.
        val reach = maxOf(5.8, 2.5 + .56 * length, (2.0 + .83 * width) / aspect)
        // Normal movement stays one-to-one. When a pair boards the truck the
        // remaining group can move the bounds by metres in a single tick.
        val center = (group.right + group.left) * .5
        val cameraNorth = group.rear - reach
        val height = 1.16 * reach
        groupEast = if (opening) center else center.coerceIn(groupEast - .25, groupEast + .25)
        groupCameraNorth = if (opening) cameraNorth else
            cameraNorth.coerceIn(groupCameraNorth - .38, groupCameraNorth + .38)
        groupHeight = if (opening) height else height.coerceIn(groupHeight - .26, groupHeight + .26)
        east = x + (groupEast - x) * blend
        north = y + (groupCameraNorth + reach - y) * blend
        behind = 4.3 + (reach - 4.3) * blend
        eyeHeight = 2.72 + (groupHeight - 2.72) * blend
        pitch = Math.toRadians(14.5 + 16.5 * blend)
        c = cos(pitch)
        s = sin(pitch)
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

    fun elevatedX(x: Double, y: Double, lift: Double) =
        (cx + (x - east) * focal / maxOf(.15, depth(y) - lift * s)).toFloat()
    fun elevatedY(y: Double, lift: Double) = (cy + ((eyeHeight - lift) * c - (y - north + behind) * s) *
        focal / maxOf(.15, depth(y) - lift * s)).toFloat()

    fun groundY(py: Float): Double {
        val slope = (py - cy) / focal
        return north - behind + eyeHeight * (c - slope * s) / maxOf(.001, s + slope * c)
    }

    fun groundX(px: Float, py: Float) = east + (px - cx) * depth(groundY(py)) / focal
}
