package app.sherdil.firstnight.loss

import app.sherdil.rules.Digest
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** The building the soldier defends, as the mission sees it. */
data class Post(val id: Long, val name: String, val hp: Double)

sealed interface Cause {
    data class SoldierFell(val at: Vec2) : Cause
    data class PostFell(val post: Post) : Cause
}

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
            is Cause.SoldierFell -> { add(0); add(cause.at) }
            is Cause.PostFell -> { add(1); add(cause.post.id); add(cause.post.name); add(cause.post.hp) }
        }
    }
}

private fun causeOf(world: World, post: Post?): Cause? = when {
    world.soldier.hp <= 0.0 -> Cause.SoldierFell(world.soldier.pos)
    post != null && post.hp <= 0.0 -> Cause.PostFell(post)
    else -> null
}
