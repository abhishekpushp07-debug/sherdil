package app.sherdil.ai.pressure

import app.sherdil.rules.Digest
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.World

/** What this phase remembers about a run. */
class Pressure : Part {
    /** While true, no new flank, push or grenade starts. Running ones finish. */
    var hold = false

    override fun copy() = Pressure().also {
        it.hold = hold
    }

    override fun digest(into: Digest) {
        into.add(hold)
    }

    companion object {
        fun of(world: World) = world.parts.getOrPut("n024") { Pressure() } as Pressure
    }
}

/** Suppression, flanking and grenades. */
fun Rules.withPressure(): Rules = this
