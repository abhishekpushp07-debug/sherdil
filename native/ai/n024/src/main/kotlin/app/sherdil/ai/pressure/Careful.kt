package app.sherdil.ai.pressure

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.rules.Input
import app.sherdil.rules.Pilot
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI

/** He keeps this far beyond the edge of a circle, in metres, so his next step does not take him back in. */
private const val MARGIN = 0.5
private const val DIRECTIONS = 8
private const val FARTHEST_EXIT = 14

/**
 * A test player who follows another one, but runs out of a grenade's circle and stays ducked while rounds pin him.
 * He reads the grenades on the ground, which the screen shows as circles.
 */
fun careful(pilot: Pilot): Pilot = { world ->
    val circles = Pressure.of(world).grenades.map { it.landing }
    val here = world.soldier.pos
    when {
        circles.any { it.reaches(here) } -> wayOut(world, circles)
        pinned(world, world.soldier.id) -> pilot(world).copy(aad = true)
        else -> pilot(world)
    }
}

private fun Vec2.reaches(place: Vec2) = distance(this, place) <= Frag.RADIUS + MARGIN

/** He runs straight to the nearest place outside every circle, or round the walls when no straight way is free. */
private fun wayOut(world: World, circles: List<Vec2>): Input {
    val here = world.soldier.pos
    val grid = gridOf(world)
    val exits = (1..FARTHEST_EXIT).flatMap { metres -> (0 until DIRECTIONS).map { here + forward(it * 2 * PI / DIRECTIONS) * metres.toDouble() } }
        .filter { exit -> circles.none { it.reaches(exit) } }
    val next = exits.firstOrNull { grid.clear(here, it) }
        ?: exits.mapNotNull { findPath(grid, here, it) }.minByOrNull { it.metres }?.points?.get(1)
        ?: return Input()
    val way = (next - here) * (1 / distance(here, next))
    return Input(mx = way.x, my = way.y, stance = Stance.STAND)
}
