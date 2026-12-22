package app.sherdil.ai.pressure

import app.sherdil.rules.Digest
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.World

/** What this phase remembers about a run. */
class Pressure : Part {
    /** While true, no new flank, push or grenade starts. Running ones finish. */
    var hold = false

    /** Whoever had a round pass close, by id. */
    internal val strains = sortedMapOf<Long, Strain>()

    override fun copy() = Pressure().also {
        it.hold = hold
        it.strains += strains
    }

    override fun digest(into: Digest) = with(into) {
        add(hold)
        addAll(strains.entries) { (who, strain) ->
            add(who)
            add(strain.value)
            add(strain.since)
        }
    }

    companion object {
        fun of(world: World) = world.parts.getOrPut("n024") { Pressure() } as Pressure
    }
}

/** Suppression, flanking and grenades. */
fun Rules.withPressure(): Rules = this
    // The first tick makes the part, so a screen that only reads it never changes the run.
    .with(Stage.INPUT) { Pressure.of(it) }
    .with(Stage.DAMAGE, ::suppress)
