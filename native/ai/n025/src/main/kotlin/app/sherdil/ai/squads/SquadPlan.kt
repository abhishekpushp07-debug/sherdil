package app.sherdil.ai.squads

import app.sherdil.rules.Digest
import app.sherdil.rules.Options
import app.sherdil.rules.Scenario
import app.sherdil.rules.World

/** The foes who fight together, by the ids the scenario gives them. */
data class PlannedSquad(val id: Long, val members: List<Long>)

/** What an author decides about squads. It is plain data beside the scenario it belongs to. */
data class SquadPlan(val squads: List<PlannedSquad> = emptyList()) {
    /** Everything that is wrong with this plan for that scenario, in words an author can act on. */
    fun problems(scenario: Scenario): List<String> = buildList {
        repeated(squads.map { it.id }).forEach { add("Duplicate squad $it") }
        repeated(squads.flatMap { it.members }).forEach { add("Foe $it is in more than one squad") }
        val foes = scenario.foes.mapTo(hashSetOf()) { it.id }
        for (squad in squads) {
            if (squad.members.isEmpty()) add("Squad ${squad.id} has no members")
            for (id in squad.members) if (id !in foes) add("Squad ${squad.id} names foe $id, who is not in the scenario")
        }
    }

    internal fun digest(into: Digest) = with(into) {
        addAll(squads) { squad ->
            add(squad.id)
            addAll(squad.members) { add(it) }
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
