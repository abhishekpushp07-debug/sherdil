package app.sherdil.ai.squads

import app.sherdil.ai.minds.Changed
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Why
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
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

/** What one man's state of mind makes of his squad. A man who lost sight of the soldier still fights. */
private fun moodOf(state: State) = when (state) {
    State.Routine, is State.Suspicious -> Mood.CALM
    is State.Alert -> Mood.SEARCHING
    is State.Combat, is State.Lost -> Mood.ENGAGED
}

private class Talk(private val world: World, private val squads: Squads) {
    private val present = presentFoes(world)

    /** Only a man near the fight starts to talk. Everyone hears, and a man who is told may pass it on. */
    private val active = activeFoes(world)

    fun run() {
        interrupt()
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

    /** Settles every squad's mood and finds the men who have just been alarmed by their own senses. */
    private fun listen(): List<() -> Unit> {
        val changes = world.events.filterIsInstance<Changed>().associateBy { it.who }
        // Everyone decides before anybody speaks, so the first shout does not silence the second man.
        val shouts = mutableListOf<() -> Unit>()
        for (squad in squads.all) {
            var mood = Mood.CALM
            var over = true
            for (member in squad.members) {
                val foe = present[member.id] ?: continue
                val state = Minds.of(world)[foe].state
                val change = changes[foe.id]
                // Each man forgets for himself when he gives up. One who was told and has not thought about it yet does not.
                if (change?.to == State.Routine) member.contact = null
                if (state != State.Routine || member.contact != null) over = false
                // A far man starts nothing, but the squad does not forget the fight while he remembers it.
                if (foe.id !in active) continue
                mood = maxOf(mood, moodOf(state))
                if (moodOf(state) == Mood.CALM) member.voice = Voice.QUIET
                if (change == null) continue
                // A man who was only told turns alert too. He shouts when he sees the soldier himself.
                val enough = if (member.voice == Voice.TOLD) Mood.ENGAGED else Mood.SEARCHING
                if (member.voice == Voice.SHOUTED || moodOf(change.to) < enough) continue
                val contact = contactOf(foe, change) ?: continue
                member.voice = Voice.SHOUTED
                member.contact = contact
                shouts += { shout(foe, squad, contact) }
            }
            squad.settle(mood, over)
        }
        return shouts
    }

    /** The place that alarmed him, as he believes it, and when he saw or heard the soldier there. */
    private fun contactOf(foe: Foe, change: Changed): Contact? {
        val place = when (val state = change.to) {
            State.Routine, is State.Suspicious -> return null
            is State.Alert -> state.lastKnown
            is State.Combat -> state.lastKnown
            is State.Lost -> state.lastKnown
        }
        val sense = Senses.of(world)[foe]
        val sound = sense.heard.takeIf { change.why == Why.HEARD }
        val tick = sound?.tick ?: sense.lastSeenTick ?: return null
        return Contact(place, tick, message = squads.nextMessage++, sound?.blur ?: 0.0)
    }

    private fun shout(foe: Foe, squad: Squad, contact: Contact, relays: Long? = null) {
        squad.learn(contact)
        world.events += Shout(foe.id, squad.id, foe.pos, contact, relays)
        world.events += Event.Noise(foe.id, foe.pos, SquadTable.SHOUT_METRES, foe.raised)
        for (mate in squad.members) {
            val hearer = present[mate.id] ?: continue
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
                val foe = present[member.id]?.takeIf { it.kind.hasRadio && it !== from } ?: continue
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

    private fun tell(foe: Foe, member: Member, squad: Squad, contact: Contact, sender: Long): Boolean {
        if (!brief(world, foe, member, squad, contact)) return false
        world.events += Told(contact, sender, foe.id, squad.id, world.tick)
        return true
    }
}

/** Gives a man news from somebody else. False when he already knew something at least as good. */
internal fun brief(world: World, foe: Foe, member: Member, squad: Squad, contact: Contact): Boolean {
    val sense = Senses.of(world)[foe]
    // A sound is too vague to count here. A glimpse counts only once it has alarmed him, or a warning would be lost on him.
    val saw = sense.lastSeenTick.takeIf { sense.aware >= Notice.ALERT.aware } ?: -1
    if (saw >= contact.seen || !contact.beats(member.contact)) return false
    member.contact = contact
    squad.learn(contact)
    if (member.voice == Voice.QUIET) member.voice = Voice.TOLD
    if (leads(world, foe, member, contact)) {
        // He hears it now, though it is about an earlier moment. The contact keeps that one.
        sense.heard = Heard(contact.place, world.tick, SquadTable.SHOUT_METRES, contact.blur).also { member.words = it }
    }
    raise(world, foe, Notice.ALERT, contact.place)
    return true
}

/** Whether the words send him to their place. Otherwise he saw or heard something better himself. */
private fun leads(world: World, foe: Foe, member: Member, contact: Contact): Boolean {
    val sense = Senses.of(world)[foe]
    // At his routine he is done with whatever he saw and heard. A far man has not thought yet about what still troubles him.
    if (Minds.of(world)[foe].state == State.Routine && !(sense.far && sense.aware >= Notice.SUSPICIOUS.aware)) return true
    if ((sense.lastSeenTick ?: -1) >= contact.seen) return false
    // What he was told before counts by its contact, and this one beats that already.
    val sound = sense.heard.takeIf { it != member.words } ?: return true
    return contact.beats(sound.tick, sound.blur)
}

/** Runs after this tick's shots, so a man who has just been killed says nothing. */
internal fun Squads.talk(world: World) = Talk(world, this).run()

/**
 * Whether the ground rises above the straight line between two men, at the eyes of a standing man. A voice carries over a
 * low bank, whether they stand or kneel. The looks are less than a metre apart.
 */
private fun ridgeBetween(world: World, a: Body, b: Body): Boolean {
    val terrain = world.terrain
    if (terrain.level) return false
    val from = terrain.height(a.pos) + a.raised + Entry.EYES
    val to = terrain.height(b.pos) + b.raised + Entry.EYES
    val parts = distance(a.pos, b.pos).toInt() + 1
    return (1 until parts).any { step ->
        val share = step.toDouble() / parts
        terrain.height(between(a.pos, b.pos, share)) > from + (to - from) * share
    }
}
