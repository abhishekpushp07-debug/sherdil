package app.sherdil.game.night

import app.sherdil.rules.Foe
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import app.sherdil.rules.targetFactor
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Six reusable draw and touch records. Resolve equal ranges by ID, independent of spawn order. */
internal class EdgeWarnings {
    class Mark {
        lateinit var foe: Foe
        var metres = 0.0
        var angle = 0f
        var x = 0f
        var y = 0f
        var singleLineHalfWidth = 106f
        var halfWidth = 106f
        val stacked get() = halfWidth < singleLineHalfWidth
        val arrowOffset get() = halfWidth - 19f
        fun nameX(left: Boolean) = -halfWidth + if (left) 39f else 8f
        fun rangeX(left: Boolean) = halfWidth - if (left) 8f else 39f
        var halfHeight = 0f
    }

    companion object {
        const val TEXT_SIZE = 24f
        val rangeInk = 0xffffbba9.toInt()
        // Outer chevron and inset, inner padding, then the space between name and range.
        fun halfWidth(name: Float, range: Float) = maxOf(106f, (39f + name + 10f + range + 8f) / 2)
    }

    private val marks = Array(6) { Mark() }
    var size = 0
        private set

    operator fun get(i: Int) = marks[i]

    fun clear() { size = 0 }

    fun idAt(x: Float, y: Float): Long? = foeAt(x, y)?.id

    fun foeAt(x: Float, y: Float): Foe? {
        for (i in 0 until size) {
            val mark = marks[i]
            if (abs(mark.x - x) <= mark.halfWidth && abs(mark.y - y) <= mark.halfHeight) return mark.foe
        }
        return null
    }

    fun offer(foe: Foe, origin: Vec2, halfWidth: Float = 106f) {
        val metres = distance(origin, foe.pos)
        var i = 0
        while (i < size) {
            val other = marks[i]
            if (metres < other.metres || metres == other.metres && foe.id < other.foe.id) break
            i++
        }
        if (i == marks.size) return
        if (size < marks.size) size++
        val entry = marks[size - 1]
        for (slot in size - 1 downTo i + 1) marks[slot] = marks[slot - 1]
        marks[i] = entry
        entry.foe = foe
        entry.metres = metres
        entry.singleLineHalfWidth = halfWidth
    }

    fun place(origin: Vec2, yaw: Double, width: Float, height: Float) {
        var leftLanes = 0
        var rightLanes = 0
        for (i in 0 until size) {
            val mark = marks[i]
            val pos = mark.foe.pos
            val rad = atan2(pos.x - origin.x, origin.y - pos.y) - Math.toRadians(yaw)
            val left = sin(rad) < 0.0
            val taken = if (left) leftLanes else rightLanes
            val preferred = 2.5f - 2.5f * cos(rad).toFloat()
            var lane = -1
            for (slot in marks.indices) {
                if (taken and (1 shl slot) != 0) continue
                if (lane == -1 || abs(preferred - slot) < abs(preferred - lane)) lane = slot
            }
            if (left) leftLanes = leftLanes or (1 shl lane) else rightLanes = rightLanes or (1 shl lane)
            // Leave the upper three right lanes above Roll, below the Fold weapon switch.
            // The lower three sit beside Roll. On a square display put the range on a
            // second line to keep the centre of the screen free without shrinking text.
            val top = if (!left && width < 1150f) 183f else 124f
            val bottom = height - if (left) 364f else 297f
            val middle = if (left) (top + bottom) / 2 else minOf((top + bottom) / 2, bottom - 144f)
            val lower = lane >= 3
            val start = if (lower) middle else top
            val pitch = ((if (lower) bottom else middle) - start) / 3
            mark.halfHeight = minOf(25f, pitch / 2 - 2f)
            mark.angle = Math.toDegrees(rad).toFloat()
            val margin = if (!left && lower) 141f else 12f
            mark.halfWidth = minOf(mark.singleLineHalfWidth, (width / 2 - margin - 18f) / 2)
            val inset = mark.halfWidth + margin
            mark.x = if (left) inset else width - inset
            mark.y = start + (lane % 3 + .5f) * pitch
        }
    }
}

/** Keep the identity from pointer down. The bearing is known even if the shot is no longer legal. */
internal fun NightSession.faceWarning(id: Long, camera: ChaseCamera) {
    if (world.status != Status.PLAYING || id !in warnings) return
    val foe = world.foe(id)?.takeIf { it.hostile } ?: return
    camera.face(foe.pos.x, foe.pos.y)
    val man = world.soldier
    val gun = man.gun
    val inReach = gun != null && id in world.visible &&
        distance(man.pos, foe.pos) <= gun.weapon.sight.limit && targetFactor(world, man, foe) > 0.0
    target(if (inReach) id else null)
}
