// STAND-IN for N021, which is not published yet. It holds the agreed names and notices nothing by itself.
// Delete this file as soon as claude/sherdil-n021 can be merged.
package app.sherdil.ai.senses

import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** What one foe knows about the soldier. */
class Sense {
    var aware = 0.0
    var base = 0.0
    var seesNow = false
    var lastSeen: Vec2? = null
    var lastSeenTick = 0L
    var heard: Vec2? = null
    var heardTick = 0L

    /** The radius of the heard noise in metres. */
    var heardLoud = 0.0

    /** Scales the time he needs to notice someone. It belongs to the kind of enemy. */
    var noticeFactor = 1.0

    /** A sleeper sees nothing and hears at half the distance. Only N022 writes it. */
    var asleep = false

    /** The director moves a far foe cheaply, and the other phases leave him alone. */
    var far = false

    fun copy() = Sense().also {
        it.aware = aware
        it.base = base
        it.seesNow = seesNow
        it.lastSeen = lastSeen
        it.lastSeenTick = lastSeenTick
        it.heard = heard
        it.heardTick = heardTick
        it.heardLoud = heardLoud
        it.noticeFactor = noticeFactor
        it.asleep = asleep
        it.far = far
    }

    fun digest(into: Digest) = with(into) {
        add(aware)
        add(base)
        add(seesNow)
        addOptional(lastSeen) { add(it) }
        add(lastSeenTick)
        addOptional(heard) { add(it) }
        add(heardTick)
        add(heardLoud)
        add(noticeFactor)
        add(asleep)
        add(far)
    }
}

class Senses private constructor() : Part {
    private val byFoe = sortedMapOf<Long, Sense>()

    operator fun get(foe: Foe) = byFoe.getOrPut(foe.id) { Sense() }

    override fun copy() = Senses().also { for ((id, sense) in byFoe) it.byFoe[id] = sense.copy() }

    override fun digest(into: Digest) = into.addAll(byFoe.entries) { (id, sense) ->
        add(id)
        sense.digest(this)
    }

    companion object {
        fun of(world: World) = world.parts.getOrPut("n021") { Senses() } as Senses
    }
}

fun Rules.withSenses(): Rules = this
