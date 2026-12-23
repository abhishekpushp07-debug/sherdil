package app.sherdil.firstnight

import app.sherdil.ai.fight.followPath
import app.sherdil.ai.fight.withFighting
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.hostile

/**
 * STAND-IN. The men see, hear, think, take cover and shoot by the game's own rules, but nothing in the game walks them
 * to their orders yet. This does only that, and only while a man is not fighting. There are no squads, grenades,
 * suppression, surrender or director here, so every result with it has to be measured again when they can be joined.
 */
fun Rules.withMarch() = withFighting().with(Stage.AI) { world ->
    val orders = Night.of(world).orders
    for (foe in world.foes) {
        val order = orders[foe.id]?.takeIf { foe.hostile } ?: continue
        val mind = mindOf(world, foe)
        if (mind.state is State.Combat || mind.state is State.Lost) continue
        mind.taken = true
        followPath(world, foe, order, foe.kind.speed)
    }
}
