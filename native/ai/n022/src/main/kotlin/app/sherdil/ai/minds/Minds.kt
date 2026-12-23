package app.sherdil.ai.minds

import app.sherdil.ai.senses.Sense
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.withSenses
import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.Part
import app.sherdil.rules.Rule
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.headingOf
import app.sherdil.rules.hostile
import app.sherdil.rules.minus
import kotlin.math.max

/** What the body shows. The renderer draws it. */
enum class Pose { STAND, WALK, SIT, WARM, LIE, TALK, WORK, AIM, POINT, KNEEL }

/** What goes on in one foe's head. */
class Mind {
    var state: State = State.Routine
        internal set
    var pose = Pose.STAND

    /**
     * A later phase sets this in every tick in which it moves the man itself. N022 then leaves his body alone during
     * the next tick and clears the mark. His state still follows what he knows.
     */
    var taken = false

    /**
     * A later phase sets this in every tick in which rounds keep the man down. He then turns at half his speed until the
     * next tick is over. N022 clears the mark when it reads it.
     */
    var pinned = false

    /** He was pinned when this tick began. A later phase may still turn him after N022 has cleared the mark. */
    var slowed = false
        internal set

    /** Another phase moved him when this tick began, and N022 has cleared the mark since. */
    internal var busy = false

    /** Where he looked when this tick began. Several rules can turn him in one tick, and together they turn him no farther than one. */
    internal var began = 0.0

    /** He runs for an exit and is done with all this. N022 leaves him alone, like a man who surrendered. */
    var out = false

    /** His job, or null when he has the simple routine of his scenario. */
    var duty: Duty? = null
        internal set

    /** Where his job takes him, in order. */
    var route: List<Vec2> = emptyList()
        internal set

    /** Which point of his route he walks to, or stands at. */
    var leg = 0
        internal set

    /** On a beat he shares, the point of his own lane that he walks to first. */
    internal var entry: Vec2? = null

    /** Where he looks when he stands at his place. He looks to both sides of it. */
    internal var facing = 0.0

    /** He could not reach the last point of his route either. */
    internal var balked = false

    /**
     * More than 0 for a man whom his own duty laid down: ticks until he stands, once he wakes. Only such a man is woken
     * here, because another phase may blind a man with the same mark.
     */
    internal var rise = 0

    /** Which of the places he searches comes next. */
    internal var point = 0

    /** Where he stood when he set off for the last known place. It decides which side of the cover he has not seen. */
    internal var setOff: Vec2? = null

    /** The man he searches with, by id, and whether he covers that man's back or leads. */
    internal var partner: Long? = null
    internal var covers = false

    /** Ticks for which he still waits for another searcher, and whether the second man runs to catch up. */
    internal var still = 0
    internal var runs = false

    /**
     * How he last walked towards the place he searches now. A way round a wall can lead away from the place first, so
     * only this tells who walks in front of whom.
     */
    internal var way: Vec2? = null

    /** Where he looks while he walks backwards, and null when he looks where he walks. */
    internal var guard: Double? = null

    /** The direction he looks in, and for how many ticks he has looked. */
    internal var look = 0.0
    internal var looked = 0

    /** Ticks left of the wait he is in, or null when it has not begun. It moves only while he is near. */
    internal var ticksLeft: Int? = null

    /** Ticks for which a man who lost the soldier still presses him. It means something only in [State.Lost]. */
    val pressTicks get() = ticksLeft ?: LOST_TICKS

    /** He is where his state sends him, or as close as he can get. */
    internal var there = false

    /** The act he has warned of. After a save is loaded this is the only trace of the warning. */
    var pending: Pending? = null
        internal set

    /** He has warned of an act that has not come yet. */
    val telling get() = pending != null
    internal var progress: Progress? = null

    /** The last tick in which he was near and able to act, so a gap shows that he was far away. */
    internal var thoughtTick = -1L

    /** The tick of the newest noise he dealt with. */
    internal var noiseTick = -1L

    /** The tick in which he, or the man who told him, last saw or heard anything. Of two places the one with the newer tick counts. */
    internal var newsTick = -1L

    /** The tick of the last shot or blast he heard, or round he felt. The next quiet sound takes its place among his senses. */
    internal var alarmTick: Long? = null

    /** Whatever he waited for in the state before does not count in this one. */
    internal fun enter(next: State) {
        state = next
        ticksLeft = null
        leave()
        balked = false
        point = 0
        setOff = null
        partner = null
        covers = false
        still = 0
        runs = false
        way = null
        looked = 0
    }

    /**
     * The same state with a newer place. Someone who runs is heard every third of a second, so this does not stop
     * him again on his way. A man who looks round already is startled anew.
     */
    internal fun follow(next: State) {
        state = next
        ticksLeft = null
        point = 0
        setOff = null
        // The new place may lie the other way.
        way = null
        if (there || next is State.Alert) looked = 0
        there = false
    }

    /** His old duty is over. */
    internal fun relieve() {
        duty = null
        route = emptyList()
        entry = null
    }

    /** He is not at his place any more, so he has to walk there and begins that walk anew. */
    internal fun leave() {
        there = false
        progress = null
    }

    /** He sets off for another place of his search. */
    internal fun next(place: Int) {
        point = place
        way = null
        looked = 0
        there = false
    }

    /** He begins to look round from where he stands, to both sides of a heading. */
    internal fun lookRound(middle: Double) {
        there = true
        look = middle
        looked = 0
    }

    /** Lets one tick of a wait pass. The length is asked for only when the wait begins. */
    internal inline fun waits(length: () -> Int): Boolean {
        val left = (ticksLeft ?: length()) - 1
        ticksLeft = left
        return left > 0
    }

    internal fun copy() = Mind().also {
        it.state = state
        it.pose = pose
        it.taken = taken
        it.pinned = pinned
        it.slowed = slowed
        it.busy = busy
        it.out = out
        it.duty = duty
        it.route = route
        it.leg = leg
        it.entry = entry
        it.facing = facing
        it.balked = balked
        it.rise = rise
        it.point = point
        it.setOff = setOff
        it.partner = partner
        it.covers = covers
        it.still = still
        it.runs = runs
        it.way = way
        it.guard = guard
        it.look = look
        it.looked = looked
        it.ticksLeft = ticksLeft
        it.there = there
        it.pending = pending
        it.progress = progress
        it.thoughtTick = thoughtTick
        it.noiseTick = noiseTick
        it.newsTick = newsTick
        it.began = began
        it.alarmTick = alarmTick
    }

    internal fun digest(into: Digest) = with(into) {
        state.digest(this)
        add(pose)
        add(taken)
        add(pinned)
        add(slowed)
        add(busy)
        add(out)
        addOptional(duty) { it.digest(this) }
        addAll(route) { add(it) }
        add(leg)
        addOptional(entry) { add(it) }
        add(facing)
        add(balked)
        add(rise)
        add(point)
        addOptional(setOff) { add(it) }
        addOptional(partner) { add(it) }
        add(covers)
        add(still)
        add(runs)
        addOptional(way) { add(it) }
        addOptional(guard) { add(it) }
        add(look)
        add(looked)
        addOptional(ticksLeft) { add(it) }
        add(there)
        addOptional(pending) { it.digest(this) }
        addOptional(progress) { it.digest(this) }
        add(thoughtTick)
        add(noiseTick)
        add(newsTick)
        add(began)
        addOptional(alarmTick) { add(it) }
    }
}

class Minds internal constructor() : Part {
    internal val byFoe = hashMapOf<Long, Mind>()

    /**
     * Looking never stores anything, so a picture or a log cannot change the run. Before a man's first tick this
     * answers with a mind that is not kept, and what is written to it is lost.
     */
    operator fun get(foe: Foe): Mind = byFoe[foe.id] ?: Mind()

    internal fun own(foe: Foe): Mind = byFoe.getOrPut(foe.id) { Mind() }

    override fun copy() = Minds().also { for ((id, mind) in byFoe) it.byFoe[id] = mind.copy() }

    override fun digest(into: Digest) = into.addAll(byFoe.toSortedMap().entries) { (id, mind) ->
        add(id)
        mind.digest(this)
    }

    companion object {
        internal const val KEY = "n022"

        fun of(world: World) = world.parts[KEY] as Minds? ?: Minds()

        internal fun own(world: World) = world.parts.getOrPut(KEY) { Minds() } as Minds
    }
}

/** The mind that is kept. A rule changes a man through this one, and a picture or a log reads him through [Minds.of]. */
fun mindOf(world: World, foe: Foe): Mind = Minds.own(world).own(foe)

/** Adds senses and minds to every foe. The walker takes him wherever his mind wants to go. */
fun Rules.withMinds(walker: Walker = ::walkTo): Rules = withSenses().with(Stage.AI, minds(walker))

internal fun minds(walker: Walker) = Rule { world ->
    val senses = Senses.of(world)
    val minds = Minds.own(world)
    for (foe in world.foes) {
        val sense = senses[foe]
        val mind = minds[foe]
        // Nobody shoots at a man who is far away.
        mind.slowed = mind.pinned && !sense.far
        mind.pinned = false
        if (!sense.far) {
            // Whoever is moved by someone else, or runs, is not asleep.
            if (mind.taken || mind.out) getUp(mind, sense)
        }
        if (!sense.far && foe.hostile && !mind.out) {
            live(world, foe, minds.own(foe), sense, walker)
            continue
        }
        // Whoever moves him instead does so in a later rule.
        foe.velocity = AT_REST
        // He never does what he announced. For a far man it would come much later, when nobody remembers the warning.
        mind.pending = null
    }
}

/** One tick of one man who is near and free to act. */
private fun live(world: World, foe: Foe, mind: Mind, sense: Sense, walker: Walker) {
    settle(world, foe, mind)
    // A gap means that he was far away until now. A man without any earlier tick may just have arrived instead.
    val gap = world.tick - mind.thoughtTick > 1
    val back = gap && mind.thoughtTick >= 0
    val free = back || !mind.taken
    // Men can pass on old sounds by turns, and only something newer than all of them is news.
    val noise = sense.heard?.takeIf { it.tick > mind.noiseTick }
    val sight = (sense.lastSeenTick ?: -1) > mind.thoughtTick
    // Whoever moves him may use walkTo too, and then the memory of that walk is still needed.
    if (back) mind.leave() else if (mind.taken) mind.there = false
    mind.busy = mind.taken
    mind.taken = false
    mind.thoughtTick = world.tick
    mind.began = foe.heading
    mind.noiseTick = noise?.tick ?: mind.noiseTick
    if (noise?.alarms == true) mind.alarmTick = noise.tick

    countDown(world, foe, mind)
    if (free) foe.velocity = AT_REST
    val change = reconsider(world, foe, mind, sense, news = sight || noise != null, missed = noise.takeIf { gap })
    // Only now does he believe the new place. Earlier his old one would count as new.
    if (sight || noise != null) mind.newsTick = max(noise?.tick ?: -1, sense.lastSeenTick ?: -1)
    if (change != null) {
        mind.enter(change.to)
        world.events += change
    } else if (free && !back) {
        // After a change, or a time far away, his body follows one tick later, so a later phase can take him first.
        act(world, foe, mind, sense, walker)
    }
}

/** Metres per second with the weapon up. */
internal const val SEARCH_SPEED = 1.8

/** Shows a pose, and brings his body to the height that goes with it, so sight and shots find him where he is drawn. */
internal fun hold(foe: Foe, mind: Mind, pose: Pose) {
    mind.pose = pose
    foe.stance = when (pose) {
        Pose.LIE -> Stance.PRONE
        Pose.SIT, Pose.WARM, Pose.KNEEL -> Stance.CROUCH
        Pose.STAND, Pose.WALK, Pose.TALK, Pose.WORK, Pose.AIM, Pose.POINT -> Stance.STAND
    }
}

/** What he does about what he believes. */
private fun act(world: World, foe: Foe, mind: Mind, sense: Sense, walker: Walker) {
    if (wakes(foe, mind, sense)) return
    when (val state = mind.state) {
        State.Routine -> work(world, foe, mind, sense, walker)
        is State.Suspicious -> goAndLook(world, foe, mind, state, walker)
        is State.Alert -> search(world, foe, mind, state, walker)
        is State.Combat -> {
            hold(foe, mind, Pose.AIM)
            if (state.lastKnown != foe.pos) face(world, foe, headingOf(state.lastKnown - foe.pos))
        }
        is State.Lost -> {
            hold(foe, mind, Pose.AIM)
            if (!mind.there) mind.there = walker.go(world, foe, state.lastKnown, SEARCH_SPEED) != Walk.WALKING
        }
    }
}
