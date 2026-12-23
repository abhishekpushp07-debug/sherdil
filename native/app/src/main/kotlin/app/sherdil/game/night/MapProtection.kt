package app.sherdil.game.night

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Body
import app.sherdil.rules.Stance
import app.sherdil.rules.World
import app.sherdil.rules.canSee
import app.sherdil.rules.eyes
import app.sherdil.rules.hostile
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Emit projected bounds in the same logical units as the HUD panels. */
internal inline fun forEachProtectedFigure(
    world: World,
    camera: ChaseCamera,
    scale: Float,
    protect: (cx: Float, cy: Float, halfWidth: Float, halfHeight: Float) -> Unit,
) {
    if (!scale.isFinite() || scale <= 0f) return
    val soldier = world.soldier
    camera.protectFigure(soldier, scale, null, protect)
    val target = soldier.aim.target?.let(world::foe) ?: return
    if (!target.hostile || target.id !in world.visible || !canSee(world, soldier, target)) return
    val reticle = if (soldier.gun == null) null else camera.projectFigure(target)
    camera.protectFigure(target, scale, reticle, protect)
}

private inline fun ChaseCamera.protectFigure(
    body: Body,
    scale: Float,
    reticle: ScreenPoint?,
    protect: (cx: Float, cy: Float, halfWidth: Float, halfHeight: Float) -> Unit,
) {
    val (x, z) = body.pos
    val snow = snowHeight(z)
    val foot = snow + body.raised
    val crown = snow + body.eyes + .2
    val centre = project(x, (foot + crown) / 2.0, z)
    if (centre.depth <= 0.0 || !centre.x.isFinite() || !centre.y.isFinite()) return

    // Project a stance-sized volume so the shoulder and feet are protected
    // even when the camera yaw or pitch makes a vertical line too narrow.
    val prone = if (body.stance == Stance.PRONE) .85 else 0.0
    val width = BODY_RADIUS + prone * abs(sin(body.heading))
    val length = BODY_RADIUS + prone * abs(cos(body.heading))
    var left = centre.x
    var right = centre.x
    var top = centre.y
    var bottom = centre.y
    for (corner in 0..7) {
        val px = if (corner and 1 == 0) x - width else x + width
        val py = if (corner and 2 == 0) foot else crown
        val pz = if (corner and 4 == 0) z - length else z + length
        val point = project(px, py, pz)
        if (point.depth <= 0.0) continue
        left = minOf(left, point.x)
        right = maxOf(right, point.x)
        top = minOf(top, point.y)
        bottom = maxOf(bottom, point.y)
    }
    if (reticle != null && reticle.depth > 0.0) {
        // Include the outer settle ring and stroke at the widest sight setting.
        val edge = (FieldReticle.LOW.radius + 10f) * scale
        left = minOf(left, reticle.x - edge)
        right = maxOf(right, reticle.x + edge)
        top = minOf(top, reticle.y - edge)
        bottom = maxOf(bottom, reticle.y + edge)
    }
    protect((left + right) / (2f * scale), (top + bottom) / (2f * scale),
        (right - left) / (2f * scale), (bottom - top) / (2f * scale))
}
