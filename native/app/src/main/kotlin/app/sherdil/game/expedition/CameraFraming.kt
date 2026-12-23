package app.sherdil.game.expedition

import app.sherdil.game.layout.LayoutClass
import app.sherdil.game.layout.layoutClass

internal data class Lens(val degrees: Double, val aspect: Double)

internal fun framing(width: Int, height: Int): Lens {
    val degrees = when (layoutClass(width, height)) {
        LayoutClass.LANDSCAPE -> 46.0
        LayoutClass.SQUARE -> 54.0
        LayoutClass.UPRIGHT -> 58.0
    }
    return Lens(degrees, width.toDouble() / height)
}
