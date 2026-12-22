package app.sherdil.ai.squads

import app.sherdil.rules.SquadRole
import app.sherdil.rules.World

/**
 * Before a fight everyone has his own job. In a fight the squad always keeps a man on the line: when the last one is
 * lost, the healthiest flanker takes his place and keeps it.
 */
internal fun Squads.giveJobs(world: World) {
    val active = activeFoes(world)
    for (squad in all) {
        val fighting = squad.state == Mood.ENGAGED
        var flanker: Member? = null
        var health = 0.0
        for (member in squad.members) {
            val foe = active[member.id]
            member.job = if (fighting && foe != null) member.job ?: foe.kind.squad else foe?.kind?.squad
            if (foe != null && member.job == SquadRole.FLANK && foe.hp > health) {
                flanker = member
                health = foe.hp
            }
        }
        if (fighting && squad.members.none { it.job == SquadRole.LINE }) flanker?.job = SquadRole.LINE
    }
}
