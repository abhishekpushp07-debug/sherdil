package app.sherdil.ai.squads

import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** A squad that may come in at any of these entries. The one nearest its caller is best. */
data class DueSquad(
    val id: Long,
    val caller: Vec2,
    val entries: List<Vec2>,
    val men: Int,
    /** The tick from which it was ready to arrive. */
    val since: Long,
    /** Help that may wait while the fight is hot. The story's own squads never wait for that. */
    val optional: Boolean = true,
) {
    init {
        require(men in 1..MOST_MEN) { "Squad $id has $men men, not 1 to $MOST_MEN" }
    }

    companion object {
        /** One at the entry and two rings of men round it. */
        const val MOST_MEN = 1 + 2 * DIRECTIONS
    }
}

/** A squad came in. The place is where its first man stands: the entry itself, unless that was taken. */
data class Arrived(val squad: Long, val at: Vec2) : Event

/** A squad on the due list, with the men who will come. */
internal class Waiting(val due: DueSquad, val kinds: List<FoeKind>) {
    fun digest(into: Digest) = with(into) {
        add(due.id)
        add(due.caller)
        addAll(due.entries) { add(it) }
        addAll(kinds) { add(it) }
        add(due.since)
        add(due.optional)
    }
}

/** Puts a squad of these men on the due list from this tick on. They stay outside until somebody calls [arrive]. */
fun expectSquad(world: World, kinds: List<FoeKind>, caller: Vec2, entries: List<Vec2>, optional: Boolean = true): DueSquad {
    val squads = Squads.own(world)
    val due = DueSquad(squads.freeId(), caller, entries.toList(), kinds.size, since = world.tick, optional)
    squads.waiting += Waiting(due, kinds.toList())
    return due
}

/**
 * The only way a squad comes in. It puts one man on each spot, takes the squad off the due list and reports [Arrived].
 * A squad that is not on the list, because it has already come, changes nothing.
 */
fun arrive(world: World, squad: DueSquad, spots: List<Vec2>) {
    val squads = Squads.own(world)
    val waiting = squads.waiting.find { it.due.id == squad.id } ?: return
    require(spots.size == waiting.due.men) { "Squad ${squad.id} has ${waiting.due.men} men, but ${spots.size} spots" }
    squads.waiting -= waiting
    squads.add(Squad(squad.id, waiting.kinds.zip(spots) { kind, spot -> Member(world.addFoe(kind, spot), kind.squad) }))
    world.events += Arrived(squad.id, spots.first())
}
