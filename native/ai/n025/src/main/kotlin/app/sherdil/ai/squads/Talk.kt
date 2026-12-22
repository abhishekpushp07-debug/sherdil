package app.sherdil.ai.squads

import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Noticed
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Body
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.hostile

/** A man called out where he believes the soldier is. The contact names the message. */
data class Shout(val who: Long, val squad: Long, val at: Vec2, val contact: Contact) : Event

/** One man learned a contact from another. The tick is when the words reached him. */
data class Told(val contact: Contact, val sender: Long, val receiver: Long, val squad: Long, val tick: Long) : Event

/** What a man has done about the present alarm. */
internal enum class Voice { QUIET, TOLD, SHOUTED }

private class Talk(private val world: World, private val squads: Squads, private val minds: FoeMinds) {
    /** The foes who can take part, by id: alive, still fighting and near enough to be played in full. */
    private val active = world.foes.filter { it.hostile && !Senses.of(world)[it].far }.associateBy { it.id }

    fun run() {
        val noticed = world.events.filterIsInstance<Noticed>().associateBy { it.foe }
        // Everyone decides before anybody speaks, so the first shout does not silence the second man.
        val shouts = mutableListOf<() -> Unit>()
        for (squad in squads.all) {
            var highest = Alarm.ROUTINE
            for (member in squad.members) {
                val foe = active[member.id] ?: continue
                val alarm = minds.alarm(world, foe)
                highest = maxOf(highest, alarm)
                if (alarm < Alarm.ALERT) member.voice = Voice.QUIET
                val notice = noticed[foe.id] ?: continue
                // A man who was only told shouts when he sees the soldier himself.
                val enough = if (member.voice == Voice.TOLD) Notice.SEEN else Notice.ALERT
                if (member.voice == Voice.SHOUTED || notice.level < enough) continue
                member.voice = Voice.SHOUTED
                shouts += { shout(foe, member, squad, Contact(notice.at, seen = world.tick, message = squads.nextMessage++)) }
            }
            squad.settleMood(highest)
        }
        shouts.forEach { it() }
    }

    private fun shout(foe: Foe, member: Member, squad: Squad, contact: Contact) {
        member.contact = contact
        squad.learn(contact)
        world.events += Shout(foe.id, squad.id, foe.pos, contact)
        world.events += Event.Noise(foe.id, foe.pos, SquadTable.SHOUT_METRES)
        for (mate in squad.members) {
            val hearer = active[mate.id] ?: continue
            if (mate === member || distance(foe.pos, hearer.pos) > SquadTable.SHOUT_METRES || ridgeBetween(world, foe, hearer)) continue
            tell(hearer, mate, squad, contact, sender = foe.id)
        }
    }

    private fun tell(foe: Foe, member: Member, squad: Squad, contact: Contact, sender: Long) {
        if (knows(foe, member) >= contact.seen) return
        member.contact = contact
        if (member.voice == Voice.QUIET) member.voice = Voice.TOLD
        minds.raise(world, foe, contact.place)
        world.events += Told(contact, sender, foe.id, squad.id, world.tick)
    }

    /** The tick of his newest news. A glimpse counts only once it has alarmed him, or a warning would be lost on him. */
    private fun knows(foe: Foe, member: Member): Long {
        val told = member.contact?.seen ?: -1
        val sense = Senses.of(world)[foe]
        if (sense.aware < Notice.ALERT.aware) return told
        return maxOf(told, sense.lastSeenTick ?: -1, sense.heard?.tick ?: -1)
    }
}

/** Runs after this tick's shots, so a man who has just been killed says nothing. */
internal fun Squads.talk(world: World, minds: FoeMinds) = Talk(world, this, minds).run()

/** Whether the ground rises above the straight line between two men's eyes. The looks are less than a metre apart. */
private fun ridgeBetween(world: World, a: Body, b: Body): Boolean {
    val terrain = world.terrain
    if (terrain.level) return false
    val from = terrain.height(a.pos) + a.eyes
    val to = terrain.height(b.pos) + b.eyes
    val parts = distance(a.pos, b.pos).toInt() + 1
    return (1 until parts).any { step ->
        val share = step.toDouble() / parts
        terrain.height(between(a.pos, b.pos, share)) > from + (to - from) * share
    }
}
