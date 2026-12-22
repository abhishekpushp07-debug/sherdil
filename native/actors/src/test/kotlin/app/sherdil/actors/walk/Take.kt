package app.sherdil.actors.walk

import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** The level map that every plain take is played on. */
fun field(soldier: Vec2 = Vec2(20.0, 50.0), foes: List<ScenarioFoe> = emptyList()): World =
    Scenario("field", Size(100.0, 100.0), soldier, foes = foes).world(seed = 7)

/** The stick for one gait along a direction of length 1. */
fun stick(gait: Gait, way: Vec2 = Vec2(1.0, 0.0)): Input = when (gait) {
    Gait.STILL -> Input()
    Gait.WALK -> Input(mx = way.x * 0.5, my = way.y * 0.5)
    Gait.RUN -> Input(mx = way.x * 0.8, my = way.y * 0.8)
    Gait.SPRINT -> Input(mx = way.x, my = way.y, sprint = true)
}

/** Figures at even display times, with the contacts by tick. Frame f is f / perTick ticks after the first tick. */
class Take(val figures: List<Figure>, val contacts: List<Contact>, val phases: List<Double>, private val perTick: Int) {
    val measure get() = Measure(figures, 1 / (30.0 * perTick))
    fun atTick(tick: Int) = figures[(tick - 1) * perTick]
    fun ticks(from: Int, to: Int) = Take(figures.subList((from - 1) * perTick, (to - 1) * perTick + 1), contacts, phases, perTick)
}

/** Plays the rules for some ticks and films one body with several figures in every tick. */
fun film(
    world: World, ticks: Int, perTick: Int = 8, who: Long = world.soldier.id, seed: Long = 7, build: Build = Build(),
    input: (Int) -> Input,
): Take {
    val walker = Walker(who, build, seed)
    walker.observe(world)
    val figures = mutableListOf<Figure>()
    val contacts = mutableListOf<Contact>()
    val phases = mutableListOf(0.0)
    for (tick in 1..ticks) {
        Rules.BASE.step(world, input(tick))
        walker.observe(world)
        contacts += walker.contacts
        phases += walker.phase
        for (i in 1..perTick) if (tick > 1 || i == perTick) figures += walker.sample(i / perTick.toDouble())
    }
    return Take(figures, contacts, phases, perTick)
}
