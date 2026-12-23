package app.sherdil.game.night

import app.sherdil.rules.Weapon

/** Logical screen units. Leave the middle clear for the player from helmet to boots. */
internal data class AmmoPanel(val left: Float, val top: Float, val swapX: Float, val swapY: Float)

internal fun ammoPanel(w: Float, h: Float): AmmoPanel {
    val wide = w >= 1150f
    val left = if (wide) w * .5f - 330f else minOf(w * .5f - 128f, w - 530f)
    val top = h - 94f
    return if (wide) AmmoPanel(left, top, left, top - 77f)
        else AmmoPanel(left, top, w - 235f, 103f)
}

/** Side profile of the field rifle. Coordinates are local to the existing fire button. */
internal object InsasBadge {
    const val titleLeft = 76f
    const val titleWidth = 69f
    val title = Weapon.INSAS.fieldName.substringBefore(' ')
    fun titleScale(width: Float) = if (width > titleWidth) titleWidth / width else 1f

    fun outline(vertex: (Float, Float) -> Unit) {
        // Butt, receiver and rear sight.
        vertex(10f, 10f)
        vertex(21f, 10f)
        vertex(24f, 7f)
        vertex(25f, 7f)
        vertex(25f, 4f)
        vertex(28f, 4f)
        vertex(28f, 7f)
        vertex(39f, 7f)
        vertex(42f, 8f)
        // Raised front sight and exposed muzzle.
        vertex(55f, 8f)
        vertex(55f, 9f)
        vertex(61f, 9f)
        vertex(64f, 4f)
        vertex(66f, 4f)
        vertex(66f, 9f)
        vertex(70f, 9f)
        vertex(70f, 11f)
        vertex(55f, 11f)
        vertex(55f, 13f)
        vertex(40f, 13f)
        // Short magazine, canted grip and comb.
        vertex(42f, 22f)
        vertex(36f, 23f)
        vertex(34f, 14f)
        vertex(30f, 14f)
        vertex(27f, 21f)
        vertex(23f, 21f)
        vertex(25f, 14f)
        vertex(22f, 14f)
        vertex(12f, 18f)
        vertex(10f, 18f)
    }
}
