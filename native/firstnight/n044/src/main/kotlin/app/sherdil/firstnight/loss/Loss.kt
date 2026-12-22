package app.sherdil.firstnight.loss

import app.sherdil.rules.Action
import app.sherdil.rules.Cover
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.WeaponClass
import app.sherdil.rules.World
import app.sherdil.rules.distance

/** The building the soldier defends, as the mission sees it. */
data class Post(val id: Long, val name: String, val hp: Double, val maxHp: Double)

/** The post fell and the run is lost. Event.Lost only ever means that the soldier died. */
data class PostLost(val post: Post) : Event

sealed interface Cause {
    /**
     * The hit is null when his health ran out and nobody is recorded as having killed him. The reason is null when none
     * of the known ones applies, and then only the facts are shown.
     */
    data class SoldierFell(val at: Vec2, val hit: FatalHit?, val reason: Reason?) : Cause
    data class PostFell(val post: Post) : Cause
}

/**
 * What killed the soldier. The kind is null when the shooter only arrived on that tick. The origin is where the fatal
 * round was fired from, and the distance is in metres. Both are null when no such shot was recorded, as with a blade.
 */
data class FatalHit(
    val actor: Long, val kind: FoeKind?, val weapon: Weapon, val origin: Vec2?, val distance: Double?,
    /** Whether the soldier could see him just before the round was fired. */
    val seen: Boolean,
) {
    internal fun digest(into: Digest) = with(into) {
        add(actor)
        add(kind)
        add(weapon)
        addOptional(origin) { add(it) }
        addOptional(distance) { add(it) }
        add(seen)
    }
}

/** What he could do differently. When several apply, the first one here is given. */
enum class Reason { BLAST, EXPOSED_SIDE, RELOADING_IN_THE_OPEN, OPEN_GROUND }

/** Everything that lost the run on its last tick, the most important first. It never changes. */
data class Loss(val tick: Long, val causes: List<Cause>) {
    val primary get() = causes.first()

    internal fun digest(into: Digest) = with(into) {
        add(tick)
        addAll(causes) { cause ->
            when (cause) {
                is Cause.SoldierFell -> { add(0); add(cause.at); addOptional(cause.hit) { it.digest(this) }; add(cause.reason) }
                // Its name is for the screen, so the language must not change the fingerprint.
                is Cause.PostFell -> { add(1); add(cause.post.id); add(cause.post.hp); add(cause.post.maxHp) }
            }
        }
    }
}

/** Null while the run goes on, and when it was won or lost for a reason that is not listed here. */
val World.loss: Loss? get() = (parts[PART] as LossWatch?)?.loss

/** Add it after every rule that can end the run. It explains a loss and never decides one. */
fun Rules.withLossRecord(post: (World) -> Post?): Rules = Stage.entries
    .fold(this) { rules, stage -> rules.with(stage) { it.watch.checkAlive(it) } }
    .with(Stage.SENSES) { it.watch.look(it) }
    .with(Stage.END) { world ->
        val causes = if (world.status == Status.LOST) causesOf(world, post(world)) else emptyList()
        if (causes.isNotEmpty()) world.watch.loss = Loss(world.tick, causes)
        for (cause in causes) if (cause is Cause.PostFell) world.events += PostLost(cause.post)
    }

private const val PART = "n044"

/** He may cross open ground for this long before it becomes the reason, from S021.16. */
private const val OPEN_TICKS = 3 * TICKS_PER_SECOND

private val World.watch get() = parts.getOrPut(PART) { LossWatch() } as LossWatch

/** Remembers what a fatal round can change before the tick ends. */
private class LossWatch : Part {
    var loss: Loss? = null

    /** Ticks in a row without cover in reach. */
    var openTicks = 0

    /** The events of this tick up to here did not kill him, because he was alive after them. */
    var survived = 0

    // These three are taken again on every tick before anyone fires, because cover can break and men can fall or leave
    // later in it. Copies and fingerprints leave out everything that lasts one tick.
    var near = emptyList<Cover>()
    var foes = emptyList<Foe>()
    var visible = emptyList<Long>()

    fun checkAlive(world: World) {
        if (world.soldier.hp > 0.0) survived = world.events.size
    }

    fun look(world: World) {
        near = world.cover.filter { distance(nearestPoint(it.shape, world.soldier.pos), world.soldier.pos) <= COVER_REACH }
        foes = world.foes.toList()
        visible = world.visible.toList()
        openTicks = if (near.isEmpty()) openTicks + 1 else 0
    }

    override fun copy() = LossWatch().also {
        it.loss = loss
        it.openTicks = openTicks
    }

    override fun digest(into: Digest) = with(into) {
        add(openTicks)
        addOptional(loss) { it.digest(this) }
    }
}

/** His own fall is what the player just lived through, so it comes before the post. */
private fun causesOf(world: World, post: Post?) = listOfNotNull(
    if (world.soldier.hp <= 0.0) soldierFell(world) else null,
    if (post != null && post.hp <= 0.0) Cause.PostFell(post) else null,
)

/** The only place that reads raw combat events, so richer ones can replace them here. */
private fun soldierFell(world: World): Cause.SoldierFell {
    val soldier = world.soldier
    val watch = world.watch
    // A later round can also report a kill on a man who has already fallen, so the first one after he was last alive counts.
    val end = world.events.withIndex().indexOfFirst { (at, it) -> at >= watch.survived && it is Event.Kill && it.target == soldier.id }
    val kill = world.events.getOrNull(end) as? Event.Kill ?: return Cause.SoldierFell(soldier.pos, hit = null, reason = null)
    val before = world.events.take(end)
    val shot = before.filterIsInstance<Event.Shot>()
        .lastOrNull { it.who == kill.who && it.weapon == kill.weapon && it.target == kill.target }
    val hit = FatalHit(
        kill.who, watch.foes.find { it.id == kill.who }?.kind, kill.weapon,
        shot?.from, shot?.let { distance(it.from, kill.at) }, seen = kill.who in watch.visible,
    )

    val cover = watch.near.filter { Event.CoverBroken(it.id) !in before }
    val reason = when {
        kill.weapon.type == WeaponClass.LAUNCHER -> Reason.BLAST
        soldier.ducked && hit.origin != null && cover.isNotEmpty() &&
            cover.none { insideArc(it.shape, soldier.pos, hit.origin) } -> Reason.EXPOSED_SIDE
        cover.isEmpty() && reloading(world, after = world.events.drop(end)) -> Reason.RELOADING_IN_THE_OPEN
        watch.openTicks > OPEN_TICKS -> Reason.OPEN_GROUND
        else -> null
    }
    return Cause.SoldierFell(soldier.pos, hit, reason)
}

/** His hands move on later in the same tick, so a reload that ended after the hit was still going when it landed. */
private fun reloading(world: World, after: List<Event>) =
    world.soldier.action is Action.Reload || after.any { it is Event.ReloadDone || it is Event.ReloadCancelled }
