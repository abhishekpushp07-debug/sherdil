package app.sherdil.ai.n026

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.pressure.Exploded
import app.sherdil.ai.squads.Arrived
import app.sherdil.ai.squads.Squads
import app.sherdil.ai.squads.withSquads
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.DT
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.hostile
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Every amount that moves morale. The Sardar's 40 and the two break points are authored, the rest are our choices. */
object Nerve {
    const val START = 100.0
    const val DEATH = 80.0
    const val CROSSFIRE = 10.0
    const val SARDAR = 40.0
    const val SARDAR_FLOOR = 31.0
    const val GRENADE = 10.0
    const val HELP = 25.0
    /** Morale per second. */
    const val RECOVER = 1.0
    /** Nobody finds his courage again this soon after one of them was hit or the squad lost morale. */
    const val SHOCK_TICKS = 10 * TICKS_PER_SECOND
    const val SHAKEN = 30.0
    const val BROKEN = 15.0

    /** Hits from this far apart, within this time, come from two sides. */
    const val CROSSFIRE_ANGLE = PI / 3
    const val CROSSFIRE_TICKS = 3 * TICKS_PER_SECOND

    /** Reinforcements steady those who see them come, up to this many metres away. */
    const val HELP_RANGE = 40.0
}

/** Far smaller than anything a player notices, so a limit that is met exactly still counts after rounding. */
internal const val ROUNDING = 1e-9

enum class NerveLevel(internal val at: Double) { SHAKEN(Nerve.SHAKEN), BROKEN(Nerve.BROKEN) }

/** A squad's morale fell to a break point. */
data class NerveLost(val squad: Long, val level: NerveLevel) : Event

/** He reached a way out and left the world alive. */
data class Escaped(val who: Long) : Event
data class Surrendered(val who: Long) : Event
data class Tied(val who: Long) : Event

/** What a tied man tells. The id "remaining" goes with how many of his squad still fight. */
data class Intel(val who: Long, val id: String, val remaining: Int) : Event

/** Left alone too long, he took his weapon back. */
data class TookUpArms(val who: Long) : Event

/** The soldier hurt a man who had given himself up. It is said once for each man in a run. */
data class Harmed(val who: Long) : Event

/** As wide as a man. */
private const val MIDDLE = 2 * BODY_RADIUS

/** Where the soldier stood when he hit someone. */
internal data class Stand(val tick: Long, val at: Vec2)

/** How a squad holds up. Its size is the number of men it started with. */
class SquadNerve(val size: Int) {
    var morale = Nerve.START
        internal set

    /** Morale at the end of the last weighing, so a fall at any time since then is never missed. */
    private var remembered = morale

    /** Where the soldier's hits of the last three seconds came from, oldest first. */
    private val stands = mutableListOf<Stand>()
    private var lastCrossfire: Long? = null

    /** When one of them was last hit, or the squad last lost morale, whether they know who did it or not. */
    private var lastShock: Long? = null

    internal fun shock(tick: Long) {
        lastShock = tick
    }

    internal fun isShocked(tick: Long) = lastShock?.let { tick - it <= Nerve.SHOCK_TICKS } ?: false

    /** The soldier hit one of them. True when he has now hit them from two sides, at most once in three seconds. */
    internal fun crossfire(tick: Long, from: Vec2, centre: Vec2): Boolean {
        stands.removeAll { tick - it.tick > Nerve.CROSSFIRE_TICKS }
        // Someone in their middle stands on no side of them, and a small step there would look like a walk around them.
        if (distance(from, centre) < MIDDLE) return false
        val heading = headingOf(from - centre)
        val twoSides = stands.any { abs(turn(headingOf(it.at - centre), heading)) >= Nerve.CROSSFIRE_ANGLE - ROUNDING }
        stands += Stand(tick, from)
        val last = lastCrossfire
        if (!twoSides || last != null && tick - last < Nerve.CROSSFIRE_TICKS) return false
        lastCrossfire = tick
        return true
    }

    /** A living Sardar stops the fall at his floor. He never lifts a squad that is already lower. */
    internal fun lower(tick: Long, cost: Double, led: Boolean) {
        if (cost > 0.0) shock(tick)
        val floor = if (led) min(morale, Nerve.SARDAR_FLOOR) else 0.0
        morale = max(floor, morale - cost)
    }

    /** The break points it has fallen to since the last weighing, the higher one first. */
    internal fun lost() = NerveLevel.entries.filter { remembered > it.at + ROUNDING && morale <= it.at + ROUNDING }

    internal fun remember() {
        remembered = morale
    }

    internal fun copy() = SquadNerve(size).also {
        it.morale = morale
        it.remembered = remembered
        it.stands += stands
        it.lastCrossfire = lastCrossfire
        it.lastShock = lastShock
    }

    internal fun write(to: SaveWriter) = with(to) {
        int(size)
        double(morale)
        double(remembered)
        list(stands) {
            long(it.tick)
            point(it.at)
        }
        optional(lastCrossfire) { long(it) }
        optional(lastShock) { long(it) }
    }

    internal fun read(from: SaveReader) = with(from) {
        morale = double()
        remembered = double()
        stands += list { Stand(long(), point()) }
        lastCrossfire = optional { long() }
        lastShock = optional { long() }
    }

    internal fun digest(into: Digest) = with(into) {
        add(size)
        add(morale)
        add(remembered)
        addAll(stands) {
            add(it.tick)
            add(it.at)
        }
        addOptional(lastCrossfire) { add(it) }
        addOptional(lastShock) { add(it) }
    }
}

/** Everything this phase remembers, in the world under "n026". */
class Morale : Part {
    private val squads = sortedMapOf<Long, SquadNerve>()

    /** The squad of every man ever seen, because a man who is gone still belonged somewhere. */
    private val squadOf = sortedMapOf<Long, Long>()

    /** Every Sardar ever seen, for the same reason. */
    private val sardars = sortedSetOf<Long>()

    internal val fleeing = sortedMapOf<Long, Flight>()

    /** Everyone who raised his hands and was not armed again, tied and fallen men too. Someone who was a prisoner from the start is not listed. */
    internal val prisoners = sortedMapOf<Long, Prisoner>()
    internal var tying: Tying? = null

    /** Where every tied man was left. He is no foe any more, so nothing can aim at him. */
    val tied = sortedMapOf<Long, TiedMan>()

    /** Freed people on their way, and where each of them is going. They are nobody's foes and stand on no roster. */
    internal val freed = sortedMapOf<Long, Errand>()

    private val done = linkedSetOf<Deed>()

    /** What the soldier did to helpless men in this run, in order. */
    val deeds get() = done.toList()

    /** False when this deed is already written down. */
    internal fun record(deed: Deed) = done.add(deed)

    /** What a man tells, by his id. It comes from [Knowledge] and never changes. */
    internal val intel = sortedMapOf<Long, String>()

    operator fun get(squad: Long): SquadNerve? = squads[squad]

    /** Runs before anyone fires, so a man who falls on the first tick still counts in his squad's size. */
    internal fun enrol(world: World) {
        for (foe in world.foes) if (foe.kind == FoeKind.SARDAR) sardars += foe.id
        // The fallen stay in their squad, so its members are the men it started with.
        for (squad in Squads.of(world).all) squads.getOrPut(squad.id) {
            for (man in squad.members) squadOf[man.id] = squad.id
            SquadNerve(squad.members.size)
        }
    }

    /** What this tick did to every squad. */
    internal fun weigh(world: World) {
        // Sorted by squad once, because a crowd can hold as many squads as men.
        val menOf = world.foes.filter { it.hostile }.groupBy { squadOf[it.id] }
        // His squad already paid for a man when he gave up.
        fun fought(man: Long) = !(world.foe(man)?.surrendered ?: (man in prisoners))
        val fallenOf = world.events.filterIsInstance<Event.Kill>().filter { fought(it.target) }.groupBy { squadOf[it.target] }
        val hitsOn = world.events.filterIsInstance<Event.Hit>().filter { it.who == world.soldier.id && fought(it.target) }.groupBy { squadOf[it.target] }
        // Whoever is killed is hit first.
        val harmed = world.events.filterIsInstance<Event.Hit>().mapTo(hashSetOf()) { squadOf[it.target] }
        val blasts = world.events.filterIsInstance<Exploded>().filter { it.by == world.soldier.id }
        val arrivals = world.events.filterIsInstance<Arrived>()
        for ((id, squad) in squads) {
            val men = menOf[id].orEmpty()
            val fighters = men.filter { it.id !in fleeing }
            val fallen = fallenOf[id].orEmpty()
            var cost = fallen.sumOf { if (it.target in sardars) Nerve.SARDAR else Nerve.DEATH / squad.size }
            val hit = hitsOn[id]?.first()
            if (hit != null && squad.crossfire(world.tick, world.soldier.pos, centreOf(fighters) ?: hit.at)) cost += Nerve.CROSSFIRE
            // The men a blast has just killed were in it too.
            cost += Nerve.GRENADE * blasts.count { blast ->
                fighters.any { distance(it.pos, blast.at) <= blast.radius } || fallen.any { distance(it.at, blast.at) <= blast.radius }
            }
            squad.lower(world.tick, cost, led = men.any { it.kind == FoeKind.SARDAR })
            // Help and calm come after the check, so they never hide a break.
            val lost = squad.lost()
            for (level in lost) world.events += NerveLost(id, level)

            if (id in harmed) squad.shock(world.tick)
            var gain = 0.0
            if (arrivals.any { (_, at) -> fighters.any { distance(it.pos, at) <= Nerve.HELP_RANGE } }) gain += Nerve.HELP
            if (!squad.isShocked(world.tick) && fighters.isNotEmpty() && fighters.none { engaged(world, it) }) gain += Nerve.RECOVER * DT
            squad.morale = min(Nerve.START, squad.morale + gain)
            squad.remember()

            if (NerveLevel.BROKEN in lost) scatter(world, men)
            else if (NerveLevel.SHAKEN in lost) shake(world, fighters)
        }
    }

    /** Whoever knows that someone is here is in the fight, seen or not. A squad shot from behind must not recover meanwhile. */
    private fun engaged(world: World, foe: Foe) = Minds.of(world)[foe].state.let { it != State.Routine && it !is State.Suspicious }

    internal fun isBroken(man: Long) = squads.getValue(squadOf.getValue(man)).morale <= Nerve.BROKEN + ROUNDING

    /** How many of his squad can still fight. */
    internal fun comrades(world: World, man: Long): Int {
        val squad = squadOf[man] ?: return 0
        return world.foes.count { it.hostile && squadOf[it.id] == squad }
    }

    /** A man who gives up or gets away still lives, so his squad feels half a loss. A Sardar who gives up costs as much as one who falls. */
    internal fun charge(world: World, foe: Foe) {
        val id = squadOf.getValue(foe.id)
        val squad = squads.getValue(id)
        val cost = if (foe.surrendered && foe.kind == FoeKind.SARDAR) Nerve.SARDAR else Nerve.DEATH / squad.size / 2
        squad.lower(world.tick, cost, led = world.foes.any { it.hostile && it.kind == FoeKind.SARDAR && squadOf[it.id] == id })
    }

    private fun centreOf(men: List<Foe>) = if (men.isEmpty()) null else men.fold(Vec2(0.0, 0.0)) { sum, man -> sum + man.pos } * (1.0 / men.size)

    override fun copy() = Morale().also {
        for ((id, squad) in squads) it.squads[id] = squad.copy()
        it.squadOf += squadOf
        it.sardars += sardars
        for ((man, flight) in fleeing) it.fleeing[man] = flight.copy()
        it.prisoners += prisoners
        it.tying = tying
        it.tied += tied
        for ((person, errand) in freed) it.freed[person] = errand.copy()
        it.done += done
        it.intel += intel
    }

    internal fun write(to: SaveWriter) = with(to) {
        list(squads.entries) { (id, squad) ->
            long(id)
            squad.write(this)
        }
        list(squadOf.entries) { (man, squad) ->
            long(man)
            long(squad)
        }
        list(sardars) { long(it) }
        list(fleeing.entries) { (man, flight) ->
            long(man)
            flight.write(this)
        }
        list(prisoners.entries) { (man, prisoner) ->
            long(man)
            long(prisoner.since)
            optional(prisoner.dropped) { long(it) }
            int(prisoner.alone)
        }
        optional(tying) {
            long(it.who)
            int(it.ticks)
        }
        list(tied.entries) { (man, left) ->
            long(man)
            point(left.pos)
            double(left.heading)
        }
        list(freed.entries) { (person, errand) ->
            long(person)
            point(errand.shelter)
            list(errand.corners) { point(it) }
            long(errand.nextTry)
            long(errand.wait)
        }
        list(done) {
            long(it.who)
            choice(it.kind)
        }
        list(intel.entries) { (man, id) ->
            long(man)
            text(id)
        }
    }

    /** Fills an empty part. */
    internal fun read(from: SaveReader) = with(from) {
        squads += list { long() to SquadNerve(int()).also { it.read(this) } }
        squadOf += list { long() to long() }
        sardars += list { long() }
        fleeing += list { long() to Flight(this) }
        prisoners += list { long() to Prisoner(since = long(), dropped = optional { long() }, alone = int()) }
        tying = optional { Tying(long(), int()) }
        tied += list { long() to TiedMan(point(), double()) }
        freed += list { long() to Errand(point(), list { point() }, long(), long()) }
        done += list { Deed(long(), choice(DeedKind.entries)) }
        intel += list { long() to text() }
    }

    override fun digest(into: Digest) = with(into) {
        addAll(squads.entries) { (id, squad) ->
            add(id)
            squad.digest(this)
        }
        addAll(squadOf.entries) { (man, squad) ->
            add(man)
            add(squad)
        }
        addAll(sardars) { add(it) }
        addAll(fleeing.entries) { (man, flight) ->
            add(man)
            flight.digest(this)
        }
        addAll(prisoners.entries) { (man, prisoner) ->
            add(man)
            add(prisoner.since)
            addOptional(prisoner.dropped) { add(it) }
            add(prisoner.alone)
        }
        addOptional(tying) {
            add(it.who)
            add(it.ticks)
        }
        addAll(tied.entries) { (man, left) ->
            add(man)
            add(left.pos)
            add(left.heading)
        }
        addAll(freed.entries) { (person, errand) ->
            add(person)
            add(errand.shelter)
            addAll(errand.corners) { add(it) }
            add(errand.nextTry)
            add(errand.wait)
        }
        addAll(done) {
            add(it.who)
            add(it.kind)
        }
        addAll(intel.entries) { (man, id) ->
            add(man)
            add(id)
        }
    }

    companion object {
        const val NAME = "n026"

        /** For those who only look. It leaves the world as it is. */
        internal fun peek(world: World) = world.parts[NAME] as Morale?

        fun of(world: World): Morale = world.parts.getOrPut(NAME) { Morale() } as Morale
    }
}

/** The senses, minds, pressure and squads, whose men can now lose their nerve. */
fun Rules.withMorale(): Rules = withSquads()
    .with(Stage.AI) { world -> Morale.of(world).enrol(world) }
    .with(Stage.AI) { world -> Morale.of(world).runAway(world) }
    .with(Stage.AI, ::holdFire)
    .with(Stage.AI) { world -> Morale.of(world).walkFreed(world) }
    .with(Stage.FIRE, ::beginNothingElse)
    // Late enough to see the hits of this tick and the reinforcements that the director brings in after them.
    .with(Stage.ITEMS) { world -> Morale.of(world).noticeHarm(world) }
    .with(Stage.ITEMS) { world -> Morale.of(world).weigh(world) }
    .with(Stage.ITEMS) { world -> Morale.of(world).tie(world) }
    .with(Stage.ITEMS) { world -> Morale.of(world).watch(world) }
