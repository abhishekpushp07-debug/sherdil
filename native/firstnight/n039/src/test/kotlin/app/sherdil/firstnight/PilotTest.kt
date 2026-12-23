package app.sherdil.firstnight

import app.sherdil.firstnight.loss.lossReport
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.plus
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val LIMIT_MINUTES = 15

/** One knob of docs/v2/mission-01.md. Everything else stays as authored. */
private class Knob(val name: String, val turn: (Mission) -> Mission)

private fun Mission.defend(change: (Step.Defend) -> Step.Defend) = copy(steps = steps.map { if (it is Step.Defend) change(it) else it })

/** One more man of this kind behind the last of a group, with an id nobody has. */
private fun Mission.more(kind: FoeKind, id: Long, group: Int) = defend { defend ->
    defend.copy(probes = defend.probes.mapIndexed { index, probe ->
        if (index != group) probe else probe.copy(men = probe.men + ScenarioFoe(id, kind, probe.men.last().pos + if (group == 0) Vec2(2.0, 0.0) else Vec2(0.0, 2.0)))
    })
}

private fun Mission.fewer(kind: FoeKind, group: Int) = defend { defend ->
    defend.copy(probes = defend.probes.mapIndexed { index, probe -> if (index != group) probe else probe.copy(men = probe.men - probe.men.last { it.kind == kind }) })
}

/** What lies in the armoury is on the way of the first step, so it is not side loot. */
private val ARMOURY_LOOT = 301L..309L

private fun Mission.sideRounds(share: Double) = copy(scenario = scenario.copy(items = scenario.items.map {
    if (it.itemId.startsWith("ammo_") && it.id !in ARMOURY_LOOT) it.copy(count = (it.count * share).roundToInt()) else it
}))

private val AS_BUILT = Knob("as built") { it }
private val KNOBS = listOf(
    AS_BUILT,
    Knob("bandookchi 10") { it.more(FoeKind.BANDOOKCHI, 116, 0).more(FoeKind.BANDOOKCHI, 117, 1) },
    Knob("bandookchi 6") { it.fewer(FoeKind.BANDOOKCHI, 0).fewer(FoeKind.BANDOOKCHI, 1) },
    Knob("pehredar 5") { it.more(FoeKind.PEHREDAR, 118, 1) },
    Knob("dhaava 4") { it.more(FoeKind.DHAAVA, 119, 2) },
    Knob("hold 252 s") { night -> night.defend { it.copy(seconds = 252) } },
    Knob("hold 168 s") { night -> night.defend { it.copy(seconds = 168) } },
    Knob("pehredar 3") { it.fewer(FoeKind.PEHREDAR, 1) },
    Knob("dhaava 2") { it.fewer(FoeKind.DHAAVA, 2) },
    Knob("side rounds x0.7") { it.sideRounds(0.7) },
    Knob("side rounds x1.3") { it.sideRounds(1.3) },
)

/**
 * Pilots play the whole night with nothing but controls. The men are the game's own except for one stand-in, see March.kt.
 * The table goes to build/pilots.txt. PILOT_KNOBS=1 adds every knob, one at a time, and takes about half a minute.
 * PILOT_FRESH=1 plays seeds 11 to 30 instead, which nothing was chosen by, and only prints.
 */
class PilotTest {
    /** Only the facts, because a night with its checkpoint is large. */
    private class Run(val won: Boolean, val minutes: Double, val armoury: Double?, val hurt: Int, val kills: Int, val end: String, val steps: List<String>, val retries: Int)

    private fun play(plan: Plan, seed: Long, mission: Mission = chowki7()): Run {
        val attempt = Attempt(mission, Rules.BASE.withMarch(), seed)
        val me = Player(attempt)
        val controls = iterator { plan(me) }
        var armoury: Double? = null
        var kills = 0
        val steps = mutableListOf<String>()
        while (me.playing && attempt.world.tick < ticks(60 * LIMIT_MINUTES)) {
            attempt.step(if (controls.hasNext()) controls.next() else Input())
            attempt.world.events.filterIsInstance<NightEvent.StepDone>().mapTo(steps) { it.step }
            kills += attempt.world.events.count { it is Event.Kill && it.who == attempt.world.soldier.id }
            if (armoury == null && steps.isNotEmpty()) armoury = me.seconds
        }
        val report = attempt.world.lossReport(0.0)
        return Run(
            attempt.world.status == Status.WON, attempt.world.tick / 1800.0, armoury, (100 - me.lowest).toInt(), kills,
            report?.reason?.name ?: report?.word?.name ?: "NEVER_ENDED", steps, attempt.run,
        )
    }

    private fun line(name: String, runs: List<Run>) = "%-24s won %2d of %d, %.1f to %.1f min, armoury after %d s, most health lost %s, kills %s, losses %s\n".format(
        name, runs.count { it.won }, runs.size, runs.minOf { it.minutes }, runs.maxOf { it.minutes }, runs.first().armoury?.toInt(),
        runs.map { it.hurt }.sorted(), runs.map { it.kills }.sorted(), runs.filter { !it.won }.groupingBy { it.end }.eachCount(),
    )

    @Test
    fun `Chowki7 · bot completes all five steps`() {
        val run = play(shelf, seed = 1)
        assertEquals(chowki7().steps.map { it.id }, run.steps)
        assertTrue(run.won)
        assertEquals(0, run.retries, "It never needed a retry")
    }

    /**
     * This does not meet N039.12. The nights are shorter than 6 minutes, and standing in the open wins more than half of
     * them. The evidence file has the numbers and what would change them.
     */
    @Test
    fun `Chowki7 · two careful ways win, and five careless ones never do`() {
        val pool = Executors.newFixedThreadPool(3)
        val plans = mapOf(
            "shelf" to shelf, "tank" to tank, "shelf, rounds left behind" to shelfWithoutRounds,
            "in the open" to inTheOpen, "ignores the hut" to ignoresTheHut, "no devices" to noDevices, "charges" to charges,
            "sits in the signal room" to signalRoom, "shoots from its doorway" to doorway,
        )
        val knobs = if (System.getenv("PILOT_KNOBS") == null) listOf(AS_BUILT) else KNOBS
        val seeds = if (System.getenv("PILOT_FRESH") == null) 1L..10L else 11L..30L
        val nights = knobs.map { knob ->
            val mission = knob.turn(chowki7())
            plans.mapValues { (_, plan) -> seeds.map { seed -> pool.submit(Callable { play(plan, seed, mission) }) } }
        }.map { table -> table.mapValues { (_, runs) -> runs.map { it.get() } } }
        pool.shutdown()
        File("build/pilots.txt").writeText((knobs zip nights).joinToString("\n") { (knob, table) ->
            "${knob.name}\n" + table.entries.joinToString("") { (name, runs) -> line(name, runs) }
        })

        if (seeds.first != 1L) return
        val built = nights.first()
        fun wins(name: String) = built.getValue(name).count { it.won }
        for (name in listOf("shelf", "tank")) assertTrue(wins(name) >= 8, "$name wins only ${wins(name)} of 10")
        for (name in listOf("ignores the hut", "no devices", "charges", "sits in the signal room", "shoots from its doorway")) assertEquals(0, wins(name), name)
    }
}
