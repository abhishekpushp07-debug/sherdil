package app.sherdil.ai.squads

import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.lineOfSight

/** Where nobody may appear. From design2/view.json. */
object Entry {
    const val MIN_METRES = 25.0
    const val SIGHT_METRES = 150.0

    /** Both ends of the line are at the eyes of a standing man, whatever the soldier does. A roof under him still counts. */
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
    val eyes = world.soldier.raised + Entry.EYES
    return lineOfSight(world, soldier, eyes, point, Entry.EYES) || lineOfSight(world, point, Entry.EYES, soldier, eyes)
}

/**
 * The gate through which every squad that is due appears. A mission that places its men itself, as the first night does, asks
 * [fairPoint] for each of them instead. This answers with a place for each man, from the entry nearest the
 * caller where all of them are fair, or null when the squad must wait.
 */
fun fairEntry(world: World, squad: DueSquad): List<Vec2>? =
    squad.entries.sortedBy { distance(it, squad.caller) }.firstNotNullOfOrNull { fairSpots(world, it, squad.men) }

/**
 * The entry itself and then the places round it, nearest first. Someone may still stand in the entry. An entry on the
 * border counts as the nearest place where a man is wholly on the map.
 */
private fun fairSpots(world: World, chosen: Vec2, men: Int): List<Vec2>? {
    if (chosen !in world.size) return null
    val entry = insideBorder(world.size, chosen)
    if (!fairPoint(world, entry)) return null
    val spots = mutableListOf<Vec2>()
    for (place in 0 until DueSquad.MOST_MEN) {
        val spot = if (place == 0) entry else beside(entry, APART * (1 + (place - 1) / DIRECTIONS), place - 1)
        if (fairPoint(world, spot) && fits(world, spot) && openGround(world, entry, spot)) spots += spot
        if (spots.size == men) return spots
    }
    return null
}
