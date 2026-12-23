package app.sherdil.ai.squads

import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.minds.withMinds
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.applyHit

// Drop withMinds() here on the day withPressure() brings it, or every man thinks twice.
val real = Rules.BASE.withMinds().withSquads()

fun Scenario.with(plan: SquadPlan) = copy(setups = listOf(plan))

/** A high wall hides the soldier from everyone east of x = 60. The men face north. */
fun walled(id: String, vararg men: ScenarioFoe) = Scenario(
    id, Size(200.0, 200.0), soldier = Vec2(50.0, 40.0),
    cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(56.0, 50.0, 140.0, 1.0))), foes = men.toList(),
)

fun World.state(foe: Long) = mindOf(this, foe(foe)!!).state

/** Plays until the first event of this kind, and answers with it. */
inline fun <reified T : Event> until(world: World, crossinline wanted: (T) -> Boolean = { true }): T {
    repeat(300) {
        real.step(world, Input(holdFire = true))
        world.events.filterIsInstance<T>().firstOrNull { wanted(it) }?.let { return it }
    }
    error("No ${T::class.simpleName} in 10 s")
}

/** Everything that happens in so many ticks, with the tick. */
fun play(world: World, ticks: Int, rules: Rules = real, input: Input = Input(holdFire = true)) = buildList {
    repeat(ticks) {
        val tick = world.tick
        rules.step(world, input)
        world.events.mapTo(this) { tick to it }
    }
}

inline fun <reified T : Event> List<Pair<Long, Event>>.only() = mapNotNull { (tick, event) -> if (event is T) tick to event else null }

fun hurt(foe: Long, damage: Double, tick: Long) = real.with(Stage.FIRE) {
    if (it.tick == tick) applyHit(it, Hit(foe, damage, Cause.BULLET, it.soldier.pos, by = 0, Weapon.INSAS))
}
