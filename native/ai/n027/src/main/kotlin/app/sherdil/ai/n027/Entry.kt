package app.sherdil.ai.n027

import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.lineOfSight

/** Where nobody may appear. From design2/view.json. */
object Entry {
    const val MIN_METRES = 25.0
    const val SIGHT_METRES = 150.0

    /** Both ends of the line are at the eyes of a standing man, whatever the soldier does. */
    const val EYES = 1.6
}

/** The soldier's facing, stance, camera and weather never matter here. */
fun fairPoint(world: World, point: Vec2): Boolean {
    val metres = distance(world.soldier.pos, point)
    return point in world.size && metres >= Entry.MIN_METRES && world.cover.none { point in it.shape } &&
        (metres > Entry.SIGHT_METRES || !clear(world, point))
}

/** Low cover can hide a man who still looks out over it, so the two directions can differ. Either one open is too open. */
private fun clear(world: World, point: Vec2): Boolean {
    val soldier = world.soldier.pos
    return lineOfSight(world, soldier, Entry.EYES, point, Entry.EYES) || lineOfSight(world, point, Entry.EYES, soldier, Entry.EYES)
}
