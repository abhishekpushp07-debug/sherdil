package app.sherdil.ai.pressure

import app.sherdil.ai.fight.gridOf
import app.sherdil.rules.Input
import app.sherdil.rules.Pilot
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.forward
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

/** He runs to the nearest place outside every circle that he can reach in a straight line. */
private fun wayOut(world: World, circles: List<Vec2>): Input {
    val here = world.soldier.pos
    val grid = gridOf(world)
    for (metres in 1..FARTHEST_EXIT) for (direction in 0 until DIRECTIONS) {
        val way = forward(direction * 2 * PI / DIRECTIONS)
        val exit = here + way * metres.toDouble()
        if (circles.none { it.reaches(exit) } && grid.clear(here, exit)) return Input(mx = way.x, my = way.y, stance = Stance.STAND)
    }
    return Input()
}
