package app.sherdil.game.night

import app.sherdil.rules.Foe
import app.sherdil.rules.Stance
import app.sherdil.rules.canSee
import app.sherdil.rules.hostile
import kotlin.math.hypot

internal fun ChaseCamera.projectFigure(foe: Foe) = project(
    foe.pos.x, snowHeight(foe.pos.y) + foe.raised + if (foe.stance == Stance.STAND) 1.0 else .58, foe.pos.y,
)

internal fun NightSession.selectFigure(camera: ChaseCamera, scale: Float, x: Float, y: Float) {
    var selected: Foe? = null
    var closest = 49f
    for (id in world.visible) {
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
    selected?.let {
        camera.face(it.pos.x, it.pos.y)
        target(it.id)
    }
}
