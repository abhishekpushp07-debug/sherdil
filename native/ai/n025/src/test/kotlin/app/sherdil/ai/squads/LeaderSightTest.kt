package app.sherdil.ai.squads

import app.sherdil.ai.minds.State
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertTrue

/** A leader who hangs back must not lose the soldier because of it. */
class LeaderSightTest {
    private val kinds = Array(6) { if (it == 1) FoeKind.RADIOWALA else FoeKind.BANDOOKCHI }

    /** Shots of the radio man and ticks in which he searches, in a minute of each of twenty fights. */
    private fun fights(y: Double, change: (World) -> Unit): Pair<Int, Int> {
        val all = eachSeed(1L..20L) { seed ->
            val scene = gate(seed, 2.5, *kinds)
            val world = scene.copy(soldier = Vec2(68.0, y), cover = scene.cover.filter { (it.shape as Shape.Box).y < y - 8 }).facing(seed)
            val rules = real.with(Stage.STANCE) { change(it) }
            var searches = 0
            val shots = (1..1_800).sumOf {
                val events = play(world, 1, rules).only<Event.Shot>()
                if (world.state(2) is State.Alert) searches++
                events.count { it.second.who == 2L }
            }
            shots to searches
        }
        return all.sumOf { it.first } to all.sumOf { it.second }
    }

    @Test
    fun `Squad · a leader does not lose a soldier who crouches`() {
        val (shots, searches) = fights(74.0) { it.soldier.stance = Stance.CROUCH }
        println("crouching: $shots shots, $searches ticks of searching")
        assertTrue(shots >= 2_000 && searches <= 1_000, "$shots shots, $searches ticks of searching")
    }

    @Test
    fun `Squad · a leader is not sent to and fro when the soldier takes a few steps`() {
        val (shots, searches) = fights(86.0) { it.soldier.pos = Vec2(68.0, 86.0 + 5 * sin(it.tick / 60.0)) }
        println("walking: $shots shots, $searches ticks of searching")
        assertTrue(shots >= 1_800 && searches <= 1_000, "$shots shots, $searches ticks of searching")
    }
}
