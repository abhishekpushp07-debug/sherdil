package app.sherdil.ai.squads

import app.sherdil.ai.fight.Spot
import app.sherdil.ai.senses.Heard
import app.sherdil.rules.FoeKind
import app.sherdil.rules.SquadRole
import app.sherdil.save.PartCodec
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter

/** The squads in a saved game. Raise the version when a field changes, once a game with it has been released. */
object SquadsCodec : PartCodec<Squads> {
    override val name = Squads.NAME
    override val version = 1

    override fun write(part: Squads, to: SaveWriter) = with(to) {
        plan(part.plan)
        list(part.all) { squad(it) }
        long(part.nextMessage)
        list(part.messages) {
            long(it.sender)
            contact(it.contact)
            long(it.sent)
            long(it.due)
        }
        long(part.aired)
        list(part.waiting) { waiting(it) }
        list(part.answered) { long(it) }
        list(part.coming) { waiting(it) }
    }

    override fun read(from: SaveReader, version: Int) = with(from) {
        Squads(plan()).also { squads ->
            squads.restore(list { squad() })
            squads.nextMessage = long()
            squads.messages += list { Message(sender = long(), contact = contact(), sent = long(), due = long()) }
            squads.aired = long()
            squads.waiting += list { waiting() }
            squads.answered += list { long() }
            squads.coming += list { waiting() }
        }
    }
}

private fun SaveWriter.plan(plan: SquadPlan) {
    list(plan.squads) { squad ->
        long(squad.id)
        list(squad.members) { long(it) }
    }
    list(plan.entries) {
        long(it.id)
        point(it.pos)
        choice(it.kind)
    }
    optional(plan.reinforcements) { help ->
        list(help.squads) { men -> list(men) { choice(it) } }
        int(help.cap)
        flag(help.optional)
    }
}

private fun SaveReader.plan() = SquadPlan(
    squads = list { PlannedSquad(id = long(), members = list { long() }) },
    entries = list { EntryPoint(id = long(), pos = point(), kind = choice(EntryKind.entries)) },
    reinforcements = optional { Reinforcements(squads = list { kinds() }, cap = int(), optional = flag()) },
)

private fun SaveWriter.squad(squad: Squad) {
    long(squad.id)
    list(squad.members) { member ->
        long(member.id)
        optional(member.job) { choice(it) }
        optional(member.half) { choice(it) }
        optional(member.order) { choice(it) }
        optional(member.contact) { contact(it) }
        choice(member.voice)
        optional(member.words) {
            point(it.at)
            long(it.tick)
            double(it.radius)
            double(it.blur)
        }
        optional(member.sent) {
            long(it.cover)
            point(it.at)
            point(it.peek)
        }
        int(member.waited)
    }
    choice(squad.state)
    optional(squad.lastKnown) { contact(it) }
    int(squad.combatTicks)
    optional(squad.call) {
        long(it.caller)
        point(it.at)
        contact(it.contact)
        long(it.due)
    }
    flag(squad.called)
}

private fun SaveReader.squad() = Squad(id = long(), members = list { member() }).also {
    it.state = choice(Mood.entries)
    it.lastKnown = optional { contact() }
    it.combatTicks = int()
    it.call = optional { Call(caller = long(), at = point(), contact = contact(), due = long()) }
    it.called = flag()
}

private fun SaveReader.member() = Member(id = long(), job = optional { choice(SquadRole.entries) }).also {
    it.half = optional { choice(Half.entries) }
    it.order = optional { choice(Order.entries) }
    it.contact = optional { contact() }
    it.voice = choice(Voice.entries)
    it.words = optional { Heard(at = point(), tick = long(), radius = double(), blur = double()) }
    it.sent = optional { Spot(cover = long(), at = point(), peek = point()) }
    it.waited = int()
}

private fun SaveWriter.contact(contact: Contact) {
    point(contact.place)
    long(contact.seen)
    long(contact.message)
    double(contact.blur)
}

private fun SaveReader.contact() = Contact(place = point(), seen = long(), message = long(), blur = double())

private fun SaveWriter.waiting(waiting: Waiting) {
    long(waiting.id)
    point(waiting.caller)
    list(waiting.entries) { point(it) }
    list(waiting.kinds) { choice(it) }
    long(waiting.since)
    flag(waiting.optional)
    optional(waiting.call) { contact(it) }
}

private fun SaveReader.waiting() = Waiting(
    id = long(), caller = point(), entries = list { point() }, kinds = kinds(), since = long(), optional = flag(),
    call = optional { contact() },
)

private fun SaveReader.kinds() = list { choice(FoeKind.entries) }
