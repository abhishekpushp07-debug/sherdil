package app.sherdil.game.night

import app.sherdil.rules.Soldier

/** Logical coordinates shared by the health track and the status row above it. */
internal class HealthBar {
    val width = 210f
    val top = 62f
    val bottom = 76f
    val markInk = FieldLabel.text
    val outline = 0xff101d23.toInt()
    var left = 0f
        private set
    var share = 0f
        private set
    var points = 0
        private set
    val right get() = left + width
    val fill get() = left + share * width
    val mark get() = left + .75f * width

    fun read(soldier: Soldier, viewWidth: Float) {
        val hp = soldier.hp.coerceIn(0.0, 100.0)
        left = viewWidth - 235f
        share = (hp / 100.0).toFloat()
        // Keep fractions in the fill. Reserve zero for death and 100 for full health.
        points = if (hp > 0.0) hp.toInt().coerceAtLeast(1) else 0
    }
}
