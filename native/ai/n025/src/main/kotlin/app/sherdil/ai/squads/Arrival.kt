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
    /** The contact of the call that brought it, with the id of that call. Null when no call did. */
    val call: Contact? = null,
) {
    init {
        require(men in 1..MOST_MEN) { "Squad $id has $men men, not 1 to $MOST_MEN" }
    }

    companion object {
        /** One at the entry and two rings of men round it. */
        const val MOST_MEN = 1 + 2 * DIRECTIONS
    }
}

/**
 * A squad came in. The place is where its first man stands: the entry itself, unless that was taken. The contact is that
 * of the call that brought it, or null when no call did.
 */
data class Arrived(val squad: Long, val at: Vec2, val call: Contact? = null) : Event

/** A squad on the due list, with the men who will come. */
internal data class Waiting(
    val id: Long, val caller: Vec2, val entries: List<Vec2>, val kinds: List<FoeKind>, val since: Long, val optional: Boolean, val call: Contact?,
) {
    val due get() = DueSquad(id, caller, entries, kinds.size, since, optional, call)

    fun digest(into: Digest) = with(into) {
        add(id)
        add(caller)
        addAll(entries) { add(it) }
        addAll(kinds) { add(it) }
        add(since)
        add(optional)
        addOptional(call) { it.digest(this) }
    }
}

/** Puts a squad of these men on the due list from this tick on. They stay outside until somebody calls [arrive]. */
fun expectSquad(world: World, kinds: List<FoeKind>, caller: Vec2, entries: List<Vec2>, optional: Boolean = true): DueSquad {
    val squads = Squads.own(world)
    val waiting = Waiting(squads.freeId(), caller, entries.toList(), kinds.toList(), since = world.tick, optional, call = null)
    return waiting.due.also { squads.waiting += waiting }
}

/**
 * The only way a squad comes in. It puts one man on each spot, takes the squad off the due list and reports [Arrived].
 * Men who were called know the place their caller gave, and nothing newer. Men nobody called know nothing.
 * A squad that is not on the list, because it has already come, changes nothing.
 */
fun arrive(world: World, squad: DueSquad, spots: List<Vec2>) {
    val squads = Squads.own(world)
    val waiting = squads.waiting.find { it.id == squad.id } ?: return
    require(spots.size == waiting.kinds.size) { "Squad ${squad.id} has ${waiting.kinds.size} men, but ${spots.size} spots" }
    squads.waiting -= waiting
    val came = Squad(squad.id, waiting.kinds.zip(spots) { kind, spot -> Member(world.addFoe(kind, spot), kind.squad) })
    squads.add(came)
    // They know what their caller radioed. Where the soldier has gone since then they do not know.
    if (waiting.call != null) for (man in came.members) brief(world, checkNotNull(world.foe(man.id)), man, came, waiting.call)
    world.events += Arrived(squad.id, spots.first(), waiting.call)
}

/**
 * Makes one squad of men who came in by themselves, and answers with its id. They must be in the world and in no squad yet,
 * so it is for the tick in which they enter, before the AI stage gives each man left over a squad of his own.
 */
fun formSquad(world: World, men: List<Long>): Long {
    // Without a plan nobody has a squad before the first tick, and these men must not get one each here.
    val squads = world.parts[Squads.NAME] as Squads? ?: Squads(SquadPlan())
    require(men.isNotEmpty() && men.distinct() == men) { "A squad needs men, each of them once: $men" }
    val foes = men.sorted().map { id -> requireNotNull(world.foe(id)) { "Man $id is not in the world" } }
    for (foe in foes) require(squads[foe] == null) { "Man ${foe.id} is in squad ${squads[foe]?.id} already" }
    world.parts[Squads.NAME] = squads
    return squads.freeId().also { id -> squads.add(Squad(id, foes.map { Member(it.id, it.kind.squad) })) }
}
