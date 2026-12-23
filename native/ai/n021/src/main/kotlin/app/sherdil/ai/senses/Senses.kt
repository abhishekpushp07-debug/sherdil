package app.sherdil.ai.senses

import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.hostile
import kotlin.math.max

/**
 * A sound a foe remembers. Blur is how many metres the place may be off, and 0 means he knows it exactly. A blurred
 * place can lie inside a wall or on his own side of it, so coming within blur of it is near enough.
 * A radius of 0 means a round he felt and did not hear. Later phases tell the two apart by it, so no sound may have it.
 */
data class Heard(val at: Vec2, val tick: Long, val radius: Double, val blur: Double)

/** How sure a foe is, by the awareness that takes him there. */
enum class Notice(val aware: Double) { SUSPICIOUS(35.0), ALERT(70.0), SEEN(100.0) }

/** A foe became this sure. The place is where he believes the soldier is, which may be wrong. */
data class Noticed(val foe: Long, val level: Notice, val at: Vec2) : Event

/** This foe is no longer a threat the player should be warned of. */
data class Forgot(val foe: Long) : Event

/** What one foe knows about the soldier. Every place in here is one he saw or heard, never the true one. */
class Sense {
    /** From 0, knowing nothing, to 100, fully noticed. */
    var aware = 0.0

    /** Awareness never drains below this. A foe who was alarmed once stays more watchful. */
    var base = 0.0

    /** Scales the time he needs to notice. Infinity means he sees nothing. */
    var noticeFactor = 1.0

    /** A sleeper sees nothing and hears only half as far. */
    var asleep = false

    /** A foe far from the action does not look, but he still hears. */
    var far = false

    var seesNow = false
        internal set

    /** Where the soldier was at the last look that found him, which way he faced, and the tick of that look. */
    var lastSeen: Vec2? = null
        internal set
    var lastSeenHeading: Double? = null
        internal set
    var lastSeenTick: Long? = null
        internal set

    /** Ticks since he last saw or heard anything. It stops when his awareness begins to fade, and at his base. */
    var unseenTicks = 0
        internal set

    /**
     * The last sound worth following. A shout writes the place that the man who shouts believes in, then calls raise.
     * It never writes the soldier's true place.
     */
    var heard: Heard? = null

    /** Where someone who hunts the soldier should go first: where he saw him, or a sound that came later. */
    val clue: Vec2? get() {
        val sound = heard ?: return lastSeen
        return if (!seesNow && sound.tick > (lastSeenTick ?: -1)) sound.at else lastSeen
    }

    internal fun copy() = Sense().also {
        it.aware = aware
        it.base = base
        it.noticeFactor = noticeFactor
        it.asleep = asleep
        it.far = far
        it.seesNow = seesNow
        it.lastSeen = lastSeen
        it.lastSeenHeading = lastSeenHeading
        it.lastSeenTick = lastSeenTick
        it.unseenTicks = unseenTicks
        it.heard = heard
    }

    internal fun digest(into: Digest) = with(into) {
        add(aware)
        add(base)
        add(noticeFactor)
        add(asleep)
        add(far)
        add(seesNow)
        addOptional(lastSeen) { add(it) }
        addOptional(lastSeenHeading) { add(it) }
        addOptional(lastSeenTick) { add(it) }
        add(unseenTicks)
        addOptional(heard) {
            add(it.at)
            add(it.tick)
            add(it.radius)
            add(it.blur)
        }
    }

    /** One number for everything in here, so a memory can be compared with an empty one. */
    internal val mark get() = Digest().also(::digest).value
}

/** What every foe knows. Later phases ask here and never look at the soldier themselves. */
class Senses : Part {
    internal val byFoe = hashMapOf<Long, Sense>()

    /** The soldier was rolling at the end of the last tick, so that roll has made its noise. */
    internal var rolling = false

    operator fun get(foe: Foe) = get(foe.id)

    operator fun get(id: Long): Sense = byFoe.getOrPut(id) { Sense() }

    /** The foes the player should be warned of when the last tick ended, by id, lowest first. */
    var threats: List<Long> = emptyList()
        internal set

    /** Finds who is a threat at the end of a tick, and tells once about everyone who no longer is. */
    internal fun updateThreats(world: World) {
        // This asks for every foe in the world, so any memory beyond their number belongs to someone who is gone.
        val now = world.foes.filter { this[it].aware >= Notice.SUSPICIOUS.aware && it.hostile }.map { it.id }.sorted()
        if (byFoe.size > world.foes.size) byFoe.keys.retainAll(world.foes.map { it.id }.toSet())
        if (now == threats) return
        for (id in threats - now.toSet()) world.events += Forgot(id)
        threats = now
    }

    override fun copy() = Senses().also {
        for ((id, sense) in byFoe) it.byFoe[id] = sense.copy()
        it.rolling = rolling
        it.threats = threats
    }

    /** Asking about a foe may give him an empty memory. That is not a change, so empty ones are left out. */
    override fun digest(into: Digest) = with(into) {
        addAll(byFoe.toSortedMap().entries.filter { it.value.mark != EMPTY }) { (id, sense) ->
            add(id)
            sense.digest(this)
        }
        add(rolling)
        addAll(threats) { add(it) }
    }

    companion object {
        internal const val NAME = "n021"
        private val EMPTY = Sense().mark

        /**
         * The first call in a world that has never been stepped adds the part, and the fingerprint counts it. Compare
         * fingerprints only after a step.
         */
        fun of(world: World) = world.parts.getOrPut(NAME) { Senses() } as Senses
    }
}

/**
 * Makes a foe at least this sure of a place he saw, heard or was told about. It never makes him less sure, and it does
 * nothing to a foe who is dead or gave up.
 */
fun raise(world: World, foe: Foe, level: Notice, at: Vec2) {
    if (!foe.hostile) return
    val sense = Senses.of(world)[foe]
    learn(world, foe, sense, max(sense.aware, level.aware), at)
}

/** Something new about this place makes a foe this aware, and he tells each level he passes on the way up. */
internal fun learn(world: World, foe: Foe, sense: Sense, aware: Double, at: Vec2) {
    for (level in Notice.entries) if (sense.aware < level.aware && level.aware <= aware) world.events += Noticed(foe.id, level, at)
    sense.aware = aware
    sense.unseenTicks = 0
}

private fun warn(world: World) = Senses.of(world).updateThreats(world)

/** Adds eyes and ears to every foe. They listen at the end of a tick, after every step and shot of that tick. */
fun Rules.withSenses(): Rules =
    with(Stage.SENSES, ::watch).with(Stage.END, ::makeNoise).with(Stage.END, ::hear).with(Stage.END, ::feel).with(Stage.END, ::warn)
