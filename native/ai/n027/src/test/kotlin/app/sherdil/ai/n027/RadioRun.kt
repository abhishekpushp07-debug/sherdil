package app.sherdil.ai.n027

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.squads.Arrived
import app.sherdil.ai.squads.CallStage
import app.sherdil.ai.squads.HelpCall
import app.sherdil.ai.squads.Reinforcements
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Pilot
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import app.sherdil.rules.hostile
import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Does a fight breathe with the help that really comes by radio? The definition was committed before the first result.
 *
 * - A fight lasts from the first tick in which a man fights the soldier to the last one in which a man does or he is hurt.
 * - It is long enough from 51 seconds on: 8 s of combat before a call, 3 s to make it, and 40 s until the earliest help. In a
 *   shorter one no second peak could come by radio. The run stops at the 180 s of the card. After a call in the
 *   first 90 s even the latest help is in by then: 60 s on its way and the 30 s that heat may hold it back.
 * - A peak is heat above 60. A pause is heat under 25 for 5 s together, the quiet that the director itself waits for.
 * - A fight is good when it has a peak, then a pause, then a peak that begins while a man who came by radio fights him. It does
 *   not ask that he lives.
 *
 * The line-ups are the two that .18 had before. The main player was named before he was measured: the strong player v14, who has two
 * bandages and uses them behind cover. The lead asked for a player who heals there. v14 fights from cover, so he can, and he was the main
 * player before. The hunter never takes cover, so he could never heal, and he is no longer shown. v14 without bandages stands beside
 * him, so that the difference is the healing alone. Both obey a warning after 0.35 to 0.7 s, like a person.
 */
class RadioRun {
    private class Fight(val lived: Boolean, val called: Boolean, val arrivals: Int, val seconds: Double, val peaks: Int, val first: Boolean, val paused: Boolean, val met: Boolean, val second: Double, val good: Boolean, val card: Boolean, val low: Boolean, val begunHealing: Int, val healed: Int, val broken: Int, val print: String) {
        val long get() = seconds >= LONG_ENOUGH
    }

    private val rifle = FoeKind.BANDOOKCHI
    private val radio = FoeKind.RADIOWALA
    private val men = listOf(rifle, rifle, rifle, radio, radio, rifle)
    private val lineUps = mapOf(
        "one squad of six, waves of four" to camp(men, Reinforcements(List(3) { listOf(rifle, rifle, rifle, radio) }, cap = 3)),
        "two squads of three, waves of two" to camp(men, Reinforcements(List(3) { listOf(rifle, radio) }, cap = 3), squads = listOf(listOf(1, 2, 4), listOf(3, 5, 6))),
    )

    /** Behind the sandbags two metres in front of him. */
    private val bags = Vec2(100.0, 119.9)
    private fun strong(seed: Long) = StrongPlayer(Style(bags, bold = 12, fears = false), seed)

    private enum class Who(val text: String) { HEALS("v14 with two bandages"), PLAIN("v14 without") }

    private fun play(scenario: Scenario, seed: Long, who: Who): Fight {
        val world = scenario.world(seed)
        if (who == Who.HEALS) world.withBandages()
        val pilot: Pilot = strong(seed).let { if (who == Who.HEALS) Healer(it) else it }
        var (begunHealing, healed, broken) = List(3) { 0 }
        var low = false
        val authored = world.foes.map { it.id }.toSet()
        // The watch fails when a call goes unanswered or help comes that nobody called.
        val rules = HeatByHand("Seed $seed").beside(Rules.BASE.withDirector())
        var (begun, ended) = List(2) { -1L }
        var (called, first, paused, met, good) = List(5) { false }
        var card = false
        var (arrivals, peaks, calm) = List(3) { 0 }
        var second = 0.0
        var before = 0.0
        while (world.tick < 180L * TICKS_PER_SECOND && world.status == Status.PLAYING) {
            rules.step(world, pilot(world))
            val fighters = world.foes.filter { it.hp > 0.0 && it.hostile && Minds.of(world)[it].let { mind -> !mind.out && mind.state is State.Combat } }
            val hurt = world.events.any { it is Event.Hit && it.target == world.soldier.id }
            if (fighters.isNotEmpty() && begun < 0) begun = world.tick
            if (begun >= 0 && (fighters.isNotEmpty() || hurt)) ended = world.tick
            if (world.events.any { it is HelpCall && it.stage == CallStage.SENT }) called = true
            arrivals += world.events.count { it is Arrived }
            if (world.status == Status.PLAYING && world.soldier.hp < 60.0) low = true
            begunHealing += world.events.count { it is Event.HealStarted }
            for (event in world.events) if (event is Event.HealEnded) if (event.done) healed++ else broken++
            val heat = Director.of(world).intensity
            val help = fighters.any { it.id !in authored }
            if (help) met = true
            if (heat > Heat.HOT_FROM && before <= Heat.HOT_FROM) {
                peaks++
                if (paused && help) good = true
                first = true
            }
            if (first && heat < Heat.CALM_UP_TO) card = true
            calm = if (heat < Heat.CALM_UP_TO) calm + 1 else 0
            if (first && calm >= PAUSE_TICKS) paused = true
            if (help) second = maxOf(second, heat)
            before = heat
        }
        return Fight(world.status == Status.PLAYING, called, arrivals, if (begun < 0) 0.0 else (ended - begun) / TICKS_PER_SECOND.toDouble(), peaks, first, paused, met, second, good, card, low, begunHealing, healed, broken, world.fingerprint())
    }

    private fun show(name: String, fights: List<Fight>) {
        val (long, short) = fights.partition { it.long }
        fun line(of: List<Fight>) = "he lived ${of.count { it.lived }}, a call went out ${of.count { it.called }}, help came ${of.count { it.arrivals > 0 }}, help fought him ${of.count { it.met }}, " +
            "a first peak ${of.count { it.first }}, a pause after it ${of.count { it.paused }}, a second peak with help ${of.count { it.good }}"
        println("## $name, ${fights.size} seeds")
        println("too short, left out: ${short.size}, ${line(short)}, longest ${short.maxOfOrNull { it.seconds }} s")
        println("long enough: ${long.size}, ${line(long)}")
        val met = long.filter { it.met }.map { it.second }.sorted()
        if (met.isNotEmpty()) println("highest heat while help fought him: a quarter under %.0f, half under %.0f, a quarter over %.0f".format(met[met.size / 4], met[met.size / 2], met[met.size * 3 / 4]))
        val helped = fights.filter { it.arrivals > 0 }
        println("by the bare words of the card, over 60 and later under 25: ${helped.count { it.card }} of the ${helped.size} where help came. He lived in ${long.count { it.good && it.lived }} of the good ones")
        println("he fell below 60 health and lived on in ${fights.count { it.low }} fights, healing begun ${fights.sumOf { it.begunHealing }} times in ${fights.count { it.begunHealing > 0 }} fights, done ${fights.sumOf { it.healed }}, broken off ${fights.sumOf { it.broken }}. He lived in ${fights.count { it.lived }} of ${fights.size} fights")
        println("SHARE $name: good ${long.count { it.good }} of ${long.size} long fights, ${if (2 * long.count { it.good } > long.size) "most" else "NOT most"}")
    }

    private val measured by lazy {
        val (big, small) = lineUps.keys.toList()
        // Without bandages on one line-up only, to stay within a minute.
        listOf(big to Who.HEALS, small to Who.HEALS, big to Who.PLAIN).associateWith { (men, who) -> eachSeed(1L..SEEDS) { play(lineUps.getValue(men), it, who) } }
    }

    /** This says only that the count is sound. Whether most fights are good is the next test. */
    @Test
    fun `Run · help by radio is counted over a hundred seeds`() {
        for ((key, fights) in measured) show("${key.first}, ${key.second.text}", fights)
        for ((key, fights) in measured) assertTrue(fights.sumOf { it.arrivals } > 0, "Nobody ever came: $key")
        val (men, scenario) = lineUps.entries.first()
        assertEquals(measured.getValue(men to Who.HEALS)[0].print, play(scenario, 1, Who.HEALS).print, "A seed repeats exactly")
        assertTrue(measured.filterKeys { it.second == Who.HEALS }.values.all { fights -> fights.any { it.healed > 0 } }, "Nobody ever healed")
        println("arena radio: OK checked ${measured.values.sumOf { it.size }}")
    }

    @Ignore("Most long fights have no second peak made by help: 2 of 24 and 1 of 30 before decisions 80 and 82. Measure again when both are in")
    @Test
    fun `Run · most long fights breathe with help by radio`() {
        for (men in lineUps.keys) {
            val long = measured.getValue(men to Who.HEALS).filter { it.long }
            assertTrue(2 * long.count { it.good } > long.size, "$men: ${long.count { it.good }} of ${long.size} long fights")
        }
    }

    private companion object {
        const val SEEDS = 100L
        const val LONG_ENOUGH = 51.0
        const val PAUSE_TICKS = 5 * TICKS_PER_SECOND
    }
}
