package app.sherdil.ai.minds

import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Sense
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.assertTrue

/** The minds alone. The tests write what the foes saw and heard, so no sense may write over it. */
internal val RULES = Rules.BASE.with(Stage.AI, minds(::walkTo))

/** An open field with the soldier far off in a corner and one foe at each place. */
internal fun field(vararg foes: Vec2, seed: Long = 7, soldier: Vec2 = Vec2(59.0, 59.0)) =
    World(seed, Size(60.0, 60.0), Soldier(0, soldier, Player.HP), nextId = 1)
        .also { world -> foes.forEach { world.addFoe(FoeKind.BANDOOKCHI, it) } }

internal fun World.mind(foe: Foe = foes[0]) = mindOf(this, foe)

internal fun World.sense(foe: Foe = foes[0]) = Senses.of(this)[foe]

/** Answers with everything that happened on the way. */
internal fun World.play(ticks: Int = 1, rules: Rules = RULES): List<Event> = List(ticks) {
    rules.step(this, Input())
    events.toList()
}.flatten()

/** He remembers a place he saw, and perhaps he still sees it. Only N021 may write this in the game, so a test must force it. */
internal fun Sense.see(world: World, at: Vec2, tick: Long = world.tick, now: Boolean = false) {
    force("lastSeen", at)
    force("lastSeenTick", tick)
    force("seesNow", now)
}

private fun Sense.force(name: String, value: Any) =
    Sense::class.java.getDeclaredField(name).also { it.isAccessible = true }.set(this, value)

/** He remembers a noise. A footstep carries 6 m and a rifle 80 m. */
internal fun Sense.hear(world: World, at: Vec2, tick: Long = world.tick, loud: Double = 6.0) {
    heard = Heard(at, tick, loud, blur = 0.0)
}

/**
 * Plays on and looks at one man after every tick, as a player would: he takes no longer step than his speed allows, turns
 * no faster than 240 degrees a second and walks the way he looks.
 */
internal fun World.watch(ticks: Int, foe: Foe = foes[0], speed: Double = 1.8, rules: Rules = RULES, look: (Int) -> Unit = {}) = repeat(ticks) { tick ->
    val from = foe.pos
    val heading = foe.heading
    play(1, rules)
    // Where a box meets a circle, slide can push a body up to 2 cm farther than its step.
    assertTrue(distance(from, foe.pos) <= speed * DT + 0.02, "Foe ${foe.id} jumped from $from to ${foe.pos}")
    assertTrue(abs(turn(heading, foe.heading)) <= 4 * PI / 3 * DT + 1e-9, "Foe ${foe.id} snapped round at ${foe.pos}")
    if (foe.pos != from) {
        val aside = abs(turn(foe.heading, headingOf(foe.pos - from)))
        assertTrue(aside <= PI / 9 + 1e-6, "Foe ${foe.id} walks ${aside * 180 / PI} degrees sideways at ${foe.pos}")
    }
    look(tick)
}
