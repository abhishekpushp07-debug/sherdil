package app.sherdil.game.night

import app.sherdil.rules.*
import java.util.Locale
import kotlin.math.sqrt
import org.junit.Assert.*
import org.junit.Test

class InsasRangeTest {
    private val seeds = 1L..192L
    // Use the same shot, damage and settling rules as the range tool. The range
    // can measure ballistics beyond the automatic fire and iron-sight gates.
    private val range = Rules.EMPTY.with(Stage.FIRE) { fireWhen(it, .0, Double.MAX_VALUE) }

    private data class Duel(val shots: Int, val hits: Int, val expectedHits: Double, val ticks: Long)

    private fun lane(metres: Double) = Scenario(
        "insas-range", Size(20.0, metres + 20.0), Vec2(10.0, metres + 10.0),
        foes = listOf(ScenarioFoe(1, FoeKind.PEHREDAR, Vec2(10.0, 10.0))),
    )

    private fun duel(lane: Scenario, seed: Long, weapon: Weapon, vest: ArmourLevel? = null): Duel {
        val world = lane.world(seed, Options(autoReload = false))
        val man = world.soldier
        val foe = world.foes.single()
        foe.hp = 100.0
        foe.vest = vest?.newVest()
        val rounds = 10_000
        val gun = world.newGun(weapon, rounds)
        man.hand = Slot.entries.first { it.fits(weapon) }
        man[man.hand] = gun
        assertTrue(canSee(world, man, foe))
        world.visible += foe.id
        man.aim.target = foe.id

        var shots = 0
        var hits = 0
        var expectedHits = .0
        while (foe.hp > .0 && world.tick < 20 * TICKS_PER_SECOND) {
            val chance = hitChance(world, man, foe, weapon, gun.bloom)
            range.step(world, Input())
            for (event in world.events) when (event) {
                is Event.Shot -> {
                    assertEquals(weapon, event.weapon)
                    assertEquals(foe.id, event.target)
                    shots++
                    expectedHits += chance
                }
                is Event.Hit -> hits++
                else -> Unit
            }
        }
        assertEquals("$weapon seed $seed failed to kill", foe.id,
            world.events.filterIsInstance<Event.Kill>().singleOrNull()?.target)
        assertEquals(shots, rounds - gun.rounds)
        return Duel(shots, hits, expectedHits, world.tick)
    }

    @Test fun `Insas · firing range measures hit rate at five distances`() {
        val rates = listOf(22.5, 45.0, 62.5, 80.0, 110.0).map { metres ->
            val lane = lane(metres)
            val results = seeds.map { duel(lane, it, Weapon.INSAS) }
            val shots = results.sumOf { it.shots }
            val hits = results.sumOf { it.hits }
            val measured = hits.toDouble() / shots
            val predicted = results.sumOf { it.expectedHits } / shots
            println(String.format(Locale.ROOT, "%.1f m: %d/%d hits (%.3f), predicted %.3f",
                metres, hits, shots, measured, predicted))
            assertEquals("$metres m, seeds $seeds", predicted, measured, .10 * predicted)
            measured
        }
        assertTrue(rates.last() < .5 * rates.first())

        val outside = InsasLane(110.0)
        repeat(TICKS_PER_SECOND) { assertTrue(outside.step().none { it is Event.Shot }) }
        assertTrue(outside.foe.id in outside.world.visible)
        assertNull(outside.man.aim.target)
    }

    @Test fun `Insas · time to kill at its band`() {
        val lane = lane(45.0)
        val comparisonSeeds = 1L..1024L
        fun times(weapon: Weapon, vest: ArmourLevel?): List<Double> =
            comparisonSeeds.map { duel(lane, it, weapon, vest).ticks * DT }

        val bare = times(Weapon.INSAS, null)
        val insas = times(Weapon.INSAS, ArmourLevel.ONE)
        val carbine = times(Weapon.CARBINE, ArmourLevel.ONE)
        val paired = carbine.zip(insas) { other, rifle -> other - rifle }
        for (count in listOf(seeds.count(), comparisonSeeds.count())) {
            val differences = paired.take(count)
            val advantage = differences.average()
            val variance = differences.sumOf { (it - advantage) * (it - advantage) } / (count - 1)
            val margin = 1.96 * sqrt(variance / count)
            val meanInsas = insas.take(count).average()
            println(String.format(Locale.ROOT,
                "45 m, seeds 1..%d, 100 HP: INSAS vest-1 %.3f s, Carbine vest-1 %.3f s, INSAS bare %.3f s. " +
                    "Carbine minus INSAS %+.3f s (approx. 95%% interval [%+.3f, %+.3f] s), INSAS vs 1.6 s target %+.3f s",
                count, meanInsas, carbine.take(count).average(), bare.take(count).average(),
                advantage, advantage - margin, advantage + margin, meanInsas - 1.6))
        }
        // Compare the authored target and both guns in the report. Require the
        // separately observable armor effect even if the two guns are too close to rank.
        assertTrue("INSAS bare ${bare.average()} s vs vest-1 ${insas.average()} s", bare.average() < insas.average())
    }
}
