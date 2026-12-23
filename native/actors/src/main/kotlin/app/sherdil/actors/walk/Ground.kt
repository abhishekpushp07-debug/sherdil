package app.sherdil.actors.walk

import app.sherdil.rules.Action
import app.sherdil.rules.Body
import app.sherdil.rules.CoverHeight
import app.sherdil.rules.Soldier
import app.sherdil.rules.Terrain
import app.sherdil.rules.World

/**
 * The ground as this body's boots find it. Stairs that are drawn on top of the map belong in here. They then count in the
 * height, and [floorUnder] leaves them out.
 */
internal fun World.ground(@Suppress("UNUSED_PARAMETER") body: Body): Terrain = terrain

/**
 * How far his floor is above that ground. The rules lift him onto low cover while he climbs over it, but how he gets up there is shown
 * by [Over].
 */
internal fun floorUnder(body: Body) = if ((body as? Soldier)?.action is Action.Climb && body.raised == CoverHeight.LOW.metres) 0.0 else body.raised
