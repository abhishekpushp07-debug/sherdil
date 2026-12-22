package app.sherdil.ai.pressure

import app.sherdil.rules.Vec2
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs

private const val FRONT_HALF_ANGLE = PI / 3

/** Whether a man at a place, facing this way, has the point in the 120 degrees before him. His own place counts as before him. */
fun inFrontArc(at: Vec2, facing: Double, point: Vec2) =
    point == at || abs(turn(facing, headingOf(point - at))) <= FRONT_HALF_ANGLE
