package app.sherdil.ai.squads

import app.sherdil.rules.Digest
import app.sherdil.rules.Options
import app.sherdil.rules.Scenario
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.contains

/** The foes who fight together, by the ids the scenario gives them. */
data class PlannedSquad(val id: Long, val members: List<Long>)

enum class EntryKind { EDGE, DOOR, VEHICLE }

/** A place where men may join the fight. */
data class EntryPoint(val id: Long, val pos: Vec2, val kind: EntryKind)

/** What an author decides about squads. It is plain data beside the scenario it belongs to. */
data class SquadPlan(val squads: List<PlannedSquad> = emptyList(), val entries: List<EntryPoint> = emptyList()) {
    /** Everything that is wrong with this plan for that scenario, in words an author can act on. */
    fun problems(scenario: Scenario): List<String> = buildList {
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
            if (scenario.cover.any { entry.pos in it.shape }) add("Entry ${entry.id} is inside cover")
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
    }
}

private fun repeated(ids: List<Long>) = ids.groupingBy { it }.eachCount().filterValues { it > 1 }.keys

/** The scenario's world with its squads in place before the first tick. */
fun Scenario.world(seed: Long, plan: SquadPlan, options: Options = Options()): World {
    val problems = plan.problems(this)
    require(problems.isEmpty()) { "Invalid squads for $id: ${problems.joinToString()}" }
    return world(seed, options).also { it.parts[Squads.NAME] = Squads.build(it, plan) }
}
