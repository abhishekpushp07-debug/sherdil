package app.sherdil.ai.n027

import app.sherdil.ai.squads.APART
import app.sherdil.ai.squads.DIRECTIONS
import app.sherdil.ai.squads.beside
import app.sherdil.ai.squads.fits
import app.sherdil.ai.squads.openGround
import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Rng
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.distance

/** Keeps the choice of men apart from the run, which starts from the same seed. */
private const val MEN_SEED = 0x5ca1ab1eL

private val NAMED_KINDS = setOf(FoeKind.RADIOWALA, FoeKind.SARDAR)

/** A half rounds up. Whole hundredths keep an exact half exact. */
internal fun scaledCount(men: Int, difficulty: Difficulty) =
    ((men * Math.round(difficulty.row.numbers * 100) + 50) / 100).toInt()

/**
 * The scenario with as many men as the level asks for. Radio men, leaders and the foes in `named`, such as the one
 * with the intel, are always there and never copied. Runs, logs and worlds use the answer like any other scenario.
 */
fun Scenario.atLevel(seed: Long, difficulty: Difficulty, named: Set<Long> = emptySet()): Scenario {
    require(foes.map { it.id }.containsAll(named)) { "Scenario $id has no foe for one of the named ids $named" }
    val rng = Rng(seed xor MEN_SEED)
    val extras = foes.filter { it.kind !in NAMED_KINDS && it.id !in named }.toMutableList()
    for (last in extras.indices.reversed()) extras += extras.removeAt(rng.below(last + 1))
    val wanted = scaledCount(extras.size, difficulty)
    return copy(foes = foes - extras.drop(wanted).toSet() + copyMen(extras, wanted - extras.size, rng))
}

/** Copies men in turn, each two metres from his original. A world shows where there is room. */
private fun Scenario.copyMen(men: List<ScenarioFoe>, count: Int, rng: Rng): List<ScenarioFoe> {
    val world = world(seed = 0)
    val copies = mutableListOf<ScenarioFoe>()
    while (copies.size < count) {
        val before = copies.size
        for (man in men) {
            if (copies.size == count) break
            val first = rng.below(DIRECTIONS)
            val spot = (first until first + DIRECTIONS).map { beside(man.pos, APART, it) }.find {
                distance(it, soldier) >= distance(man.pos, soldier) && openGround(world, man.pos, it) && fits(world, it)
            } ?: continue
            copies += man.copy(id = world.addFoe(man.kind, spot, man.routine), pos = spot)
        }
        check(copies.size > before) { "Scenario $id has no room for ${count - copies.size} more men" }
    }
    return copies
}
