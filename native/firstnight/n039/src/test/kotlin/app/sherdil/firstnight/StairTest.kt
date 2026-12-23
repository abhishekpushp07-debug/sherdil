package app.sherdil.firstnight

import app.sherdil.ai.fight.withFighting
import app.sherdil.rules.Deck
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The stair to the signal roof: 17 treads and the landing as the last step. */
class StairTest {
    private val attempt = Attempt(chowki7(), Rules.BASE, seed = 7).apply { world.foes.clear() }
    private val soldier get() = attempt.world.soldier
    private val night get() = Night.of(attempt.world)
    private val stair = chowki7().scenario.decks.filterIsInstance<Deck.Stair>().single()

    private fun hold(mx: Double, my: Double, until: () -> Boolean) {
        for (tick in 1..300) {
            if (until()) return
            val before = soldier.raised
            attempt.step(Input(mx = mx, my = my, holdFire = true))
            assertTrue(abs(soldier.raised - before) <= stair.step + 1e-9, "From $before to ${soldier.raised} at ${soldier.pos}")
        }
        error("He came only to ${soldier.pos}")
    }

    @Test
    fun `Stair · he walks up to the roof and down again, and no tick takes him farther than one tread`() {
        soldier.pos = STAIR_FOOT
        hold(0.0, 1.0) { soldier.pos.y >= 94.85 }
        assertEquals(1.5, soldier.raised, 0.06)
        assertEquals(Floor.OUTSIDE, night.floor)
        hold(0.0, 1.0) { soldier.pos.y >= 97.5 }
        assertEquals(ROOF_METRES to Floor.ROOF, soldier.raised to night.floor)
        hold(0.0, 1.0) { soldier.pos.y >= LANDING.y }
        hold(-1.0, 0.0) { soldier.pos.x <= 84.0 }
        assertEquals(ROOF_METRES to Floor.ROOF, soldier.raised to night.floor)
        hold(1.0, 0.0) { soldier.pos.x >= LANDING.x }
        hold(0.0, -1.0) { soldier.pos.y <= STAIR_FOOT.y }
        assertEquals(0.0 to Floor.OUTSIDE, soldier.raised to night.floor)
    }

    @Test
    fun `Stair · the guards walk their beats and never set foot on it`() {
        for (difficulty in Difficulty.entries) {
            val night = Attempt(chowki7(), Rules.BASE.withFighting(), seed = 7, Options(difficulty))
            val world = night.world
            val beats = world.foes.associate { it.id to (it.routine as Routine.Patrol).points }
            // A man whom the hardest level adds shares a beat, and stops beside the man who has it already.
            val authored = chowki7().scenario.foes.map { it.id }.toSet()
            val turns = hashSetOf<Pair<Long, Vec2>>()
            repeat(ticks(120)) {
                night.step(Input(holdFire = true))
                for (guard in world.foes) {
                    assertEquals(0.0, guard.raised)
                    assertTrue(distance(guard.pos, STAIR_FOOT) > 2.0, "Guard ${guard.id} stands at ${guard.pos}")
                    val near = if (guard.id in authored) 0.5 else 1.5
                    beats.getValue(guard.id).filter { distance(it, guard.pos) < near }.forEach { turns += guard.id to it }
                }
            }
            assertEquals(beats.values.sumOf { it.size }, turns.size, "Not every guard came to both ends of his beat on $difficulty")
        }
    }
}
