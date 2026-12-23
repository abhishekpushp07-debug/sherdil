package app.sherdil.ai.senses.tools

import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.withSenses
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rng
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.canSee
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.scenarios.SCENARIOS
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.math.ceil

private const val WARM_UP = 6_000
private const val SAMPLES = 6_000
private const val LIMIT_MS = 1.5

/** Times the senses alone, without the rest of the rules. The phone is several times slower than this machine. */
fun Report.load() {
    println("%-34s %9s %9s %7s %7s".format("milliseconds a step", "mean", "p99", "saw him", "heard"))

    val sixty = sixty()
    val mean = time("60 foes, 200 covers", sixty, shotEvery = 5)
    require(mean < LIMIT_MS) { "60 foes cost $mean ms a step, and the limit is $LIMIT_MS ms" }
    checked = sawHim(sixty)
    require(sixty.foes.all { Senses.of(sixty)[it].heard != null }) { "Some of the 60 foes never heard the shots, so hearing cost nothing" }
    // The larger worlds would only make a slow answer slower.
    if (failures.isNotEmpty()) return

    val crowd = SCENARIOS.getValue("crowd")().world(seed = 1)
    time("crowd of 200, a shot now and then", crowd, shotEvery = 5)
    time("200 foes see him and hear a shot", besieged(), shotEvery = 1)
}

/** Steps with a footstep every tenth tick and a shot as often as asked. Answers with the mean. */
private fun time(name: String, world: World, shotEvery: Int): Double {
    val me = world.soldier.id
    val step = Event.Step(me, world.soldier.pos, world.terrain.surface(world.soldier.pos), 14.0)
    val shot = Event.Noise(me, world.soldier.pos, 150.0)
    val senses = Rules.EMPTY.with(Stage.NOISE) {
        if (it.tick % 10 == 0L) it.events += step
        if (it.tick % shotEvery == 0L) it.events += shot
    }.withSenses()
    val input = Input()
    repeat(WARM_UP) { senses.step(world, input) }
    val times = LongArray(SAMPLES) {
        val start = System.nanoTime()
        senses.step(world, input)
        System.nanoTime() - start
    }
    times.sort()
    val mean = times.average() / 1e6
    val p99 = times[ceil(SAMPLES * 0.99).toInt() - 1] / 1e6
    println("%-34s %9.4f %9.4f %7d %7d".format(name, mean, p99, sawHim(world), world.foes.count { Senses.of(world)[it].heard != null }))
    return mean
}

/** Everyone hears the shots, so only those who saw him prove that the sight rule was busy. */
private fun sawHim(world: World) = world.foes.count { Senses.of(world)[it].lastSeen != null }

/** Sixty foes around him, all in range and all looking his way, among 200 small pieces of cover. */
private fun sixty(): World {
    val rng = Rng(1)
    val middle = Vec2(60.0, 60.0)
    val cover = List(200) {
        val kind = rng.pick(CoverKind.entries)
        Cover(1_000L + it, kind, Shape.Box(rng.between(0.0, 118.0), rng.between(0.0, 118.0), 1.6, 0.5), kind.hp)
    }
    return field(middle, List(60) { facing(middle, 10L + it, rng, 45.0) }, cover, size = Size(120.0, 120.0))
}

/** The crowd's own map, but every one of its 200 foes stands where he can see the soldier. */
private fun besieged(): World {
    val world = SCENARIOS.getValue("crowd")().world(seed = 1)
    val rng = Rng(1)
    val ids = world.foes.map { it.id }
    world.foes.clear()
    for (id in ids) world.foes += generateSequence { facing(world.soldier.pos, id, rng, 34.0) }.first { canSee(world, it, world.soldier) }
    return world
}

private fun facing(soldier: Vec2, id: Long, rng: Rng, farthest: Double): Foe {
    val kind = rng.pick(FoeKind.entries)
    val at = soldier + forward(rng.between(-PI, PI)) * rng.between(4.0, minOf(farthest, kind.sight))
    return Foe(id, kind, at, kind.hp, Routine.Stand).also { it.heading = headingOf(soldier - at) }
}
