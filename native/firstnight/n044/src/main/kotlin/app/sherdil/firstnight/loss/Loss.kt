package app.sherdil.firstnight.loss

import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** The building the soldier defends, as the mission sees it. */
data class Post(val id: Long, val name: String, val hp: Double)

sealed interface Cause {
    /** The hit is null when no recorded shot explains the fall. */
    data class SoldierFell(val at: Vec2, val hit: FatalHit?) : Cause
    data class PostFell(val post: Post) : Cause
}

/** The round that killed the soldier, as it was when it was fired. */
data class FatalHit(val origin: Vec2)

/** Why the run was lost, and the tick it happened on. It never changes. */
data class Loss(val tick: Long, val cause: Cause)

val World.loss: Loss? get() = (parts[PART] as LossPart?)?.loss

/** Add it after every rule that can end the run. It explains a loss and never decides one. */
fun Rules.withLossRecord(post: (World) -> Post?): Rules = with(Stage.END) { world ->
    if (world.status == Status.LOST) causeOf(world, post(world))?.let { world.parts[PART] = LossPart(Loss(world.tick, it)) }
}

private const val PART = "n044"

private class LossPart(val loss: Loss) : Part {
    override fun copy() = this

    override fun digest(into: Digest) = with(into) {
        add(loss.tick)
        when (val cause = loss.cause) {
            is Cause.SoldierFell -> { add(0); add(cause.at); addOptional(cause.hit) { add(it.origin) } }
            is Cause.PostFell -> { add(1); add(cause.post.id); add(cause.post.name); add(cause.post.hp) }
        }
    }
}

private fun causeOf(world: World, post: Post?): Cause? = when {
    world.soldier.hp <= 0.0 -> Cause.SoldierFell(world.soldier.pos, fatalHit(world))
    post != null && post.hp <= 0.0 -> Cause.PostFell(post)
    else -> null
}

/** The only place that reads raw combat events, so richer ones can replace them here. */
private fun fatalHit(world: World): FatalHit? {
    val shot = world.events.filterIsInstance<Event.Shot>().lastOrNull { it.target == world.soldier.id } ?: return null
    return FatalHit(shot.from)
}
