package app.sherdil.ai.n027

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.pressure.Pressure
import app.sherdil.ai.pressure.careful
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.rules.Action
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.CoverMaterial
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Kit
import app.sherdil.rules.Options
import app.sherdil.rules.Pilot
import app.sherdil.rules.Player
import app.sherdil.rules.Routine
import app.sherdil.rules.Rng
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.hostile
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import app.sherdil.rules.visionRange
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertTrue

/** He looks north when the fight begins, towards the camp. */
private const val NORTH = 0.0

/** Cover protects this far to either side of its front. */
internal const val FRONT = PI / 3

/** The south side of the sandbags west of where he begins. */
private val GOOD_COVER = Vec2(51.5, 109.1)

internal fun off(front: Double, from: Vec2, to: Vec2) = if (from == to) 0.0 else abs(turn(front, headingOf(to - from)))

/** What every player here does with his gun: he changes an empty magazine, and draws the pistol when the rifle has nothing left. */
internal fun hands(world: World): Input {
    val soldier = world.soldier
    val gun = soldier.gun ?: return Input()
    val spent = gun.rounds == 0 && gun.weapon.calibre?.let { soldier.ammo[it] } == 0
    return Input(reload = gun.rounds == 0 && !spent, swap = if (spent) Slot.SIDE else null)
}

internal fun reloads(world: World) = world.soldier.gun?.rounds == 0 || world.soldier.action is Action.Reload

internal fun seen(world: World) = world.visible.mapNotNull(world::foe).filter { it.hostile }

/** One tick of running towards a place, round whatever the map shows in between. Null when he is there or no way leads there. */
internal fun towards(world: World, to: Vec2): Vec2? {
    val here = world.soldier.pos
    if (distance(here, to) <= 0.12) return null
    val grid = gridOf(world)
    val corner = if (grid.clear(here, to)) to else findPath(grid, here, to)?.points?.find { distance(here, it) > 0.2 } ?: return null
    // The last step is a slow one, so he does not run past the place.
    return (corner - here) * (minOf(1.0, distance(here, to) + 0.3) / distance(here, corner))
}

/** B. He stays where he begins, upright in the open, and fires. */
internal fun stander(): Pilot = ::hands

/**
 * C. He walks to the sandbags first, 8 m in the field, and never leaves them. He ducks while he reloads and for a second and a half
 * after each hit he takes, and is up otherwise.
 */
internal fun sitter(rest: Int = TICKS_PER_SECOND * 3 / 2, place: Vec2 = GOOD_COVER): Pilot {
    var arrived = false
    var down = 0L
    return { world ->
        val way = if (arrived) null else towards(world, place)
        if (way != null) hands(world).copy(mx = way.x, my = way.y)
        else {
            if (!arrived) down = world.tick + TICKS_PER_SECOND / 2
            arrived = true
            if (world.events.any { it is Event.Hit && it.target == world.soldier.id }) down = world.tick + rest
            hands(world).copy(aad = world.tick < down || reloads(world))
        }
    }
}

/**
 * A. He presses the cover button after every warning, each time after 0.35 to 0.7 s like a person, and stays down until a second after the shot
 * was due. Otherwise he fights from cover: he takes a new place when someone stands beside his front, goes looking when he
 * has seen nobody for ten seconds, and runs out of the circle of a grenade.
 */
internal class Ducker(
    /** Added after the first results: he takes a new place only when it has more of the men he sees in front of it. */
    private val weighs: Boolean = false,
    /** Added after the first results: he never leaves the first sandbags, so only the ducking differs from the sitter. */
    private val stays: Boolean = false,
    /** He heeds only the warnings of men he sees, and not those behind a wall or while he is down himself. */
    private val sees: Boolean = false,
    seed: Long = 1,
) : Pilot {
    private val rng = Rng(seed)
    private var presses = listOf<LongRange>()
    private var place: Vec2? = GOOD_COVER
    private var beside = 0
    private var lastSeen = 0L
    private val remembered = sortedMapOf<Long, Vec2>()
    private val searched = hashSetOf<Vec2>()

    private val run = careful(::fight)

    override fun invoke(world: World): Input {
        for (event in world.events) if (event is Tell && (!sees || event.who in world.visible)) {
            presses = presses + listOf(world.tick - 1 + (rng.between(0.35, 0.7) * TICKS_PER_SECOND).roundToInt()..world.tick - 1 + (event.seconds * TICKS_PER_SECOND).roundToInt() + TICKS_PER_SECOND)
        }
        presses = presses.filter { it.last >= world.tick }
        val foes = seen(world)
        if (foes.isNotEmpty()) lastSeen = world.tick
        for (foe in foes) remembered[foe.id] = foe.pos
        for (event in world.events) if (event is Event.Kill) remembered -= event.target
        val circles = Pressure.of(world).grenades.any { distance(it.landing, world.soldier.pos) <= CIRCLE + 1.0 }
        return if (circles && !stays) run(world) else fight(world)
    }

    private fun fight(world: World): Input {
        val here = world.soldier.pos
        val foes = seen(world).sortedBy { distance(here, it.pos) }
        val shelter = world.soldier.shelter
        val nearest = foes.firstOrNull()
        beside = if (shelter != null && nearest != null && off(shelter.heading, here, nearest.pos) > FRONT) beside + 1 else 0
        val stands = place == null || distance(here, checkNotNull(place)) <= 0.12
        if (!stays && nearest != null && stands && (shelter == null && place == null || beside > TICKS_PER_SECOND / 2)) {
            place = coverFrom(world, nearest.pos, foes)
            beside = 0
        }
        val searches = !stays && nearest == null && world.tick - lastSeen > 10 * TICKS_PER_SECOND
        if (searches) place = null
        val goal = place ?: if (searches) nextLook(world) else null
        val way = goal?.let { towards(world, it) }
        val ducks = presses.any { world.tick in it } || reloads(world)
        if (way != null) return hands(world).copy(mx = way.x, my = way.y)
        // He has to press once at the wall before it is his cover.
        return hands(world).copy(aad = ducks || place != null && shelter == null)
    }

    /** The nearest side of a hard piece that has this man in front of it. All of it is on the screen. */
    private fun coverFrom(world: World, threat: Vec2, foes: List<Foe>): Vec2? {
        val grid = gridOf(world)
        fun covered(at: Vec2, front: Double) = foes.count { off(front, at, it.pos) <= FRONT }
        val now = if (weighs) world.soldier.shelter?.let { covered(world.soldier.pos, it.heading) } ?: -1 else -1
        return world.cover.filter { it.kind.material in HARD }.flatMap { piece ->
            val box = piece.shape as Shape.Box
            listOf(
                Vec2(box.x + box.w / 2, box.y - ROOM) to PI, Vec2(box.x + box.w / 2, box.y + box.h + ROOM) to 0.0,
                Vec2(box.x - ROOM, box.y + box.h / 2) to PI / 2, Vec2(box.x + box.w + ROOM, box.y + box.h / 2) to -PI / 2,
            )
        }.filter { (at, front) ->
            distance(at, threat) >= 8.0 && distance(at, world.soldier.pos) <= 30.0 && grid.clear(at, at) &&
                if (weighs) covered(at, front) > now else off(front, at, threat) <= PI / 4
        }.minWithOrNull(compareBy({ (at, front) -> if (weighs) -covered(at, front) else 0 }, { (at, _) -> distance(at, world.soldier.pos) }))?.first
            ?: if (weighs) place else null
    }

    /** Where he last saw someone, then beside every piece of cover on the map, the nearest first. */
    private fun nextLook(world: World): Vec2? {
        val here = world.soldier.pos
        remembered.values.removeAll { distance(it, here) <= 3.0 }
        val grid = gridOf(world)
        val beside = world.cover.map { (it.shape as Shape.Box).let { box -> Vec2(box.x + box.w / 2, box.y - 1.0) } }
        searched += beside.filter { distance(it, here) <= 3.0 }
        if (searched.size >= beside.size) searched.clear()
        return (remembered.values.minByOrNull { distance(it, here) } ?: beside.filter { it !in searched && grid.clear(it, it) }.minByOrNull { distance(it, here) })
    }

    private companion object {
        const val ROOM = 0.5

        /** The circle of a grenade as the screen draws it, in metres. */
        const val CIRCLE = 6.0
        val HARD = setOf(CoverMaterial.SANDBAG, CoverMaterial.STONE, CoverMaterial.EARTH)
    }
}

/**
 * Three ways to play the same fight, and two ducking variants added after the first results, on every level, by day and at night. It measures and only checks that every run was
 * played. A man is flanked in a tick when a foe who still fights is within his own sight range of him, with a clear line
 * both ways, more than 60 degrees off the soldier's front. The front is that of the cover he is using. For a man without
 * cover it is north, where the camp is, and only the stander is counted then. A flank counts once until a second has
 * passed without one.
 */
class PlayersRun {
    private enum class Who(val pilot: () -> Pilot) { DUCKS({ Ducker() }), STANDS(::stander), STAYS(::sitter), DUCKS_WEIGHS({ Ducker(weighs = true) }), DUCKS_STAYS({ Ducker(stays = true) }) }

    private class Fight(
        val won: Boolean, val died: Boolean, val lost: Double, val fired: Int, val hits: Int, val blasts: Int, val flanks: Int, val flankHits: Int, val kills: Int, val firstFlank: Double?, val seconds: Double,
    )

    private val foes = listOf(
        patrol(1, FoeKind.PEHREDAR, Vec2(60.0, 85.0), Vec2(70.0, 85.0)),
        patrol(2, FoeKind.BANDOOKCHI, Vec2(50.0, 74.0), Vec2(50.0, 82.0)),
        patrol(3, FoeKind.BANDOOKCHI, Vec2(66.0, 72.0), Vec2(66.0, 80.0)),
        patrol(4, FoeKind.BANDOOKCHI, Vec2(59.0, 64.0), Vec2(59.0, 76.0)),
        patrol(5, FoeKind.DHAAVA, Vec2(38.0, 70.0), Vec2(38.0, 82.0)),
        patrol(6, FoeKind.DHAAVA, Vec2(80.0, 70.0), Vec2(80.0, 82.0)),
        patrol(7, FoeKind.GOLABAAZ, Vec2(72.0, 62.0), Vec2(72.0, 70.0)),
        patrol(8, FoeKind.SARDAR, Vec2(54.0, 60.0), Vec2(54.0, 68.0)),
    )

    private fun patrol(id: Long, kind: FoeKind, from: Vec2, to: Vec2) = ScenarioFoe(id, kind, from, Routine.Patrol(listOf(from, to)))

    /** Eight men 25 to 50 m north of him, cover among them and on both sides of him. */
    internal fun field(weather: Weather, kit: Kit = Kit()) = Scenario(
        "players", Size(120.0, 140.0), soldier = Vec2(60.0, 110.0),
        cover = listOf(
            CoverKind.SANDBAG_WALL to Shape.Box(49.0, 108.0, 5.0, 0.6),
            CoverKind.SANDBAG_WALL to Shape.Box(56.0, 80.0, 5.0, 0.6), CoverKind.SANDBAG_WALL to Shape.Box(43.0, 78.0, 4.0, 0.6),
            CoverKind.STONE_WALL_HIGH to Shape.Box(68.0, 76.0, 4.0, 0.8), CoverKind.STONE_WALL_LOW to Shape.Box(60.0, 92.0, 4.0, 0.8),
            CoverKind.CRATE to Shape.Box(62.0, 68.0, 1.5, 1.5), CoverKind.CRATE to Shape.Box(46.0, 70.0, 1.5, 1.5),
            CoverKind.BRICK_WALL to Shape.Box(54.0, 48.0, 12.0, 6.0),
            CoverKind.STONE_WALL_LOW to Shape.Box(28.0, 92.0, 4.0, 0.8), CoverKind.ROCK to Shape.Box(36.0, 101.0, 2.0, 2.0),
            CoverKind.STONE_WALL_LOW to Shape.Box(84.0, 94.0, 4.0, 0.8), CoverKind.ROCK to Shape.Box(75.0, 99.0, 2.0, 2.0),
            CoverKind.STONE_WALL_LOW to Shape.Box(92.0, 108.0, 0.8, 4.0), CoverKind.LOG_PILE to Shape.Box(26.0, 110.0, 1.0, 4.0),
            CoverKind.BERM to Shape.Box(58.0, 126.0, 5.0, 1.0),
        ).map { (kind, box) -> ScenarioCover(kind, box) },
        foes = foes, weather = weather, kit = kit,
        setups = listOf(SquadPlan(listOf(PlannedSquad(1, listOf(2, 3, 4, 8)), PlannedSquad(2, listOf(1, 5, 6, 7))))),
    )

    private fun World.flankedBy(foe: Foe, who: Who): Boolean {
        val front = soldier.shelter?.heading ?: if (who == Who.STANDS) NORTH else return false
        return threatOf(this, foe) >= Threat.ALERT && distance(foe.pos, soldier.pos) <= visionRange(this, foe, soldier.pos) &&
            off(front, soldier.pos, foe.pos) > FRONT && lineOfSight(this, foe, soldier) && lineOfSight(this, soldier, foe)
    }

    private fun play(who: Who, seed: Long, level: Difficulty, weather: Weather, kit: Kit): Fight {
        val world = field(weather, kit).atLevel(seed, level).world(seed, Options(level))
        val rules = Rules.BASE.withDirector()
        val pilot = who.pilot()
        val me = world.soldier.id
        var (fired, hits, blasts, flanks, flankHits) = List(5) { 0 }
        var kills = 0
        var firstFlank: Double? = null
        var clearSince = -TICKS_PER_SECOND.toLong()
        for (tick in 0 until LIMIT * TICKS_PER_SECOND) {
            rules.step(world, pilot(world))
            val flankers = world.foes.filter { world.flankedBy(it, who) }.map { it.id }
            if (flankers.isNotEmpty()) {
                if (world.tick - clearSince > TICKS_PER_SECOND) flanks++
                clearSince = world.tick
                firstFlank = firstFlank ?: (world.tick / TICKS_PER_SECOND.toDouble())
            }
            for (event in world.events) when {
                event is Event.Shot && event.target == me -> fired++
                event is Event.Hit && event.target == me -> {
                    if (event.cause == Cause.BLAST) blasts++ else hits++
                    if (event.who in flankers) flankHits++
                }
                event is Event.Kill && event.who == me -> kills++
            }
            if (world.status != Status.PLAYING || world.foes.all { threatOf(world, it) == Threat.OUT }) break
        }
        val died = world.status != Status.PLAYING
        val won = !died && world.foes.all { threatOf(world, it) == Threat.OUT }
        return Fight(won, died, Player.HP - world.soldier.hp, fired, hits, blasts, flanks, flankHits, kills, firstFlank, world.tick / TICKS_PER_SECOND.toDouble())
    }

    private fun table(weather: Weather, kit: Kit = Kit()) {
        println("$weather, ${if (kit == Kit()) "no armour" else "armour of level 2"} | level | men | won | died | time out | health lost | rounds at him | bullet hits | blast hits | runs flanked | flanks a run | flank hits | kills | first flank at | seconds")
        for (who in Who.entries) for (level in Difficulty.entries) {
            val fights = eachSeed(1L..SEEDS) { play(who, it, level, weather, kit) }
            fun mean(of: (Fight) -> Number) = "%.1f".format(fights.sumOf { of(it).toDouble() } / fights.size)
            println(
                "$who | $level | ${field(weather).atLevel(1, level).foes.size} | ${fights.count { it.won }} | ${fights.count { it.died }} | ${fights.count { !it.won && !it.died }} | " +
                    "${mean { it.lost }} | ${mean { it.fired }} | ${mean { it.hits }} | ${mean { it.blasts }} | ${fights.count { it.flanks > 0 }} | " +
                    "${mean { it.flanks }} | ${mean { it.flankHits }} | ${mean { it.kills }} | ${fights.mapNotNull { it.firstFlank }.let { if (it.isEmpty()) "never" else "%.1f".format(it.average()) }} | ${mean { it.seconds }}",
            )
            assertTrue(fights.all { it.seconds > 0.0 })
        }
    }

    @Test
    fun `Run · three players by day`() = table(Weather.CLEAR)

    @Test
    fun `Run · three players at night`() = table(Weather.NIGHT)

    /** The vest and helmet of the ladder run, which is not what a new soldier wears. */
    @Test
    fun `Run · three players by day in armour`() = table(Weather.CLEAR, Kit(ArmourLevel.TWO, ArmourLevel.TWO))

    private companion object {
        const val LIMIT = 180
        const val SEEDS = 10L
    }
}
