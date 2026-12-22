package app.sherdil.ai.fight

import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** How a foe stands towards the soldier: unaware, fighting him, or looking for the man he lost. */
enum class Fight { CALM, COMBAT, LOST }

/**
 * All that a foe knows about the soldier. He plans with the last place he knew, never with the real one.
 * A far foe is too distant to matter, so he is left out until he comes near.
 */
class Known(val stance: Fight, val seesNow: Boolean, val lastKnown: Vec2?, val far: Boolean = false)

fun interface Knows {
    fun of(world: World, foe: Foe): Known
}

/** What one foe does in the fight. */
class Fighter {
    /** The cover he has claimed. A squad may write it to send him there. */
    var spot: Spot? = null

    /** While true he stays where he is and covers the others. */
    var holds = false

    /** Whose front he keeps out of while he walks, as he last saw him. */
    var avoid: Avoid? = null

    internal var route = Route()
        private set

    internal fun copy() = Fighter().also {
        it.spot = spot
        it.holds = holds
        it.avoid = avoid
        it.route = route.copy()
    }

    internal fun digest(into: Digest) = with(into) {
        addOptional(spot) {
            add(it.cover)
            add(it.at)
            add(it.peek)
        }
        add(holds)
        addOptional(avoid) { it.digest(this) }
        route.digest(this)
    }
}

/** Where a foe is walking and how he gets there. */
internal class Route {
    /** Where he last asked to go, or null when he should ask again. */
    var goal: Vec2? = null
    var path: Path? = null

    /** The point of the path that he walks towards. */
    var next = 0

    /** There is no way to his goal. */
    var stuck = false

    fun copy() = Route().also {
        it.goal = goal
        it.path = path
        it.next = next
        it.stuck = stuck
    }

    fun digest(into: Digest) = with(into) {
        addOptional(goal) { add(it) }
        addOptional(path) { path -> addAll(path.points) { add(it) } }
        add(next)
        add(stuck)
    }
}

/** What a foe asks for: a way to a place, hidden from the threat, or out of the front of a man he avoids. */
private data class Wish(val to: Vec2, val threat: Vec2?, val avoid: Avoid?) {
    fun digest(into: Digest) = with(into) {
        add(to)
        addOptional(threat) { add(it) }
        addOptional(avoid) { it.digest(this) }
    }
}

/** A foe waiting for his path. The search begins from where he stands when his turn comes. */
private class Request(val foe: Long, var wish: Wish) {
    var from: Vec2? = null

    /** What he wants by now. A search that has begun is finished first, or a man after a moving goal would never get a path. */
    var newest = wish

    /** Spent on it so far. */
    var spent = 0

    fun copy() = Request(foe, wish).also {
        it.from = from
        it.newest = newest
        it.spent = spent
    }

    fun digest(into: Digest) = with(into) {
        add(foe)
        wish.digest(this)
        addOptional(from) { add(it) }
        newest.digest(this)
        add(spent)
    }
}

/** What all searches together may spend in one tick, counted in nodes. */
private const val NODES_PER_TICK = 1500

/** Naming the areas of a grid again takes as long as one node for this many cells. */
private const val CELLS_PER_NODE = 35

private const val PART = "n023"

/** The fighting state of every foe. */
class Fighting private constructor() : Part {
    private var grid: Grid? = null
    private val fighters = sortedMapOf<Long, Fighter>()
    private val requests = ArrayDeque<Request>()
    private val seeker = PathSearch()

    /** Whether the seeker holds the first request. A copy starts without that memory and searches the same nodes again. */
    private var seeking = false

    /** Work on the grid that the next search tick must pay for. */
    private var owed = 0

    operator fun get(foe: Foe): Fighter = fighters.getOrPut(foe.id) { Fighter() }

    internal fun gridFor(world: World) = grid?.takeIf { it.matches(world) } ?: Grid(world.size, world.cover)

    /** Follows the cover. Men whose path new cover may block, and men who had no path at all, ask again. */
    internal fun refresh(world: World) {
        val old = grid
        if (old?.matches(world) == true) return
        grid = old?.changed(world.cover)?.also { if (it.renamed) owed += it.cells / CELLS_PER_NODE } ?: Grid(world.size, world.cover)
        val blocked = old?.lacks(world) == true
        for (fighter in fighters.values) if (blocked || fighter.route.stuck) {
            fighter.route.goal = null
            fighter.route.stuck = false
        }
        requests.firstOrNull()?.let {
            it.wish = it.newest
            it.from = null
            it.spent = 0
        }
        seeking = false
    }

    /** Puts a foe in the queue for a path, hidden from the threat if there is one. A goal in plain reach needs no search. */
    internal fun ask(foe: Foe, to: Vec2, threat: Vec2? = null) {
        val route = this[foe].route
        route.goal = to
        route.stuck = false
        val wish = Wish(to, threat, this[foe].avoid)
        val waiting = requests.find { it.foe == foe.id }
        when {
            threat == null && wish.avoid == null && checkNotNull(grid).clear(foe.pos, to) -> {
                withdraw(foe.id)
                answer(foe, Path(listOf(foe.pos, to)))
            }
            waiting == null -> requests += Request(foe.id, wish)
            else -> {
                waiting.newest = wish
                if (waiting.from == null) waiting.wish = wish
            }
        }
    }

    internal fun waits(foe: Foe) = requests.any { it.foe == foe.id }

    private fun withdraw(foe: Long) {
        if (requests.firstOrNull()?.foe == foe) seeking = false
        requests.removeAll { it.foe == foe }
    }

    private fun answer(foe: Foe, path: Path?) {
        val route = this[foe].route
        route.path = path
        route.stuck = path == null
        // He may have walked on while he waited. If he cannot join the path further on, he goes back to its start.
        route.next = if (path != null && !checkNotNull(grid).clear(foe.pos, path.points[1])) 0 else 1
    }

    /** One tick of searching, first come first served. Answers with what the searches spent. */
    internal fun search(world: World): Int {
        val budget = NODES_PER_TICK - owed
        var left = budget
        owed = 0
        while (left >= BEGINNING) {
            val request = requests.firstOrNull() ?: break
            val foe = checkNotNull(world.foe(request.foe))
            if (!seeking) {
                val from = request.from ?: foe.pos.also { request.from = it }
                val (to, threat, avoid) = request.wish
                seeker.begin(checkNotNull(grid), from, to, threat, avoid)
                seeking = true
            }
            seeker.advance(world, request.spent + left)
            left -= seeker.spent - request.spent
            request.spent = seeker.spent
            if (!seeker.finished) break
            seeking = false
            requests.removeFirst()
            answer(foe, seeker.path)
            if (request.newest != request.wish) {
                requests += Request(request.foe, request.newest)
                this[foe].route.stuck = false
            }
        }
        return budget - left
    }

    /** Everyone else gives back whatever he holds: the dead, those who gave up and those who are far away. */
    internal fun keepOnly(active: Set<Long>) {
        for (id in fighters.keys.filter { it !in active }) {
            fighters -= id
            withdraw(id)
        }
    }

    /** The grid follows from the cover, so copies share it and the digest leaves it out. */
    override fun copy() = Fighting().also {
        it.grid = grid
        it.owed = owed
        for ((id, fighter) in fighters) it.fighters[id] = fighter.copy()
        for (request in requests) it.requests += request.copy()
    }

    /** A man about whom there is nothing to say is left out, so looking at him changes nothing. */
    override fun digest(into: Digest) = with(into) {
        addAll(fighters.entries.filter { (_, fighter) -> digestOf(fighter) != NOTHING }) { (id, fighter) ->
            add(id)
            fighter.digest(this)
        }
        addAll(requests) { it.digest(this) }
        add(owed)
    }

    companion object {
        private fun digestOf(fighter: Fighter) = Digest().also(fighter::digest).value
        private val NOTHING = digestOf(Fighter())

        /** For looking. Before the first tick there is nothing to see, and looking must not change the world. */
        fun of(world: World) = world.parts[PART] as Fighting? ?: Fighting()

        /** For the rules, which keep what they write. */
        internal fun attach(world: World) = world.parts.getOrPut(PART) { Fighting() } as Fighting
    }
}

/** Adds the fight. The caller says what each foe knows. */
fun Rules.withFighting(knows: Knows): Rules = with(Stage.AI) { world ->
    val fighting = Fighting.attach(world)
    fighting.refresh(world)
    val active = world.foes.filter { it.hp > 0.0 && !it.surrendered && !knows.of(world, it).far }.sortedBy { it.id }
    fighting.keepOnly(active.mapTo(hashSetOf()) { it.id })
    fighting.search(world)
}
