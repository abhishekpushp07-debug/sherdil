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
import app.sherdil.rules.World
import app.sherdil.rules.hostile

/** What the body shows. The renderer draws it. */
enum class Pose { STAND, WALK, SIT, WARM, LIE, TALK, WORK, AIM, POINT }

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
    internal var pending: Pending? = null
    internal var progress: Progress? = null

    /** The last tick in which he was near and able to act, so a gap shows that he was far away. */
    internal var thoughtTick = -1L

    /** The tick of the last noise he dealt with. */
    internal var noiseTick = -1L

    internal fun copy() = Mind().also {
        it.state = state
        it.pose = pose
        it.taken = taken
        it.pending = pending
        it.progress = progress
        it.thoughtTick = thoughtTick
        it.noiseTick = noiseTick
    }

    internal fun digest(into: Digest) = with(into) {
        state.digest(this)
        add(pose)
        add(taken)
        addOptional(pending) { it.digest(this) }
        addOptional(progress) { it.digest(this) }
        add(thoughtTick)
        add(noiseTick)
    }
}

class Minds private constructor() : Part {
    private val byFoe = sortedMapOf<Long, Mind>()

    /**
     * Looking never stores anything, so a picture or a log cannot change the run. Before a man's first tick this
     * answers with a mind that is not kept, and what is written to it is lost.
     */
    operator fun get(foe: Foe): Mind = byFoe[foe.id] ?: Mind()

    internal fun own(foe: Foe): Mind = byFoe.getOrPut(foe.id) { Mind() }

    override fun copy() = Minds().also { for ((id, mind) in byFoe) it.byFoe[id] = mind.copy() }

    override fun digest(into: Digest) = into.addAll(byFoe.entries) { (id, mind) ->
        add(id)
        mind.digest(this)
    }

    companion object {
        private const val KEY = "n022"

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
        when {
            sense.far -> {}
            foe.hostile -> live(world, foe, minds.own(foe), sense, walker)
            else -> {
                // Whatever he announced will not happen any more, and he walks no farther.
                minds[foe].pending = null
                foe.velocity = AT_REST
            }
        }
    }
}

/** One tick of one man who is near and free to act. */
private fun live(world: World, foe: Foe, mind: Mind, sense: Sense, walker: Walker) {
    val back = world.tick - mind.thoughtTick > 1
    val free = back || !mind.taken
    val missed = sense.heard?.takeIf { back && it.tick > mind.noiseTick }
    mind.taken = false
    mind.thoughtTick = world.tick
    mind.noiseTick = sense.heard?.tick ?: mind.noiseTick

    countDown(world, foe, mind)
    if (free) foe.velocity = AT_REST
    val change = changeOf(foe.id, mind.state, sense, missed)
    if (change != null) {
        // His body follows on the next tick, so a later phase may already move him on this one.
        mind.state = change.to
        world.events += change
    } else if (free) {
        act(mind)
    }
}

/** What he does about what he believes. */
private fun act(mind: Mind) {
    mind.pose = when (mind.state) {
        State.Routine, is State.Suspicious -> Pose.STAND
        is State.Alert, is State.Combat, is State.Lost -> Pose.AIM
    }
}
