package app.sherdil.ai.minds

import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.withSenses
import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.Part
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

    internal fun copy() = Mind().also {
        it.state = state
        it.pose = pose
    }

    internal fun digest(into: Digest) = with(into) {
        state.digest(this)
        add(pose)
    }
}

class Minds private constructor() : Part {
    private val byFoe = sortedMapOf<Long, Mind>()

    /**
     * Looking never stores anything, so a picture or a log cannot change the run. Before a man's first tick this
     * answers with a mind that is not kept, and what is written to it is lost.
     */
    operator fun get(foe: Foe): Mind = byFoe[foe.id] ?: Mind()

    /** The mind that is kept, for the rules to change. */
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

fun Rules.withMinds(): Rules = withSenses().with(Stage.AI, ::think)

internal fun think(world: World) {
    val senses = Senses.of(world)
    val minds = Minds.own(world)
    for (foe in world.foes) {
        val mind = minds.own(foe)
        if (!foe.hostile) continue
        val change = changeOf(foe.id, mind.state, senses[foe]) ?: continue
        mind.state = change.to
        world.events += change
    }
}
