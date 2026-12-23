package app.sherdil.game.night

import app.sherdil.rules.ArmourPiece
import app.sherdil.rules.Soldier

/** Two reusable badges. Their footprints stay fixed when the other piece breaks. */
internal class ArmourPanel(val piece: ArmourPiece) {
    val width = 80f
    val height = 54f
    var left = 0f
        private set
    var top = 0f
        private set
    var level = 0
        private set
    var share = 0f
        private set

    fun place(viewWidth: Float) {
        val across = viewWidth >= 980f
        val helmet = piece == ArmourPiece.HELMET
        // Keep the weapon switch beneath health free on a Fold. On a phone,
        // tuck both badges below the compass, above the first possible edge marker.
        left = viewWidth - 327f - if (across && helmet) width + 8f else 0f
        top = if (across) 58f else if (helmet) 8f else 66f
    }

    fun read(soldier: Soldier): Boolean {
        val worn = soldier[piece] ?: return false
        val maximum = when (piece) {
            ArmourPiece.VEST -> worn.level.vestDurability
            ArmourPiece.HELMET -> worn.level.helmetDurability
        }
        level = worn.level.ordinal + 1
        share = (worn.left / maximum).toFloat().coerceIn(0f, 1f)
        return true
    }
}
