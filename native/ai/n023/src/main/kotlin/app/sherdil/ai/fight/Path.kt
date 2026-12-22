package app.sherdil.ai.fight

import app.sherdil.rules.Vec2
import app.sherdil.rules.distance

/** A way to walk, from the first point to the last in straight legs. */
class Path(val points: List<Vec2>) {
    val metres get() = points.zipWithNext(::distance).sum()
}

/** The shortest way round the cover, or null when there is none. */
fun findPath(grid: Grid, from: Vec2, to: Vec2): Path? = TODO("N023.02")
