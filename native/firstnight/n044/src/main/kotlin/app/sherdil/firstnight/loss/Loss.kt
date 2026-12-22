package app.sherdil.firstnight.loss

import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.distance

/** The building the soldier defends, as the mission sees it. */
data class Post(val id: Long, val name: String, val hp: Double, val maxHp: Double)

/** The post fell and the run is lost. Event.Lost only ever means that the soldier died. */
data class PostLost(val post: Post) : Event

sealed interface Cause {
    /** The hit is null when his health ran out and nobody is recorded as having killed him. */
    data class SoldierFell(val at: Vec2, val hit: FatalHit?) : Cause
    data class PostFell(val post: Post) : Cause
}

/**
 * What killed the soldier. The kind is null when the shooter is no longer in the world. The origin is where the fatal
 * round was fired from, and the distance is in metres. Both are null when no such shot was recorded, as with a blade.
 */
data class FatalHit(val actor: Long, val kind: FoeKind?, val weapon: Weapon, val origin: Vec2?, val distance: Double?) {
    internal fun digest(into: Digest) = with(into) {
        add(actor)
        add(kind)
        add(weapon)
        addOptional(origin) { add(it) }
        addOptional(distance) { add(it) }
    }
}

/** Everything that lost the run on its last tick, the most important first. It never changes. */
data class Loss(val tick: Long, val causes: List<Cause>) {
    val primary get() = causes.first()
}

/** Null while the run goes on, and when it was won or lost for a reason that is not listed here. */
val World.loss: Loss? get() = (parts[PART] as LossPart?)?.loss

/** Add it after every rule that can end the run. It explains a loss and never decides one. */
fun Rules.withLossRecord(post: (World) -> Post?): Rules = with(Stage.END) { world ->
    val causes = if (world.status == Status.LOST) causesOf(world, post(world)) else emptyList()
    if (causes.isNotEmpty()) world.parts[PART] = LossPart(Loss(world.tick, causes))
    for (cause in causes) if (cause is Cause.PostFell) world.events += PostLost(cause.post)
}

private const val PART = "n044"

private class LossPart(val loss: Loss) : Part {
    override fun copy() = this

    override fun digest(into: Digest) = with(into) {
        add(loss.tick)
        addAll(loss.causes) { cause ->
            when (cause) {
                is Cause.SoldierFell -> { add(0); add(cause.at); addOptional(cause.hit) { it.digest(this) } }
                // Its name is for the screen, so the language must not change the fingerprint.
                is Cause.PostFell -> { add(1); add(cause.post.id); add(cause.post.hp); add(cause.post.maxHp) }
            }
        }
    }
}

/** His own fall is what the player just lived through, so it comes before the post. */
private fun causesOf(world: World, post: Post?) = listOfNotNull(
    if (world.soldier.hp <= 0.0) Cause.SoldierFell(world.soldier.pos, fatalHit(world)) else null,
    if (post != null && post.hp <= 0.0) Cause.PostFell(post) else null,
)

/** The only place that reads raw combat events, so richer ones can replace them here. */
private fun fatalHit(world: World): FatalHit? {
    // A later round can also report a kill on a man who has already fallen, so the first one counts.
    val end = world.events.indexOfFirst { it is Event.Kill && it.target == world.soldier.id }
    val kill = world.events.getOrNull(end) as? Event.Kill ?: return null
    val shot = world.events.take(end).filterIsInstance<Event.Shot>()
        .lastOrNull { it.who == kill.who && it.weapon == kill.weapon && it.target == kill.target }
    val kind = world.foe(kill.who)?.kind
    return FatalHit(kill.who, kind, kill.weapon, shot?.from, shot?.let { distance(it.from, kill.at) })
}
