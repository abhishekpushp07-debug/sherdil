package app.sherdil.ai.n027

import app.sherdil.ai.pressure.careful
import app.sherdil.ai.squads.Arrived
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.fingerprint
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The card of N027.18: a three minute fight with waves rises above 60 and later falls under 25. Two waves of four come at set
 * times, at 30 s and 70 s, and nobody calls them. RadioRun counts the fights with help that comes by radio. What follows
 * was committed before the first result.
 *
 * - The card speaks of fights of three minutes, so those are judged in which the soldier still lives after 180 s. The others are
 *   counted and shown. They must be the smaller part of the hundred, or the run says nothing and fails.
 * - Such a fight breathes when its heat goes above 60 while a man from a wave fights him, and later falls under 25.
 * - More than half of them must breathe. The card names no share, and "most" is what the lead asked for with help by radio.
 * - The player is the hunter who played before, and his health is refilled in every tick. **He is a stand-in:** no real player
 *   lasts like that. The heat still counts all the harm he takes, but his low health never makes the director ease the fight.
 *   What the same hunter does with one life is counted beside him on 20 seeds and not judged.
 *
 * How often the heat holds a wave back is only shown, because it hangs on the balance of the day. RealHoldDirectorTest stages
 * that moment.
 *
 * He was chosen before anybody looked at the heat. The first rule was to take whoever lasts three minutes most often on seeds
 * 101 to 140. On today's rules and with N023's new ones the hunter lasted on 13 and 6 of 40, the strong v14 on 19 and 5, and two
 * who sit behind sandbags on all 40. But those two were never hit on 34 and 36 of them, and four men who do not hurt him make
 * only 48. So nobody with one life both fights and lasts.
 */
class PaceRun {
    private class Run(val seed: Long, val samples: List<Sample>, val lived: Boolean, val waves: List<Long>, val health: Double, val heat: HeatByHand, val print: String) {
        val peak = samples.maxOfOrNull { it.intensity } ?: 0.0
    }

    @Test
    fun `Run · most fights of three minutes with waves rise and fall`() {
        val mortal = eachSeed(1L..20L) { play(it, refill = false) }
        println("with one life, only shown: lasts ${mortal.count { it.lived }} of ${mortal.size}, breathes ${mortal.count { it.heat.breathed }}, both ${mortal.count { it.lived && it.heat.breathed }}, the heat held a wave back on ${mortal.count { it.heat.held.isNotEmpty() }} seeds")
        val runs = eachSeed(1L..SEEDS) { play(it, refill = true) }
        for (run in runs) with(run) {
            val end = if (lived) "lived" else "died"
            println("seed $seed: $end, ${samples.size} s, waves at ${waves.map { it / TICKS_PER_SECOND }} s, health %.0f, peak %.0f, wave made it hot ${heat.rose}, breathes ${heat.breathed}, held back ${heat.held.values.toList()} ticks".format(health, peak))
        }
        val (whole, short) = runs.partition { it.lived }
        val held = runs.count { it.heat.held.isNotEmpty() }
        println("heat worked out again in ${runs.sumOf { it.heat.ticks }} ticks, ${runs.sumOf { it.waves.size }} waves came, the heat held one back on $held seeds")
        println("shorter than three minutes, left out: ${short.size}, wave made it hot ${short.count { it.heat.rose }}, breathed before he died ${short.count { it.heat.breathed }}")
        println("SHARE pace: three minutes ${whole.size} of ${runs.size}, of these wave made it hot ${whole.count { it.heat.rose }}, breathes ${whole.count { it.heat.breathed }}")
        assertTrue(runs.all { it.waves.isNotEmpty() || !it.lived }, "A whole fight had no wave")
        val again = play(1, refill = true)
        assertEquals(runs[0].print to runs[0].samples, again.print to again.samples, "A seed repeats exactly, and its rows as well")
        assertTrue(2 * whole.size > runs.size, "Only ${whole.size} of ${runs.size} last three minutes")
        val good = whole.filter { it.heat.breathed }
        assertTrue(2 * good.size > whole.size, "Only ${good.size} of ${whole.size} rise and fall")
        val file = File("build/intensity-set-times.csv").apply { writeText(intensityCsv(good[0].samples)) }
        println("arena pace: OK checked ${good[0].samples.size}, seed ${good[0].seed} is written to ${file.absolutePath}")
    }

    private fun play(seed: Long, refill: Boolean): Run {
        val world = camp(men = 3).world(seed)
        val pilot = careful(hunter)
        val heat = HeatByHand("Seed $seed")
        val rules = heat.beside(Rules.BASE.withDirector()).with(Stage.INPUT) { if (refill) it.soldier.hp = Player.HP }.with(Stage.OBJECTIVES) {
            if (it.tick == 30L * TICKS_PER_SECOND || it.tick == 70L * TICKS_PER_SECOND) it.expect(it.soldier.pos, CAMP_ENTRIES, men = 4)
        }
        val samples = mutableListOf<Sample>()
        val waves = mutableListOf<Long>()
        for (tick in 0L until 180L * TICKS_PER_SECOND) {
            rules.step(world, pilot(world))
            for (event in world.events) if (event is Arrived) waves += tick
            sample(world)?.let { samples += it }
            // A finished run stands still, so another sample would only repeat the last one.
            if (world.status != Status.PLAYING) break
        }
        assertEquals((1L..world.tick / TICKS_PER_SECOND).toList(), samples.map { it.second }, "One row for each second he played")
        assertEquals(world.tick, heat.ticks.toLong(), "The heat was checked in every tick he played")
        return Run(seed, samples, world.status == Status.PLAYING, waves, world.soldier.hp, heat, world.fingerprint())
    }

    private companion object {
        const val SEEDS = 100L
    }
}
