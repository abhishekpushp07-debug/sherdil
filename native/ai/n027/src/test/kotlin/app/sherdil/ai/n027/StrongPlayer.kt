package app.sherdil.ai.n027

import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.pressure.Pressure
import app.sherdil.ai.pressure.careful
import app.sherdil.rules.Action
import app.sherdil.rules.CoverMaterial
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Pilot
import app.sherdil.rules.Rng
import app.sherdil.rules.Shape
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.lineOfSight
import kotlin.math.PI
import kotlin.math.roundToInt

/** One way to play the strong player. Every version that was measured is kept in [STRONG]. */
class Style(
    /** Where he goes first. */
    val first: Vec2,
    /** Ticks he stays down after a warned shot was due. */
    val after: Int = 15,
    /** He reloads behind cover once so few rounds are left. */
    val topUp: Int = 0,
    /** How much worse his place must be than another before he moves. */
    val moves: Double = 1.5,
    /** From this near a man counts as able to hit him. */
    val sight: Double = 45.0,
    /** Seconds without seeing anyone before he goes looking. */
    val patience: Int = 10,
    /** He stays up under the warning of a man farther away than this. */
    val heeds: Double = 999.0,
    /** He trades shots with a man who is alone in his view while he has at least this much health. */
    val trades: Double = 999.0,
    /** When this many seconds pass without a hit and he knows of [few] men at most, he goes after the nearest. */
    val bold: Int = 999,
    val few: Int = 2,
    /** He hunts from cover to cover instead of walking at the man, and waits [bold] seconds at each. */
    val hops: Boolean = false,
    /** He also ducks at the warning of a man he cannot see, which costs him wins. */
    val fears: Boolean = true,
)

/**
 * The strongest player tried so far, and no upper bound: a better one may win more. He fights from the best cover for the men he sees or saw a moment
 * ago, ducks under every warned shot, each time after 0.35 to 0.7 s like a person, reloads down, changes to the pistol, moves when someone comes beside him and runs
 * out of grenade circles. He uses the map, visible men, events and grenade circles, which the screen shows.
 */
class StrongPlayer(private val style: Style, seed: Long = 1) : Pilot {
    private class Seen(val at: Vec2, val tick: Long)

    private class Place(val at: Vec2, val front: Double)

    private val rng = Rng(seed)
    private var presses = listOf<LongRange>()
    private var goal: Vec2? = style.first
    private var lastSeen = 0L
    private var lastHit = 0L
    private var hop: Vec2? = null
    private val tried = hashSetOf<Vec2>()
    private var chosen = -100L
    private val known = sortedMapOf<Long, Seen>()
    private val searched = hashSetOf<Vec2>()
    private val run = careful(::fight)

    override fun invoke(world: World): Input {
        for (event in world.events) if (event is Tell && event.act != Act.CALL && heeds(world, event.who)) {
            presses = presses + listOf(world.tick - 1 + (rng.between(0.35, 0.7) * TICKS_PER_SECOND).roundToInt()..world.tick - 1 + (event.seconds * TICKS_PER_SECOND).roundToInt() + style.after)
        }
        if (world.events.any { it is Event.Hit && it.who == world.soldier.id }) lastHit = world.tick
        presses = presses.filter { it.last >= world.tick }
        val foes = seen(world)
        if (foes.isNotEmpty()) lastSeen = world.tick
        for (foe in foes) known[foe.id] = Seen(foe.pos, world.tick)
        for (event in world.events) if (event is Event.Kill) known -= event.target
        // A man who is seen with his hands up is no danger.
        for (id in world.visible) if (foes.none { it.id == id }) known -= id
        val circles = Pressure.of(world).grenades.any { distance(it.landing, world.soldier.pos) <= CIRCLE + 1.0 }
        return if (circles) run(world) else fight(world)
    }

    private fun heeds(world: World, who: Long): Boolean {
        val foe = world.foe(who) ?: return true
        if (who !in world.visible) return style.fears
        if (distance(foe.pos, world.soldier.pos) > style.heeds) return false
        return !(seen(world).size == 1 && world.soldier.hp >= style.trades)
    }

    private fun fight(world: World): Input {
        val here = world.soldier.pos
        val foes = seen(world)
        val searches = world.tick - lastSeen > style.patience * TICKS_PER_SECOND
        if (foes.isNotEmpty() && world.tick - chosen >= TICKS_PER_SECOND / 2) choose(world)
        if (style.hops && world.tick - lastHit > style.bold * TICKS_PER_SECOND && known.isNotEmpty() && known.size <= style.few) {
            lastHit = world.tick
            val man = known.values.minBy { distance(it.at, here) }.at
            tried += places(world).map { it.at }.filter { distance(it, here) <= 3.0 }
            goal = places(world).filter { it.at !in tried && distance(it.at, man) in 6.0..distance(here, man) + 5 && off(it.front, it.at, man) <= FRONT }
                .minByOrNull { distance(it.at, here) }?.at?.also { hop = it } ?: man
        }
        if (hop != null && goal != hop) goal = hop
        val hunts = !style.hops && world.tick - lastHit > style.bold * TICKS_PER_SECOND && known.size <= style.few
        if (hunts) goal = known.values.map { it.at }.minByOrNull { distance(it, here) } ?: nextLook(world) else if (searches) goal = nextLook(world)
        val way = goal?.let { towards(world, it) }
        val gun = world.soldier.gun
        val low = gun != null && gun.rounds <= style.topUp && gun.weapon.calibre?.let { world.soldier.ammo[it] > 0 } == true
        val ducks = presses.any { world.tick in it } || reloads(world) || low
        val hands = hands(world).let { if (low && world.soldier.action !is Action.Reload) it.copy(reload = true) else it }
        if (way != null) return hands.copy(mx = way.x, my = way.y)
        return hands.copy(aad = ducks || !searches && world.soldier.shelter == null)
    }

    private fun choose(world: World) {
        chosen = world.tick
        val here = world.soldier.pos
        val places = places(world)
        val now = goal?.let { at -> places.find { distance(it.at, at) < 0.1 } }
        val best = places.minByOrNull { danger(world, it) + distance(here, it.at) / 15 } ?: return
        if (now == null || danger(world, best) + distance(here, best.at) / 15 + style.moves < danger(world, now) + distance(here, now.at) / 15) goal = best.at
    }

    private fun danger(world: World, place: Place): Double {
        var sum = 0.0
        var shots = 0
        for (seen in known.values) {
            if (world.tick - seen.tick > 6 * TICKS_PER_SECOND) continue
            val metres = distance(place.at, seen.at)
            val covered = off(place.front, place.at, seen.at) <= FRONT
            if (metres <= 75.0 && covered) shots++
            if (metres > style.sight + 3 || !lineOfSight(world, seen.at, 1.6, place.at, 1.6)) continue
            sum += if (covered) 0.5 else 3.0
            if (metres < 12.0) sum += 2.0
        }
        return if (shots == 0) sum + 1.0 else sum
    }

    private fun places(world: World): List<Place> {
        val grid = gridOf(world)
        return world.cover.filter { it.kind.material in HARD }.flatMap { piece ->
            val box = piece.shape as Shape.Box
            listOf(
                Place(Vec2(box.x + box.w / 2, box.y - ROOM), PI), Place(Vec2(box.x + box.w / 2, box.y + box.h + ROOM), 0.0),
                Place(Vec2(box.x - ROOM, box.y + box.h / 2), PI / 2), Place(Vec2(box.x + box.w + ROOM, box.y + box.h / 2), -PI / 2),
            )
        }.filter { grid.clear(it.at, it.at) }
    }

    /** Where he last saw someone, then along the cover of the map. */
    private fun nextLook(world: World): Vec2? {
        val here = world.soldier.pos
        known.values.removeAll { distance(it.at, here) <= 6.0 }
        val spots = places(world).map { it.at }
        searched += spots.filter { distance(it, here) <= 3.0 }
        if (searched.size >= spots.size) searched.clear()
        return known.values.map { it.at }.minByOrNull { distance(it, here) } ?: spots.filter { it !in searched }.minByOrNull { distance(it, here) }
    }

    private companion object {
        const val ROOM = 0.5
        const val CIRCLE = 6.0
        val HARD = setOf(CoverMaterial.SANDBAG, CoverMaterial.STONE, CoverMaterial.EARTH)
    }
}

private val BERM = Vec2(60.5, 127.5)
private val SANDBAGS = Vec2(51.5, 109.1)

/** Every version in the order it was tried. */
val STRONG = linkedMapOf(
    "v1 sandbags" to Style(SANDBAGS),
    "v2 berm" to Style(BERM),
    "v3 berm, stays put" to Style(BERM, moves = 3.0),
    "v4 berm, tops up" to Style(BERM, topUp = 5),
    "v5 berm, no fear past 46 m" to Style(BERM, heeds = 46.0),
    "v6 v5 and trades" to Style(BERM, heeds = 46.0, trades = 50.0),
    "v7 sandbags, trades" to Style(SANDBAGS, trades = 50.0),
    "v8 v7, up sooner" to Style(SANDBAGS, trades = 50.0, after = 6),
    "v9 v2, then hunts" to Style(BERM, bold = 12),
    "v10 v1, then hunts" to Style(SANDBAGS, bold = 12),
    "v11 v2, hunts any number" to Style(BERM, bold = 15, few = 4),
    "v12 v11 from cover to cover" to Style(BERM, bold = 10, few = 4, hops = true),
    "v13 v2, fears only whom he sees" to Style(BERM, fears = false),
    "v14 v10, fears only whom he sees" to Style(SANDBAGS, bold = 12, fears = false),
)
