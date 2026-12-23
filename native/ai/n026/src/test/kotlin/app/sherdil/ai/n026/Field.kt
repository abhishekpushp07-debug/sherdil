package app.sherdil.ai.n026

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.raise
import app.sherdil.ai.squads.EntryKind
import app.sherdil.ai.squads.EntryPoint
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.ai.squads.Squads
import app.sherdil.ai.squads.arrive
import app.sherdil.ai.squads.expectSquad
import app.sherdil.ai.squads.world
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus

/**
 * An open field of a hundred metres with an unarmed soldier in the middle, so only the test decides which foe is shot.
 * They shoot back, and time ends with him. He outlives them here, because these cases are about what the foes do. RealTest gives him no such help.
 */
fun field(vararg exits: Vec2): World {
    val entries = exits.mapIndexed { index, pos -> EntryPoint(index + 1L, pos, EntryKind.DOOR) }
    return Scenario("field", Size(100.0, 100.0), soldier = Vec2(50.0, 50.0)).world(7, SquadPlan(entries = entries)).also {
        it.soldier.hp = 1e6
        it.soldier[Slot.LONG0] = null
        it.soldier[Slot.SIDE] = null
    }
}

/** A squad comes in the way reinforcements do, one man on each spot. */
fun World.bringIn(vararg men: Pair<FoeKind, Vec2>): List<Long> {
    arrive(this, expectSquad(this, men.map { it.first }, caller = soldier.pos, entries = emptyList()), men.map { it.second })
    return Squads.of(this).all.last().members.map { it.id }
}

/** Turns a man to the soldier and makes him sure of him. His own eyes and mind do the rest. */
fun World.alarm(man: Long) {
    val foe = foe(man)!!
    foe.heading = headingOf(soldier.pos - foe.pos)
    raise(this, foe, Notice.SEEN, soldier.pos)
}

/** He fights the soldier, or lost sight of him only a moment ago. */
fun World.fights(man: Long) = Minds.of(this)[foe(man)!!].state.let { it is State.Combat || it is State.Lost }

/** He knows that someone is here, even when he only heard him or has searched for him since. */
fun World.alert(man: Long) = Minds.of(this)[foe(man)!!].state.let { it is State.Alert || fights(man) }

fun World.squadOf(man: Long) = Squads.of(this)[foe(man)!!]!!.id
