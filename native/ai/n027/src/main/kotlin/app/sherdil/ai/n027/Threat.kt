package app.sherdil.ai.n027

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Foe
import app.sherdil.rules.World
import app.sherdil.rules.hostile

/** What a foe is to the soldier, from no part in the fight at all to shooting at him. */
internal enum class Threat {
    /** He is dead, has given up or runs for a way out. */
    OUT, CALM, SUSPICIOUS, ALERT, FIGHTING
}

/**
 * A far man does not think, so his mind says nothing yet about what he has just heard or been told. His senses do.
 * One who has lost the soldier searches for him and no longer fights him.
 */
internal fun threatOf(world: World, foe: Foe): Threat {
    val mind = Minds.of(world)[foe]
    if (!foe.hostile || mind.out) return Threat.OUT
    val state = mind.state
    val aware = Senses.of(world)[foe].aware
    return when {
        state is State.Combat -> Threat.FIGHTING
        state is State.Lost || state is State.Alert || aware >= Notice.ALERT.aware -> Threat.ALERT
        state is State.Suspicious || aware >= Notice.SUSPICIOUS.aware -> Threat.SUSPICIOUS
        else -> Threat.CALM
    }
}
