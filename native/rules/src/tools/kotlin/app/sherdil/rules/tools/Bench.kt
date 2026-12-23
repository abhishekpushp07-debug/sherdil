package app.sherdil.rules.tools

import app.sherdil.rules.Calibre
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Pilot
import app.sherdil.rules.Player
import app.sherdil.rules.Rng
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.forward
import app.sherdil.rules.length
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.randomPilot
import app.sherdil.rules.scenarios.SCENARIOS
import app.sherdil.rules.slide
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.system.exitProcess

const val WARM_UP = 3_000
const val SAMPLES = 6_000
private const val SIGHT_LINES = 60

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

/** Times the rules alone. No enemy walks yet, so a second clock times all of them running once a tick and turning back at whatever they meet. */
private fun timeWalking(): Double {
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
    println("Both together p99: %.4f ms".format(slow))
    check(bumps > 0 && shots > 0) { "Bumps: $bumps, shots: $shots. The time says nothing about contact or fire" }
    return slow
}

/** The crowd on twelve terraces, each at its own height, so sight has to follow the ground. */
fun hills(crowd: Scenario) = crowd.copy(
    zones = List(12) { Zone(Shape.Box(it % 4 * 52.0 + 4, it / 4 * 70.0 + 5, 40.0, 55.0), Surface.GRASS, 0.5 + it * 7 % 12 * 0.5) },
)

/** Times one tick of the base rules plus the sight lines that the enemies will ask for. It answers with the p99 in milliseconds. */
private fun timeSight(name: String, scenario: Scenario): Double {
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

/** Rows that a runner follows across the lower half of the crowd. The things on the ground lie on them, 10 metres apart. */
private val ROUTE = List(20) { Vec2(if (it % 4 in 1..2) 6.0 else 196.0, 106.0 + it / 2 * 10.0) }

/** A runner who never stops, so every bench run meets the same piles. */
private fun runner(): Pilot {
    var next = 0
    return { world ->
        val at = world.soldier.pos
        if (next < ROUTE.lastIndex && distance(at, ROUTE[next]) < 0.5) next++
        val way = ROUTE[next] - at
        Input(mx = way.x / way.length, my = way.y / way.length)
    }
}

/** The time of each step, and again of each that put rounds in his reserve. Nothing but walking over a pile does that here. */
private fun timeSteps(world: World, pilot: Pilot, steps: Int): Pair<LongArray, LongArray> {
    val times = LongArray(steps)
    val walkOvers = mutableListOf<Long>()
    for (step in 0 until steps) {
        val input = pilot(world)
        val before = world.soldier.ammo[Calibre.MM556]
        val start = System.nanoTime()
        Rules.BASE.step(world, input)
        times[step] = System.nanoTime() - start
        if (world.soldier.ammo[Calibre.MM556] > before) walkOvers += times[step]
    }
    check(world.tick == steps.toLong()) { "The run ended at tick ${world.tick}, so later samples are empty" }
    return times to walkOvers.toLongArray()
}

/**
 * Times a man who keeps picking rounds up, and a man who stands on 400 piles that do not fit.
 * So few steps pick something up that a slow pickup would hide in the p99 of all steps. They have their own, which is the slowest.
 * It answers with the slowest of the three.
 */
private fun timeLoot(crowd: Scenario): Double {
    fun heap() = crowd.copy(items = crowd.items.map { it.copy(itemId = "ammo_5.56_ball", pos = crowd.soldier) }).world(seed = 1).also {
        it.soldier.pack = 3
        it.soldier.ammo.add(Calibre.MM556, Calibre.MM556.carry)
    }
    // He holds his fire, or a reload would make room for more rounds.
    val still: Pilot = { Input(holdFire = true) }
    timeSteps(crowd.world(seed = 1), runner(), WARM_UP)
    timeSteps(heap(), still, WARM_UP)

    // Fresh worlds, so all 400 things lie there when the first sample is taken.
    val (route, walkOvers) = timeSteps(crowd.world(seed = 1), runner(), SAMPLES)
    val (standing, _) = timeSteps(heap(), still, SAMPLES)
    check(walkOvers.size >= 20) { "Walk-over pickups: ${walkOvers.size}. The time says nothing about picking up" }
    val slowest = listOf(route, walkOvers, standing).map { p99(it) / 1e6 }
    println("Crowd with loot: p99 %.4f ms. Walk-over pickups: %d, p99 %.4f ms. On 400 piles: p99 %.4f ms".format(slowest[0], walkOvers.size, slowest[1], slowest[2]))
    return slowest.max()
}

/** The limit in milliseconds. A step is never slower than NaN or infinity, so those would let everything pass. */
fun limitOf(args: Array<String>): Double = args.getOrElse(0) { "4" }.toDouble()
    .also { require(it > 0.0 && it < Double.POSITIVE_INFINITY) { "A limit of $it ms means nothing" } }

/** Graphics have their own budget and their own check. */
fun main(args: Array<String>) {
    val limit = limitOf(args)
    val crowd = SCENARIOS.getValue("crowd")()
    val slowest = maxOf(timeWalking(), timeSight("Crowd", crowd), timeSight("Crowd on hills", hills(crowd)), timeLoot(crowd))
    println("Slowest p99 over %d warmed steps: %.4f ms, limit %.4f ms".format(SAMPLES, slowest, limit))
    if (slowest >= limit) exitProcess(1)
}
