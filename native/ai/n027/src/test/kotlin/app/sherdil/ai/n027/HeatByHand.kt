package app.sherdil.ai.n027

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.squads.Arrived
import app.sherdil.ai.squads.CallStage
import app.sherdil.ai.squads.DueSquad
import app.sherdil.ai.squads.HelpCall
import app.sherdil.ai.squads.Squads
import app.sherdil.ai.squads.answer
import app.sherdil.ai.squads.fairEntry
import app.sherdil.rules.Event
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.World
import kotlin.math.abs
import kotlin.test.assertTrue

/**
 * Follows a real run beside the director. It works the heat out again from the hits on the soldier and the men who
 * fight him, with its own numbers, and checks in every tick that the director says the same. It also checks who may come
 * in. One watch serves one run.
 */
class HeatByHand(private val name: String) {
    private var heat = 0.0
    private var quiet = 0
    private val ids = hashSetOf<Long>()
    private val due = hashMapOf<Long, DueSquad>()
    private var newcomers = setOf<Long>()
    private var rising = false

    var ticks = 0
        private set

    /** The squads that had a fair way in and stayed out because of the heat, and for how many ticks. */
    val held = sortedMapOf<Long, Int>()

    /** The heat in the tick each optional squad came in, and the ticks it had waited. */
    val arrivals = mutableListOf<Pair<Double, Long>>()

    /** The heat went above 60 while a man from a wave fought the soldier, and later fell under 25. */
    var rose = false
        private set
    var breathed = false
        private set

    /** It looks right after the director, because men may still give up later in the tick. */
    fun beside(rules: Rules): Rules = rules
        .with(Stage.INPUT) { world ->
            ids.clear()
            world.foes.mapTo(ids) { it.id }
            // A squad may come in the first tick after somebody asked for it.
            for (squad in Squads.of(world).due) due[squad.id] = squad
        }
        .with(Stage.DAMAGE, ::look)

    private fun look(world: World) {
        ticks++
        val fighters = world.foes.filter { it.hp > 0.0 && !it.surrendered && Minds.of(world)[it].let { mind -> !mind.out && mind.state is State.Combat } }
        val harm = world.events.filterIsInstance<Event.Hit>().filter { it.target == world.soldier.id }.sumOf { it.damage }
        quiet = if (fighters.isEmpty() && harm == 0.0) quiet + 1 else 0
        val before = heat
        val roof = fighters.size * 12.0
        heat += harm
        if (heat < roof) heat = minOf(roof, heat + 20.0 / 30) else if (quiet > 150) heat -= 5.0 / 30
        heat = heat.coerceIn(0.0, 100.0)
        val said = Director.of(world).intensity
        assertTrue(abs(heat - said) <= 1e-9, "$name, tick ${world.tick}: the director says $said, by hand it is $heat")

        // Help may come in the tick in which it reaches the map, so it is known from the call. Asking again changes nothing.
        for (event in world.events) if (event is HelpCall && event.stage == CallStage.SENT) answer(world, event)?.let { due[it.id] = it }
        for (event in world.events) if (event is Arrived) {
            newcomers = newcomers + world.foes.map { it.id }.filter { it !in ids }
            val squad = checkNotNull(due[event.squad]) { "Squad ${event.squad} came unasked" }
            if (!squad.optional) continue
            val waited = world.tick - squad.since
            arrivals += heat to waited
            assertTrue(heat < 60.0 || waited >= 900, "$name, tick ${world.tick}: help came at heat $heat after $waited ticks")
        }
        for (squad in Squads.of(world).due) {
            if (fairEntry(world, squad) == null) continue
            assertTrue(squad.optional && heat >= 60.0, "$name, tick ${world.tick}: squad ${squad.id} waits at heat $heat with a fair way in")
            held.merge(squad.id, 1, Int::plus)
        }
        if (before <= 60.0 && heat > 60.0) rising = fighters.any { it.id in newcomers }
        if (heat > 60.0 && rising) rose = true
        if (rose && heat < 25.0) breathed = true
    }
}
