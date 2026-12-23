package app.sherdil.actors.walk

import app.sherdil.rules.Action
import app.sherdil.rules.Body
import app.sherdil.rules.CoverHeight
import app.sherdil.rules.Soldier
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.treadTop
import kotlin.math.abs

/** The ground as this body's boots find it. On stairs, landings and roofs it is the tread or floor under them that belongs to his own height. */
internal fun World.ground(body: Body): Terrain = if (decks.isEmpty()) terrain else Decked(this, body.raised)

/** A floor farther than this above or below him is none that he could step to: the yard below a roof, or the roof over a room. */
private const val OTHER_FLOOR = 1.0

/** The rules move him up a stair evenly, but a boot stands on a flat tread. Past the edge of a roof his own floor goes on, so nothing pulls him down. */
private class Decked(private val world: World, private val near: Double) : Terrain {
    override fun height(at: Vec2) = world.terrain.height(at) + world.treadTop(at, near).let { if (abs(it - near) > OTHER_FLOOR) near else it }
    override fun surface(at: Vec2) = world.terrain.surface(at)
}

/**
 * How far his floor is above that ground: never at all on a deck, which is ground already. The rules lift him onto low cover while he climbs
 * over it, but how he gets up there is shown by [Over].
 */
internal fun World.floorUnder(body: Body) = when {
    decks.isNotEmpty() || (body as? Soldier)?.action is Action.Climb && body.raised == CoverHeight.LOW.metres -> 0.0
    else -> body.raised
}
