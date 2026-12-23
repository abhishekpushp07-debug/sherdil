package app.sherdil.ai.n027

import app.sherdil.ai.squads.APART
import app.sherdil.ai.squads.DIRECTIONS
import app.sherdil.ai.squads.beside
import app.sherdil.ai.squads.fits
import app.sherdil.ai.squads.insideBorder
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
 * The scenario with as many men as the level asks for. Radio men, leaders and whoever the author marked are always
 * there and never copied. Its setups follow: a copy joins the squad of his original. Runs, logs and worlds use the
 * answer like any other scenario, on that level only.
 */
fun Scenario.atLevel(seed: Long, difficulty: Difficulty): Scenario {
    require(level == null) { "Scenario $id is already scaled for $level" }
    val rng = Rng(seed xor MEN_SEED)
    val extras = foes.filter { it.kind !in NAMED_KINDS && !it.always }.toMutableList()
    for (last in extras.indices.reversed()) extras += extras.removeAt(rng.below(last + 1))
    val wanted = scaledCount(extras.size, difficulty)
    val copies = copyMen(extras, wanted - extras.size, rng)
    val gone = extras.drop(wanted)
    val originals = copies.associate { (man, original) -> man.id to original }
    return copy(
        foes = foes - gone.toSet() + copies.map { it.first },
        setups = setups.map { it.withMen(gone.mapTo(linkedSetOf()) { man -> man.id }, originals) },
        level = difficulty,
    )
}

/** Copies men in turn, each two metres from his original, and names that original. A world shows where there is room. */
private fun Scenario.copyMen(men: List<ScenarioFoe>, count: Int, rng: Rng): List<Pair<ScenarioFoe, Long>> {
    val world = world(seed = 0)
    val copies = mutableListOf<Pair<ScenarioFoe, Long>>()
    while (copies.size < count) {
        val before = copies.size
        for (man in men) {
            if (copies.size == count) break
            val first = rng.below(DIRECTIONS)
            // A man may stand on the border of the map itself, but nobody fits right beside him there.
            val from = insideBorder(size, man.pos)
            val spot = (first until first + DIRECTIONS).map { beside(from, APART, it) }.find {
                distance(it, soldier) >= distance(from, soldier) && openGround(world, from, it) && fits(world, it)
            } ?: continue
            copies += man.copy(id = world.addFoe(man.kind, spot, man.routine), pos = spot) to man.id
        }
        check(copies.size > before) { "Scenario $id has no room for ${count - copies.size} more men" }
    }
    return copies
}
