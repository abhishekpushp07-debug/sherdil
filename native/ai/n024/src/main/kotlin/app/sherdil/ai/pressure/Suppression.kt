package app.sherdil.ai.pressure

import app.sherdil.rules.Body
import app.sherdil.rules.Event
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.bulletPath
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.minus

/** A round passing this close to a man is near him, in metres. */
private const val NEAR = 1.5

/** One round that passed close to one man. */
data class NearRound(val who: Long, val shot: Event.Shot)

/** Every round of this tick beside every living man it passed, whoever fired it. */
fun nearRounds(world: World): List<NearRound> {
    if (world.events.none { it is Event.Shot }) return emptyList()
    val near = mutableListOf<NearRound>()
    var shot: Event.Shot? = null
    for (event in world.events) {
        if (event is Event.Shot) shot = event
        val done = shot ?: continue
        // A hit, or the impact of a miss, ends the shot before it.
        val end = when (event) {
            is Event.Hit -> event.at
            is Event.Impact -> if (event.material == null) strayEnd(world, done, event.at) else event.at
            else -> continue
        }
        shot = null
        fun check(man: Body) {
            if (man.id != done.who && man.hp > 0.0 && metresToLine(man.pos, done.from, end) <= NEAR) near += NearRound(man.id, done)
        }
        check(world.soldier)
        world.foes.forEach(::check)
    }
    return near
}

private fun World.body(id: Long): Body? = if (id == soldier.id) soldier else foe(id)

/** A stray round lands beside its target without a look at the cover on its way, so the first piece that stops it is found here. */
private fun strayEnd(world: World, shot: Event.Shot, landing: Vec2): Vec2 {
    val shooter = world.body(shot.who) ?: return landing
    val target = world.body(shot.target) ?: return landing
    val stop = bulletPath(world, shot.from, shooter.eyes, landing, target.eyes, shot.weapon.penetration).stoppedAt ?: return landing
    return between(shot.from, landing, stop)
}

private fun metresToLine(point: Vec2, from: Vec2, to: Vec2): Double {
    val line = to - from
    val way = point - from
    val square = line.x * line.x + line.y * line.y
    if (square == 0.0) return distance(point, from)
    return distance(point, between(from, to, ((way.x * line.x + way.y * line.y) / square).coerceIn(0.0, 1.0)))
}
