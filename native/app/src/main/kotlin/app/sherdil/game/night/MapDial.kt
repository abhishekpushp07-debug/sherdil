package app.sherdil.game.night

import app.sherdil.rules.Vec2
import kotlin.math.abs
import kotlin.math.hypot

/** All offsets are in the 720-short-side HUD space. The north-up frame never rotates. */
internal class MapDial {
    companion object {
        const val RADIUS = 80f
        const val RIM = 84f
        const val UNITS = RADIUS / MAP_COVER_RADIUS
    }

    var x = 0f
        private set
    var y = 0f
        private set
    var opacity = 1f
        private set
    var hasGoal = false
        private set
    var distant = false
        private set
    var goalX = 0f
        private set
    var goalY = 0f
        private set

    fun objective(from: Vec2, at: Vec2?) {
        hasGoal = at != null
        if (at == null) return
        goalX = ((at.x - from.x) * UNITS).toFloat()
        goalY = ((at.y - from.y) * UNITS).toFloat()
        val length = hypot(goalX, goalY)
        distant = length > RADIUS
        // Inset the centre just enough for the entire glyph to survive the aperture clip.
        val limit = RADIUS - 10f
        if (length > limit) {
            goalX *= limit / length
            goalY *= limit / length
        }
    }

    fun overlaps(cx: Float, cy: Float, halfWidth: Float, halfHeight: Float): Boolean {
        val dx = maxOf(0f, abs(cx - x) - halfWidth)
        val dy = maxOf(0f, abs(cy - y) - halfHeight)
        return dx * dx + dy * dy <= RIM * RIM
    }

    fun protect(cx: Float, cy: Float, halfWidth: Float, halfHeight: Float) {
        if (overlaps(cx, cy, halfWidth, halfHeight)) opacity = .15f
    }

    fun place(w: Float, h: Float, edges: EdgeWarnings): Boolean {
        opacity = 1f
        // Never take over the warning's touch rectangle. Prefer the same side on a wide phone.
        if (slot(104f, 216f, w, h, edges)) return true
        var inset = 0f
        for (i in 0 until edges.size) {
            val m = edges[i]
            if (m.x < w / 2) inset = maxOf(inset, m.x + m.halfWidth)
        }
        if (slot(inset + RIM + 8f, 216f, w, h, edges)) return true
        return slot(w - 234f, 268f, w, h, edges)
    }

    private fun slot(cx: Float, cy: Float, w: Float, h: Float, edges: EdgeWarnings): Boolean {
        x = cx
        y = cy
        if (abs(cx - w / 2) < RIM + 24f || cy + RIM > h - 357f) return false
        for (i in 0 until edges.size) {
            val m = edges[i]
            if (overlaps(m.x, m.y, m.halfWidth, m.halfHeight)) return false
        }
        return true
    }
}
