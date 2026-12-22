package app.sherdil.ai.squads

import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Noticed
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.hostile

/** A man called out where he believes the soldier is. The contact names the message. */
data class Shout(val who: Long, val squad: Long, val at: Vec2, val contact: Contact) : Event

/** What a man has done about the present alarm. */
internal enum class Voice { QUIET, SHOUTED }

/** The foes who can take part, by id: alive, still fighting and near enough to be played in full. */
private fun active(world: World): Map<Long, Foe> {
    val senses = Senses.of(world)
    return world.foes.filter { it.hostile && !senses[it].far }.associateBy { it.id }
}

/** Runs after this tick's shots, so a man who has just been killed says nothing. */
internal fun Squads.talk(world: World, minds: FoeMinds) {
    val active = active(world)
    val noticed = world.events.filterIsInstance<Noticed>().associateBy { it.foe }
    for (squad in all) {
        var highest = Alarm.ROUTINE
        for (member in squad.members) {
            val foe = active[member.id] ?: continue
            val alarm = minds.alarm(world, foe)
            highest = maxOf(highest, alarm)
            if (alarm < Alarm.ALERT) member.voice = Voice.QUIET
            val notice = noticed[foe.id] ?: continue
            if (notice.level >= Notice.ALERT && member.voice == Voice.QUIET) {
                member.voice = Voice.SHOUTED
                shout(world, foe, squad, Contact(notice.at, seen = world.tick, message = nextMessage++))
            }
        }
        squad.settleMood(highest)
    }
}

private fun shout(world: World, foe: Foe, squad: Squad, contact: Contact) {
    world.events += Shout(foe.id, squad.id, foe.pos, contact)
    world.events += Event.Noise(foe.id, foe.pos, SquadTable.SHOUT_METRES)
}
