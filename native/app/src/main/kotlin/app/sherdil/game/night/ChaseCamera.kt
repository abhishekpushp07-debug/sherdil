package app.sherdil.game.night

import app.sherdil.game.expedition.framing
import app.sherdil.firstnight.NightView
import app.sherdil.game.layout.LayoutClass
import app.sherdil.game.layout.layoutClass
import app.sherdil.rules.*
import kotlin.math.*

// Visual snow joins the centres of each 0.5 m high, 3 m deep mission terrace.
// The authored ground remains authoritative for hits, pickups and sight.
internal fun snowHeight(z: Double) = ((142.5 - z) / 6.0).coerceIn(0.0, 4.0)

internal data class ScreenPoint(val x: Float, val y: Float, val depth: Double)

/** One camera basis for the 3D lens, projected objectives and the touch surface.
 * East is +x and south is +z. North is zero degrees, turning clockwise.
 */
internal class ChaseCamera : ShotLens {
    var revision = 0L
        private set
    var yawDegrees = 328.0
        private set
    private var pitchDegrees = -180.0 / 19.0
    override var eyeX = 0.0
        private set
    override var eyeY = 0.0
        private set
    override var eyeZ = 0.0
        private set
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
    private var normalFocal = 1.0
    private var normalFov = 46.0
    private val optic = FieldOptic()
    private var landscape = false
    private val posture = LowStancePose()
    private val coverLook = CoverLook()
    private val glance = FlareLook()
    val assistance = AssistedYaw()
    var fov = 46.0
        private set
    override val forwardX get() = sinYaw * cosPitch
    override val forwardY get() = sinPitch
    override val forwardZ get() = -cosYaw * cosPitch

    fun resize(width: Int, height: Int) {
        require(width > 0 && height > 0)
        landscape = layoutClass(width, height) == LayoutClass.LANDSCAPE
        // The first wide view places the armoury left of the helmet and the summit
        // clear of health. A later surface change must never steer an existing look.
        if (cx == 0.0 && revision == 0L && landscape) yawDegrees = 335.0
        cx = width * 0.5
        cy = height * 0.5
        normalFov = framing(width, height).degrees
        normalFocal = cy / tan(Math.toRadians(normalFov / 2))
        setLens()
    }

    private fun setLens() {
        val gain = max(glance.gain, optic.gain)
        focal = normalFocal * gain
        fov = if (gain == 1.0) normalFov else Math.toDegrees(2 * atan(cy / focal))
    }

    fun turn(rightDegrees: Double, upDegrees: Double) {
        if (!rightDegrees.isFinite() || !upDegrees.isFinite()) return
        if (rightDegrees == 0.0 && upDegrees == 0.0) return
        interruptGlance()
        optic.interrupt()
        assistance.cancel()
        revision++
        yawDegrees = (yawDegrees + rightDegrees).mod(360.0)
        pitchDegrees = (pitchDegrees + upDegrees).coerceIn(-44.0, 8.0)
    }

    fun face(x: Double, z: Double) {
        if (!x.isFinite() || !z.isFinite() || (x == foot.x && z == foot.y)) return
        interruptGlance()
        optic.select()
        assistance.cancel()
        revision++
        yawDegrees = Math.toDegrees(atan2(x - foot.x, foot.y - z)).mod(360.0)
        pitchDegrees = -180.0 / 19.0
    }

    fun select(world: World, foe: Foe) {
        interruptGlance()
        optic.select()
        assistance.cancel()
        val point = projectFigure(foe)
        // Compare projected pixels at their own precision so that both
        // boundary pixels still belong to the middle third.
        if (point.depth > 0 && (point.x < (2 * cx / 3).toFloat() || point.x > (4 * cx / 3).toFloat())) {
            assistance.begin(world, foe)
        }
    }

    fun interruptGlance() = glance.interrupt()

    fun follow(world: World, view: NightView? = null, lastHit: Long = -1L) {
        val soldier = world.soldier
        val cue = glance.advance(world, view, lastHit, assistance.turning || assistance.reducedMotion,
            yawDegrees, pitchDegrees)
        if (cue) pitchDegrees = glance.pitch
        val yawStep = if (cue) glance.yaw else assistance.advance(world, yawDegrees)
        if (yawStep != yawDegrees) {
            yawDegrees = yawStep
            revision++
        }
        posture.observe(world)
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
        // Ease into the signal room from all sides, including the east stair.
        // For the larger armoury, track the north entry aisle so the full gable
        // remains in view along the bank and the lens clears the lintel at the door.
        val dx = max(0.0, abs(foot.x - 84.0) - 3.0)
        val dz = max(0.0, abs(foot.y - 96.0) - 3.0)
        val across = max(0.0, abs(foot.x - 54.3) - .35)
        val along = max(0.0, abs(foot.y - 94.5) - 2.8)
        val distance = min(sqrt(dx * dx + dz * dz) / 7.6, sqrt(across * across + along * along) / 5.6)
        val u = max(0.0, 1.0 - distance)
        val room = u * u * (3.0 - 2.0 * u)
        val inside = Math.toRadians(7.0 - look)
        // Follow the drop onto the elbows on the stance clock. Shorten the
        // outside boom and lower its pivot without changing the look angle.
        // Keep the interior clearance and the existing field of view.
        val low = posture.prone
        val normalPivot = .90 - .48 * low
        val boom = 1.0 - .30 * low * (1.0 - room)
        val normalReach = boom * (yardReach + room * (4.25 * cos(inside) - yardReach))
        val normalLift = boom * (yardLift + room * (4.25 * sin(inside) - yardLift))
        val shoulder = altitude + 1.98 - 1.26 * low
        if (cy > 0) {
            val scale = min(cx, cy) / 360.0
            optic.observe(world, sinYaw, cosYaw, normalReach, shoulder, normalFocal / scale,
                2 * cx / scale, assistance.turning || cue || glance.gain > 1.0)
            setLens()
        }
        val blend = optic.blend
        // Pivot the close view around the shooting shoulder. Retain the
        // player's exact look angle. On a Fold allow more space beside the gun.
        val peek = coverLook.advance(world) * (1 - blend) * (1 - room) * (1 - low)
        val pivot = normalPivot + .56 * peek
        val closePitch = Math.toRadians(look)
        val arm = if (landscape) 1.51 else 1.80
        val reach = normalReach + (arm * cos(closePitch) - normalReach) * peek
        val lift = normalLift + (-arm * sin(closePitch) - normalLift) * peek
        val shift = optic.shoulderSide(normalReach) * blend + (if (landscape) .61 else .50) * peek
        eyeX = foot.x - sinYaw * reach + cosYaw * shift
        eyeZ = foot.y + cosYaw * reach + sinYaw * shift
        eye = Vec2(eyeX, eyeZ)
        val raised = altitude + pivot + lift
        val desired = raised + (shoulder - raised) * blend
        val outside = hypot(eyeX - eyeX.coerceIn(0.0,world.size.w), eyeZ - eyeZ.coerceIn(0.0,world.size.h))
        // The first 7 m outside the perimeter stay level. Keep the longer yard boom clear
        // of the apron as the orbit passes beyond that band.
        val rim = max(0.0, outside - 6.0)
        eyeY = max(desired, snowHeight(eyeZ) + 0.75 + .55 * rim * rim)
        val corrected = Math.toRadians(look) + (atan2(lift, reach) - atan2(eyeY - altitude - pivot, reach))
        val pitch = corrected + (optic.tilt - corrected) * blend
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
        if (id == -3L) return eyeY < 6.25 || crossing(foot, eye, ARMOURY) == null
        if (id <= 0) return true
        val piece = world.cover.firstOrNull { it.id == id } ?: return false
        // Keep all extant bunker surfaces in the depth pass. Only the section
        // between lens and shoulders is clipped in valley.mat. A single wall can
        // span most of the image and must not switch off at a doorway.
        if (id in 230L..233L && piece.kind == CoverKind.HUT_WALL) return true
        val t = crossing(foot, eye, piece.shape) ?: return true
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
