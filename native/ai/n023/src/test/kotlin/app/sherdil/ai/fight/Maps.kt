package app.sherdil.ai.fight

import app.sherdil.ai.minds.Mind
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Rng
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.minus
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.distance
import app.sherdil.rules.slide
import kotlin.test.assertTrue

/** A map with nothing on it but the given cover. */
fun map(w: Double, h: Double, vararg cover: Pair<CoverKind, Shape>): World =
    Scenario("test", Size(w, h), Vec2(0.5, 0.5), cover.map { (kind, shape) -> ScenarioCover(kind, shape) }).world(seed = 1)

fun World.bandookchi(x: Double, y: Double): Foe = foe(addFoe(FoeKind.BANDOOKCHI, Vec2(x, y)))!!

fun World.piece(kind: CoverKind): Cover = cover.first { it.kind == kind }

/** Walks the path with the rules' own feet and fails if anything stands in the way. */
fun assertWalkable(world: World, path: Path) {
    var at = path.points.first()
    for (point in path.points.drop(1)) {
        val moved = slide(world, at, point - at)
        // Any push sideways leaves him beside the point. Rounding may move a man who only brushes the cover.
        assertTrue(distance(moved.end, point) < 1e-5, "He bumps into cover between $at and $point and ends at ${moved.end}")
        at = moved.end
    }
}

fun randomMap(seed: Long): World {
    val rng = Rng(seed)
    return map(27.0, 24.0, *Array(90) {
        val x = rng.between(1.0, 24.0)
        val y = rng.between(0.0, 21.0)
        val shape = if (rng.next() < 0.3) Shape.Circle(x + 1, y + 1, rng.between(0.2, 1.0)) else Shape.Box(x, y, rng.between(0.1, 3.0), rng.between(0.1, 3.0))
        CoverKind.BRICK_WALL to shape
    })
}

/** A map as large as the largest operation, with 200 walls that leave long ways round. */
fun largeMap(foes: Int): World {
    val rng = Rng(5)
    val world = map(160.0, 220.0, *Array(200) {
        val long = rng.between(3.0, 14.0)
        val shape = if (rng.next() < 0.5) Shape.Box(rng.between(2.0, 145.0), rng.between(2.0, 217.0), long, 0.6)
        else Shape.Box(rng.between(2.0, 158.0), rng.between(2.0, 205.0), 0.6, long)
        CoverKind.BRICK_WALL to shape
    })
    val grid = gridOf(world)
    repeat(foes) {
        val at = generateSequence { Vec2(rng.between(1.0, 159.0), rng.between(1.0, 219.0)) }.first { grid.clear(it, it) }
        world.bandookchi(at.x, at.y)
    }
    return world
}

val corner = Vec2(155.5, 215.5)

fun searching(world: World) = Fighting.attach(world).also { it.refresh(world) }

fun Fighting.pathOf(foe: Foe) = this[foe].route.path?.points

val fight = Rules.EMPTY.withFighting()

/** He fights, and this is the last place he knew. Only the minds may write this in the game, so a test must force it. */
fun World.believes(foe: Foe, lastKnown: Vec2) {
    fun write(field: String, value: Any?) = Mind::class.java.getDeclaredField(field).also { it.isAccessible = true }.set(mindOf(this, foe), value)
    write("state", State.Combat(lastKnown))
    // Or else he counts as lost a second later.
    write("ticksLeft", null)
}
