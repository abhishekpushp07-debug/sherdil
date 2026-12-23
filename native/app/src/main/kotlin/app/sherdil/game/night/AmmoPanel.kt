package app.sherdil.game.night

/** Logical screen units. Leave the middle clear for the player from helmet to boots. */
internal data class AmmoPanel(val left: Float, val top: Float, val swapX: Float, val swapY: Float)

internal fun ammoPanel(w: Float, h: Float): AmmoPanel {
    val wide = w >= 1150f
    val left = if (wide) w * .5f - 330f else minOf(w * .5f - 128f, w - 530f)
    val top = h - 94f
    return if (wide) AmmoPanel(left, top, left, top - 77f)
        else AmmoPanel(left, top, w - 235f, 103f)
}
