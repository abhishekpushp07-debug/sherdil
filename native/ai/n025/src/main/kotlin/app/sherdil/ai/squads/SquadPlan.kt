package app.sherdil.ai.squads

import app.sherdil.rules.Digest
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.Setup
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.contains

/** The foes who fight together, by the ids the scenario gives them. */
data class PlannedSquad(val id: Long, val members: List<Long>)

enum class EntryKind { EDGE, DOOR, VEHICLE }

/** A place where men may join the fight. */
data class EntryPoint(val id: Long, val pos: Vec2, val kind: EntryKind)

/** Help that a call can bring: one squad of these men for each call, in this order, until so many have been sent. */
data class Reinforcements(
    val squads: List<List<FoeKind>>,
    val cap: Int = 1,
    /** Help that may wait while the fight is hot. The story's own squads never wait for that. */
    val optional: Boolean = true,
)

/** What an author decides about squads. A scenario carries it among its setups, so the squads are there before the first tick. */
data class SquadPlan(
    val squads: List<PlannedSquad> = emptyList(),
    val entries: List<EntryPoint> = emptyList(),
    val reinforcements: Reinforcements? = null,
) : Setup {
    override val name get() = Squads.NAME

    override fun make(world: World) = Squads.build(world, this)

    /** A copy joins the squad of his original. */
    override fun withMen(gone: Set<Long>, copies: Map<Long, Long>) = copy(
        squads = squads.map { squad ->
            PlannedSquad(squad.id, squad.members - gone + copies.filterValues { it in squad.members }.keys.sorted())
        }.filter { it.members.isNotEmpty() },
    )

    override fun problems(scenario: Scenario): List<String> = buildList {
        repeated(squads.map { it.id }).forEach { add("Duplicate squad $it") }
        repeated(squads.flatMap { it.members }).forEach { add("Foe $it is in more than one squad") }
        val foes = scenario.foes.mapTo(hashSetOf()) { it.id }
        for (squad in squads) {
            if (squad.members.isEmpty()) add("Squad ${squad.id} has no members")
            for (id in squad.members) if (id !in foes) add("Squad ${squad.id} names foe $id, who is not in the scenario")
        }
        repeated(entries.map { it.id }).forEach { add("Duplicate entry $it") }
        for (entry in entries) {
            if (entry.pos !in scenario.size) {
                add("Entry ${entry.id} is outside the map")
                continue
            }
            val (x, y) = entry.pos
            val border = minOf(x, y, minOf(scenario.size.w - x, scenario.size.h - y))
            if (entry.kind == EntryKind.EDGE && border > 2.0) add("Entry ${entry.id} is an edge entry more than 2 m from the border")
            // Men come in at the nearest place where they are wholly on the map.
            val place = insideBorder(scenario.size, entry.pos)
            if (scenario.cover.any { entry.pos in it.shape || place in it.shape }) add("Entry ${entry.id} is inside cover")
            if (scenario.decks.any { it.solid && it.box.gap(place) <= 0.0 }) add("Entry ${entry.id} is inside a stair or a platform")
        }
        if (reinforcements != null) {
            val (men, cap) = reinforcements
            if (cap !in 1..men.size) add("Reinforcements have a cap of $cap, but ${men.size} squads")
            for (squad in men) if (squad.size !in 1..DueSquad.MOST_MEN) add("Reinforcements have a squad of ${squad.size} men, not 1 to ${DueSquad.MOST_MEN}")
            if (entries.isEmpty()) add("Reinforcements have no entry")
        }
    }

    internal fun digest(into: Digest) = with(into) {
        addAll(squads) { squad ->
            add(squad.id)
            addAll(squad.members) { add(it) }
        }
        addAll(entries) {
            add(it.id)
            add(it.pos)
            add(it.kind)
        }
        addOptional(reinforcements) { help ->
            addAll(help.squads) { men -> addAll(men) { add(it) } }
            add(help.cap)
            add(help.optional)
        }
    }
}

private fun repeated(ids: List<Long>) = ids.groupingBy { it }.eachCount().filterValues { it > 1 }.keys
