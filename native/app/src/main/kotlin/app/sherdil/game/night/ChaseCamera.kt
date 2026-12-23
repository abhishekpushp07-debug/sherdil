package app.sherdil.game.night

import app.sherdil.rules.*
import kotlin.math.*

// Visual snow joins the centres of each 0.5 m high, 3 m deep mission terrace.
// The authored ground remains authoritative for hits, pickups and sight.
internal fun snowHeight(z: Double) = ((142.5 - z) / 6.0).coerceIn(0.0, 4.0)

internal data class ScreenPoint(val x: Float, val y: Float, val depth: Double)

/** One camera basis for the 3D lens, projected objectives and the touch surface.
 * East is +x and south is +z. North is zero degrees, turning clockwise.
 */
internal class ChaseCamera {
    var revision = 0L
        private set
    var yawDegrees = 328.0
        private set
    private var pitchDegrees = -180.0 / 19.0
    var eyeX = 0.0
        private set
    var eyeY = 0.0
        private set
    var eyeZ = 0.0
        private set
    // The four signal walls never move. Only the lens gets a clearance margin,
    // built once from each authored footprint, outside the rules and visibility model.
    private val paddedWalls = arrayOfNulls<Shape.Box>(4)
    private var foot = Vec2(0.0, 0.0)
    private var altitude = 0.0
    private var eye = foot
    private var sinYaw = 0.0
    private var cosYaw = 1.0
    private var sinPitch = 0.0
    private var cosPitch = 1.0
    private var cx = 0.0
    private var cy = 0.0
    private var focal = 1.0
    private var landscape = false
    var fov = 46.0
        private set
    val forwardX get() = sinYaw * cosPitch
    val forwardY get() = sinPitch
    val forwardZ get() = -cosYaw * cosPitch

    fun resize(width: Int, height: Int) {
        require(width > 0 && height > 0)
        landscape = width >= height * 1.3
        // The first wide view places the armoury left of the helmet and the summit
        // clear of health. A later surface change must never steer an existing look.
        if (cx == 0.0 && revision == 0L && landscape) yawDegrees = 335.0
        cx = width * 0.5
        cy = height * 0.5
        fov = if (landscape) 46.0 else 54.0
        focal = cy / tan(Math.toRadians(fov / 2))
    }

    fun turn(rightDegrees: Double, upDegrees: Double) {
        if (!rightDegrees.isFinite() || !upDegrees.isFinite()) return
        if (rightDegrees == 0.0 && upDegrees == 0.0) return
        revision++
        yawDegrees = (yawDegrees + rightDegrees).mod(360.0)
        pitchDegrees = (pitchDegrees + upDegrees).coerceIn(-44.0, 8.0)
    }

    fun face(x: Double, z: Double) {
        if (!x.isFinite() || !z.isFinite() || (x == foot.x && z == foot.y)) return
        revision++
        yawDegrees = Math.toDegrees(atan2(x - foot.x, foot.y - z)).mod(360.0)
        pitchDegrees = -180.0 / 19.0
    }

    fun follow(world: World) {
        val soldier = world.soldier
        foot = soldier.pos
        altitude = snowHeight(foot.y) + soldier.raised
        val yaw = Math.toRadians(yawDegrees)
        sinYaw = sin(yaw)
        cosYaw = cos(yaw)
        // Pull back as the approach opens onto the yard. The hall and the entrance are then
        // visible together. The six metre approach keeps the player readable against the snow.
        val close = ((foot.y - 112.0) / 20.0).coerceIn(0.0, 1.0).let { it * it * (3 - 2 * it) }
        // The narrower landscape lens needs extra sky at the foot of the climb.
        // Ease back to the common angle before the first cover, independent of frame rate.
        val entry = if (landscape) ((foot.y - 132.0) / 6.0).coerceIn(0.0, 1.0) else 0.0
        val look = (pitchDegrees + 12.0 * close + 4.0 * entry * entry * (3 - 2 * entry)).coerceAtMost(8.0)
        val down = Math.toRadians(10.0 - look)
        val delta = Math.toRadians(-180.0 / 19.0 - look)
        val yardReach = (1 - close) * (10.1 * cos(delta) - 3.75 * sin(delta)) + close * 6.7 * cos(down)
        val yardLift = (1 - close) * (3.75 * cos(delta) + 10.1 * sin(delta)) + close * 6.7 * sin(down)
        // Ease into the six-metre signal room from any side, including the east stair.
        // The boom follows the soldier's position independently of look gestures and
        // the room/roof switch. A shorter boom needs less tilt to keep both boots in view.
        val dx = max(0.0, abs(foot.x - 84.0) - 3.0)
        val dz = max(0.0, abs(foot.y - 96.0) - 3.0)
        val u = max(0.0, 1.0 - sqrt(dx * dx + dz * dz) / 7.6)
        val room = u * u * (3.0 - 2.0 * u)
        val inside = Math.toRadians(7.0 - look)
        val reach = yardReach + room * (4.25 * cos(inside) - yardReach)
        val lift = yardLift + room * (4.25 * sin(inside) - yardLift)
        eyeX = foot.x - sinYaw * reach
        eyeZ = foot.y + cosYaw * reach
        eye = Vec2(eyeX, eyeZ)
        val desired = altitude + 0.90 + lift
        val outside = hypot(eyeX - eyeX.coerceIn(0.0,world.size.w), eyeZ - eyeZ.coerceIn(0.0,world.size.h))
        // The first 7 m outside the perimeter stay level. Keep the longer yard boom clear
        // of the apron as the orbit passes beyond that band.
        val rim = max(0.0, outside - 6.0)
        eyeY = max(desired, snowHeight(eyeZ) + 0.75 + .55 * rim * rim)
        val corrected = atan2(lift, reach) - atan2(eyeY - altitude - .90, reach)
        val pitch = Math.toRadians(look) + corrected
        sinPitch = sin(pitch)
        cosPitch = cos(pitch)
    }

    fun project(x: Double, y: Double, z: Double): ScreenPoint {
        val dx = x - eyeX
        val dy = y - eyeY
        val dz = z - eyeZ
        val along = sinYaw * dx - cosYaw * dz
        val depth = along * cosPitch + dy * sinPitch
        val scale = focal / max(0.01, abs(depth))
        return ScreenPoint((cx + (dx * cosYaw + dz * sinYaw) * scale).toFloat(),
            (cy - (dy * cosPitch - along * sinPitch) * scale).toFloat(), depth)
    }

    // Cut away only the pieces between the player and lens. AI visibility stays authoritative.
    fun showPiece(id: Long, world: World): Boolean {
        if (id == -2L) {
            // Preserve the ceiling, lamp and cornice when looking under the lintel.
            // Looking down from above it still cuts away the complete overhead batch.
            return world.soldier.raised > 0 || eyeY < 6.25 || crossing(foot, eye, SIGNAL) == null
        }
        if (id == -3L) return crossing(foot, eye, ARMOURY) == null
        if (id <= 0) return true
        val piece = world.cover.firstOrNull { it.id == id } ?: return false
        val footprint = piece.shape
        val occluder = if (id in 230L..233L && footprint is Shape.Box) {
            val slot = (id - 230L).toInt()
            val margin = .27 // Shoulders and projecting jambs, less than the 35 cm body radius.
            paddedWalls[slot] ?: Shape.Box(footprint.x - margin, footprint.y - margin,
                footprint.w + 2 * margin, footprint.h + 2 * margin).also { paddedWalls[slot] = it }
        } else footprint
        val t = crossing(foot, eye, occluder) ?: return true
        val base = when (val shape = piece.shape) {
            is Shape.Circle -> shape.y
            is Shape.Box -> (foot.y + (eye.y - foot.y) * t).coerceIn(shape.y, shape.y + shape.h)
        }
        val top = snowHeight(base) + piece.kind.height.metres
        return altitude + 0.65 + t * (eyeY - altitude - 0.65) > top + 0.1
    }

    private companion object {
        val SIGNAL = Shape.Box(81.0, 93.0, 6.0, 6.0)
        val ARMOURY = Shape.Box(49.5, 92.0, 9.0, 8.0)
    }
}
