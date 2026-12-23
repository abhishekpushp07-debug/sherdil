package app.sherdil.ai.n027

import app.sherdil.ai.squads.Arrived
import app.sherdil.ai.squads.CallStage
import app.sherdil.ai.squads.EntryKind
import app.sherdil.ai.squads.EntryPoint
import app.sherdil.ai.squads.HelpCall
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.Reinforcements
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Rng
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * N025.22. A real sighting, a real fight and a real call bring a squad through the director. It stands in this module
 * because N025 cannot see the director. Only the soldier's health is refilled, because a world stands still once he is dead.
 */
class ArrivalRun {
    /** Behind a wall of its own, near the callers, and often less than 25 m from the soldier. */
    private val close = Vec2(78.0, 212.0)

    private val rules = Rules.BASE.withDirector().with(Stage.INPUT) { it.soldier.hp = Player.HP }

    private class Count(
        val calls: Int, val squads: Int, val men: Int, val tooNear: Int, val inSight: Int, val offEntry: Int, val uncalled: Int, val offTime: Int,
        val refused: Int, val tooClose: Int, val door: Int, val waited: Long, val print: String,
    )

    @Test
    fun `Run · two hundred seeds and every arrival is fair`() {
        val counts = eachSeed(1L..200L, ::play)
        val men = counts.sumOf { it.men }
        val bad = counts.sumOf { it.tooNear + it.inSight + it.offEntry + it.uncalled + it.offTime }
        val alone = counts.count { it.squads != 1 }
        println("seeds=${counts.size} calls=${counts.sumOf { it.calls }} squads=${counts.sumOf { it.squads }} men=$men seeds without help=$alone")
        println("under 25 m=${counts.sumOf { it.tooNear }} in sight within 150 m=${counts.sumOf { it.inSight }} not on an entry=${counts.sumOf { it.offEntry }} " +
            "not called=${counts.sumOf { it.uncalled }} off time=${counts.sumOf { it.offTime }}")
        println("a nearer entry was in sight or too near=${counts.sumOf { it.refused }}, hidden but too near=${counts.sumOf { it.tooClose }} entries used=${counts.map { it.door }.toSet().size} " +
            "men through an entry on the border=${counts.filter { it.door in 1..2 }.sumOf { it.men }} came at the promised second=${counts.count { it.waited == 0L }} longest wait after it=${counts.maxOf { it.waited } / TICKS_PER_SECOND.toDouble()} s")
        // Nobody came, nobody used the border, or no entry in sight or hidden close by ever had to be refused: then this shows nothing.
        val sound = bad == 0 && alone == 0 && men >= 400 && counts.any { it.door in 1..2 } && counts.sumOf { it.tooClose } >= 20 && counts.sumOf { it.refused } >= 50
        println("arena arrivals: ${if (sound) "OK" else "FAIL"} checked $men")
        assertTrue(sound)
        assertEquals(counts[0].print, play(1).print, "A seed repeats exactly")
    }

    private fun play(seed: Long): Count {
        val (scenario, entries) = map(seed)
        val world = scenario.world(seed)
        val rng = Rng(seed + 10_000)
        val kinds = (scenario.setups.single() as SquadPlan).reinforcements!!
        var sent: Pair<Long, HelpCall>? = null
        var calls = 0
        var squads = 0
        var men = 0
        var tooNear = 0
        var inSight = 0
        var offEntry = 0
        var uncalled = 0
        var offTime = 0
        var refused = 0
        var tooClose = 0
        var door = -1
        var waited = 0L
        var input = Input(holdFire = true)
        while (world.tick < LAST_TICK && squads == 0) {
            val tick = world.tick
            // He holds his fire until the call is out, so that there is one. Then he fights and moves about in his fence.
            if (tick % TICKS_PER_SECOND == 0L) input = Input(rng.between(-1.0, 1.0), rng.between(-1.0, 1.0), holdFire = sent == null || rng.below(2) == 0)
            val before = world.foes.mapTo(hashSetOf()) { it.id }
            rules.step(world, input)
            check(world.tick == tick + 1) { "Seed $seed stands still at tick $tick" }
            for (call in world.events.filterIsInstance<HelpCall>()) if (call.stage == CallStage.SENT) {
                calls++
                sent = tick to call
            }
            val soldier = world.soldier.pos
            val fresh = world.foes.filter { it.id !in before }
            val arrivals = world.events.filterIsInstance<Arrived>()
            // Whoever is new belongs to a squad that arrived, and that squad was called.
            if (arrivals.isEmpty()) uncalled += fresh.size
            for (arrival in arrivals) {
                squads++
                men += fresh.size
                val (at, call) = sent ?: (0L to null)
                if (call == null || arrival.call != call.contact || fresh.map { it.kind } != kinds.squads[0]) uncalled++
                // The seconds the player was told, and at most the longest wait of a hot fight on top. The story's own help comes at once.
                waited = tick - at - (call?.eta ?: 0) * TICKS_PER_SECOND
                if (call?.eta !in 40..60 || waited !in 0L..(if (kinds.optional) 30L * TICKS_PER_SECOND else 0L)) offTime++
                door = entries.indexOfFirst { distance(it, arrival.at) <= 0.5 }
                if (door < 0) offEntry++
                for (man in fresh) {
                    val metres = distance(soldier, man.pos)
                    if (metres < 25.0) tooNear++
                    if (metres <= 150.0 && plainSight(world, soldier, man.pos)) inSight++
                    // A whole man is on the map.
                    val room = minOf(minOf(man.pos.x, world.size.w - man.pos.x), minOf(man.pos.y, world.size.h - man.pos.y))
                    if (distance(man.pos, arrival.at) > 4.01 || room < 0.349) offEntry++
                }
                val caller = call?.at ?: soldier
                if (distance(soldier, close) < 25.0 && !plainSight(world, soldier, close) && distance(close, caller) < distance(arrival.at, caller)) tooClose++
                refused += entries.count { distance(it, caller) < distance(arrival.at, caller) && distance(it, soldier) <= 150.0 && (distance(it, soldier) < 25.0 || plainSight(world, soldier, it)) }
            }
        }
        return Count(calls, squads, men, tooNear, inSight, offEntry, uncalled, offTime, refused, tooClose, door, waited, world.fingerprint())
    }

    /** The soldier stands in a small fence on open ground with three men before him. Walls stand anywhere behind them. The first entry is the close one, the next two lie on the border itself, and the last one is always far enough away. */
    private fun map(seed: Long): Pair<Scenario, List<Vec2>> {
        val rng = Rng(seed)
        fun fence(x: Double, y: Double, w: Double, h: Double) = ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(x, y, w, h))
        val fences = listOf(fence(95.0, 190.0, 10.0, 0.5), fence(95.0, 200.0, 10.0, 0.5), fence(95.0, 190.0, 0.5, 10.5), fence(105.0, 190.0, 0.5, 10.5))
        val screen = ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(83.0, 194.0, 1.0, 24.0))
        val walls = List(24) {
            val wide = rng.next() < 0.5
            val left = rng.next() < 0.5
            val kind = rng.pick(listOf(CoverKind.BRICK_WALL, CoverKind.HUT_WALL, CoverKind.STONE_WALL_HIGH, CoverKind.CRATE))
            val x = if (left) rng.between(10.0, 65.0) else rng.between(125.0, 175.0)
            ScenarioCover(kind, Shape.Box(x, rng.between(60.0, 230.0), if (wide) 14.0 else 1.0, if (wide) 1.0 else 14.0))
        }
        val spots = listOf(close) + List(6) {
            val side = when (it) { 0 -> 0.0; 1 -> 200.0; else -> null }
            generateSequence { Vec2(side ?: rng.between(8.0, 192.0), rng.between(60.0, 240.0)) }
                .first { at -> distance(at, Vec2(100.0, 195.0)) > 12.0 && (walls + screen).none { (it.shape as Shape.Box).run { at.x in x - 1..x + w + 1 && at.y in y - 1..y + h + 1 } } }
        } + Vec2(100.0, 5.0)
        val men = listOf(FoeKind.RADIOWALA, FoeKind.BANDOOKCHI, FoeKind.SARDAR)
            .mapIndexed { index, kind -> ScenarioFoe(index + 1L, kind, Vec2(92.0 + 8 * index, 222.0 + rng.between(-3.0, 3.0))) }
        val help = Reinforcements(listOf(List(1 + rng.below(5)) { rng.pick(listOf(FoeKind.BANDOOKCHI, FoeKind.DHAAVA, FoeKind.SARDAR)) }), optional = rng.next() < 0.5)
        val plan = SquadPlan(listOf(PlannedSquad(1, listOf(1, 2, 3))), spots.mapIndexed { index, at -> EntryPoint(index + 1L, at, EntryKind.DOOR) }, help)
        return Scenario("arrivals", Size(200.0, 250.0), Vec2(100.0, 195.0), cover = fences + screen + walls, foes = men, setups = listOf(plan)) to spots
    }

    private companion object {
        /** A sighting, a call, the longest promise, the longest wait and some seconds to spare. */
        const val LAST_TICK = 3_600L
    }
}
