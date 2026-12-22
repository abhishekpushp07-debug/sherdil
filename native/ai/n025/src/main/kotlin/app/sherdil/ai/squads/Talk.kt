package app.sherdil.ai.squads

import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Noticed
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.raise
import app.sherdil.rules.Body
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.hostile

/** A man called out where he believes the soldier is. The contact names the message. If he passes on a radio report, relays names that. */
data class Shout(val who: Long, val squad: Long, val at: Vec2, val contact: Contact, val relays: Long? = null) : Event

enum class RadioStage { START, DONE }

/** A radio man began to report, or his report went out. A report he could not finish has no DONE. */
data class Radio(val sender: Long, val squad: Long, val at: Vec2, val contact: Contact, val stage: RadioStage) : Event

/** A radio report on its way. The contact holds its id. */
internal data class Message(val sender: Long, val contact: Contact, val sent: Long, val due: Long) {
    fun digest(into: Digest) = with(into) {
        add(sender)
        contact.digest(this)
        add(sent)
        add(due)
    }
}

/** One man learned a contact from another. The tick is when the words reached him. */
data class Told(val contact: Contact, val sender: Long, val receiver: Long, val squad: Long, val tick: Long) : Event

/** What a man has done about the present alarm. */
internal enum class Voice { QUIET, TOLD, SHOUTED }

/** Only these men carry a radio. */
val FoeKind.hasRadio get() = this == FoeKind.RADIOWALA || this == FoeKind.SARDAR

private class Talk(private val world: World, private val squads: Squads, private val minds: FoeMinds) {
    private val hostile = world.foes.filter { it.hostile }.associateBy { it.id }
    private val active = activeFoes(world)

    fun run() {
        interrupt()
        // This reads what the senses noticed before anybody is told, because telling a man makes them notice too.
        listen().forEach { it() }
        deliver()
        transmit()
    }

    /** A sender who is out of the fight never finishes, and one who was hit begins his two seconds again. */
    private fun interrupt() {
        if (squads.messages.isEmpty()) return
        squads.messages.removeAll { it.sender !in active }
        val hit = world.events.mapNotNullTo(hashSetOf()) { (it as? Event.Hit)?.target }
        squads.messages.replaceAll { if (it.sender in hit) it.copy(due = world.tick + SquadTable.RADIO_TICKS) else it }
    }

    /** Settles every squad's mood and finds the men whose own senses give them something to shout. */
    private fun listen(): List<() -> Unit> {
        val noticed = world.events.filterIsInstance<Noticed>().associateBy { it.foe }
        // Everyone decides before anybody speaks, so the first shout does not silence the second man.
        val shouts = mutableListOf<() -> Unit>()
        for (squad in squads.all) {
            var highest = Alarm.ROUTINE
            var forget = true
            for (member in squad.members) {
                val foe = hostile[member.id] ?: continue
                val alarm = minds.alarm(world, foe)
                if (alarm > Alarm.ROUTINE) forget = false
                // A far man takes no part, but the squad does not forget the fight while he remembers it.
                if (foe.id !in active) continue
                highest = maxOf(highest, alarm)
                if (alarm < Alarm.ALERT) member.voice = Voice.QUIET
                val notice = noticed[foe.id] ?: continue
                // A man who was only told shouts when he sees the soldier himself.
                val enough = if (member.voice == Voice.TOLD) Notice.SEEN else Notice.ALERT
                if (member.voice == Voice.SHOUTED || notice.level < enough) continue
                member.voice = Voice.SHOUTED
                val contact = Contact(notice.at, seen = world.tick, message = squads.nextMessage++)
                member.contact = contact
                shouts += { shout(foe, squad, contact) }
            }
            squad.settleMood(highest, forget)
        }
        return shouts
    }

    private fun shout(foe: Foe, squad: Squad, contact: Contact, relays: Long? = null) {
        squad.learn(contact)
        world.events += Shout(foe.id, squad.id, foe.pos, contact, relays)
        world.events += Event.Noise(foe.id, foe.pos, SquadTable.SHOUT_METRES)
        for (mate in squad.members) {
            val hearer = active[mate.id] ?: continue
            if (hearer === foe || distance(foe.pos, hearer.pos) > SquadTable.SHOUT_METRES || ridgeBetween(world, foe, hearer)) continue
            tell(hearer, mate, squad, contact, sender = foe.id)
        }
    }

    /** A report reaches every other radio. In another squad the man who hears it passes it on with one shout. */
    private fun deliver() {
        val due = squads.messages.filter { it.due <= world.tick }
        squads.messages.removeAll(due)
        for ((sender, report) in due) {
            val from = active.getValue(sender)
            val home = checkNotNull(squads[from])
            world.events += Radio(sender, home.id, from.pos, report, RadioStage.DONE)
            squads.aired = maxOf(squads.aired, report.seen)
            // Every radio hears it before anybody shouts, or the first shout would keep the next man from passing it on.
            val relays = mutableListOf<Pair<Foe, Squad>>()
            for (squad in squads.all) for (member in squad.members) {
                val foe = active[member.id]?.takeIf { it.kind.hasRadio && it !== from } ?: continue
                if (tell(foe, member, squad, report, sender) && squad !== home) relays += foe to squad
            }
            for ((foe, squad) in relays) shout(foe, squad, report.copy(message = squads.nextMessage++), relays = report.message)
        }
    }

    /** One man in each squad may be on the air. He sends what he himself knows, once. */
    private fun transmit() {
        for (squad in squads.all) {
            var sender: Foe? = null
            var news: Contact? = null
            for (member in squad.members) {
                val contact = member.contact?.takeIf { it.seen > squads.aired } ?: continue
                val foe = active[member.id]?.takeIf { it.kind.hasRadio } ?: continue
                if (sender == null || sender.kind == FoeKind.SARDAR && foe.kind == FoeKind.RADIOWALA) {
                    sender = foe
                    news = contact
                }
            }
            if (sender == null || news == null || squads.messages.any { on -> squad.members.any { it.id == on.sender } }) continue
            val report = news.copy(message = squads.nextMessage++)
            squads.messages += Message(sender.id, report, sent = world.tick, due = world.tick + SquadTable.RADIO_TICKS)
            world.events += Radio(sender.id, squad.id, sender.pos, report, RadioStage.START)
        }
    }

    /** False when he already knew something at least as new. */
    private fun tell(foe: Foe, member: Member, squad: Squad, contact: Contact, sender: Long): Boolean {
        if (knows(foe, member) >= contact.seen) return false
        member.contact = contact
        squad.learn(contact)
        if (member.voice == Voice.QUIET) member.voice = Voice.TOLD
        raise(world, foe, Notice.ALERT, contact.place)
        world.events += Told(contact, sender, foe.id, squad.id, world.tick)
        return true
    }

    /**
     * The tick of his newest sighting, his own or one he was told. A sound is too vague to count. A glimpse counts only
     * once it has alarmed him, or a warning would be lost on him.
     */
    private fun knows(foe: Foe, member: Member): Long {
        val sense = Senses.of(world)[foe]
        val seen = sense.lastSeenTick.takeIf { sense.aware >= Notice.ALERT.aware }
        return maxOf(member.contact?.seen ?: -1, seen ?: -1)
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
