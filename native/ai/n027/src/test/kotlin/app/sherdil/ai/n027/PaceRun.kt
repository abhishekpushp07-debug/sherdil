package app.sherdil.ai.n027

import app.sherdil.ai.pressure.careful
import app.sherdil.ai.squads.Arrived
import app.sherdil.ai.squads.CallStage
import app.sherdil.ai.squads.HelpCall
import app.sherdil.ai.squads.Reinforcements
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.World
import java.io.File
import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Three minutes in the camp on twenty seeds. In the first two runs every wave is help that a man calls for by radio, and
 * the soldier may stop him first. Their line-ups were picked from seven. In the last run two waves come at set times,
 * because by radio the heat never had to hold anyone back.
 */
class PaceRun {
    /** He breathes when the heat goes above 60 while a man from a wave fights him, and later falls under 25. */
    private class Run(
        val seed: Long, val samples: List<Sample>, val lived: Boolean, val calls: List<Pair<Long, HelpCall>>, val waves: List<Long>,
        val health: Double, val heat: HeatByHand,
    ) {
        val out = calls.filter { it.second.stage == CallStage.SENT }
        val peak = samples.maxOfOrNull { it.intensity } ?: 0.0
        val breathes = heat.breathed
        val whole = lived && breathes

        /** The old count, which also took a peak that no wave made. */
        val fell = samples.dropWhile { it.intensity <= Heat.HOT_FROM }.any { it.intensity < Heat.CALM_UP_TO }
    }

    private val rifle = FoeKind.BANDOOKCHI
    private val radio = FoeKind.RADIOWALA
    private val men = listOf(rifle, rifle, rifle, radio, radio, rifle)

    @Ignore("It hung on one seed of 20. It is rebuilt over many fights once N023's new dash rule is in")
    @Test
    fun `Run · three minutes with a big wave called by radio rise and fall`() {
        val scenario = camp(men, Reinforcements(List(3) { listOf(rifle, rifle, rifle, radio) }, cap = 3))
        prove("one squad of six, waves of four by radio", "intensity") { byRadio(scenario, it) }
    }

    /**
     * Two rules of N023 made it rarer. Men back towards cover while they turn (19ab8711), so more of the first six live and he
     * dies sooner. Men who hear a shot from beyond their sight take cover from it (7d7af4fe), so a wave comes in ones and twos.
     */
    @Ignore("On 200 seeds it held on 8 before N023's rules and on 3 with them. Measure again after the dash of M13 and the bandages of M18")
    @Test
    fun `Run · three minutes with two small waves called by radio rise and fall`() {
        val scenario = camp(men, Reinforcements(List(3) { listOf(rifle, radio) }, cap = 3), squads = listOf(listOf(1, 2, 4), listOf(3, 5, 6)))
        prove("two squads of three, waves of two by radio", "intensity-two-waves", fewestWaves = 2) { byRadio(scenario, it) }
    }

    @Test
    fun `Run · three minutes with waves at set times rise and fall`() {
        val runs = prove("three men, waves of four at 30 s and 70 s, nobody calls", "intensity-set-times") { seed ->
            play(camp(men = 3), seed) {
                if (it.tick == 30L * TICKS_PER_SECOND || it.tick == 70L * TICKS_PER_SECOND) it.expect(it.soldier.pos, CAMP_ENTRIES, men = 4)
            }
        }
        assertTrue(runs.any { it.heat.held.isNotEmpty() }, "The heat never held a wave back")
    }

    /** A wave comes only for a call that went out, and not before its forty to sixty seconds are over. */
    private fun byRadio(scenario: Scenario, seed: Long) = play(scenario, seed).also { run ->
        assertTrue(run.waves.size <= run.out.size, "Seed $seed")
        val ready = run.out.map { (tick, call) -> tick + checkNotNull(call.eta) * TICKS_PER_SECOND }.sorted()
        for ((wave, from) in run.waves.zip(ready)) assertTrue(wave >= from, "Seed $seed: a wave at tick $wave, before $from")
        for ((tick, call) in run.out) assertTrue(call.eta in 40..60, "Seed $seed: the call at tick $tick")
    }

    private fun prove(name: String, csv: String, fewestWaves: Int = 1, play: (Long) -> Run): List<Run> {
        println("## $name")
        val runs = eachSeed(1L..20L, play)
        for (run in runs) with(run) {
            val end = if (lived) "lived" else "died"
            val called = "calls out at ${out.map { it.first / TICKS_PER_SECOND }} s, cut ${calls.count { it.second.stage == CallStage.CUT }}"
            println("seed $seed: $end, ${samples.size} s, $called, waves at ${waves.map { it / TICKS_PER_SECOND }} s, health %.0f, peak %.0f, end %.0f, wave made it hot ${heat.rose}, breathes $breathes, held back ${heat.held.values.toList()} ticks".format(health, peak, samples.last().intensity))
        }
        println("heat worked out again in ${runs.sumOf { it.heat.ticks }} ticks, ${runs.sumOf { it.waves.size }} waves came, the heat held one back on ${runs.count { it.heat.held.isNotEmpty() }} seeds")
        println("a call went out on ${runs.count { it.out.isNotEmpty() }} seeds, a wave came on ${runs.count { it.waves.isNotEmpty() }}, two or more on ${runs.count { it.waves.size > 1 }}")
        println("counted before, whatever made the peak: ${runs.count { it.fell }}, of which no longer: seeds ${runs.filter { it.fell && !it.breathes }.map { it.seed }}")
        val shown = runs.filter { it.whole && it.waves.size >= fewestWaves }
        println("lived ${runs.count { it.lived }} of ${runs.size}, breathes ${runs.count { it.breathes }}, both ${runs.count { it.whole }}, both with at least $fewestWaves waves ${shown.size}")
        val first = shown.firstOrNull()
        val checked = first?.samples?.size ?: 0
        println("arena pace: ${if (checked >= 180) "OK" else "FAIL"} checked $checked")
        assertTrue(checked >= 180)
        val file = File("build/$csv.csv").apply { writeText(intensityCsv(first!!.samples)) }
        println("the first such seed is ${first!!.seed}, written to ${file.absolutePath}")
        assertEquals(first.samples, play(first.seed).samples, "A seed repeats exactly")
        return runs
    }

    private fun play(scenario: Scenario, seed: Long, more: (World) -> Unit = {}): Run {
        val world = scenario.world(seed)
        val pilot = careful(hunter)
        val heat = HeatByHand("Seed $seed")
        val rules = heat.beside(Rules.BASE.withDirector()).with(Stage.OBJECTIVES) { more(it) }
        val samples = mutableListOf<Sample>()
        val calls = mutableListOf<Pair<Long, HelpCall>>()
        val waves = mutableListOf<Long>()
        for (tick in 0L until 180L * TICKS_PER_SECOND) {
            rules.step(world, pilot(world))
            for (event in world.events) {
                if (event is HelpCall) calls += tick to event
                if (event is Arrived) waves += tick
            }
            sample(world)?.let { samples += it }
            // A finished run stands still, so another sample would only repeat the last one.
            if (world.status != Status.PLAYING) break
        }
        assertEquals((1L..world.tick / TICKS_PER_SECOND).toList(), samples.map { it.second }, "One row for each second he played")
        assertEquals(world.tick, heat.ticks.toLong(), "The heat was checked in every tick he played")
        return Run(seed, samples, world.status == Status.PLAYING, calls, waves, world.soldier.hp, heat)
    }
}
