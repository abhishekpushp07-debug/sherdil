package app.sherdil.ai.n027.tools

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.n027.withDirector
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.squads.DueSquad
import app.sherdil.ai.squads.fairEntry
import app.sherdil.rules.Calibre
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rng
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.system.exitProcess
import java.lang.management.ManagementFactory

private const val WARM_UP = 3_000
private const val SAMPLES = 3_600
private const val TURN_TICKS = 90

/** A busy machine takes the thread off its core. This clock then stands still. */
private val CLOCK = ManagementFactory.getThreadMXBean()

/** The whole game. Nobody dies of his wounds and the rifle never runs out, so the last step is as busy as the first. */
private val RULES = Rules.BASE.withDirector().with(Stage.END) { world ->
    // A grenade can take a hundred in one tick.
    world.soldier.hp = 10_000.0
    world.soldier.ammo.add(Calibre.MM556, Calibre.MM556.carry)
    for (foe in world.foes) if (foe.hp > 0.0) foe.hp = foe.kind.hp
}

/** So many men on one map with cover, half of them on patrol, and the first of them [close] to the soldier. */
private fun yard(men: Int, size: Size, covers: Int, walls: List<ScenarioCover> = emptyList(), close: Int = 0, seed: Long = 3): Scenario {
    val rng = Rng(seed)
    fun spot() = Vec2(rng.between(2.0, size.w - 4.0), rng.between(2.0, size.h - 4.0))
    val kinds = listOf(CoverKind.SANDBAG_WALL, CoverKind.BRICK_WALL, CoverKind.CRATE, CoverKind.STONE_WALL_HIGH)
    val cover = List(covers) { ScenarioCover(kinds[it % kinds.size], spot().let { at -> Shape.Box(at.x, at.y, 3.0, 0.6) }) } + walls
    fun free(at: Vec2) = cover.none { val box = it.shape as Shape.Box; at.x in box.x - 1..box.x + box.w + 1 && at.y in box.y - 1..box.y + box.h + 1 }
    fun open() = generateSequence(::spot).first(::free)
    val foes = List(men) { index ->
        val at = if (index < close) generateSequence(::open).first { distance(it, Vec2(size.w / 2, size.h / 2)) in 20.0..45.0 } else open()
        ScenarioFoe(1_000L + index, FoeKind.entries[index % FoeKind.entries.size], at, if (index % 2 == 0) Routine.Stand else Routine.Patrol(listOf(at, open())))
    }
    return Scenario("yard$men", size, soldier = generateSequence { Vec2(size.w / 2 + rng.between(-5.0, 5.0), size.h / 2 + rng.between(-5.0, 5.0)) }.first(::free), cover = cover, foes = foes)
}

/** Counts which rule the running thread is in, a thousand times a second. */
private class Sampler(private val runner: Thread) {
    val seen = mutableMapOf<String, Int>()

    @Volatile var on = false

    @Volatile private var alive = true
    private val watcher = thread(isDaemon = true) {
        while (alive) {
            Thread.sleep(1)
            if (!on) continue
            val stack = runner.stackTrace
            val step = stack.indexOfLast { it.className == "app.sherdil.rules.Rules" && it.methodName == "step" }
            // The step calls itself once, and each rule hides behind a small class that the compiler makes.
            val rule = stack.take(maxOf(step, 0)).lastOrNull { "app.sherdil" in it.className && "Rules" != it.className.substringAfterLast('.') && !it.isSynthetic() } ?: continue
            seen.merge("${rule.fileName}:${rule.methodName}", 1, Int::plus)
        }
    }

    private fun StackTraceElement.isSynthetic() = "\$sam\$" in className || methodName == "run" || methodName == "invoke" || lineNumber < 0

    fun stop() {
        alive = false
        watcher.join()
    }
}

private val EDGES = List(8) { Vec2(20.0 + it % 4 * 40, if (it < 4) 1.5 else 218.5) }

/** Layout 2 is the busiest of ten. A long wall hides each place at the edges. A squad of four has room there and one of seventeen never. */
private fun walled() = yard(
    60, Size(160.0, 220.0), 150, close = 24, seed = 2,
    walls = EDGES.map { ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(it.x - 15, if (it.y < 9) 4.5 else 214.5, 30.0, 1.0)) },
)

private fun waiting(squads: Int, men: Int) = List(squads) { DueSquad(1_000L + it, EDGES[it % EDGES.size], EDGES, men, since = 0) }

/**
 * Plays a man who runs about and shoots. Answers with the p99 of its own processor time in milliseconds. A place is looked
 * for in every tick for the squads that wait, but nobody lets them in, so the fight is the same without them.
 */
private fun time(name: String, scenario: Scenario, waiting: List<DueSquad> = emptyList()): Double {
    val rules = if (waiting.isEmpty()) RULES else RULES.with(Stage.DAMAGE) { world -> for (squad in waiting) fairEntry(world, squad) }
    val world = scenario.world(seed = 1).also { it.soldier.hp = 10_000.0 }
    val times = LongArray(SAMPLES)
    val own = LongArray(SAMPLES)
    val rng = Rng(5)
    var way = Vec2(0.0, 0.0)
    val sampler = Sampler(Thread.currentThread())
    var full = 0
    var fought = 0
    var shots = 0
    for (step in -WARM_UP until SAMPLES) {
        if (world.tick % TURN_TICKS == 0L) way = forward(rng.between(0.0, 2 * PI))
        val input = Input(mx = way.x, my = way.y)
        sampler.on = step >= 0
        val busy = CLOCK.currentThreadCpuTime
        val start = System.nanoTime()
        rules.step(world, input)
        val took = System.nanoTime() - start
        val worked = CLOCK.currentThreadCpuTime - busy
        check(world.status == Status.PLAYING) { "$name: the run ended at tick ${world.tick}, so later samples would be empty" }
        if (step < 0) continue
        times[step] = took
        own[step] = worked
        val near = world.near()
        check(near <= 24) { "$name: $near men thought fully at once" }
        full += near
        fought += world.foes.count { it.hp > 0.0 && Minds.of(world)[it].state is State.Combat }
        shots += world.events.count { it is Event.Shot && it.who != world.soldier.id }
    }
    sampler.on = false
    sampler.stop()
    fun LongArray.at(share: Double) = sorted()[ceil(SAMPLES * share).toInt() - 1] / 1e6
    // An idle world would be a cheap one.
    check(fought >= SAMPLES * minOf(12, world.foes.size / 3) && shots > 0) { "$name: ${fought / SAMPLES} men in combat, $shots shots. The time says nothing about a fight" }
    val total = sampler.seen.values.sum().coerceAtLeast(1)
    val slowest = sampler.seen.entries.sortedByDescending { it.value }.take(5).joinToString { "${it.key} ${it.value * 100 / total}%" }
    println("%s: men %d, p50 %.3f ms, p99 %.3f ms, max %.3f ms. Its own processor time: p99 %.3f ms, max %.3f ms".format(name, world.foes.size, times.at(0.5), times.at(0.99), times.at(1.0), own.at(0.99), own.at(1.0)))
    println("   a step, on average: near %.1f, in combat %.1f, enemy shots %.2f. Where the time goes: %s".format(full.toDouble() / SAMPLES, fought.toDouble() / SAMPLES, shots.toDouble() / SAMPLES, slowest))
    return own.at(0.99)
}

private fun World.near() = foes.count { it.hp > 0.0 && !Senses.of(this)[it].far }

fun main(args: Array<String>) {
    val limit = args.getOrElse(0) { "4" }.toDouble()
    val slowest = maxOf(
        time("Fight of 16", yard(16, Size(90.0, 90.0), 40)),
        time("Sixty", yard(60, Size(160.0, 220.0), 150)),
        time("Sixty and hidden edges", walled()),
        time("Two squads of four look for room there", walled(), waiting(2, men = 4)),
        time("Eight squads of seventeen find none", walled(), waiting(8, men = DueSquad.MOST_MEN)),
        time("Crowd", SCENARIOS.getValue("crowd")()),
    )
    println("Slowest p99 of processor time: %.3f ms, limit %.3f ms".format(slowest, limit))
    if (slowest >= limit) exitProcess(1)
}
