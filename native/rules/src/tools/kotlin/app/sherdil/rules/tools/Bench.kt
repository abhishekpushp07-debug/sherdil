package app.sherdil.rules.tools

import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Shape
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Zone
import app.sherdil.rules.eyes
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.randomPilot
import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.math.ceil
import kotlin.system.exitProcess

private const val WARM_UP = 3_000
private const val SAMPLES = 6_000
private const val SIGHT_LINES = 60

fun p99(times: LongArray): Long = times.sorted()[ceil(times.size * 0.99).toInt() - 1]

/** The crowd on twelve terraces, each at its own height, so sight has to follow the ground. */
fun hills(crowd: Scenario) = crowd.copy(
    zones = List(12) { Zone(Shape.Box(it % 4 * 52.0 + 4, it / 4 * 70.0 + 5, 40.0, 55.0), Surface.GRASS, 0.5 + it * 7 % 12 * 0.5) },
)

/** Times one tick of the base rules plus the sight lines that the enemies will ask for. It answers with the p99 in milliseconds. */
private fun time(name: String, scenario: Scenario): Double {
    val world = scenario.world(seed = 1)
    val lookouts = List(SIGHT_LINES) { world.foes[it * world.foes.size / SIGHT_LINES] }
    lookouts.forEachIndexed { index, foe -> foe.stance = Stance.entries[index % Stance.entries.size] }
    val pilot = randomPilot(1)
    val times = LongArray(SAMPLES)
    var clear = 0
    for (step in -WARM_UP until SAMPLES) {
        val input = pilot(world)
        val start = System.nanoTime()
        Rules.BASE.step(world, input)
        val soldier = world.soldier
        val seen = lookouts.count { lineOfSight(world, it.pos, it.eyes, soldier.pos, soldier.eyes) }
        if (step < 0) continue
        times[step] = System.nanoTime() - start
        clear += seen
    }
    check(world.tick == (WARM_UP + SAMPLES).toLong()) { "The run ended at tick ${world.tick}, so later samples are empty" }
    val blocked = SAMPLES * SIGHT_LINES - clear
    check(clear > 0 && blocked > 0) { "Clear lines: $clear, blocked lines: $blocked. The time says nothing about the other kind" }
    val slow = p99(times) / 1e6
    println("%s: p99 %.4f ms, median %.4f ms. Sight lines a step: %d. Clear: %d, blocked: %d".format(name, slow, times.sorted()[SAMPLES / 2] / 1e6, SIGHT_LINES, clear, blocked))
    return slow
}

/** Times the rules alone. Graphics have their own budget and their own check. */
fun main(args: Array<String>) {
    val limit = args.getOrElse(0) { "4" }.toDouble()
    val crowd = SCENARIOS.getValue("crowd")()
    println("Rules.BASE over %d warmed steps, limit %.4f ms".format(SAMPLES, limit))
    val slowest = maxOf(time("Crowd", crowd), time("Crowd on hills", hills(crowd)))
    if (slowest >= limit) exitProcess(1)
}
