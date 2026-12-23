package app.sherdil.firstnight

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.squads.fairPoint
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Foe
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.gap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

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

    private fun Attempt.until(second: Int, each: () -> Unit = {}) {
        while (world.tick < ticks(second)) {
            assertEquals(Status.PLAYING, world.status)
            step(Input(holdFire = true))
            Night.of(world).hutLoss = 0
            each()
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

    @Test
    fun `Entries · two groups that need the same entry in the same tick both come whole, and nobody stands on another`() {
        // From here only the south-east entry is open.
        val mission = chowki7().run {
            copy(steps = steps.map { step -> if (step is Step.Defend) step.copy(probes = step.probes.map { it.copy(enters = 0, advances = 0) }) else step })
        }
        val attempt = night(mission, at = Vec2(3.0, 184.0))
        val probes = Night.of(attempt.world).defend.probes
        val came = mutableMapOf<Long, Long>()
        while (attempt.world.tick < ticks(40)) {
            attempt.until((attempt.world.tick / ticks(1)).toInt() + 1) {
                val new = attempt.world.events.filterIsInstance<NightEvent.Entered>().map { attempt.world.foe(it.foe)!! }
                for (man in new) {
                    came[man.id] = attempt.world.tick
                    for (other in attempt.world.foes) if (other.id != man.id) assertTrue(distance(man.pos, other.pos) >= 1.0, "${man.id} and ${other.id}")
                }
            }
        }
        for (probe in probes) assertEquals(1, probe.men.map { came[it.id] }.toSet().size, "$came")
        assertEquals(probes.sumOf { it.men.size }, came.size)
    }

    @Test
    fun `Entries · prisoners in an entry do not split a group, and it comes by another way`() {
        val attempt = night(chowki7(), at = Vec2(20.0, 20.0))
        val west = Night.of(attempt.world).defend.probes.last().men
        for (man in west) attempt.world.foes += Foe(900 + man.id, man.kind, man.pos, man.kind.hp, man.routine).also { it.surrendered = true }
        attempt.until(139)
        assertEquals(emptyList(), west.filter { attempt.world.foe(it.id) != null })
        attempt.until(141)
        assertEquals(west.size, west.count { attempt.world.foe(it.id) != null })
    }
}
