package app.sherdil.game.night

import kotlin.math.abs

internal object FieldLabel {
    val text = 0xfff8f4e5.toInt()
    val backing = 0xc9142228.toInt()
    const val moveSize = 24f
    const val distanceSize = 24f
    const val buttonSize = 24f
    const val promptSize = 24f
    // Both offsets are relative to the centre of the round button.
    const val symbolY = -16f
    const val buttonBaseline = 26f
    const val above = 24f
    const val below = 9f

    fun halfWidth(textWidth: Float) = textWidth / 2 + 7f

    // At the Fold opening the diamond sits just above the helmet. Put its caption on top.
    fun distanceBaseline(x: Float, y: Float, width: Float) =
        if (y > 230f && abs(x - width * .5f) < 82f) y - 32f else y + 46f
}
