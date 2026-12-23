package app.sherdil.ai.n026

import app.sherdil.ai.pressure.Exploded
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.bulletPath
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.row

/** Fragments fly from just above the ground and go through what a rifle round goes through, as they do in the fight. */
private const val BLAST_HEIGHT = 0.3
private const val BLAST_PENETRATION = 2

private fun reaches(world: World, blast: Exploded, at: Vec2, height: Double) = distance(blast.at, at) <= blast.radius &&
    !bulletPath(world, blast.at, BLAST_HEIGHT, at, height, BLAST_PENETRATION).blocked

/** Writes down every prisoner the soldier hurt in this tick. It runs before anyone else can give up. */
internal fun Morale.noticeHarm(world: World) {
    val soldier = world.soldier.id
    val blasts = world.events.filterIsInstance<Exploded>().filter { it.by == soldier }
    // Whoever threw it before the man gave up could not know.
    fun blasted(man: Long, at: Vec2, height: Double) = blasts.any { it.thrownTick > (prisoners[man]?.since ?: -1) && reaches(world, it, at, height) }

    for (foe in world.foes) {
        if (!foe.surrendered || prisoners[foe.id]?.since == world.tick) continue
        // A man who was dead before this tick is beyond harm. One who died in it is not.
        if (foe.hp <= 0.0 && world.events.none { it is Event.Kill && it.target == foe.id }) continue
        val hit = world.events.any { it is Event.Hit && it.who == soldier && it.target == foe.id && it.cause != Cause.BLAST }
        if (hit || blasted(foe.id, foe.pos, foe.eyes)) harm(world, foe.id)
    }
    for ((man, left) in tied) if (blasted(man, left.pos, Stance.CROUCH.row.eyes)) harm(world, man)
}

private fun Morale.harm(world: World, man: Long) {
    if (record(Deed(man, DeedKind.HARM))) world.events += Harmed(man)
}
