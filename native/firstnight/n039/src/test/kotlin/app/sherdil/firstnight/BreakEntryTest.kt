package app.sherdil.firstnight

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.squads.fairPoint
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.contains
import app.sherdil.rules.gap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/** Can he keep a group out of the night by where he stands? Sherdil has the biggest groups. */
class BreakEntryTest {
    /** The attack begins with the next tick, he does not shoot, and neither he nor the hut can fall. */
    private fun night(mission: Mission, at: Vec2) = Attempt(mission, NIGHT_RULES, seed = 5, Options(Difficulty.SHERDIL)).apply {
        world.foes.clear()
        world.soldier.pos = at
        world.soldier.hp = 1e9
        with(Night.of(world)) {
            arrived = 0
            spotStates.fill(SpotState.SPENT)
        }
    }

    private fun Attempt.until(second: Int) {
        while (world.tick < ticks(second)) {
            assertEquals(Status.PLAYING, world.status)
            step(Input(holdFire = true))
            Night.of(world).hutLoss = 0
        }
    }

    @Test
    fun `Entries · wherever he stands, on every level each group has an entry with room for all its men`() {
        val shut = mutableListOf<String>()
        for (level in Difficulty.entries) {
            val world = chowki7().start(seed = 5, Options(level))
            world.foes.clear()
            // The fence falls after the flare, and then he sees the most.
            world.removeCover(ChowkiId.WEST_FENCE)
            val defend = Night.of(world).defend
            for (x in 1..159 step 3) for (y in 1..219 step 3) for (raised in listOf(0.0, 3.0)) {
                val at = Vec2(x.toDouble(), y.toDouble())
                val onRoof = at in defend.hut.walls
                if (onRoof != (raised > 0.0) || !onRoof && world.cover.any { it.shape.gap(at) < BODY_RADIUS }) continue
                world.soldier.pos = at
                world.soldier.raised = raised
                for (group in defend.probes) {
                    if (defend.probes.none { entry -> group.placesAt(entry).count { fairPoint(world, it) } >= group.men.size }) shut += "$level ${group.men.first().id} from $at"
                }
            }
        }
        assertEquals(emptyList(), shut)
    }

    @Test
    fun `Entries · a west group that he kept out still comes whole at 140 s, and its radio can be fetched`() {
        // From here he leaves room for three of the five at their own entry.
        val attempt = night(chowki7(), at = Vec2(26.0, 106.0))
        val west = Night.of(attempt.world).defend.probes.last().men.map { it.id }
        assertEquals(5, west.size)
        attempt.until(139)
        assertEquals(emptyList(), attempt.world.foes.map { it.id }.filter { it in west })
        attempt.until(142)
        assertEquals(west.toSet(), attempt.world.foes.map { it.id }.filter { it in west }.toSet())
        attempt.until(211)
        assertNotNull(findPath(gridOf(attempt.world), ARMOURY, assertNotNull(Night.of(attempt.world).radioAt)))
    }

    @Test
    fun `Entries · if the west group never came, the radio lies at its entry and he can walk there`() {
        val mission = chowki7().run {
            copy(steps = steps.map { step -> if (step is Step.Defend) step.copy(probes = step.probes.dropLast(1) + step.probes.last().copy(enters = ticks(220), advances = ticks(220))) else step })
        }
        val attempt = night(mission, at = Vec2(20.0, 20.0))
        attempt.until(211)
        val night = Night.of(attempt.world)
        assertEquals(night.collect, night.step)
        assertEquals(Vec2(2.0, 97.0), night.radioAt)
        assertNotNull(findPath(gridOf(attempt.world), ARMOURY, assertNotNull(night.radioAt)))
    }
}
