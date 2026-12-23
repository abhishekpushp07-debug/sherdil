package app.sherdil.firstnight

import app.sherdil.ai.fight.followPath
import app.sherdil.ai.minds.Duty
import app.sherdil.ai.minds.Place
import app.sherdil.ai.minds.Pose
import app.sherdil.ai.minds.Roster
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.assign
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.n027.withDirector
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Foe
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.hostile
import app.sherdil.rules.minus

/** The whole enemy, and men who go where the mission sends them. A host gives this to [Attempt] and to a replay. */
val NIGHT_RULES = Rules.BASE.withDirector().withOrders()

/** From here on he takes the last steps to his place by himself. */
private const val NEAR_METRES = 0.3

private const val ORDER = "order"

/**
 * Sends calm men to their orders at a run. An order is also the post a man keeps, so when he has given up on the soldier
 * he goes back to it and not to where he came from. Anyone who suspects something, fights or runs away follows his own mind.
 * Add it after the rules of the enemy.
 */
fun Rules.withOrders(): Rules = this
    // The director walks far men along their beat, several ticks at once. Whoever has an order is never far.
    .with(Stage.NOISE) { world ->
        val orders = Night.of(world).orders
        val senses = Senses.of(world)
        for (foe in world.foes) {
            val order = orders[foe.id] ?: continue
            senses[foe].far = false
            // His routine must not walk him too in the tick in which he sets off for a new order.
            if (isOnHisWay(world, foe, order)) mindOf(world, foe).taken = true
        }
    }
    .with(Stage.AI, ::followOrders)

private fun followOrders(world: World) {
    val night = Night.of(world)
    for (foe in world.foes) {
        val mind = mindOf(world, foe)
        if (!foe.hostile || mind.out) continue
        val order = night.orders[foe.id]
        val isPosted = (mind.duty as? Duty.Post)?.place == ORDER
        if (order == null) {
            // The post is safe, so nothing calls him back to it any more.
            if (isPosted) world.assign(Roster(emptyList(), mapOf(foe.id to Duty.Stand)))
            continue
        }
        // A bed or a talk may lie at that very place, so the place alone does not say that he keeps the post.
        if (!isPosted || mind.route.singleOrNull() != order) world.assign(Roster(listOf(Place(ORDER, order)), mapOf(foe.id to Duty.Post(ORDER, night.lookout(order)))))
        if (!isOnHisWay(world, foe, order)) continue
        // N022 asks for this from everyone who moves a man himself, so his own mind leaves him alone in the next tick.
        mind.taken = true
        mind.pose = Pose.WALK
        foe.stance = Stance.STAND
        followPath(world, foe, order, foe.kind.speed)
    }
}

/** He is calm and not yet at the place he is sent to. */
private fun isOnHisWay(world: World, foe: Foe, order: Vec2): Boolean {
    val mind = mindOf(world, foe)
    return foe.hostile && !mind.out && mind.state == State.Routine && distance(foe.pos, order) > NEAR_METRES
}

/** At the hut and around it he keeps his back to it. Anywhere else he looks towards it. */
private fun Night.lookout(order: Vec2): Double {
    val hut = defend.hut.walls.nearest(order)
    return headingOf(if (isAround(order)) order - hut else hut - order)
}
