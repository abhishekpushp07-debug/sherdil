package app.sherdil.rules.tools

import app.sherdil.rules.Calibre
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.Pilot
import app.sherdil.rules.Player
import app.sherdil.rules.Rng
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.randomPilot
import app.sherdil.rules.scenarios.SCENARIOS
import app.sherdil.rules.slide
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.system.exitProcess

const val WARM_UP = 3_000
const val SAMPLES = 6_000

/** His rifle never runs out, so he is still shooting when the timing begins. */
val BENCH_RULES = Rules.BASE.with(Stage.END) { it.soldier.ammo.add(Calibre.MM556, Calibre.MM556.carry) }

/** He heads for another piece of cover close by after this many ticks. */
private const val LEG_TICKS = 120
private const val LEG_METRES = 25.0

fun p99(times: LongArray): Long = times.sorted()[ceil(times.size * 0.99).toInt() - 1]

/** Runs and sprints by turns at one box after another, with busy hands. He keeps his rifle up and never drops anything. */
fun coverPilot(seed: Long): Pilot {
    val hands = randomPilot(seed)
    val rng = Rng(seed)
    var goal = Vec2(0.0, 0.0)
    return { world ->
        val at = world.soldier.pos
        if (world.tick % LEG_TICKS == 0L) {
            goal = rng.pick(
                world.cover.map { it.shape }.filterIsInstance<Shape.Box>().map { Vec2(it.x + it.w / 2, it.y + it.h / 2) }
                    .filter { distance(at, it) < LEG_METRES },
            )
        }
        hands(world).copy(
            mx = goal.x - at.x, my = goal.y - at.y, sprint = world.tick / LEG_TICKS % 2 == 0L, stance = null,
            holdFire = false, swap = null, drop = false, dropPack = null,
        )
    }
}

/**
 * Times the rules alone. Graphics have their own budget and their own check.
 * No enemy walks yet, so a second clock times all of them running once a tick and turning back at whatever they meet.
 */
fun main(args: Array<String>) {
    val limit = args.getOrElse(0) { "4" }.toDouble()
    val world = SCENARIOS.getValue("crowd")().world(seed = 1)
    val pilot = coverPilot(1)
    val steps = LongArray(SAMPLES)
    val walks = LongArray(SAMPLES)
    val both = LongArray(SAMPLES)
    var bumps = 0
    var shots = 0
    val rng = Rng(2)
    val places = Array(world.foes.size) { world.foes[it].pos }
    val ways = Array(places.size) { forward(rng.between(0.0, 2 * PI)) * (Player.RUN * DT) }
    for (step in -WARM_UP until SAMPLES) {
        val input = pilot(world)
        val start = System.nanoTime()
        BENCH_RULES.step(world, input)
        val stepped = System.nanoTime()
        for (foe in places.indices) {
            val moved = slide(world, places[foe], ways[foe])
            places[foe] = moved.end
            if (moved.metres < Player.RUN * DT / 2) ways[foe] = ways[foe] * -1.0
        }
        val walked = System.nanoTime()
        if (step < 0) continue
        steps[step] = stepped - start
        walks[step] = walked - stepped
        both[step] = walked - start
        if (world.soldier.bumped) bumps++
        shots += world.events.count { it is Event.Shot }
    }
    check(world.tick == (WARM_UP + SAMPLES).toLong()) { "The run ended at tick ${world.tick}, so later samples are empty" }
    val slow = p99(both) / 1e6
    println("Crowd step p99: %.4f ms over %d warmed steps, bumps %d ticks in contact, shots %d".format(p99(steps) / 1e6, SAMPLES, bumps, shots))
    println("%d enemies walking p99: %.4f ms".format(places.size, p99(walks) / 1e6))
    println("Both together p99: %.4f ms, limit %.4f ms".format(slow, limit))
    if (slow >= limit || bumps == 0 || shots == 0) exitProcess(1)
}
