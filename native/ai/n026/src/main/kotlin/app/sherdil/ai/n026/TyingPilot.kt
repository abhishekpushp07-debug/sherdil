package app.sherdil.ai.n026

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.rules.Input
import app.sherdil.rules.Pilot
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import app.sherdil.rules.minus
import app.sherdil.rules.times

/** A prisoner farther away than this is not worth the walk. */
private const val ERRAND = 20.0

/** A corner this near is behind him already. */
private const val AT_CORNER = 0.2

/** Walks to every prisoner he sees nearby and ties him, while no enemy is in sight. Otherwise the other pilot plays. */
fun tyingPilot(base: Pilot): Pilot = { world -> errand(world) ?: base(world).copy(tie = false) }

private fun errand(world: World): Input? {
    val seen = world.visible.mapNotNull(world::foe)
    if (seen.any { it.hostile }) return null
    if (inReach(world) != null) return Input(tie = true)
    val here = world.soldier.pos
    val corner = seen.filter { it.surrendered && it.hp > 0.0 && distance(it.pos, here) <= ERRAND }
        .sortedBy { distance(it.pos, here) }
        .firstNotNullOfOrNull { nextCorner(world, here, it.pos) } ?: return null
    val way = (corner - here) * (1 / distance(corner, here))
    return Input(mx = way.x, my = way.y, tie = true)
}

/** The next point to walk straight to, or null when no path leads there. */
internal fun nextCorner(world: World, from: Vec2, to: Vec2) =
    findPath(gridOf(world), from, to)?.points?.find { distance(it, from) > AT_CORNER }
