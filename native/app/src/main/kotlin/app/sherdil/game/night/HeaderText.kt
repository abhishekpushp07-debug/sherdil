package app.sherdil.game.night

/** Logical bounds at the narrowest compass width, with NW at the extreme left.
 *
 *     x44   [ CHOWKI 7  ·  05 / 05 ]   263     277 [ NW ] 316
 *     y90   [ countdown and supply ]   123     124 [ first warning lane ]
 */
internal object HeaderText {
    const val progressSize = 24f
    const val progressX = 44f
    const val compassSize = 24f
    const val compassFrom = 980f
    const val tickWidth = 43f
    const val clockSize = 24f
    const val clockY = 114f

    fun compassX(width: Float, slot: Int, yaw: Double) = width / 2 + (slot - yaw / 15.0).toFloat() * tickWidth
    fun progress(step: String) = "CHOWKI 7  ·  $step / 05"
}
