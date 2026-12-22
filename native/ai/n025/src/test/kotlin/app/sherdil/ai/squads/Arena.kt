package app.sherdil.ai.squads

import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/** Runs each seed by itself, three at a time, and answers in seed order. */
fun <T> eachSeed(seeds: LongRange, run: (Long) -> T): List<T> {
    val pool = Executors.newFixedThreadPool(3)
    try {
        return pool.invokeAll(seeds.map { seed -> Callable { run(seed) } }).map { it.get() }
    } finally {
        pool.shutdownNow()
    }
}

/**
 * Whether two standing men on level ground see each other. It is worked out apart from the game's own sight: a line
 * meets a box when their bounds overlap and the box has corners on both sides of the line.
 */
fun plainSight(world: World, a: Vec2, b: Vec2) = world.cover.none { it.kind.height.metres >= 1.6 && meets(a, b, it.shape as Shape.Box) }

private fun meets(a: Vec2, b: Vec2, box: Shape.Box): Boolean {
    if (maxOf(a.x, b.x) < box.x || minOf(a.x, b.x) > box.x + box.w || maxOf(a.y, b.y) < box.y || minOf(a.y, b.y) > box.y + box.h) return false
    val sides = listOf(box.x, box.x + box.w).flatMap { x -> listOf(box.y, box.y + box.h).map { y -> (b.x - a.x) * (y - a.y) - (b.y - a.y) * (x - a.x) } }
    return sides.min() <= 0.0 && sides.max() >= 0.0
}

/** Brings in every squad that is due as soon as it has a fair entry. In the game the director decides when. */
fun Rules.withArrivals() = with(Stage.DAMAGE) { world ->
    for (due in Squads.of(world).due) fairEntry(world, due)?.let { arrive(world, due, it) }
}
