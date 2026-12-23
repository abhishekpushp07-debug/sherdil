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
import app.sherdil.rules.Surface
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.between
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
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
        val crowded: Int, val stuck: Int, val passedOver: Int, val soldierLooksOut: Int, val manLooksOut: Int,
    )

    @Test
    fun `Run · two hundred seeds and every arrival is fair`() {
        val counts = eachSeed(1L..200L, ::play)
        val men = counts.sumOf { it.men }
        val bad = counts.sumOf { it.tooNear + it.inSight + it.offEntry + it.uncalled + it.offTime + it.crowded + it.stuck + it.passedOver }
        val alone = counts.count { it.squads != 1 }
        println("seeds=${counts.size} calls=${counts.sumOf { it.calls }} squads=${counts.sumOf { it.squads }} men=$men seeds without exactly one squad=$alone")
        println("under 25 m=${counts.sumOf { it.tooNear }} in sight within 150 m=${counts.sumOf { it.inSight }} not on an entry=${counts.sumOf { it.offEntry }} " +
            "not called=${counts.sumOf { it.uncalled }} off time=${counts.sumOf { it.offTime }}")
        println("under 0.7 m apart=${counts.sumOf { it.crowded }} in cover or cut off from the entry=${counts.sumOf { it.stuck }} a nearer fair entry left out=${counts.sumOf { it.passedOver }}")
        println("a nearer entry was open one way only: the soldier looks out=${counts.sumOf { it.soldierLooksOut }}, a man there looks out=${counts.sumOf { it.manLooksOut }}")
        println("a nearer entry was in sight or too near=${counts.sumOf { it.refused }}, hidden but too near=${counts.sumOf { it.tooClose }} entries used=${counts.map { it.door }.toSet().size} " +
            "men through an entry on the border=${counts.filter { it.door in 1..2 }.sumOf { it.men }} came at the promised second=${counts.count { it.waited == 0L }} longest wait after it=${counts.maxOf { it.waited } / TICKS_PER_SECOND.toDouble()} s")
        // Nobody came, nobody used the border, no entry in sight, open one way or hidden close by ever had to be refused, or no hot fight
        // kept help waiting: then this shows nothing.
        val sound = bad == 0 && alone == 0 && men >= 400 && counts.any { it.door in 1..2 } && counts.sumOf { it.tooClose } >= 10 && counts.sumOf { it.refused } >= 50 &&
            counts.sumOf { it.soldierLooksOut } >= 10 && counts.sumOf { it.manLooksOut } >= 10 && counts.count { it.waited > 0 } >= 20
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
        var crowded = 0
        var stuck = 0
        var passedOver = 0
        var soldierLooksOut = 0
        var manLooksOut = 0
        var last = LAST_TICK
        var input = Input(holdFire = true)
        while (world.tick < last) {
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
                // The same call must bring nobody else.
                if (squads == 1) last = tick + AFTER_TICKS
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
                    if (metres <= 150.0 && clearLine(world, scenario.zones, soldier, man.pos, EYES)) inSight++
                    crowded += fresh.count { it !== man && distance(it.pos, man.pos) < 0.7 }
                    if (gap(world, man.pos) < 0.349 || !clearLine(world, emptyList(), arrival.at, man.pos, 0.0)) stuck++
                    // A whole man is on the map.
                    val room = minOf(minOf(man.pos.x, world.size.w - man.pos.x), minOf(man.pos.y, world.size.h - man.pos.y))
                    if (distance(man.pos, arrival.at) > 4.01 || room < 0.349) offEntry++
                }
                val caller = call?.at ?: soldier
                if (entries[0] == close && distance(soldier, close) < 25.0 && !clearLine(world, scenario.zones, soldier, close, EYES) && distance(close, caller) < distance(arrival.at, caller)) tooClose++
                val nearer = entries.map { inside(world, it) }.filter { distance(it, caller) < distance(arrival.at, caller) - 0.5 }
                val seen = nearer.filter { distance(it, soldier) in 25.0..150.0 && clearLine(world, scenario.zones, soldier, it, EYES) }
                refused += seen.size + nearer.count { distance(it, soldier) < 25.0 }
                soldierLooksOut += seen.count { !lineOfSight(world, it, EYES, soldier, EYES) }
                manLooksOut += seen.count { !lineOfSight(world, soldier, EYES, it, EYES) }
                val others = world.foes.filter { it !in fresh && it.hp > 0.0 }.map { it.pos }
                passedOver += nearer.count { room(world, scenario.zones, it, others) >= fresh.size }
            }
        }
        return Count(calls, squads, men, tooNear, inSight, offEntry, uncalled, offTime, refused, tooClose, door, waited, world.fingerprint(), crowded, stuck, passedOver, soldierLooksOut, manLooksOut)
    }

    private fun inside(world: World, at: Vec2) = Vec2(at.x.coerceIn(0.35, world.size.w - 0.35), at.y.coerceIn(0.35, world.size.h - 0.35))

    private fun gap(world: World, at: Vec2) = world.cover.minOf { piece ->
        (piece.shape as Shape.Box).run { distance(at, Vec2(at.x.coerceIn(x, x + w), at.y.coerceIn(y, y + h))) }
    }

    /**
     * How many men have a fair place at this entry: on it, and in eight directions 2 m and 4 m from it. No place counts when the
     * entry itself is not fair. This and the line below are worked out apart from the game's own entry rule and its own sight.
     */
    private fun room(world: World, zones: List<Zone>, entry: Vec2, others: List<Vec2>): Int {
        val soldier = world.soldier.pos
        fun fair(at: Vec2) = distance(at, soldier) > 25.001 && gap(world, at) > 0.0 &&
            (distance(at, soldier) > 150.001 || !clearLine(world, zones, soldier, at, EYES))
        if (!fair(entry)) return 0
        val ring = (0 until 8).map { it * PI / 4 }.flatMap { turn -> listOf(2.0, 4.0).map { entry + Vec2(sin(turn), cos(turn)) * it } }
        return (ring + entry).count { at ->
            fair(at) && gap(world, at) > 0.351 && distance(at, inside(world, at)) < 1e-9 && others.none { distance(it, at) < 0.701 } &&
                clearLine(world, zones, entry, at, 0.0)
        }
    }

    /**
     * Whether nothing touches one straight line between two men at this height above their feet. Low cover close before a man hides him
     * in the game from somebody he can still see himself. This knows no such difference, so it is open when either of them can look out.
     */
    private fun clearLine(world: World, zones: List<Zone>, a: Vec2, b: Vec2, height: Double): Boolean {
        val boxes = world.cover.map { it.shape as Shape.Box to it.kind.height.metres }
        val ground = zones.map { it.shape as Shape.Box to it.ground }
        fun floor(at: Vec2) = ground.firstOrNull { (box) -> at in box }?.second ?: 0.0
        val low = floor(a) + height
        val rise = floor(b) + height - low
        // Between two edges the ground and the cover stay the same.
        val cuts = (boxes + ground).flatMap { (box) ->
            listOf((box.x - a.x) / (b.x - a.x), (box.x + box.w - a.x) / (b.x - a.x), (box.y - a.y) / (b.y - a.y), (box.y + box.h - a.y) / (b.y - a.y))
        }.filter { it > 0.0 && it < 1.0 }.sorted()
        return (listOf(0.0) + cuts + 1.0).zipWithNext().none { (from, to) ->
            val at = between(a, b, (from + to) / 2)
            val bottom = floor(at)
            val line = low + minOf(rise * from, rise * to)
            line < bottom - 1e-9 || boxes.any { (box, top) -> at in box && line <= bottom + top }
        }
    }

    /**
     * The soldier stands in a small fence on open ground with three men before him. Walls stand anywhere behind them. The first entry is
     * the close one, the next two lie on the border itself, and the last one is always far enough away. In one seed of six he stands
     * in a pit, so close to a low fence on its bank that he looks out over it unseen. In another one, four entries lie like that behind low
     * cover. There the first entry is far away too, or it would nearly always be the one they use.
     */
    private fun map(seed: Long): Pair<Scenario, List<Vec2>> {
        val rng = Rng(seed)
        fun fence(x: Double, y: Double, w: Double, h: Double) = ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(x, y, w, h))
        val pit = seed % 6 == 2L
        val hollows = seed % 6 == 4L
        val fences = if (pit) listOf(fence(98.5, 193.5, 3.0, 0.5), fence(98.5, 196.5, 3.0, 0.5), fence(98.5, 193.5, 0.5, 3.5), fence(101.0, 193.5, 0.5, 3.5))
        else listOf(fence(95.0, 190.0, 10.0, 0.5), fence(95.0, 200.0, 10.0, 0.5), fence(95.0, 190.0, 0.5, 10.5), fence(105.0, 190.0, 0.5, 10.5))
        val screen = ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(83.0, 194.0, 1.0, 24.0))
        val walls = List(24) {
            val wide = rng.next() < 0.5
            val left = rng.next() < 0.5
            val kind = rng.pick(listOf(CoverKind.BRICK_WALL, CoverKind.HUT_WALL, CoverKind.STONE_WALL_HIGH, CoverKind.CRATE))
            val x = if (left) rng.between(10.0, 65.0) else rng.between(125.0, 175.0)
            ScenarioCover(kind, Shape.Box(x, rng.between(60.0, 230.0), if (wide) 14.0 else 1.0, if (wide) 1.0 else 14.0))
        }
        val spots = mutableListOf(if (pit || hollows) Vec2(100.0, 20.0) else close)
        for (index in 0 until 6) {
            val side = when (index) { 0 -> 0.0; 1 -> 200.0; else -> null }
            spots += generateSequence { Vec2(side ?: rng.between(8.0, 192.0), rng.between(60.0, 240.0)) }
                .first { at -> distance(at, Vec2(100.0, 195.0)) > 12.0 && (!hollows || spots.all { distance(it, at) > 16.0 }) && (walls + screen).none { (it.shape as Shape.Box).run { at.x in x - 1..x + w + 1 && at.y in y - 1..y + h + 1 } } }
        }
        spots += Vec2(100.0, 5.0)
        // On the side of the soldier a hollow ends in a bank with low cover on it, 1 m from the entry.
        val lips = if (hollows) spots.subList(3, 7).map { if (it.x < 100.0) fence(it.x + 1.0, it.y - 5.0, 0.3, 10.0) else fence(it.x - 1.3, it.y - 5.0, 0.3, 10.0) } else emptyList()
        // A standing man's eyes are two millimetres lower than the top of the cover on such a bank.
        val banks = (if (pit) listOf(fences[0], fences[2], fences[3]) else lips).map { Zone(it.shape, Surface.GROUND, ground = BANK) }
        val low = if (pit) listOf(Shape.Box(88.0, 185.0, 24.0, 25.0)) else if (hollows) spots.subList(3, 7).map { Shape.Box(it.x - 5.0, it.y - 5.0, 10.0, 10.0) } else emptyList()
        val zones = if (low.isEmpty()) emptyList() else banks + low.map { Zone(it, Surface.GROUND, ground = 0.0) } + Zone(Shape.Box(0.0, 0.0, 200.0, 250.0), Surface.GROUND, ground = 1.0)
        val men = listOf(FoeKind.RADIOWALA, FoeKind.BANDOOKCHI, FoeKind.SARDAR)
            .mapIndexed { index, kind -> ScenarioFoe(index + 1L, kind, Vec2(92.0 + 8 * index, 222.0 + rng.between(-3.0, 3.0))) }
        val help = Reinforcements(listOf(List(1 + rng.below(5)) { rng.pick(listOf(FoeKind.BANDOOKCHI, FoeKind.DHAAVA, FoeKind.SARDAR)) }), optional = rng.next() < 0.5)
        val plan = SquadPlan(listOf(PlannedSquad(1, listOf(1, 2, 3))), spots.mapIndexed { index, at -> EntryPoint(index + 1L, at, EntryKind.DOOR) }, help)
        return Scenario("arrivals", Size(200.0, 250.0), Vec2(100.0, 195.0), cover = fences + screen + walls + lips, zones = zones, foes = men, setups = listOf(plan)) to spots
    }

    private companion object {
        /** A sighting, a call, the longest promise, the longest wait and some seconds to spare. */
        const val LAST_TICK = 3_600L

        /** Play goes on for five seconds after the squad came. */
        const val AFTER_TICKS = 150L
        const val EYES = 1.6
        const val BANK = 0.602
    }
}
