package app.sherdil.ai.senses.tools

import app.sherdil.ai.senses.withSenses
import app.sherdil.rules.Cover
import app.sherdil.rules.Foe
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import kotlin.system.exitProcess

/** The real rules. An arena steps them and never calls a formula of the senses, or it would prove nothing. */
val GAME = Rules.BASE.withSenses()

/** What an arena measured, and everything that was wrong. */
class Report {
    var checked = 0
    val failures = mutableListOf<String>()

    fun require(right: Boolean, problem: () -> String) {
        if (!right) failures += problem()
    }
}

/** An arena that checks fewer things than this has not really run. */
private class Arena(val least: Int, val run: Report.() -> Unit)

private val ARENAS = mapOf(
    "senses" to Arena(least = 12, Report::senses),
    "noise" to Arena(least = 6, Report::noise),
    "mix" to Arena(least = 20, Report::mix),
    "picture" to Arena(least = 3, Report::picture),
    "sneak" to Arena(least = 2, Report::sneak),
    "load" to Arena(least = 20, Report::load),
)

fun main(args: Array<String>) {
    val name = args.singleOrNull()
    val arena = ARENAS[name]
    if (arena == null) {
        println("Name one arena: ${ARENAS.keys.joinToString()}")
        exitProcess(1)
    }
    val report = Report().also(arena.run)
    report.require(report.checked >= arena.least) { "Only ${report.checked} checked, and ${arena.least} are needed" }
    report.failures.forEach(::println)
    val passed = report.failures.isEmpty()
    println("arena $name: ${if (passed) "OK" else "FAIL"} checked ${report.checked}")
    if (!passed) exitProcess(1)
}

/** A field with an unarmed soldier. */
fun field(
    soldier: Vec2, foes: List<Foe>,
    cover: List<Cover> = emptyList(), weather: Weather = Weather.CLEAR, size: Size = Size(200.0, 200.0),
) = World(
    seed = 1, size = size, soldier = Soldier(1, soldier, Player.HP), nextId = 10_000,
    foes = foes, cover = cover, weather = weather,
)

fun Rules.play(world: World, ticks: Int, input: Input) = repeat(ticks) { step(world, input) }
