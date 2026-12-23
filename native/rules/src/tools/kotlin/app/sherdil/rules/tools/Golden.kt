package app.sherdil.rules.tools

import app.sherdil.rules.Calibre
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Status
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import app.sherdil.rules.fighter
import app.sherdil.rules.fingerprint
import app.sherdil.rules.run
import app.sherdil.rules.scenarios.SCENARIOS
import app.sherdil.rules.scenarios.range
import java.io.File
import kotlin.system.exitProcess

private const val TICKS = 900L

/** Every small scenario with every pilot but the fighter, on five seeds. The crowd is for timing. */
private fun goldenRows(): List<String> = (SCENARIOS - "crowd").flatMap { (name, scenario) ->
    (PILOTS - "fighter").flatMap { (pilot, player) ->
        (1L..5L).map { seed ->
            "$name $pilot $seed ${scenario().run(seed, Rules.BASE, player(seed), TICKS).fingerprint}"
        }
    }
} + (1L..5L).flatMap { seed -> listOf(range(), nightRange()).map { "${it.id} fighter $seed ${shortFight(seed, it).fingerprint()}" } }

/** The range by night. A lamp shines on the second target only, so he can shoot at that one from as far as by day. */
fun nightRange() = range().let { it.copy(id = "night", weather = Weather.NIGHT, lamps = listOf(it.foes[1].pos)) }

/** The fighter on the range with seven rounds for his rifle, so he has to load it once and then turn to the pistol. */
fun shortFight(seed: Long, scenario: Scenario = range(), watch: (World) -> Unit = {}): World {
    val world = scenario.world(seed)
    val soldier = world.soldier
    checkNotNull(soldier.gun).rounds = 3
    soldier.ammo.take(Calibre.MM556, soldier.ammo[Calibre.MM556] - 4)
    while (world.tick < TICKS && world.status == Status.PLAYING) {
        Rules.BASE.step(world, fighter(world))
        watch(world)
    }
    return world
}

/** Names every run whose fingerprint differs from the recorded one. A run with two results is wrong too: a merge may keep both. */
fun goldenProblems(recorded: List<String>, played: List<String>): List<String> {
    fun List<String>.byRun() = groupBy({ it.substringBeforeLast(' ') }, { it.substringAfterLast(' ') })
    fun List<String>?.text() = this?.joinToString(" and ") ?: "nothing"
    val want = recorded.byRun()
    val got = played.byRun()
    return (want.keys + got.keys).filter { want[it] != got[it] || want[it]?.size != 1 }
        .map { "$it: expected ${want[it].text()}, got ${got[it].text()}" }
}

/** With one file it records the results. With a second file it checks them and marks the pass there. */
fun main(args: Array<String>) {
    val file = File(args[0])
    val rows = goldenRows()
    if (args.size == 1) {
        file.writeText(rows.joinToString("\n", postfix = "\n"))
        println("Recorded runs: ${rows.size}")
        return
    }
    val problems = goldenProblems(file.readLines(), rows)
    problems.forEach(System.err::println)
    if (problems.isNotEmpty()) exitProcess(1)
    println("Matching runs: ${rows.size}")
    File(args[1]).writeText("${rows.size}\n")
}
