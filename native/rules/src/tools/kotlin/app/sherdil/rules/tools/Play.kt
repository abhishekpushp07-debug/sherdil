package app.sherdil.rules.tools

import app.sherdil.rules.Pilot
import app.sherdil.rules.Rules
import app.sherdil.rules.coverDrill
import app.sherdil.rules.fighter
import app.sherdil.rules.figureEight
import app.sherdil.rules.hider
import app.sherdil.rules.idle
import app.sherdil.rules.randomPilot
import app.sherdil.rules.run
import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.system.exitProcess

val PILOTS: Map<String, (seed: Long) -> Pilot> = mapOf(
    "idle" to { _ -> idle },
    "random" to ::randomPilot,
    "fighter" to { _ -> fighter },
    "figure8" to { _ -> figureEight() },
    "hide" to { _ -> hider },
    "takecover" to { _ -> coverDrill },
)

private val SEEDS = Regex("""(\d{1,18})(?:-(\d{1,18}))?""")

/** Reads "3" as one seed and "1-10" as ten. */
fun parseSeeds(text: String): LongRange {
    val (first, last) = requireNotNull(SEEDS.matchEntire(text)) { "Seeds look like 3 or 1-10, not \"$text\"" }.destructured
    val seeds = first.toLong()..last.ifEmpty { first }.toLong()
    require(!seeds.isEmpty()) { "The seeds $text run backwards" }
    return seeds
}

fun playRows(scenario: String, seeds: LongRange, pilot: String, maxTicks: Long): List<String> {
    val start = requireNotNull(SCENARIOS[scenario]) { "No scenario $scenario. Choose from ${SCENARIOS.keys}" }()
    val player = requireNotNull(PILOTS[pilot]) { "No pilot $pilot. Choose from ${PILOTS.keys}" }
    return seeds.map { seed ->
        val end = start.run(seed, Rules.BASE, player(seed), maxTicks)
        "$scenario seed $seed: ${end.status.name.lowercase()}, ${end.ticks} ticks, fingerprint ${end.fingerprint}, kills ${end.kills} hp ${tidy(end.hp)}"
    }
}

fun main(args: Array<String>) {
    try {
        require(args.size in 2..4) { "Use: play <scenario> <seeds> [pilot] [ticks]" }
        val ticks = args.getOrElse(3) { "1800" }
        playRows(
            scenario = args[0],
            seeds = parseSeeds(args[1]),
            pilot = args.getOrElse(2) { "random" },
            maxTicks = requireNotNull(ticks.toLongOrNull()?.takeIf { it >= 0 }) { "Ticks are a whole number, not \"$ticks\"" },
        ).forEach(::println)
    } catch (problem: IllegalArgumentException) {
        System.err.println(problem.message)
        exitProcess(2)
    }
}
