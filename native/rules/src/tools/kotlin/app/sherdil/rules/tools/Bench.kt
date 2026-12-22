package app.sherdil.rules.tools

import app.sherdil.rules.Rules
import app.sherdil.rules.randomPilot
import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.math.ceil
import kotlin.system.exitProcess

private const val WARM_UP = 3_000
private const val SAMPLES = 6_000

fun p99(times: LongArray): Long = times.sorted()[ceil(times.size * 0.99).toInt() - 1]

/** Times the rules alone. Graphics have their own budget and their own check. */
fun main(args: Array<String>) {
    val limit = args.getOrElse(0) { "4" }.toDouble()
    val world = SCENARIOS.getValue("crowd")().world(seed = 1)
    val pilot = randomPilot(1)
    val times = LongArray(SAMPLES)
    for (step in -WARM_UP until SAMPLES) {
        val input = pilot(world)
        val start = System.nanoTime()
        Rules.BASE.step(world, input)
        if (step >= 0) times[step] = System.nanoTime() - start
    }
    check(world.tick == (WARM_UP + SAMPLES).toLong()) { "The run ended at tick ${world.tick}, so later samples are empty" }
    val slow = p99(times) / 1e6
    println("Crowd step p99: %.4f ms over %d warmed steps, limit %.4f ms".format(slow, SAMPLES, limit))
    if (slow >= limit) exitProcess(1)
}
