package app.sherdil.rules.tools

import app.sherdil.rules.Rules
import app.sherdil.rules.run
import app.sherdil.rules.scenarios.SCENARIOS
import java.io.File
import kotlin.system.exitProcess

private const val TICKS = 900L

/** Every small scenario with every pilot, on five seeds. The crowd is for timing. */
private fun goldenRows(): List<String> = (SCENARIOS - "crowd").flatMap { (name, scenario) ->
    PILOTS.flatMap { (pilot, player) ->
        (1L..5L).map { seed ->
            "$name $pilot $seed ${scenario().run(seed, Rules.BASE, player(seed), TICKS).fingerprint}"
        }
    }
}

/** Names every run whose fingerprint differs from the recorded one. */
fun goldenProblems(recorded: List<String>, played: List<String>): List<String> {
    fun List<String>.byRun() = associate { it.substringBeforeLast(' ') to it.substringAfterLast(' ') }
    val want = recorded.byRun()
    val got = played.byRun()
    return (want.keys + got.keys).filter { want[it] != got[it] }
        .map { "$it: expected ${want[it] ?: "nothing"}, got ${got[it] ?: "nothing"}" }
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
