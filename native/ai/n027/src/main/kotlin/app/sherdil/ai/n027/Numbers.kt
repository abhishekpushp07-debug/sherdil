package app.sherdil.ai.n027

import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Options
import app.sherdil.rules.Rng
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.World
import app.sherdil.rules.distance

private val NAMED_KINDS = setOf(FoeKind.RADIOWALA, FoeKind.SARDAR)

/** A half rounds up. Whole hundredths keep an exact half exact. */
internal fun scaledCount(men: Int, difficulty: Difficulty) =
    ((men * Math.round(difficulty.row.numbers * 100) + 50) / 100).toInt()

/**
 * Builds the scenario with as many men as the level asks for. Radio men, leaders and the foes in `named`,
 * such as the one with the intel, are always there and never copied.
 */
fun Scenario.worldAtLevel(seed: Long, options: Options = Options(), named: Set<Long> = emptySet()): World {
    require(foes.map { it.id }.containsAll(named)) { "Scenario $id has no foe for one of the named ids $named" }
    val authored = world(seed, options)
    // A generator of its own, so the run's chances stay the same on every level.
    val rng = Rng(seed)
    val extras = foes.filter { it.kind !in NAMED_KINDS && it.id !in named }.toMutableList()
    for (last in extras.indices.reversed()) extras += extras.removeAt(rng.below(last + 1))
    val wanted = scaledCount(extras.size, options.difficulty)
    val gone = extras.drop(wanted).toSet()
    val copies = copyMen(authored, extras, wanted - extras.size, rng)
    return copy(foes = foes - gone + copies).world(seed, options)
}

/** Copies men in turn, each two metres from his original. The world only shows where there is room. */
private fun Scenario.copyMen(world: World, men: List<ScenarioFoe>, count: Int, rng: Rng): List<ScenarioFoe> {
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
