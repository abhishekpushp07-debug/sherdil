package app.sherdil.ai.senses

import app.sherdil.rules.*
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.test.fail

private const val MAP = 90.0
private const val SOLDIER = 0L
private const val FOES = 8
private const val HIDDEN_TICKS = 400

/** Every tenth world goes on for a minute and a half in all, for enemies who are told only after a long search. */
private const val LONG_TICKS = 2400

/** One twin changes his place this often, so a foe who only looks now and then is caught as well. */
private const val STAY = 5

/** A foe this near could bump into him or hear him, so no hiding place is so close. */
private const val TOO_CLOSE = 3.0

/** A round that passes nearer than this may frighten him or hit him, and that is no cheat. */
private const val ROUND_TOUCHES = 4.0

/** What the paired worlds contained. It shows that a pass was not an empty one. */
data class TwinReport(
    val worlds: Int, val ticks: Int, val shots: Int, val metresWalked: Int,
    /** Foes who were dead, and who had given up, at the end. */
    val dead: Int, val gaveUp: Int,
    /** Worlds that ended early because he came into view, or because something fired at an old place touched him. */
    val cameIntoView: Int, val touched: Int,
)

/**
 * Proves that enemies under these rules never cheat. Many random worlds begin with a fight. Then the soldier disappears,
 * and each world is played twice. The two differ only in where he hides, so everything else must stay exactly the same: every foe,
 * every other thing, every part, every draw of chance and every event.
 *
 * In many worlds one twin stays near the place where he was last seen, while the other one slips away.
 *
 * Name in notesOnHim a part that keeps something about the soldier himself, such as how long he has been ducked. The part may then
 * differ, but whatever a foe does or says because of it is still a cheat.
 * It has limits. He never makes a sound, so rules that learn too much from a sound need their own test. What the soldier sees and feels is
 * not compared until it changes something else.
 *
 * Arrange may add to a scenario before its world is built, such as a squad plan. The foes in it have the ids 1 to 8. The first
 * is always a leader and the second a grenadier.
 */
fun assertNoCheating(
    rules: Rules, worlds: Int = 150, notesOnHim: Set<String> = emptySet(), arrange: (Scenario) -> Scenario = { it },
): TwinReport {
    val pairs = (1L..worlds).map { Twins(rules, it, notesOnHim, arrange) }
    val cheats = pairs.mapNotNull { it.play() }
    val report = TwinReport(
        worlds, pairs.sumOf { it.ticks }, pairs.sumOf { it.shots }, pairs.sumOf { it.walked }.toInt(),
        pairs.sumOf { it.dead }, pairs.sumOf { it.gaveUp },
        pairs.count { it.end == End.IN_VIEW }, pairs.count { it.end == End.TOUCHED },
    )
    println(report)
    if (cheats.isNotEmpty()) fail("Enemies know where the hidden soldier is in ${cheats.size} of $worlds worlds. $report\n" + cheats.take(5).joinToString("\n"))
    if (pairs.count { it.hunted } < worlds / 2) fail("The foes hardly ever saw him before he hid, so this proves nothing. $report")
    if (report.ticks < worlds * HIDDEN_TICKS / 4) fail("He could not stay hidden long enough, so this proves too little. $report")
    return report
}

private enum class End { TIME, NOWHERE_TO_HIDE, IN_VIEW, TOUCHED }

private data class Spot(val at: Vec2, val stance: Stance)

private class Twins(private val rules: Rules, private val seed: Long, private val notesOnHim: Set<String>, arrange: (Scenario) -> Scenario) {
    private val rng = Rng(seed * 7919)
    private val world = arrange(scenario()).world(seed)
    private val long = seed % 10 == 7L
    private val small = seed / 2 % 4 == 0L
    private val spots = List(300) { Spot(somewhere(), rng.pick(Stance.entries)) }.filter { isFree(world, it.at) }
    var end = End.TIME
        private set
    var ticks = 0
        private set
    var shots = 0
        private set
    var walked = 0.0
        private set
    var hunted = false
        private set
    var dead = 0
        private set
    var gaveUp = 0
        private set

    private fun somewhere() = Vec2(rng.between(2.0, MAP - 2), rng.between(2.0, MAP - 2))

    private fun scenario(): Scenario {
        val zones = List(3) {
            Zone(Shape.Box(rng.between(0.0, MAP - 30), rng.between(0.0, MAP - 30), 30.0, 30.0), rng.pick(Surface.entries), ground = 0.0)
        }
        val cover = List(10 + rng.below(10)) {
            val at = somewhere()
            val (w, h) = rng.pick(listOf(14.0 to 0.6, 0.6 to 14.0, 5.0 to 4.0, 2.0 to 1.0))
            ScenarioCover(rng.pick(CoverKind.entries), Shape.Box(min(at.x, MAP - w), min(at.y, MAP - h), w, h))
        }
        val bare = Scenario("twins", Size(MAP, MAP), Vec2(1.0, 1.0), cover = cover.filter { Vec2(1.0, 1.0) !in it.shape }, zones = zones)
        val empty = bare.world(seed)
        fun free() = generateSequence(::somewhere).first { isFree(empty, it) }
        val foes = List(FOES) {
            val routine = if (rng.below(3) == 0) Routine.Patrol(listOf(free(), free())) else Routine.Stand
            val kind = if (it < 2) listOf(FoeKind.SARDAR, FoeKind.GOLABAAZ)[it] else rng.pick(FoeKind.entries)
            ScenarioFoe(it + 1L, kind, free(), routine)
        }
        return bare.copy(
            soldier = free(), foes = foes, weather = rng.pick(Weather.entries), lamps = List(rng.below(3)) { somewhere() },
        )
    }

    /** Outside every piece of cover, and a tiny push that meets nothing means that nothing touches him either. */
    private fun isFree(world: World, at: Vec2) = world.cover.none { at in it.shape } && !slide(world, at, Vec2(1e-6, 0.0)).bumped

    private fun isBesideCover(world: World, at: Vec2) = List(4) { forward(it * PI / 2) }.any { slide(world, at, it).bumped }

    /** In half of the worlds nobody falls by this. In the others many do, so that the rest have a reason to lose their nerve. */
    private val deadly = when (seed / 2 % 4) {
        0L, 1L -> rules
        2L -> rules.killing(every = 25) { rng.pick(it) }
        // One squad after another is wiped out while he stands close.
        else -> rules.killing(every = 12) { foes -> foes.minBy { it.id } }
    }

    /**
     * While he hides, they go on falling in the same worlds, by a blast that nobody caused. It is the same in both twins, so whoever
     * now runs away or gives up must not know where the soldier is.
     */
    private val hidden = if (long || seed / 2 % 4 < 2) rules else rules.with(Stage.FIRE) { world ->
        if (world.tick % 40 != 0L) return@with
        val foe = world.foes.filter { it.hostile }.ifEmpty { return@with }.minBy { it.id }
        applyHit(world, Hit(foe.id, 1000.0, Cause.BLAST, foe.pos, by = null))
    }

    private fun Rules.killing(every: Long, whom: (List<Foe>) -> Foe) = with(Stage.FIRE) { world ->
        if (world.tick % every != 0L) return@with
        val foe = whom(world.foes.filter { it.hostile }.ifEmpty { return@with })
        applyHit(world, Hit(foe.id, rng.pick(listOf(10.0, 60.0, 200.0)), Cause.BULLET, world.soldier.pos, world.soldier.id, Weapon.INSAS))
    }

    /** He shows himself to some of them and shoots. Nothing kills him, but rounds and grenades hurt and frighten both sides. */
    private fun fight() {
        val soldier = world.soldier
        // Asking for the senses makes them, so both twins must have them before they part.
        Senses.of(world)
        for (foe in world.foes) foe.heading = rng.between(-PI, PI)
        // In a small fight he can stay behind his cover for a long time before anyone comes round it.
        if (small) for (foe in world.foes.drop(3)) foe.hp = 0.0
        repeat(if (small) 1 else 3 + rng.below(3)) {
            val foe = if (small) world.foes[1] else world.foes.filter { it.hostile }.ifEmpty { return }.let(rng::pick)
            val places = List(40) { foe.pos + forward(foe.heading + rng.between(-0.6, 0.6)) * rng.between(5.0, 25.0) }
            val seen = places.filter { it in world.size && isFree(world, it) && canSeeAt(world, foe, Spot(it, Stance.STAND)) }
            // Beside cover he can stay where they last saw him.
            (seen.find { isBesideCover(world, it) } ?: seen.firstOrNull())?.let { soldier.pos = it }
            val input = Input(rng.between(-1.0, 1.0), rng.between(-1.0, 1.0), holdFire = rng.below(2) == 0, stance = rng.pick(Stance.entries))
            repeat(20 + rng.below(60)) {
                soldier.hp = Player.HP
                deadly.step(world, input)
            }
        }
    }

    /** His gun is gone and he does nothing more, so he makes no sound. */
    private fun disappear() = with(world.soldier) {
        for (slot in Slot.entries) if (slot != Slot.KHUKRI) this[slot] = null
        hp = Player.HP
        shelter = null
        action = null
        change = null
        gait = Gait.STILL
        velocity = Vec2(0.0, 0.0)
        aim.target = null
        aim.tapped = null
        aim.watched = null
        aim.seenAt = null
        aim.unsettle()
    }

    private fun canSeeAt(world: World, foe: Foe, spot: Spot): Boolean {
        val heading = foe.heading
        foe.heading = headingOf(spot.at - foe.pos)
        val man = Soldier(SOLDIER, spot.at, Player.HP).also { it.stance = spot.stance }
        return canSee(world, foe, man).also { foe.heading = heading }
    }

    /** No living foe could see him there, whichever way he turns. */
    private fun isHidden(world: World, spot: Spot) = world.foes.none {
        it.hp > 0.0 && (distance(it.pos, spot.at) <= TOO_CLOSE || canSeeAt(world, it, spot))
    }

    private val World.spot get() = Spot(soldier.pos, soldier.stance)

    /** Low places where the last men who saw him expect him, as long as nobody can look behind them. */
    private fun spotsWhereHeWas(): List<Spot> {
        val memories = world.foes.map { Senses.of(world)[it] }.filter { it.lastSeenTick != null }
        val newest = memories.maxOfOrNull { it.lastSeenTick!! } ?: return emptyList()
        val places = memories.filter { it.lastSeenTick!! > newest - TICKS_PER_SECOND }.map { it.lastSeen!! }
        return List(200) { Spot(rng.pick(places) + forward(rng.between(-PI, PI)) * rng.between(0.0, 2.0), rng.pick(listOf(Stance.CROUCH, Stance.PRONE))) }
            .filter { it.at in world.size && isFree(world, it.at) && isBesideCover(world, it.at) }
    }

    private fun hide(world: World, among: List<Spot>, notAt: Vec2? = null): Boolean {
        val first = rng.below(max(1, among.size))
        val spot = among.indices.asSequence().map { among[(first + it) % among.size] }
            .find { (notAt == null || distance(it.at, notAt) > 8.0) && isHidden(world, it) } ?: return false
        world.soldier.pos = spot.at
        world.soldier.stance = spot.stance
        return true
    }

    /** Null when the enemies were honest. */
    fun play() = compare().also {
        dead = FOES - world.foes.count { it.hp > 0.0 }
        gaveUp = world.foes.count { it.hp > 0.0 && it.surrendered }
    }

    private fun compare(): String? {
        fight()
        if (world.status != Status.PLAYING) return null.also { end = End.NOWHERE_TO_HIDE }
        disappear()
        hunted = world.foes.any { it.hostile && Senses.of(world)[it].lastSeen != null }
        val one = world
        val two = world.copy()
        val near = if (small || seed % 2 == 0L) spotsWhereHeWas() else emptyList()
        repeat(if (long) LONG_TICKS else HIDDEN_TICKS) { tick ->
            val stays = tick > 0 && near.isNotEmpty() && isHidden(one, one.spot)
            if (!stays && (tick % STAY == 0 || !isHidden(one, one.spot)) && !hide(one, near) && !hide(one, spots) ||
                (tick % STAY == 0 || !isHidden(two, two.spot)) && !hide(two, spots, one.soldier.pos)
            ) return null.also { end = End.NOWHERE_TO_HIDE }
            val before = one.foes.associate { it.id to it.pos }
            for (twin in listOf(one, two)) {
                twin.soldier.hp = Player.HP
                twin.soldier.aim.target = null
                hidden.step(twin, Input())
            }
            ticks++
            shots += one.events.count { it is Event.Shot }
            walked += one.foes.sumOf { foe -> before[foe.id]?.let { distance(it, foe.pos) } ?: 0.0 }
            val difference = difference(one, two) ?: return@repeat
            if (wasTouched(one, two)) return null.also { end = End.TOUCHED }
            // Somebody really saw him, or walked into him. That he only could see him is no excuse for knowing it.
            if (cameIntoView(one) || cameIntoView(two)) return null.also { end = End.IN_VIEW }
            return "World $seed, tick $tick, he hides at ${one.soldier.pos} or ${two.soldier.pos}: $difference"
        }
        return null
    }

    private fun cameIntoView(world: World) = world.foes.any {
        it.hp > 0.0 && (Senses.of(world)[it].seesNow || distance(it.pos, world.soldier.pos) <= TOO_CLOSE)
    }

    /**
     * A difference may come from something both worlds fired alike, if it came near the place where he hides in one of them. It may
     * hurt or frighten him and use up chance, but no foe may do or know anything because of it.
     */
    private fun wasTouched(one: World, two: World): Boolean {
        val everybody = one.foes.mapTo(hashSetOf()) { it.id }
        if (print(one, everybody, setOf(Senses.NAME)) != print(two, everybody, setOf(Senses.NAME))) return false
        val alike = told(one).zip(told(two)).takeWhile { (a, b) -> a == b }.map { it.first }
        return listOf(one, two).any { world ->
            val man = world.soldier
            alike.any { it is Event.Shot && metresToRound(man.pos, it) <= ROUND_TOUCHES } || world.events.any { hit ->
                hit is Event.Hit && hit.target == man.id && hit.cause == Cause.BLAST && alike.any { it is Event.Noise && it.at == hit.from }
            }
        }
    }

    private fun metresToRound(at: Vec2, shot: Event.Shot): Double {
        val way = shot.to - shot.from
        val along = if (way.length == 0.0) 0.0 else ((at.x - shot.from.x) * way.x + (at.y - shot.from.y) * way.y) / (way.length * way.length)
        return distance(at, between(shot.from, shot.to, along.coerceIn(0.0, 1.0)))
    }

    private fun difference(one: World, two: World): String? {
        val parts = one.parts.keys + two.parts.keys - notesOnHim
        val said = told(one)
        val saidInTwo = told(two)
        if (print(one, null, parts) == print(two, null, parts) && said == saidInTwo && one.rng.copy().next() == two.rng.copy().next()) return null
        val ids = (one.foes + two.foes).map { it.id }.distinct()
        return buildList {
            for (id in ids) if (print(one, setOf(id), emptySet()) != print(two, setOf(id), emptySet())) {
                add("foe $id is ${describe(one.foe(id))} or ${describe(two.foe(id))}")
            }
            for (part in parts) if (print(one, emptySet(), setOf(part)) != print(two, emptySet(), setOf(part))) {
                add("part $part remembers something else")
            }
            if (said != saidInTwo) {
                val at = said.zip(saidInTwo).count { (a, b) -> a == b }
                add("the events are ${said.getOrNull(at)} or ${saidInTwo.getOrNull(at)}")
            }
            if (one.rng.copy().next() != two.rng.copy().next()) add("chance was asked another number of times")
        }.ifEmpty { listOf("items, cover or civilians differ") }.joinToString("; ")
    }

    private fun describe(foe: Foe?) = foe?.run { "$kind at $pos facing $heading, $posture $stance, aiming $aiming, health $hp${if (surrendered) ", gave up" else ""}" }

    /** What he does and feels himself may differ. */
    private fun told(world: World) = world.events.filter { it !is Event.Step || it.who != world.soldier.id }

    /** Everything in the world except the soldier. */
    private fun print(world: World, foes: Set<Long>?, parts: Set<String>) = with(world) {
        World(
            seed, size, Soldier(SOLDIER, Vec2(0.0, 0.0), 1.0), if (foes == null) nextId else 0, this.foes.filter { foes == null || it.id in foes }, civilians,
            if (foes == null) items else emptyList(), if (foes == null) cover else emptyList(),
        ).also { copy -> copy.parts += this.parts.filterKeys { it in parts } }.fingerprint()
    }
}
