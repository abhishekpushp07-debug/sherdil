package app.sherdil.ai.squads

import app.sherdil.rules.Foe
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** How alarmed a foe is. LOST is a fight in which he no longer sees the soldier. */
enum class Alarm { ROUTINE, SUSPICIOUS, ALERT, COMBAT, LOST }

/** What squads need from the minds of N022. It goes away when those are merged. */
interface FoeMinds {
    fun alarm(world: World, foe: Foe): Alarm

    /** Makes a man who was told of a place at least alert. The real one is raise in N021, once it works. */
    fun raise(world: World, foe: Foe, at: Vec2)
}

/** Until the minds are merged nobody is ever alarmed. */
object NoMinds : FoeMinds {
    override fun alarm(world: World, foe: Foe) = Alarm.ROUTINE
    override fun raise(world: World, foe: Foe, at: Vec2) = Unit
}
