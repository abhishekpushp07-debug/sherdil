package app.sherdil.firstnight.replay

import app.sherdil.rules.Vec2
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI

/**
 * A finger on the stick, turned into a direction on the map for Input. A recording then never needs to know where the
 * camera looked. The camera's heading is in radians clockwise from north.
 */
fun push(right: Double, up: Double, camera: Double): Vec2 = forward(camera) * up + forward(camera + PI / 2) * right
