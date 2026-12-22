package app.sherdil.ai.fight

import app.sherdil.rules.Foe
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

enum class Walk { WALKING, ARRIVED, STUCK }

/** One tick of walking towards a place, round whatever stands in the way. Speed is in metres per second. */
fun followPath(world: World, foe: Foe, to: Vec2, speed: Double): Walk = TODO("N023.05")
