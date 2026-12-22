package app.sherdil.rules

internal fun positive(value: Double) = value.isFinite() && value > 0.0

/** Edges count as inside. A value that is not a number is always outside. */
operator fun Size.contains(point: Vec2) = point.x in 0.0..w && point.y in 0.0..h

/** Edges count as inside. */
operator fun Shape.contains(point: Vec2): Boolean {
    return when (this) {
        is Shape.Circle -> {
            val dx = point.x - x
            val dy = point.y - y
            dx * dx + dy * dy <= r * r
        }
        is Shape.Box -> point.x in x..x + w && point.y in y..y + h
    }
}

fun Shape.isSolid() = when (this) {
    is Shape.Circle -> positive(r)
    is Shape.Box -> positive(w) && positive(h)
}

fun Shape.fitsIn(size: Size) = when (this) {
    is Shape.Circle -> Vec2(x - r, y - r) in size && Vec2(x + r, y + r) in size
    is Shape.Box -> Vec2(x, y) in size && Vec2(x + w, y + h) in size
}
