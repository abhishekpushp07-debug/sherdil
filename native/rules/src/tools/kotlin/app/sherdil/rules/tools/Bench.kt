package app.sherdil.rules.tools

import app.sherdil.rules.Calibre
import app.sherdil.rules.Input
import app.sherdil.rules.Pilot
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.math.ceil
import kotlin.system.exitProcess

private const val WARM_UP = 3_000
private const val SAMPLES = 6_000

fun p99(times: LongArray): Long = times.sorted()[ceil(times.size * 0.99).toInt() - 1]

/** Rows that a runner follows across the lower half of the crowd. The things on the ground lie on them, 10 metres apart. */
private val ROUTE = List(20) { Vec2(if (it % 4 in 1..2) 6.0 else 196.0, 106.0 + it / 2 * 10.0) }

/** A runner who never stops, so every bench run meets the same piles. */
fun runner(): Pilot {
    var next = 0
    return { world ->
        val at = world.soldier.pos
        if (next < ROUTE.lastIndex && distance(at, ROUTE[next]) < 0.5) next++
        val way = ROUTE[next] - at
        Input(mx = way.x / way.length, my = way.y / way.length)
    }
}

/** The time of each step, and how many of the steps put rounds in the reserve. No other thing than walking over them does that here. */
private fun time(world: World, pilot: Pilot, steps: Int): Pair<LongArray, Int> {
    val times = LongArray(steps)
    var walkOvers = 0
    for (step in 0 until steps) {
        val input = pilot(world)
        val before = world.soldier.ammo[Calibre.MM556]
        val start = System.nanoTime()
        Rules.BASE.step(world, input)
        times[step] = System.nanoTime() - start
        if (world.soldier.ammo[Calibre.MM556] > before) walkOvers++
    }
    check(world.tick == steps.toLong()) { "The run ended at tick ${world.tick}, so later samples are empty" }
    return times to walkOvers
}

/** Times the rules alone. Graphics have their own budget and their own check. */
fun main(args: Array<String>) {
    val limit = args.getOrElse(0) { "4" }.toDouble()
    val crowd = SCENARIOS.getValue("crowd")()
    val feet = crowd.soldier
    /** Every pile is in reach and none fits, so each step looks at all 400 and takes nothing. */
    fun heap() = crowd.copy(items = crowd.items.map { it.copy(itemId = "ammo_5.56_ball", pos = feet) }).world(seed = 1).also {
        it.soldier.pack = 3
        it.soldier.ammo.add(Calibre.MM556, Calibre.MM556.carry)
    }
    // He holds his fire, or a reload would make room for more rounds.
    val still: Pilot = { Input(holdFire = true) }
    time(crowd.world(seed = 1), runner(), WARM_UP)
    time(heap(), still, WARM_UP)

    // Fresh worlds, so all 400 things lie there when the first sample is taken.
    val (route, walkOvers) = time(crowd.world(seed = 1), runner(), SAMPLES)
    val (standing, _) = time(heap(), still, SAMPLES)
    println("Walk-over pickups in timed steps: $walkOvers")
    check(walkOvers >= 20) { "The bench needs real pickups" }
    var failed = false
    for ((name, times) in listOf("Crowd" to route, "Crowd on 400 piles" to standing)) {
        val slow = p99(times) / 1e6
        println("$name step p99: %.4f ms over %d warmed steps, limit %.4f ms".format(slow, SAMPLES, limit))
        if (slow >= limit) failed = true
    }
    if (failed) exitProcess(1)
}
