package app.sherdil.firstnight.pacing

import app.sherdil.firstnight.Mission
import app.sherdil.rules.ScenarioFoe

/** One thing in which a trial differs from the authored night. Null when it is not there at all. */
data class Difference(val what: String, val authored: String?, val tried: String?) {
    override fun toString() = "$what: ${authored ?: "none"} -> ${tried ?: "none"}"
}

/**
 * Everything in which a trial differs. The accepted differences are the knobs of N045. Whatever else was changed for an experiment is an
 * override, and a night that is shipped has none.
 */
data class Manifest(val accepted: List<Difference>, val overrides: List<String>) {
    override fun toString() = (listOf("Accepted differences: ${accepted.size}") + accepted.map { "  $it" } +
        "Active overrides: ${overrides.size}" + overrides.map { "  $it" }).joinToString("\n")
}

fun Mission.manifest(trial: Mission) = Manifest(differences(trial), trialProblems(trial))

private fun Mission.differences(trial: Mission): List<Difference> {
    fun compare(authored: Map<String, String>, tried: Map<String, String>) =
        (authored.keys + tried.keys).filter { authored[it] != tried[it] }.map { Difference(it, authored[it], tried[it]) }
    return compare(times(), trial.times()) + compare(rounds(), trial.rounds()) + compare(men(), trial.men()) + compare(help(), trial.help())
}

private fun Mission.times() = steps.flatMap { it.times().entries }.associate { it.key to "${it.value}" }

private fun Mission.rounds() = sideRounds().entries.associate { "Rounds in item ${it.key}" to "${it.value}" }

/** The guards are group 0. */
private fun Mission.men() = groups().flatMapIndexed { group, men -> men.map { "Man ${it.id} of group $group" to it.told() } }.toMap()

private fun ScenarioFoe.told() = "${kind.id} at $pos, $routine${if (always) ", on every level" else ""}"

private fun Mission.help(): Map<String, String> {
    val plan = plan() ?: return emptyMap()
    return buildMap {
        if (plan.squads.isNotEmpty()) put("Squads", "${plan.squads}")
        if (plan.entries.isNotEmpty()) put("Entrances", "${plan.entries}")
        plan.reinforcements?.let { put("Help", "$it") }
    }
}
