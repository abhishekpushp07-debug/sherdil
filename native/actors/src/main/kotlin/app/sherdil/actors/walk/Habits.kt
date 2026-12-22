package app.sherdil.actors.walk

/** From 0 to 1 with a soft start and a soft end. */
internal fun ease(t: Double): Double {
    val x = t.coerceIn(0.0, 1.0)
    return x * x * (3 - 2 * x)
}
