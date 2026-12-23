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
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

enum class CallStage { START, SENT, CUT }

/** A radio man asks for help. The contact names the call, and it is the same in every stage. */
data class HelpCall(val stage: CallStage, val squad: Long, val caller: Long, val at: Vec2, val contact: Contact) : Event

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
    val active = activeFoes(world)
    for (squad in all) {
        val call = squad.call
        if (call == null) {
            if (squad.state == Mood.ENGAGED && !squad.called && squad.combatTicks >= SquadTable.CALL_TICKS) begin(world, squad, active)
            continue
        }
        val stage = when {
            call.caller !in active -> CallStage.CUT
            world.tick >= call.due -> CallStage.SENT
            else -> continue
        }
        squad.call = null
        if (stage == CallStage.SENT) squad.called = true
        world.events += HelpCall(stage, squad.id, call.caller, call.at, call.contact)
    }
}

/** The caller needs a radio, and has to know himself where the soldier is. */
private fun Squads.begin(world: World, squad: Squad, active: Map<Long, Foe>) {
    for (member in squad.members) {
        val foe = active[member.id]?.takeIf { it.kind == FoeKind.RADIOWALA } ?: continue
        val news = member.contact ?: continue
        // He may be busy with something else he has announced. Then he calls a little later.
        if (!startTell(world, foe, Act.CALL, SquadTable.KNEEL_TICKS * DT)) continue
        val contact = news.copy(message = nextMessage++)
        // From now on neither his search nor his fight moves him.
        mindOf(world, foe).taken = true
        fighterOf(world, foe).busy = true
        squad.call = Call(foe.id, foe.pos, contact, due = world.tick + SquadTable.KNEEL_TICKS)
        world.events += HelpCall(CallStage.START, squad.id, foe.id, foe.pos, contact)
        return
    }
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
