package app.sherdil.firstnight.pacing

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.firstnight.Mission
import app.sherdil.firstnight.Step
import app.sherdil.rules.FoeKind
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.ScenarioItem
import app.sherdil.rules.Setup
import app.sherdil.rules.distance
import app.sherdil.rules.itemRow

/** How many men of each kind a trial may have, over the whole night. There are none of any other kind. */
private val MEN = mapOf(FoeKind.PEHREDAR to 3..5, FoeKind.BANDOOKCHI to 6..10, FoeKind.DHAAVA to 2..4)

/** In tenths of the authored number, both ends included. A result between two whole numbers is never rounded beyond an end. */
private val TIME = 8..12
private val SIDE_ROUNDS = 7..13

private const val MOST_CALLS = 3

/**
 * Rounds this near the place of the first step are part of what he is sent to fetch, in metres. This is our own number and not the
 * card's. On the authored map those rounds lie within 3.6 m and the others from 11.7 m on.
 */
private const val FETCHED = 6.0

/**
 * Everything that forbids trying this other version of the authored night, in words an author can act on. A trial may change
 * how many men come, the times, the rounds that lie aside, and how often help may be called. All else is as authored. What
 * a weapon does and how well an enemy shoots are not part of a mission, so no trial can hold them.
 */
fun Mission.trialProblems(trial: Mission): List<String> = trial.problems() + buildList {
    for (kind in FoeKind.entries) {
        val allowed = MEN[kind] ?: 0..0
        val men = trial.roster.count { it.kind == kind }
        if (men !in allowed) add("${kind.id}: $men men, not ${allowed.first} to ${allowed.last}")
    }
    if (steps.size != trial.steps.size) add("The steps are not the authored ones")
    for ((step, tried) in steps.zip(trial.steps)) {
        if (tried.withTimesAndMenOf(step) != step) {
            add("Step ${step.id} changes more than its times and men")
            continue
        }
        if (tried is Step.Defend) tried.probes.forEachIndexed { index, probe ->
            if (probe.advances < probe.enters) add("Group ${index + 1} advances at ${probe.advances}, before it enters at ${probe.enters}")
        }
        for ((name, time) in step.times()) {
            val other = tried.times().getValue(name)
            if (!within(TIME, time, other)) add("$name: $other instead of $time, not 0.8 to 1.2 times as long")
        }
    }
    val sideRounds = sideRounds()
    for ((id, count) in sideRounds) {
        val other = trial.scenario.items.find { it.id == id }?.count ?: continue
        if (!within(SIDE_ROUNDS, count, other)) add("Item $id: $other rounds instead of $count, not 0.7 to 1.3 times as many")
    }
    val items = trial.scenario.items.map { it.copy(count = sideRounds[it.id] ?: it.count) }
    if (trial.scenario.copy(foes = scenario.foes, items = items, setups = scenario.setups) != scenario || trial.cache != cache) {
        add("The map, its things or its level change in more than the rounds that lie aside")
    }

    // Whoever is in both nights is the same man in the same group.
    val here = roster.map { it.id }.toSet()
    val there = trial.roster.map { it.id }.toSet()
    if (groups().map { men -> men.filter { it.id in there } } != trial.groups().map { men -> men.filter { it.id in here } }) {
        add("A man is not as authored, or not in his authored group")
    }
    if (trial.problems().isEmpty()) addAll(trial.lost(there - here))
    val changed = (here + there) - (here intersect there)
    val entries = plan()?.entries.orEmpty()
    if (setupsWithout(changed, entries.isEmpty()) != trial.setupsWithout(changed, entries.isEmpty())) {
        add("The setups change in more than the men and the help that may come")
    }
    val help = trial.plan()?.reinforcements ?: return@buildList
    if (help.cap > MOST_CALLS) add("Help can be called ${help.cap} times, not 0 to $MOST_CALLS")
    for (kind in help.squads.flatten().distinct() - MEN.keys) add("${kind.id}: no such man may come as help")
}

/** The new men who cannot walk from where they come in to where their group waits, and on to its goal. Walls are as authored, so all others can. */
private fun Mission.lost(new: Set<Long>): List<String> {
    val grid by lazy { gridOf(start(seed = 1)) }
    return steps.filterIsInstance<Step.Defend>().flatMap { it.probes }.flatMap { probe ->
        probe.men.filter { it.id in new && (findPath(grid, it.pos, probe.wait) == null || findPath(grid, probe.wait, probe.goal) == null) }
            .map { "Man ${it.id} cannot reach the goal of his group" }
    }
}

private fun within(tenths: IntRange, authored: Int, tried: Int) = tried * 10L in authored.toLong() * tenths.first..authored.toLong() * tenths.last

/** By the name an author reads. The attack counts in seconds and its groups in ticks, as in the mission. */
internal fun Step.times(): Map<String, Int> = when (this) {
    is Step.Plant -> mapOf("Step $id" to seconds)
    is Step.Defend -> mapOf("Step $id" to seconds) + probes.flatMapIndexed { index, probe ->
        listOf("Group ${index + 1} enters" to probe.enters, "Group ${index + 1} advances" to probe.advances)
    }
    else -> emptyMap()
}

private fun Step.withTimesAndMenOf(other: Step): Step = when {
    this is Step.Plant && other is Step.Plant -> copy(seconds = other.seconds)
    this is Step.Defend && other is Step.Defend && probes.size == other.probes.size -> copy(
        seconds = other.seconds,
        probes = probes.zip(other.probes) { probe, its -> probe.copy(men = its.men, enters = its.enters, advances = its.advances) },
    )
    else -> this
}

/** The rounds he can do without, by the id of the item. */
internal fun Mission.sideRounds(): Map<Long, Int> {
    val fetched = steps.filterIsInstance<Step.Reach>().map { it.at }
    fun ScenarioItem.isSide() = itemRow(itemId)?.calibre != null && fetched.none { distance(it, pos) <= FETCHED }
    return scenario.items.filter { it.isSide() }.associate { it.id to it.count }
}

/** The guards, and then each group of the attack. */
internal fun Mission.groups(): List<List<ScenarioFoe>> =
    listOf(scenario.foes) + steps.filterIsInstance<Step.Defend>().flatMap { it.probes }.map { it.men }

internal fun Mission.plan() = scenario.setups.filterIsInstance<SquadPlan>().firstOrNull()

/** Without these men and without help. Where the author named no place for help to come in, a trial has to. */
private fun Mission.setupsWithout(men: Set<Long>, noEntries: Boolean): List<Setup> = scenario.setups
    .map { setup -> setup.withMen(men, emptyMap()) }
    .map { if (it is SquadPlan) it.copy(entries = if (noEntries) emptyList() else it.entries, reinforcements = null) else it }
    .filter { it != SquadPlan() }
