package app.sherdil.ai.squads

import app.sherdil.rules.Foe
import app.sherdil.rules.World

/** How alarmed a foe is. LOST is a fight in which he no longer sees the soldier. */
enum class Alarm { ROUTINE, SUSPICIOUS, ALERT, COMBAT, LOST }

/** What squads need from the minds of N022. It goes away when those are merged. */
interface FoeMinds {
    fun alarm(world: World, foe: Foe): Alarm
}

/** Until the minds are merged nobody is ever alarmed. */
object NoMinds : FoeMinds {
    override fun alarm(world: World, foe: Foe) = Alarm.ROUTINE
}
