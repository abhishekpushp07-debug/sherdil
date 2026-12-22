package app.sherdil.ai.n027

import app.sherdil.rules.DT
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Part
import app.sherdil.rules.World
import app.sherdil.rules.hostile
import kotlin.math.max
import kotlin.math.min

/** How hot a fight feels, from 0 to 100. The amounts are our choices. */
object Heat {
    const val MOST = 100.0
    const val PER_FIGHTER = 12.0

    /** Points a second. */
    const val RISE = 20.0
}

/** Everything the director remembers, in the world under "n027". */
class Director : Part {
    var intensity = 0.0
        internal set

    override fun copy() = Director().also { it.intensity = intensity }

    override fun digest(into: Digest) = into.add(intensity)

    companion object {
        const val NAME = "n027"

        fun of(world: World) = world.parts.getOrPut(NAME) { Director() } as Director
    }
}

/** Harm to the soldier and men who fight him heat the fight. */
internal fun feel(world: World, below: Below) {
    val director = Director.of(world)
    val fighters = world.foes.count { it.hostile && below.threat(world, it) == Threat.FIGHTING }
    val harm = world.events.sumOf { if (it is Event.Hit && it.target == world.soldier.id) it.damage else 0.0 }
    val hurt = director.intensity + harm
    val risen = min(hurt + Heat.RISE * DT, fighters * Heat.PER_FIGHTER)
    director.intensity = min(Heat.MOST, max(hurt, risen))
}
