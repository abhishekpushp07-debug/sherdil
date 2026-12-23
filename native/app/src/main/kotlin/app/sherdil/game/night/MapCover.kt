package app.sherdil.game.night

import app.sherdil.rules.Shape
import app.sherdil.rules.World

internal const val MAP_COVER_RADIUS = 40.0

/**
 * Visits live footprints that intersect the map aperture, in metres from the soldier.
 * East is positive x and south is positive y. Apply the shared circular clip when displaying them.
 */
internal inline fun World.forEachMapCover(
    circle: (east: Double, south: Double, radius: Double) -> Unit,
    box: (left: Double, top: Double, right: Double, bottom: Double) -> Unit,
) {
    val origin = soldier.pos
    val floor = soldier.raised
    val pieces = cover
    for (index in pieces.indices) {
        val piece = pieces[index]
        if (piece.kind.height.metres <= floor) continue
        when (val shape = piece.shape) {
            is Shape.Circle -> {
                val east = shape.x - origin.x
                val south = shape.y - origin.y
                val reach = MAP_COVER_RADIUS + shape.r
                if (east * east + south * south <= reach * reach) circle(east, south, shape.r)
            }
            is Shape.Box -> {
                val left = shape.x - origin.x
                val top = shape.y - origin.y
                val right = left + shape.w
                val bottom = top + shape.h
                val nearX = maxOf(0.0, left, -right)
                val nearY = maxOf(0.0, top, -bottom)
                if (nearX * nearX + nearY * nearY <= MAP_COVER_RADIUS * MAP_COVER_RADIUS) {
                    box(left, top, right, bottom)
                }
            }
        }
    }
}
