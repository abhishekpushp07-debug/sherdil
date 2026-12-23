package app.sherdil.game.night

import app.sherdil.rules.Status
import kotlin.math.abs

internal class ButtonArea(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val x = (left + right) / 2
    val y = (top + bottom) / 2
    val radius = (bottom - top) / 2
    // Keep the full horizontal reach. At a 320 px short side, 108 units give 48 px.
    // Allow 8 units outside the painted disk, leaving its empty corners for gestures.
    fun hitsRound(px: Float, py: Float): Boolean {
        val dx = abs(px - x)
        val dy = abs(py - y)
        val reach = radius + 8f
        return dx <= right - x && dy <= maxOf(radius, 54f) && dx * dx + dy * dy <= reach * reach
    }

    fun contains(px: Float, py: Float) = px >= left && px < right && py >= top && py < bottom
}

/** The same bounds drive both drawing and hit testing. Construct once per display size. */
internal class FieldControls(private val w: Float, private val h: Float) {
    val stickX = if (w < 930f) 106f else 143f
    val stickY = h - 156f
    private val runX = maxOf(stickX, 138f)
    private val ammo = ammoPanel(w, h)
    val sprint = ButtonArea(runX - 59f, h - 354f, runX + 59f, h - 252f)
    // Beside Sprint, clear of the edge warnings, the Fold switch and the action prompt.
    val heal = ButtonArea(212f, h - 357f, 320f, h - 249f)
    val crouch = ButtonArea(w - 133f, h - 153f, w - 21f, h - 41f)
    val shelter = ButtonArea(w - 266f, h - 153f, w - 154f, h - 41f)
    val reload = ButtonArea(w - 133f, h - 290f, w - 21f, h - 178f)
    val roll = ButtonArea(reload.left, reload.top - 137f, reload.right, reload.bottom - 137f)
    val use = ButtonArea(w - 325f, h - 282f, w - 150f, h - 188f)
    val fire = ButtonArea(ammo.left, ammo.top, ammo.left + 256f, ammo.top + 82f)
    val swap = ButtonArea(ammo.swapX, ammo.swapY, ammo.swapX + 155f, ammo.swapY + 70f)
    val retry = ButtonArea(w / 2 - 143f, h / 2 + 54f, w / 2 + 143f, h / 2 + 138f)

    fun buttonAt(x: Float, y: Float, game: NightSession): Control? = when {
        game.world.status == Status.LOST && retry.contains(x, y) -> Control.RETRY
        game.world.status != Status.PLAYING -> null
        game.view.button != null && use.contains(x, y) -> Control.USE
        hitCover(x - shelter.x, y - shelter.y, shelter.radius) && game.canCover -> Control.COVER
        swap.contains(x, y) && game.nextWeapon != null -> Control.SWAP
        sprint.hitsRound(x, y) -> Control.SPRINT
        heal.hitsRound(x, y) && game.showHeal -> Control.HEAL
        crouch.hitsRound(x, y) -> Control.STANCE
        reload.hitsRound(x, y) -> Control.RELOAD
        roll.hitsRound(x, y) -> Control.ROLL
        fire.contains(x, y) -> Control.FIRE
        else -> null
    }

    fun controlAt(x: Float, y: Float, game: NightSession): Control? = buttonAt(x, y, game) ?: when {
        game.world.status != Status.PLAYING -> null
        x < w * .5f -> Control.MOVE
        else -> Control.LOOK
    }

    fun look(touch: FieldTouch, x: Float, y: Float, camera: ChaseCamera) {
        if (touch.control != Control.LOOK) return
        touch.travel(x, y)
        if (!touch.dragged) return
        camera.turn((x - touch.lastX) * touch.scale * .25, (touch.lastY - y) * 78.0 / h)
        touch.lastX = x
        touch.lastY = y
    }

    fun release(touch: FieldTouch, x: Float, y: Float, game: NightSession, camera: ChaseCamera): Boolean {
        // The last motion may arrive only on pointer up. It still belongs to the original finger.
        if (game.world.status == Status.PLAYING) look(touch, x, y, camera)
        return touch.releasesOn(controlAt(x, y, game), x, y)
    }
}
