package app.sherdil.ai.fight

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.withMinds
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Feed
import app.sherdil.rules.Foe
import app.sherdil.rules.Gun
import app.sherdil.rules.Part
import app.sherdil.rules.Posture
import app.sherdil.rules.Rules
import app.sherdil.rules.SquadRole
import app.sherdil.rules.Stage
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import app.sherdil.rules.reloadTicks

/** A place above the ground. */
internal data class Above(val at: Vec2, val raised: Double)

/** What one foe does in the fight. */
class Fighter {
    /**
     * The cover he has claimed. A squad may write it to send him there. A place that is no good changes
     * nothing. With null it gives his place up, and he chooses again, once.
     */
    var spot: Spot? = null

    /** While true he stays where he is and covers the others, down for as short a time as he can. */
    var holds = false

    /**
     * Another phase sets this in every tick in which it needs his hands, to throw something for example. In the next tick
     * the fight then leaves him standing where he is and clears the mark. Afterwards he goes on, with a new warning before he fires.
     */
    var busy = false

    /** Whose front he keeps out of while he walks, as he last saw him. */
    var avoid: Avoid? = null

    /** What his squad has him do. With null he does what his kind does. */
    var role: SquadRole? = null

    /** His squad wants one blind burst from him. */
    internal var blind = false
    internal var route = Route()
    internal var plan: Plan? = null

    /** His last search for cover, if he found none. */
    internal var tried: Tried? = null

    /** When he last heard a shot. His ears remember only the newest sound, and a call from a mate would replace it. */
    internal var shotAt: Long? = null

    /** Where he last saw the soldier, while that was above the ground. */
    internal var above: Above? = null

    /** What he does under far shots, between two places. */
    internal var dash: Dash? = null

    internal fun copy() = Fighter().also {
        it.spot = spot
        it.holds = holds
        it.busy = busy
        it.avoid = avoid
        it.role = role
        it.route = route.copy()
        it.plan = plan
        it.tried = tried
        it.shotAt = shotAt
        it.above = above
        it.dash = dash
        it.blind = blind
    }

    internal fun digest(into: Digest) = with(into) {
        addOptional(spot) { it.digest(this) }
        add(holds)
        add(busy)
        addOptional(avoid) { it.digest(this) }
        add(role)
        route.digest(this)
        addOptional(plan) { it.digest(this) }
        add(blind)
        addOptional(tried) { it.digest(this) }
        addOptional(shotAt) { add(it) }
        addOptional(dash) { it.digest(this) }
        // On level ground his print stays as it was before there were floors.
        above?.let {
            add(it.at)
            add(it.raised)
        }
    }
}

/** When he looked for cover in vain, and from whom he wanted to hide. */
internal data class Tried(val tick: Long, val threat: Vec2) {
    fun digest(into: Digest) = with(into) {
        add(tick)
        add(threat)
    }
}

/** Where a foe is walking and how he gets there. */
internal class Route {
    /** Where he last asked to go, or null when he should ask again, and whom he then avoided. */
    var goal: Vec2? = null
    var avoid: Avoid? = null
    var path: Path? = null

    /** The point of the path that he walks towards. */
    var next = 0

    /** There is no way to his goal. */
    var stuck = false

    /** Where the last step left him. */
    var left: Vec2? = null

    /** For how many ticks somebody has stood in his way. */
    var crowded = 0

    /** He goes round them on his left. He keeps to the side he took, or he would step to and fro. */
    var leftward = false

    fun copy() = Route().also {
        it.goal = goal
        it.avoid = avoid
        it.path = path
        it.next = next
        it.stuck = stuck
        it.left = left
        it.crowded = crowded
        it.leftward = leftward
    }

    fun digest(into: Digest) = with(into) {
        addOptional(goal) { add(it) }
        addOptional(avoid) { it.digest(this) }
        addOptional(path) { path -> addAll(path.points) { add(it) } }
        add(next)
        add(stuck)
        addOptional(left) { add(it) }
        add(crowded)
        add(leftward)
    }
}

/** What a foe asks for: a way to a place, hidden from the threat, or out of the front of a man he avoids. */
internal data class Wish(val to: Vec2, val threat: Vec2?, val avoid: Avoid?) {
    fun digest(into: Digest) = with(into) {
        add(to)
        addOptional(threat) { add(it) }
        addOptional(avoid) { it.digest(this) }
    }
}

/** A foe waiting for his path. The search begins from where he stands when his turn comes. */
internal class Request(val foe: Long, var wish: Wish) {
    var from: Vec2? = null

    /** What he wants by now. A search that has begun is finished first, or a man after a moving goal would never get a path. */
    var newest = wish

    /** Spent on it so far. */
    var spent = 0

    /** Forgets a search that has begun. */
    fun restart() {
        wish = newest
        from = null
        spent = 0
    }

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

/** A choice of cover also looks at every piece near him, and each takes about as long as this many nodes. */
internal const val NODES_PER_PIECE = 40

/** A man who found no cover looks again after so many ticks, or when the threat is so many metres from where it was. */
private const val LOOK_AGAIN_TICKS = 2 * TICKS_PER_SECOND
private const val LOOK_AGAIN_METRES = 1.0

/** Naming the areas of a grid again takes as long as one node for this many cells. */
private const val CELLS_PER_NODE = 35

/** A reload carries this many metres. */
private const val RELOAD_NOISE = 5.0

internal const val PART = "n023"

/** The fighting state of every foe. */
class Fighting internal constructor() : Part {
    internal var grid: Grid? = null

    /** When the cover last changed. */
    internal var changed = 0L

    internal val fighters = sortedMapOf<Long, Fighter>()

    /** Everyone who has fought has a gun of his own, and it stays as he left it. */
    internal val guns = sortedMapOf<Long, Gun>()
    /** Ticks left of a reload that someone has begun. Whatever interrupts him, he still has to do the rest. */
    internal val reloads = sortedMapOf<Long, Int>()

    /** Those whose gun was taken. They do not fight until they get one again. */
    internal val unarmed = sortedSetOf<Long>()
    internal val requests = ArrayDeque<Request>()
    private var seeker = PathSearch()

    /** Whether the seeker holds the first request. */
    private var seeking = false

    /** The search that has begun, for a save. */
    internal val running get() = seeker.takeIf { seeking }

    /** Goes on with the first request where a save left it, on the grid it began on. */
    internal fun resume(progress: PathSearch.Progress, on: Grid) {
        val request = requests.first()
        val (to, threat, avoid) = request.wish
        seeker.resume(progress, on, checkNotNull(request.from), to, threat, avoid)
        seeking = true
    }

    /** Work on the grid and on choices of cover that must be paid for before anyone searches again. */
    internal var owed = 0

    /** Nodes spent on choices and searches in the last tick. A far man may still use the rest. */
    internal var spentLastTick = 0

    operator fun get(foe: Foe): Fighter = fighters.getOrPut(foe.id) { Fighter() }

    internal fun gunOf(world: World, foe: Foe) = guns.getOrPut(foe.id) { world.newGun(foe.kind.weapon) }

    internal fun isArmed(foe: Foe) = foe.id !in unarmed

    internal fun disarm(world: World, foe: Foe): Gun? {
        if (!isArmed(foe)) return null
        val gun = gunOf(world, foe)
        guns -= foe.id
        reloads -= foe.id
        unarmed += foe.id
        standDown(foe)
        return gun
    }

    internal fun arm(foe: Foe, gun: Gun): Boolean {
        // A launcher has no trigger that a foe can hold.
        if (isArmed(foe) || foe.hp <= 0.0 || gun.weapon.rpm == 0.0 || guns.values.any { it.serial == gun.serial }) return false
        guns[foe.id] = gun
        unarmed -= foe.id
        return true
    }

    /** One tick of changing his magazine. True once the gun is full. */
    internal fun reload(world: World, foe: Foe, gun: Gun): Boolean {
        val left = reloads[foe.id] ?: (reloadTicks(gun.weapon) * if (gun.weapon.feed == Feed.PER_ROUND) gun.weapon.magazine else 1).also {
            world.events += Event.Noise(foe.id, foe.pos, RELOAD_NOISE, foe.raised)
        }
        if (left > 1) {
            reloads[foe.id] = left - 1
            return false
        }
        reloads -= foe.id
        gun.rounds = gun.weapon.magazine
        gun.warned = false
        return true
    }

    /** His fight is over, so his body and his place are free again. */
    internal fun standDown(foe: Foe) {
        val fighter = fighters[foe.id] ?: return
        fighter.busy = false
        if (fighter.plan == null) return
        fighter.plan = null
        fighter.spot = null
        fighter.tried = null
        fighter.dash = null
        fighter.blind = false
        forget(foe)
        foe.posture = Posture.OPEN
        foe.aiming = false
    }

    /** The place someone has claimed. Asking does not make a fighter of him. */
    internal fun spotOf(foe: Foe) = fighters[foe.id]?.spot

    internal fun gridFor(world: World) = grid?.takeIf { it.matches(world) } ?: Grid(world)

    /** Remembers how high the soldier stood when he saw him. */
    internal fun watch(world: World, foe: Foe) {
        if (!Senses.of(world)[foe].seesNow) return
        val soldier = world.soldier
        if (soldier.raised > 0.0) this[foe].above = Above(soldier.pos, soldier.raised) else fighters[foe.id]?.above = null
    }

    /** Remembers when he last heard a shot, as long as it matters. */
    internal fun listen(world: World, foe: Foe) {
        val shot = shotHeard(world, foe)
        if (shot != null || foe.id in fighters) this[foe].shotAt = shot
    }

    /** Follows the cover. Men whose path new cover may block, and men who had no path at all, ask again. */
    internal fun refresh(world: World) {
        val old = grid ?: Grid(world)
        grid = old
        if (old.matches(world)) return
        grid = old.changed(world.cover, onRenamed = { owed += old.cells / CELLS_PER_NODE })
        changed = world.tick
        val blocked = old.lacks(world)
        for (fighter in fighters.values) if (blocked || fighter.route.stuck) {
            fighter.route.goal = null
            fighter.route.stuck = false
        }
        // Where a piece has gone every way is still free, so a search goes on with the map it began on.
        if (!blocked) return
        requests.firstOrNull()?.restart()
        seeking = false
    }

    private fun lookingRound(world: World, foe: Foe) = piecesNear(world, foe).size * NODES_PER_PIECE

    /** Whether there is time in this tick for one more choice of cover. */
    internal fun mayLook(world: World, foe: Foe) =
        owed == 0 || owed + FLOOD_NODES <= NODES_PER_TICK && owed + FLOOD_NODES + lookingRound(world, foe) <= NODES_PER_TICK

    /** Whether a man who has a place already may look for a better one. That is only when nobody without a place needs the time. */
    internal fun mayGlance(world: World) =
        owed == 0 && world.foes.none { mate -> mate.hp > 0.0 && fighters[mate.id]?.plan.let { it != null && it.spot == null } }

    /** Whether there is time for one more choice of cover, and he has a reason to look. If not, he waits. */
    internal fun mayChoose(world: World, foe: Foe, threat: Vec2) =
        mayLook(world, foe) && this[foe].tried.let { it == null || world.tick - it.tick >= LOOK_AGAIN_TICKS || changed > it.tick || distance(threat, it.threat) >= LOOK_AGAIN_METRES }

    /**
     * Men who wait for cover choose first, and among them whoever looked longest ago, so nobody waits for ever behind men
     * who find none. A man whom something hides where he is lets the others go first for a while.
     */
    internal fun turn(world: World, foe: Foe): Long {
        val fighter = fighters[foe.id]
        if (fighter?.plan == null || fighter.plan?.spot != null) return Long.MAX_VALUE
        val hidden = threatTo(world, foe)?.let { hides(world, foe.pos, it) } == true
        return (fighter.tried?.tick ?: 0) + if (hidden) LOOK_AGAIN_TICKS else 0
    }

    internal fun choose(world: World, foe: Foe, threat: Vec2): Spot? {
        owed += lookingRound(world, foe)
        val spot = bestSpot(world, foe, threat, this[foe].avoid) { owed += it }
        this[foe].tried = if (spot == null) Tried(world.tick, threat) else null
        return spot
    }

    internal fun chooseSooner(world: World, foe: Foe, threat: Vec2, now: Spot, seconds: Double): Spot? {
        owed += lookingRound(world, foe)
        return soonerSpot(world, foe, threat, now, seconds) { owed += it }
    }

    /** Puts a foe in the queue for a path, hidden from the threat if there is one. A goal in plain reach needs no search. */
    internal fun ask(foe: Foe, to: Vec2, danger: Vec2? = null) {
        // Only the shortest way to cover is quick enough, and in the open under far shots. Whoever was sent may take his time.
        val fighter = this[foe]
        val toCover = fighter.avoid == null && fighter.plan?.own == true && fighter.plan?.spot?.at == to
        val threat = danger.takeUnless { toCover || fighter.dash?.runs == true }
        val route = this[foe].route
        route.goal = to
        route.avoid = this[foe].avoid
        route.stuck = false
        val wish = Wish(to, threat, route.avoid)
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

    /** Gives him his way over floors and stairs at once. */
    internal fun climb(world: World, foe: Foe, leg: Leg) {
        withdraw(foe.id)
        val route = this[foe].route
        route.goal = leg.to
        route.avoid = this[foe].avoid
        answer(foe, climb(world, foe, leg) { owed += it })
    }

    internal fun waits(foe: Foe) = requests.any { it.foe == foe.id }

    /** He is not on his way anywhere any more. */
    internal fun forget(foe: Foe) {
        this[foe].route = Route()
        withdraw(foe.id)
    }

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

    /** Who is served first: a man who needs cover, then the others in a fight, such as one on his way round somebody's front, then those who stroll, and the far ones last. */
    private fun rank(world: World, request: Request): Int {
        val fighter = fighters[request.foe]
        val plan = fighter?.plan ?: return if (Senses.of(world)[checkNotNull(world.foe(request.foe))].far) 3 else 2
        return if (fighter.avoid == null && plan.step == Step.RUN && plan.spot?.at == request.newest.to) 0 else 1
    }

    /** One tick of searching, in the order of rank and then first come first served. Answers with what the searches spent. */
    internal fun search(world: World): Int {
        // An expensive choice is paid off over several ticks.
        val budget = maxOf(0, NODES_PER_TICK - owed)
        var left = budget
        owed = maxOf(0, owed - NODES_PER_TICK)
        while (left >= BEGINNING) {
            // A search that has begun is finished first, whoever wants it.
            if (requests.firstOrNull()?.from == null) requests.minByOrNull { rank(world, it) }?.let {
                requests.remove(it)
                requests.addFirst(it)
            }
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
        spentLastTick = NODES_PER_TICK - left
        return budget - left
    }

    /**
     * Everyone else gives back whatever he holds: the dead, those who gave up or are out of the fight, and those who are far away.
     * Those who may still [walk] keep their way. Whoever is only far away avoids nobody any more.
     */
    internal fun keepOnly(world: World, active: Set<Long>, walk: Set<Long> = emptySet(), far: Set<Long> = emptySet()) {
        for (id in fighters.keys.filter { it !in active }) {
            world.foe(id)?.let(::standDown)
            if (id in walk) {
                val old = checkNotNull(fighters[id])
                fighters[id] = Fighter().also {
                    it.route = old.route
                    if (id !in far) it.avoid = old.avoid
                }
                continue
            }
            fighters -= id
            withdraw(id)
        }
    }

    /** Goes on searching with what the last searches left of their tick. */
    internal fun searchOn(world: World) {
        owed += spentLastTick
        search(world)
    }

    /** The grid follows from the cover, so copies share it and the digest leaves it out. */
    override fun copy() = Fighting().also {
        it.grid = grid
        it.owed = owed
        it.changed = changed
        it.spentLastTick = spentLastTick
        for ((id, fighter) in fighters) it.fighters[id] = fighter.copy()
        for ((id, gun) in guns) it.guns[id] = gun.copy()
        it.reloads.putAll(reloads)
        it.unarmed += unarmed
        for (request in requests) it.requests += request.copy()
        it.seeking = seeking
        if (seeking) it.seeker = seeker.copy()
    }

    /** A man about whom there is nothing to say is left out, so looking at him changes nothing. */
    override fun digest(into: Digest) = with(into) {
        addAll(fighters.entries.filter { (_, fighter) -> digestOf(fighter) != NOTHING }) { (id, fighter) ->
            add(id)
            fighter.digest(this)
        }
        addAll(guns.entries) { (id, gun) ->
            add(id)
            add(gun.serial)
            add(gun.weapon)
            add(gun.rounds)
            add(gun.mode)
            add(gun.bloom)
            add(gun.bloomIdleTicks)
            add(gun.cooldown)
            add(gun.burstShots)
            add(gun.warned)
            addOptional(gun.ammoType) { add(it) }
            addAll(gun.attachments) { add(it) }
        }
        addAll(reloads.entries) { (id, left) ->
            add(id)
            add(left)
        }
        addAll(unarmed) { add(it) }
        addAll(requests) { it.digest(this) }
        add(owed)
        add(changed)
        add(spentLastTick)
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

/**
 * Builds the walking grid while a scene loads, so that its first tick is as short as the others. The world has this part from
 * then on, so a replay must call it at the same place. After the first tick the world is the same with it or without it.
 */
fun prepareFight(world: World) = Fighting.attach(world).refresh(world)

/** What this foe does in the fight, for a squad that tells him where to go. A picture or a log looks through [Fighting.of]. */
fun fighterOf(world: World, foe: Foe): Fighter = Fighting.attach(world)[foe]

/**
 * Takes this foe's gun as he left it, with the rounds that are in it, to lay it on the ground for example. Null if it was
 * taken before. Without a gun he does not fight, but he still walks. He keeps the stance he had.
 */
fun takeGun(world: World, foe: Foe): Gun? = Fighting.attach(world).disarm(world, foe)

/**
 * Gives a gun to a foe whose own was taken. False if he is dead or has one, if another foe holds this one, or if it is a
 * launcher. From then on it is his, so whoever gives it must take it off the ground or out of the hands it was in.
 */
fun giveGun(world: World, foe: Foe, gun: Gun): Boolean = Fighting.attach(world).arm(foe, gun)

/** Ticks left of a reload that he has begun, or null. It stands still while something keeps him from it. Looking changes nothing. */
fun reloadLeft(world: World, foe: Foe): Int? = Fighting.of(world).reloads[foe.id]

/** What a foe has in his hands. A man who has not fought yet still has the gun of his kind, and nobody has counted it. */
sealed interface InHand {
    data object Nothing : InHand
    data object Untouched : InHand

    /** Only for reading. */
    data class Held(val gun: Gun) : InHand
}

/** For a picture of him. Looking changes nothing, not even the serial of the next gun. */
fun inHand(world: World, foe: Foe): InHand {
    val fighting = Fighting.of(world)
    val gun = fighting.guns[foe.id]
    return if (!fighting.isArmed(foe)) InHand.Nothing else if (gun == null) InHand.Untouched else InHand.Held(gun)
}

/** Adds the fight, with the senses and the minds under it. */
fun Rules.withFighting(): Rules = withMinds(::followPath).with(Stage.AI) { world ->
    val fighting = Fighting.attach(world)
    fighting.refresh(world)
    val senses = Senses.of(world)
    val minds = Minds.of(world)
    val active = world.foes.filter { it.hostile && !senses[it].far && !minds[it].out && fighting.isArmed(it) }.sortedBy { it.id }
    val (far, near) = world.foes.filter { it.hostile }.partition { senses[it].far && !minds[it].out && fighting.isArmed(it) }
    fighting.keepOnly(world, active.mapTo(hashSetOf()) { it.id }, walk = (far + near).mapTo(hashSetOf()) { it.id }, far.mapTo(hashSetOf()) { it.id })
    for (foe in active) {
        fighting.watch(world, foe)
        fighting.listen(world, foe)
    }
    for (foe in active.sortedBy { fighting.turn(world, it) }) fight(world, fighting, foe)
    fighting.search(world)
}
