package app.sherdil.ai.n027

import app.sherdil.rules.Foe
import app.sherdil.rules.World
import app.sherdil.rules.hostile

/** What a living foe is to the soldier, from no part in the fight at all to shooting at him. */
enum class Threat {
    /** He runs for a way out, has given up or is tied. */
    OUT, CALM, SUSPICIOUS, ALERT, FIGHTING
}

/** Everything the director asks of the phases below it. Tests hand in a small one of their own. */
interface Below {
    fun threat(world: World, foe: Foe): Threat

    /** A far foe does not look, plan or fight. He still hears. */
    fun isFar(world: World, foe: Foe): Boolean

    fun setFar(world: World, foe: Foe, far: Boolean)

    /**
     * Lets a calm man live this many ticks of his routine at once: he walks straight on, pauses and turns, and looks
     * for nobody. A near man lives through the same code one tick at a time, so both take the same way.
     */
    fun walkRoutine(world: World, foe: Foe, ticks: Int)

    /** While true, no new flank, push or grenade starts. Running ones finish. */
    fun holdPushes(world: World, hold: Boolean)
}

/** The dead and those who gave up are out of the fight, whatever the phases below still say. */
internal fun Below.threatOf(world: World, foe: Foe) = if (foe.hostile) threat(world, foe) else Threat.OUT
