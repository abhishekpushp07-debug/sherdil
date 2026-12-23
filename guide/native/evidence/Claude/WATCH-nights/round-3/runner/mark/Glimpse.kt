package app.sherdil.ai.fight
import app.sherdil.ai.minds.*
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.*
import kotlin.math.abs
/** For my measurements only. It changes nothing. */
class Glimpse(val step: String, val waitsToReact: Boolean, val cover: Boolean, val sees: Boolean, val state: String, val metres: Double, val reach: Double, val inCone: Boolean, val line: Boolean)
fun glimpse(world: World, foe: Foe): Glimpse {
    val plan = Fighting.of(world).fighters[foe.id]?.plan
    val him = world.soldier
    val off = if (foe.pos == him.pos) 0.0 else abs(turn(foe.heading, headingOf(him.pos - foe.pos)))
    return Glimpse(plan?.step?.name ?: "-", plan != null && world.tick < plan.ready, plan?.spot != null, Senses.of(world)[foe].seesNow, Minds.of(world)[foe].state::class.simpleName!!,
        distance(foe.pos, him.pos), visionRange(world, foe, him.pos) * him.stance.row.sight, off <= foe.kind.cone * Math.PI / 360, lineOfSight(world, foe, him))
}
/** False when he fires at the last seen place in a burst that he began as an aimed one. */
fun plannedBlind(world: World, who: Long) = Fighting.of(world).fighters[who]?.plan?.blind
