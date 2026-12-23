package app.sherdil.ai.squads

import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Pose
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.minds.startTell
import app.sherdil.rules.DT
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Stance
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

enum class CallStage { START, SENT, CUT }

/**
 * A radio man or a Sardar asks for help. The contact names the call, and it is the same in every stage. Pictures and sounds follow
 * this event and not `Acted`, which also comes after a call that was cut.
 */
data class HelpCall(
    val stage: CallStage, val squad: Long, val caller: Long, val at: Vec2, val contact: Contact,
    /** Whole seconds until help may come in, when the call is out. Null in every other stage, and when no help is left. */
    val eta: Int? = null,
) : Event

/** A call that is not out yet. */
internal data class Call(val caller: Long, val at: Vec2, val contact: Contact, val due: Long) {
    fun digest(into: Digest) = with(into) {
        add(caller)
        add(at)
        contact.digest(this)
        add(due)
    }
}

/** Runs after this tick's shots, so a man who has just been stopped does not get his call out. */
internal fun Squads.callForHelp(world: World) {
    bringHelp(world)
    val active = activeFoes(world)
    for (squad in all) {
        val call = squad.call
        if (call == null) {
            // Only a fight brings the time nearer. Once it has come, a man who was busy then may still call while they search.
            if (helpLeft > 0 && squad.state != Mood.CALM && !squad.called && squad.combatTicks >= SquadTable.CALL_TICKS) begin(world, squad, active)
            continue
        }
        val stage = when {
            call.caller !in active -> CallStage.CUT
            world.tick >= call.due -> CallStage.SENT
            else -> continue
        }
        squad.call = null
        val event = HelpCall(stage, squad.id, call.caller, call.at, call.contact)
        val help = if (stage == CallStage.SENT) answer(world, event) else null
        if (stage == CallStage.SENT) squad.called = true
        world.events += event.copy(eta = help?.let { ((it.since - world.tick) / TICKS_PER_SECOND).toInt() })
    }
}

/**
 * Sends the next squad of help for a call that went out, and answers with it. The same call brings the same squad however
 * often it is asked for, also after a save, and nobody once that squad has arrived. Two squads may call at once when there
 * is help for only one. Then the later call goes out in vain.
 */
fun answer(world: World, call: HelpCall): DueSquad? {
    require(call.stage == CallStage.SENT) { "Call ${call.contact.message} has not gone out" }
    val squads = Squads.own(world)
    val id = call.contact.message
    if (id in squads.answered) return (squads.coming + squads.waiting).find { it.call?.message == id }?.due
    val help = squads.plan.reinforcements?.takeIf { squads.helpLeft > 0 } ?: return null
    // Whole seconds, so that the player can be told how long he has.
    val ticks = SquadTable.ARRIVAL_LEAST_TICKS + world.rng.below(ARRIVAL_CHOICES) * TICKS_PER_SECOND
    val kinds = help.squads[squads.answered.size]
    val coming = Waiting(squads.freeId(), call.at, squads.entries.map { it.pos }, kinds, since = world.tick + ticks, help.optional, call.contact)
    squads.answered += id
    squads.coming += coming
    return coming.due
}

private const val ARRIVAL_CHOICES = (SquadTable.ARRIVAL_MOST_TICKS - SquadTable.ARRIVAL_LEAST_TICKS) / TICKS_PER_SECOND + 1

/** Those who have come as far as the map wait outside until somebody lets them in. */
private fun Squads.bringHelp(world: World) {
    val here = coming.filter { it.since <= world.tick }
    coming -= here
    waiting += here
}

/** The caller needs a radio, and has to know himself where the soldier is. A radio man goes before a Sardar. */
private fun Squads.begin(world: World, squad: Squad, active: Map<Long, Foe>) {
    val (foe, news) = squad.members.mapNotNull { member -> active[member.id]?.let { foe -> member.contact?.let { foe to it } } }
        .filter { (foe) -> foe.kind.hasRadio }
        .minByOrNull { (foe) -> if (foe.kind == FoeKind.RADIOWALA) 0 else 1 } ?: return
    // He may be busy with something else he has announced. Then he calls a little later.
    if (!startTell(world, foe, Act.CALL, SquadTable.KNEEL_TICKS * DT)) return
    val contact = news.copy(message = nextMessage++)
    // From now on neither his search nor his fight moves him.
    mindOf(world, foe).taken = true
    fighterOf(world, foe).busy = true
    squad.call = Call(foe.id, foe.pos, contact, due = world.tick + SquadTable.KNEEL_TICKS)
    world.events += HelpCall(CallStage.START, squad.id, foe.id, foe.pos, contact)
}

/** A caller kneels where he is, so the player can see him and stop him. He is up again in the tick in which his call ends. */
internal fun Squads.kneel(world: World) {
    val active = activeFoes(world)
    for (squad in all) {
        val call = squad.call?.takeIf { world.tick < it.due } ?: continue
        val foe = active[call.caller] ?: continue
        val mind = mindOf(world, foe)
        mind.pose = Pose.KNEEL
        mind.taken = true
        fighterOf(world, foe).busy = true
        foe.stance = Stance.CROUCH
        foe.velocity = Vec2(0.0, 0.0)
    }
}
