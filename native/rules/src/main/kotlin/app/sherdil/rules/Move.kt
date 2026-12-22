package app.sherdil.rules

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/** Half the width of the soldier's body in metres. */
const val BODY_RADIUS = 0.35

/** Radians clockwise from north. The strict version gives the same bits on every machine. */
fun headingOf(x: Double, y: Double) = StrictMath.atan2(x, -y)

/** Turns whatever the stick reported into a push of length 1 or less. */
internal fun readControls(world: World) {
    val asked = world.controls
    val x = asked.mx.takeIf(Double::isFinite) ?: 0.0
    val y = asked.my.takeIf(Double::isFinite) ?: 0.0
    // Scale before squaring, so the largest finite values stay finite.
    val scale = max(1.0, max(abs(x), abs(y)))
    val length = max(1.0, sqrt(x / scale * (x / scale) + y / scale * (y / scale)))
    world.controls = asked.copy(mx = x / scale / length, my = y / scale / length)
}

internal fun move(world: World) {
    val (mx, my) = world.controls
    val push = sqrt(mx * mx + my * my)
    if (push == 0.0) return
    val soldier = world.soldier
    val step = Player.WALK * DT / push
    soldier.heading = headingOf(mx, my)
    soldier.pos = Vec2(
        keepIn(soldier.pos.x + mx * step, world.size.w),
        keepIn(soldier.pos.y + my * step, world.size.h),
    )
}

private fun keepIn(position: Double, size: Double) =
    if (size < 2 * BODY_RADIUS) size / 2 else position.coerceIn(BODY_RADIUS, size - BODY_RADIUS)
