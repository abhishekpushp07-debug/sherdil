package app.sherdil.firstnight.loss

import app.sherdil.rules.Shape
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.headingOf
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs

// N012 owns these questions. Its guard and its insideArc replace this file once they are merged.

/** Metres from a piece within which the soldier uses it, from N012.02. */
internal const val COVER_REACH = 0.8

/** The protected arc reaches this far to either side of the cover's facing, from N012.04. */
private const val HALF_ARC = PI / 3

internal val Soldier.ducked get() = stance != Stance.STAND

internal fun nearestPoint(shape: Shape, to: Vec2): Vec2 = when (shape) {
    is Shape.Circle -> {
        val away = to - Vec2(shape.x, shape.y)
        if (away.length <= shape.r) to else Vec2(shape.x, shape.y) + away * (shape.r / away.length)
    }
    is Shape.Box -> Vec2(to.x.coerceIn(shape.x, shape.x + shape.w), to.y.coerceIn(shape.y, shape.y + shape.h))
}

/** Cover faces from the man to its nearest point. A man inside the piece has no exposed side. */
internal fun insideArc(cover: Shape, man: Vec2, from: Vec2): Boolean {
    val facing = nearestPoint(cover, man) - man
    return facing.length == 0.0 || abs(turn(headingOf(facing), headingOf(from - man))) <= HALF_ARC
}
