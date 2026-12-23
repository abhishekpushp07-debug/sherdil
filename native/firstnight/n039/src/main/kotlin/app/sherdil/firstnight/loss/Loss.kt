package app.sherdil.firstnight.loss

import app.sherdil.rules.Action
import app.sherdil.rules.COVER_REACH
import app.sherdil.rules.Cause
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverHeight
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Guard
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.crossing
import app.sherdil.rules.distance
import app.sherdil.rules.guard
import app.sherdil.rules.hostile
import app.sherdil.rules.insideArc

/** The building the soldier defends, as the mission sees it. */
data class Post(val id: Long, val name: String, val hp: Double, val maxHp: Double)

/** The post fell and the run is lost. Event.Lost only ever means that the soldier died. */
data class PostLost(val post: Post) : Event

sealed interface LossCause {
    /**
     * The hit is null when his health ran out and nobody is recorded as having killed him. The reason is null when none
     * of the known ones applies, and then only the facts are shown.
     */
    data class SoldierFell(val at: Vec2, val hit: FatalHit?, val reason: Reason?) : LossCause
    data class PostFell(val post: Post) : LossCause
}

/**
 * What killed the soldier, as recorded when the harm set out. The actor is null for a fall, and the weapon for a
 * grenade. The origin is the muzzle or the centre of a blast, and the distance from there is in metres.
 */
data class FatalHit(
    val actor: Long?,
    /** Null when nobody did it, or when he only arrived on that tick. */
    val kind: FoeKind?,
    val weapon: Weapon?, val cause: Cause, val origin: Vec2, val distance: Double,
    /** Whether the soldier could see him just before anyone fired. */
    val seen: Boolean,
) {
    internal fun digest(into: Digest) = with(into) {
        addOptional(actor) { add(it) }
        add(kind)
        add(weapon)
        add(cause)
        add(origin)
        add(distance)
        add(seen)
    }
}

/** What he could do differently. When several apply, the first one here is given. */
enum class Reason { BLAST, EXPOSED_SIDE, RELOADING_IN_THE_OPEN, OPEN_GROUND, WENT_TOO_CLOSE, STOOD_UNDER_FIRE }

/** Everything that lost the run on its last tick, the most important first. It never changes. */
data class Loss(val tick: Long, val causes: List<LossCause>) {
    val primary get() = causes.first()

    internal fun digest(into: Digest) = with(into) {
        add(tick)
        addAll(causes) { cause ->
            when (cause) {
                is LossCause.SoldierFell -> { add(0); add(cause.at); addOptional(cause.hit) { it.digest(this) }; add(cause.reason) }
                // Its name is for the screen, so the language must not change the fingerprint.
                is LossCause.PostFell -> { add(1); add(cause.post.id); add(cause.post.hp); add(cause.post.maxHp) }
            }
        }
    }
}

/** Null while the run goes on, and when it was won or lost for a reason that is not listed here. */
val World.loss: Loss? get() = (parts[PART] as LossWatch?)?.loss

/**
 * Add it last, after every rule of SENSES and every rule that can end the run. It explains a loss and never decides
 * one. A mission adds it itself, and a second one is refused, because it would count the time in the open twice.
 */
fun Rules.withLossRecord(post: (World) -> Post?): Rules = this
    .with(Stage.SENSES) { it.watch.look(it) }
    .with(Stage.END) { world ->
        val causes = if (world.status == Status.LOST) causesOf(world, post(world)) else emptyList()
        world.watch.remember(world)
        if (causes.isNotEmpty()) world.watch.loss = Loss(world.tick, causes)
        for (cause in causes) if (cause is LossCause.PostFell) world.events += PostLost(cause.post)
    }

private const val PART = "n044"

/** He may cross open ground for this long before it becomes the reason, from S021.16. */
private const val OPEN_TICKS = 3 * TICKS_PER_SECOND

/** How far back the last two reasons look. */
private const val RECENT_TICKS = 3 * TICKS_PER_SECOND

private val World.watch get() = parts.getOrPut(PART) { LossWatch() } as LossWatch

/** The end of one tick. Men who gave up are left out, and so is every shot at somebody else. */
private class Moment(val at: Vec2, val usedCover: Boolean, val armed: Map<Long, Vec2>, val shotAt: Boolean, val bySomeoneSeen: Boolean) {
    fun digest(into: Digest) = with(into) {
        add(at)
        add(usedCover)
        addAll(armed.entries) { (id, pos) -> add(id); add(pos) }
        add(shotAt)
        add(bySomeoneSeen)
    }
}

/** Remembers what a fatal round can change before the tick ends, and the last three seconds. */
private class LossWatch : Part {
    var loss: Loss? = null

    /** Ticks in a row that he was in the open. */
    var openTicks = 0

    /** The ends of the ticks before this one, the oldest first. */
    var recent = emptyList<Moment>()

    /** The tick of the first round in this stretch of fire at him. It ends when none has come for three seconds. */
    var underFireSince: Long? = null

    // These three are taken again on every tick before anyone fires, because cover can break and men can fall or leave
    // later in it. Copies and fingerprints leave out everything that lasts one tick.
    var cover = emptyList<Cover>()
    var foes = emptyList<Foe>()
    var visible = emptyList<Long>()

    private var lookedAt = -1L

    fun look(world: World) {
        check(lookedAt != world.tick) { "The loss record was added twice" }
        lookedAt = world.tick
        cover = world.cover.toList()
        foes = world.foes.toList()
        visible = world.visible.toList()
        openTicks = if (isOpen(world.soldier.pos, cover)) openTicks + 1 else 0
    }

    fun now(world: World): Moment {
        val soldier = world.soldier
        val shooters = world.events.filterIsInstance<Event.Shot>().filter { it.target == soldier.id }.map { it.who }
        return Moment(
            soldier.pos, soldier.guard != Guard.OPEN, world.foes.filter { it.hostile }.associate { it.id to it.pos },
            shotAt = shooters.isNotEmpty(), bySomeoneSeen = shooters.any { it in visible },
        )
    }

    fun remember(world: World) {
        recent = recent.takeLast(RECENT_TICKS - 1) + now(world)
        underFireSince = if (recent.any { it.shotAt }) underFireSince ?: world.tick else null
    }

    override fun copy() = LossWatch().also {
        it.loss = loss
        it.openTicks = openTicks
        it.recent = recent
        it.underFireSince = underFireSince
    }

    override fun digest(into: Digest) = with(into) {
        add(openTicks)
        addAll(recent) { it.digest(this) }
        addOptional(underFireSince) { add(it) }
        addOptional(loss) { it.digest(this) }
    }
}

/** His own fall is what the player just lived through, so it comes before the post. */
private fun causesOf(world: World, post: Post?) = listOfNotNull(
    if (world.soldier.hp <= 0.0) soldierFell(world) else null,
    if (post != null && post.hp <= 0.0) LossCause.PostFell(post) else null,
)

private fun soldierFell(world: World): LossCause.SoldierFell {
    val watch = world.watch
    val kill = world.death ?: return LossCause.SoldierFell(world.soldier.pos, hit = null, reason = null)
    val hit = FatalHit(
        kill.who, watch.foes.find { it.id == kill.who }?.kind, kill.weapon, kill.cause,
        kill.from, kill.distance, seen = kill.who in watch.visible,
    )
    val reason = when (kill.cause) {
        Cause.BLAST -> Reason.BLAST
        Cause.BULLET -> bulletReason(world, kill)
        Cause.FALL, Cause.BLADE -> null
    }
    return LossCause.SoldierFell(kill.at, hit, reason)
}

/** Low cover shelters him only when it is this close in front of him, as in the rules of sight. */
private const val SHELTER_METRES = 1.5

/** An exact edge counts as in reach, as it does in the rules of cover. */
private const val ROUNDING = 1e-9

private fun Shape.metresFrom(at: Vec2) = when (this) {
    is Shape.Circle -> distance(at, Vec2(x, y)) - r
    is Shape.Box -> distance(at, Vec2(at.x.coerceIn(x, x + w), at.y.coerceIn(y, y + h)))
}

/**
 * With any cover this near, on whatever side and however low, nothing is said about open ground. The marker in the
 * armoury is 3.7 m from its nearest wall, and nobody there is in the open.
 */
private const val OPEN_METRES = 4.0

private fun isOpen(at: Vec2, cover: List<Cover>) = cover.none { it.shape.metresFrom(at) <= OPEN_METRES + ROUNDING }

private fun bulletReason(world: World, kill: Event.Kill): Reason? {
    // His body can be moved later in the tick, so he is judged where the round met him.
    val man = world.soldier.copy().also { it.pos = kill.at }
    // The round itself can break what it goes through, so cover counts as it stood when it was fired.
    val fired = world.events.takeWhile { it !== kill }.indexOfLast { it is Event.Shot && it.who == kill.who && it.target == man.id }
    val broken = world.events.take(maxOf(fired, 0)).filterIsInstance<Event.CoverBroken>()
    val cover = world.watch.cover.filter { piece -> broken.none { it.id == piece.id } }
    // Low cover must be beside him to matter. A high wall counts wherever the round came through it, also his own long one.
    val cameThrough = cover.any { piece ->
        val metres = crossing(kill.at, kill.from, piece.shape)?.times(kill.distance)
        metres != null && (metres <= SHELTER_METRES || piece.kind.height != CoverHeight.LOW)
    }
    val inTheOpen = isOpen(kill.at, cover) && !cameThrough
    // The rules keep him ducked when he walks away with the button held, so his cover must still be in reach.
    val behindCover = man.guard == Guard.DUCKED &&
        cover.any { it.id == man.shelter?.cover && it.shape.metresFrom(kill.at) <= COVER_REACH + ROUNDING }
    return when {
        behindCover && !cameThrough && !insideArc(world, man, kill.from) -> Reason.EXPOSED_SIDE
        inTheOpen && man.action is Action.Reload -> Reason.RELOADING_IN_THE_OPEN
        inTheOpen && world.watch.openTicks > OPEN_TICKS -> Reason.OPEN_GROUND
        wentTooClose(world.watch, kill) -> Reason.WENT_TOO_CLOSE
        stoodUnderFire(world, kill) -> Reason.STOOD_UNDER_FIRE
        else -> null
    }
}

private const val TOO_CLOSE_METRES = 5.0
private const val AWAY_METRES = 10.0

/** Three seconds ago no armed man was near, and he covered more of the way to the man who shot him than that man did. */
private fun wentTooClose(watch: LossWatch, kill: Event.Kill): Boolean {
    val before = watch.recent.takeIf { it.size == RECENT_TICKS }?.first() ?: return false
    val shooter = before.armed[kill.who] ?: return false
    return kill.distance <= TOO_CLOSE_METRES && kill.who in watch.visible &&
        before.armed.values.none { distance(it, before.at) <= AWAY_METRES } &&
        // The less that is left of the way after the steps of one of them alone, the more he covered.
        distance(kill.at, shooter) < distance(before.at, kill.from)
}

private const val STOOD_METRES = 1.0

/** Rounds came for three seconds and he neither moved away nor used cover. Fire from hidden men alone must not be told. */
private fun stoodUnderFire(world: World, kill: Event.Kill): Boolean {
    val since = world.watch.underFireSince ?: return false
    val recent = world.watch.recent
    val now = world.watch.now(world)
    return world.tick - since >= RECENT_TICKS && (recent + now).any { it.bySomeoneSeen } &&
        // Where his body lies now says nothing, because it can be moved later in the tick.
        !now.usedCover && recent.none { it.usedCover || distance(it.at, kill.at) > STOOD_METRES }
}
