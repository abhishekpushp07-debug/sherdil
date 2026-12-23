package app.sherdil.game.night

import app.sherdil.rules.Foe
import app.sherdil.rules.Stance
import app.sherdil.rules.canSee
import app.sherdil.rules.hostile
import kotlin.math.hypot

internal fun ChaseCamera.projectFigure(foe: Foe) = project(
    foe.pos.x, snowHeight(foe.pos.y) + foe.raised + if (foe.stance == Stance.STAND) 1.0 else .58, foe.pos.y,
)

/** Bind the finger to the actual guard, never the reusable edge slot or a later occupant. */
internal fun NightSession.beginTouch(
    control: Control, x: Float, y: Float, warning: Foe?, scale: Float, camera: ChaseCamera,
): FieldTouch {
    val actor = warning ?: if (control == Control.LOOK || control == Control.MOVE)
        figureAt(camera, scale, x, y) else null
    return FieldTouch(control, x, y, actor, scale, edge = warning != null)
}

internal fun NightSession.tapField(touch: FieldTouch, camera: ChaseCamera, x: Float, y: Float) {
    val actor = touch.actor ?: return
    if (world.foe(actor.id) !== actor) return
    if (touch.edge) faceWarning(actor.id, camera)
    else selectFigure(camera, touch.scale, x, y, actor)
}

private fun NightSession.figureAt(
    camera: ChaseCamera, scale: Float, x: Float, y: Float, pressed: Foe? = null,
): Foe? {
    var selected: Foe? = null
    var closest = 49f
    for (id in world.visible) {
        if (pressed != null && id != pressed.id) continue
        val foe = world.foe(id) ?: continue
        if (!foe.hostile) continue
        val p = camera.projectFigure(foe)
        val d = hypot(x - p.x / scale, y - p.y / scale)
        // Cover can change after the last sensing tick. Recheck only contenders near the finger.
        if (p.depth > 0 && d < closest && canSee(world, world.soldier, foe)) {
            selected = foe
            closest = d
        }
    }
    return selected
}

internal fun NightSession.selectFigure(
    camera: ChaseCamera, scale: Float, x: Float, y: Float, pressed: Foe? = null,
) {
    figureAt(camera, scale, x, y, pressed)?.let {
        camera.select(world, it)
        target(it.id)
    }
}
