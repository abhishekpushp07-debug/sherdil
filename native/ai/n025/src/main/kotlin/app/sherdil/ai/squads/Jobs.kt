package app.sherdil.ai.squads

import app.sherdil.rules.FoeKind
import app.sherdil.rules.World

/** What a man does for his squad in a fight. */
enum class Job { SENTRY, LINE, FLANK, SUPPORT, OVERWATCH, PUSH, COMMAND, CREW }

/** From the squad field of design2/enemies.json. */
val FoeKind.job get() = when (this) {
    FoeKind.PEHREDAR -> Job.SENTRY
    FoeKind.BANDOOKCHI -> Job.LINE
    FoeKind.DHAAVA -> Job.FLANK
    FoeKind.GOLABAAZ, FoeKind.MACHINEGUN -> Job.SUPPORT
    FoeKind.NISHANCHI -> Job.OVERWATCH
    FoeKind.DHAALWALA, FoeKind.BHAARI -> Job.PUSH
    FoeKind.RADIOWALA, FoeKind.SARDAR -> Job.COMMAND
    FoeKind.TOPWALA, FoeKind.DRONEWALA -> Job.CREW
}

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
            member.job = if (fighting && foe != null) member.job ?: foe.kind.job else foe?.kind?.job
            if (foe != null && member.job == Job.FLANK && foe.hp > health) {
                flanker = member
                health = foe.hp
            }
        }
        if (fighting && squad.members.none { it.job == Job.LINE }) flanker?.job = Job.LINE
    }
}
