package app.sherdil.firstnight

import app.sherdil.firstnight.loss.lossReport
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Options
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
 * Pilots play the whole night with nothing but controls, against the rules of the real night.
 * The table goes to build/pilots.txt. PILOT_KNOBS=1 adds every knob, one at a time, and takes about two minutes.
 * PILOT_SEEDS=31-60 plays these seeds and PILOT_LEVEL=RANGROOT plays on that level, by itself with seeds 1 to 30. Both only print.
 * PILOT_PLANS="shelf,tank" plays only these.
 */
class PilotTest {
    /** Only the facts, because a night with its checkpoint is large. */
    private class Run(
        val won: Boolean, val minutes: Double, val armoury: Double?, val hurt: Int, val kills: Int, val end: String, val steps: List<String>, val retries: Int,
        /** By the guards, the south, the south-east and the west group. */
        val shots: List<Int>, val devices: Int, val left: Int, val empty: Int?, val picked: Set<String>, val ducked: Boolean,
    )

    private val level = System.getenv("PILOT_LEVEL")?.let(Difficulty::valueOf)

    private fun play(plan: Plan, seed: Long, mission: Mission = chowki7(), difficulty: Difficulty = level ?: Difficulty.JAWAN): Run {
        val attempt = Attempt(mission, NIGHT_RULES, seed, Options(difficulty))
        val groups = Night.of(attempt.world).mission.let { night -> listOf(night.scenario.foes) + (night.steps[2] as Step.Defend).probes.map { it.men } }
        val me = Player(attempt)
        val controls = iterator {
            repeat(me.hesitates) { yield(Input(holdFire = true)) }
            plan(me)
        }
        var armoury: Double? = null
        var kills = 0
        val shots = MutableList(4) { 0 }
        var empty: Int? = null
        var devices = 0
        var ducked = false
        val picked = mutableSetOf<String>()
        val steps = mutableListOf<String>()
        while (me.playing && attempt.world.tick < ticks(60 * LIMIT_MINUTES)) {
            attempt.step(if (controls.hasNext()) controls.next() else Input())
            for (event in attempt.world.events) when (event) {
                is NightEvent.StepDone -> steps += event.step
                is NightEvent.DeviceFired -> devices++
                is Event.Kill -> if (event.who == attempt.world.soldier.id) kills++
                is Event.Shot -> if (event.who != attempt.world.soldier.id) {
                    shots[groups.indexOfFirst { men -> men.any { it.id == event.who } }]++
                }
                is Event.Picked -> picked += event.itemId
                is Event.Ducked -> ducked = true
                else -> Unit
            }
            if (empty == null && me.rounds == 0 && me.spare == 0) empty = me.seconds.toInt()
            if (armoury == null && steps.isNotEmpty()) armoury = me.seconds
        }
        val report = attempt.world.lossReport(0.0)
        return Run(
            attempt.world.status == Status.WON, attempt.world.tick / 1800.0, armoury, (100 - me.lowest).toInt(), kills,
            report?.reason?.name ?: report?.word?.name ?: "NEVER_ENDED", steps, attempt.run, shots, devices, me.left, empty, picked, ducked,
        )
    }

    private fun line(name: String, runs: List<Run>) = "%-24s won %2d of %d, %.1f to %.1f min, armoury after %d s, most health lost %s, kills %s, enemy shots %s, by the guards, south, south-east and west %s, devices fired %s, rounds left %s, rifle empty after %s s, losses %s\n".format(
        name, runs.count { it.won }, runs.size, runs.minOf { it.minutes }, runs.maxOf { it.minutes }, runs.first().armoury?.toInt(),
        runs.map { it.hurt }.sorted(), runs.map { it.kills }.sorted(), runs.map { it.shots.sum() }.sorted(), (0..3).map { group -> runs.sumOf { it.shots[group] } }, runs.map { it.devices }.sorted(),
        runs.map { it.left }.sorted(), runs.mapNotNull { it.empty }.sorted(), runs.filter { !it.won }.groupingBy { it.end }.eachCount(),
    )

    @Test
    fun `Chowki7 · bot completes all five steps`() {
        val run = play(shelf, seed = 1)
        assertEquals(chowki7().steps.map { it.id }, run.steps)
        assertTrue(run.won)
        assertEquals(0, run.retries, "It never needed a retry")
        assertTrue(run.picked.containsAll(setOf("vest1", "helmet1", "ammo_5.56_ball")), "It took ${run.picked}")
        assertTrue(run.ducked)
    }

    @Test
    fun `Chowki7 · however careless he is, on every level the night ends, won or lost`() {
        val careless = mapOf(
            "in the open" to inTheOpen, "ignores the hut" to ignoresTheHut, "no devices" to noDevices, "charges" to charges, "sits in the signal room" to signalRoom,
            "stands in its doorway" to doorway, "never fills the second mark" to beginnerWhoNeverComesBack,
        )
        val pool = Executors.newFixedThreadPool(3)
        val nights = Difficulty.entries.flatMap { on ->
            careless.flatMap { (name, plan) -> (1L..2L).map { seed -> "$name on $on, seed $seed" to pool.submit(Callable { play(plan, seed, difficulty = on) }) } }
        }
        pool.shutdown()
        assertEquals(emptyList(), nights.filter { (_, run) -> run.get().end == "NEVER_ENDED" && !run.get().won }.map { (name) -> name }, "They still go on after $LIMIT_MINUTES minutes")
    }

    /**
     * This does not meet N039.12: the careful nights are shorter than 6 minutes. The evidence file has the numbers.
     */
    @Test
    fun `Chowki7 · two careful ways win, and four careless ones never do`() {
        val pool = Executors.newFixedThreadPool(3)
        val plans = mapOf(
            "shelf" to shelf, "tank" to tank, "shelf, rounds left behind" to shelfWithoutRounds,
            "in the open" to inTheOpen, "ignores the hut" to ignoresTheHut, "no devices" to noDevices, "charges" to charges,
            "sits in the signal room" to signalRoom, "stands in its doorway" to doorway,
            "knows the map" to knowsTheMap,
            "beginner by the marks" to beginnerByTheMarks, "beginner who forgets" to beginnerWhoForgets,
            "beginner who obeys" to beginnerWhoObeys,
        ).filterKeys { name -> System.getenv("PILOT_PLANS")?.split(",")?.contains(name) ?: true }
        val knobs = if (System.getenv("PILOT_KNOBS") == null) listOf(AS_BUILT) else KNOBS
        val wanted = System.getenv("PILOT_SEEDS") ?: if (level == null) "1-10" else "1-30"
        val seeds = wanted.split("-").let { (first, last) -> first.toLong()..last.toLong() }
        val nights = knobs.map { knob ->
            val mission = knob.turn(chowki7())
            plans.mapValues { (_, plan) -> seeds.map { seed -> pool.submit(Callable { play(plan, seed, mission) }) } }
        }.map { table -> table.mapValues { (_, runs) -> runs.map { it.get() } } }
        pool.shutdown()
        File("build/pilots.txt").writeText((knobs zip nights).joinToString("\n") { (knob, table) ->
            "${knob.name}\n" + table.entries.joinToString("") { (name, runs) -> line(name, runs) }
        })

        if (seeds != 1L..10L) return
        val built = nights.first()
        fun wins(name: String) = built.getValue(name).count { it.won }
        for (name in listOf("shelf", "tank")) assertTrue(wins(name) >= 8, "$name wins only ${wins(name)} of 10")
        // Each one loses for its own reason, so a pilot that is stuck does not count as a loss.
        val endings = mapOf(
            "ignores the hut" to setOf("HUT_BURNT", "OUT_SHOT"), "sits in the signal room" to setOf("HUT_BURNT"), "stands in its doorway" to setOf("HUT_BURNT"),
            "charges" to setOf("OPEN_GROUND", "OUT_SHOT", "RELOADING_IN_THE_OPEN"),
        )
        for ((name, expected) in endings) {
            assertEquals(0, wins(name), name)
            assertEquals(emptySet(), built.getValue(name).mapTo(mutableSetOf()) { it.end } - expected, name)
        }
        // Without a device he wins only when nobody is left to attack.
        assertEquals(emptyList(), built.filterValues { runs -> runs.any { !it.won && it.end == "NEVER_ENDED" } }.keys.toList(), "They still go on after $LIMIT_MINUTES minutes")
        // On the long way to the spots he may be shot, but it is the hut that he loses the night by.
        val burnt = built.getValue("ignores the hut").count { it.end == "HUT_BURNT" }
        assertTrue(burnt >= 8, "The hut burns only $burnt times when he ignores it")
    }
}
