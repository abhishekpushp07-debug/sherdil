package app.sherdil.ai.n027

import app.sherdil.ai.pressure.careful
import app.sherdil.ai.squads.Arrived
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Three minutes in the camp against two waves. The waves come at set times, because a call for help brings nobody before N025.15. */
class PaceRun {
    /** He breathes when the heat goes above 60 while a man from a wave fights him, and later falls under 25. */
    private class Run(val seed: Long, val samples: List<Sample>, val lived: Boolean, val waves: Int, val health: Double, val heat: HeatByHand) {
        val peak = samples.maxOfOrNull { it.intensity } ?: 0.0
        val breathes = heat.breathed

        /** The old count, which also took a peak that no wave made. */
        val fell = samples.dropWhile { it.intensity <= Heat.HOT_FROM }.any { it.intensity < Heat.CALM_UP_TO }
    }

    @Test
    fun `Run · three minutes with waves at set times rise and fall, N025·15 not built yet`() {
        val runs = eachSeed(1L..20L, ::play)
        println("waves at set times (30 s and 70 s), N025.15 not built yet: no radio help in this run")
        for (run in runs) with(run) {
            println("seed $seed: ${if (lived) "lived" else "died"}, ${samples.size} s, waves $waves, health %.0f, peak %.0f, end %.0f, wave made it hot ${heat.rose}, breathes $breathes, held back ${heat.held.values.toList()} ticks".format(health, peak, samples.last().intensity))
        }
        val whole = runs.filter { it.lived && it.breathes }
        val waited = runs.count { it.heat.held.isNotEmpty() }
        println("heat worked out again in ${runs.sumOf { it.heat.ticks }} ticks, ${runs.sumOf { it.heat.arrivals.size }} waves came, the heat held one back on $waited seeds")
        println("counted before, whatever made the peak: ${runs.count { it.fell }}, of which no longer: seeds ${runs.filter { it.fell && !it.breathes }.map { it.seed }}")
        assertTrue(waited >= 1, "The heat never held a wave back")
        println("lived ${runs.count { it.lived }} of ${runs.size}, breathes ${runs.count { it.breathes }}, both ${whole.size}")
        val shown = whole.firstOrNull()
        if (shown != null) {
            val file = File("build/intensity.csv").apply { writeText(intensityCsv(shown.samples)) }
            println("the first seed that did both is ${shown.seed}, written to ${file.absolutePath}")
        }
        val checked = shown?.samples?.size ?: 0
        println("arena pace: ${if (checked >= 180) "OK" else "FAIL"} checked $checked")
        assertTrue(checked >= 180)
        assertEquals(shown?.samples, shown?.let { play(it.seed).samples }, "A seed repeats exactly")
    }

    private fun play(seed: Long): Run {
        val world = camp(men = 3).world(seed)
        val pilot = careful(hunter)
        val heat = HeatByHand("Seed $seed")
        val rules = heat.beside(Rules.BASE.withDirector()).with(Stage.OBJECTIVES) {
            if (it.tick == 30L * TICKS_PER_SECOND || it.tick == 70L * TICKS_PER_SECOND) it.expect(it.soldier.pos, CAMP_ENTRIES, men = 4)
        }
        val samples = mutableListOf<Sample>()
        var waves = 0
        for (tick in 0 until 180 * TICKS_PER_SECOND) {
            rules.step(world, pilot(world))
            waves += world.events.count { it is Arrived }
            sample(world)?.let { samples += it }
            // A finished run stands still, so another sample would only repeat the last one.
            if (world.status != Status.PLAYING) break
        }
        assertEquals((1L..world.tick / TICKS_PER_SECOND).toList(), samples.map { it.second }, "One row for each second he played")
        assertEquals(world.tick, heat.ticks.toLong(), "The heat was checked in every tick he played")
        return Run(seed, samples, world.status == Status.PLAYING, waves, world.soldier.hp, heat)
    }
}
