package app.sherdil.ai.senses

import app.sherdil.rules.*
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.test.fail

private const val MAP = 90.0
private const val SOLDIER = 0L
private const val FOES = 8
private const val HIDDEN_TICKS = 240

/** He changes his place this often, so a foe who only looks now and then is caught as well. */
private const val STAY = 5

/** A foe this near could bump into him or hear him, so no hiding place is so close. */
private const val TOO_CLOSE = 3.0

/** A round that passes nearer than this may frighten him or hit him, and that is no cheat. */
private const val ROUND_TOUCHES = 4.0

/** What the paired worlds contained. It shows that a pass was not an empty one. */
data class TwinReport(
    val worlds: Int, val ticks: Int, val shots: Int, val metresWalked: Int,
    /** Worlds that ended early because he came into view, or because something fired at an old place touched him. */
    val cameIntoView: Int, val touched: Int,
)

/**
 * Proves that enemies under these rules never cheat. Many random worlds begin with a fight. Then the soldier disappears,
 * and each world is played twice. The two differ only in where he hides, so everything else must stay exactly the same: every foe,
 * every other thing, every part, every draw of chance and every event.
 *
 * Arrange may add to a scenario before its world is built, such as a squad plan. The foes in it have the ids 1 to 8.
 */
fun assertNoCheating(rules: Rules, worlds: Int = 60, arrange: (Scenario) -> Scenario = { it }): TwinReport {
    val pairs = (1L..worlds).map { Twins(rules, it, arrange) }
    val cheats = pairs.mapNotNull { it.play() }
    val report = TwinReport(
        worlds, pairs.sumOf { it.ticks }, pairs.sumOf { it.shots }, pairs.sumOf { it.walked }.toInt(),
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

private class Twins(private val rules: Rules, private val seed: Long, arrange: (Scenario) -> Scenario) {
    private val rng = Rng(seed * 7919)
    private val world = arrange(scenario()).world(seed)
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
            ScenarioFoe(it + 1L, rng.pick(FoeKind.entries), free(), routine)
        }
        return bare.copy(
            soldier = free(), foes = foes, weather = rng.pick(Weather.entries), lamps = List(rng.below(3)) { somewhere() },
        )
    }

    /** Outside every piece of cover, and a tiny push that meets nothing means that nothing touches him either. */
    private fun isFree(world: World, at: Vec2) = world.cover.none { at in it.shape } && !slide(world, at, Vec2(1e-6, 0.0)).bumped

    /** He shows himself to some of them and shoots. Nothing kills him, but rounds and grenades hurt and frighten both sides. */
    private fun fight() {
        val soldier = world.soldier
        for (foe in world.foes) foe.heading = rng.between(-PI, PI)
        repeat(3 + rng.below(3)) {
            val foe = world.foes.filter { it.hostile }.ifEmpty { return }.let(rng::pick)
            val places = List(12) { foe.pos + forward(foe.heading + rng.between(-0.6, 0.6)) * rng.between(5.0, 25.0) }
            places.find { it in world.size && isFree(world, it) && canSeeAt(world, foe, Spot(it, Stance.STAND)) }?.let { soldier.pos = it }
            val input = Input(rng.between(-1.0, 1.0), rng.between(-1.0, 1.0), holdFire = rng.below(2) == 0, stance = rng.pick(Stance.entries))
            repeat(20 + rng.below(60)) {
                soldier.hp = Player.HP
                rules.step(world, input)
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
        aim.tappedAt = null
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

    private fun hide(world: World, notAt: Vec2?): Boolean {
        val first = rng.below(max(1, spots.size))
        val spot = spots.indices.asSequence().map { spots[(first + it) % spots.size] }
            .find { (notAt == null || distance(it.at, notAt) > 8.0) && isHidden(world, it) } ?: return false
        world.soldier.pos = spot.at
        world.soldier.stance = spot.stance
        return true
    }

    /** Null when the enemies were honest. */
    fun play(): String? {
        fight()
        if (world.status != Status.PLAYING) return null.also { end = End.NOWHERE_TO_HIDE }
        disappear()
        hunted = world.foes.any { it.hostile && Senses.of(world)[it].lastSeen != null }
        val one = world
        val two = world.copy()
        repeat(HIDDEN_TICKS) { tick ->
            if (tick % STAY == 0 || !isHidden(one, one.spot) || !isHidden(two, two.spot)) {
                if (!hide(one, null) || !hide(two, one.soldier.pos)) return null.also { end = End.NOWHERE_TO_HIDE }
            }
            val before = one.foes.associate { it.id to it.pos }
            for (twin in listOf(one, two)) {
                twin.soldier.hp = Player.HP
                twin.soldier.aim.target = null
                rules.step(twin, Input())
            }
            ticks++
            shots += one.events.count { it is Event.Shot }
            walked += one.foes.sumOf { foe -> before[foe.id]?.let { distance(it, foe.pos) } ?: 0.0 }
            val difference = difference(one, two) ?: return@repeat
            if (wasTouched(one, two)) return null.also { end = End.TOUCHED }
            // They walk after they look, so one of them may only now have come round the corner.
            if (!isHidden(one, one.spot) || !isHidden(two, two.spot)) return null.also { end = End.IN_VIEW }
            return "World $seed, tick $tick, he hides at ${one.soldier.pos} or ${two.soldier.pos}: $difference"
        }
        return null
    }

    /** A difference may come from something both worlds fired alike, if it came near the place where he hides in one of them. */
    private fun wasTouched(one: World, two: World): Boolean {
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
        val said = told(one)
        val saidInTwo = told(two)
        if (print(one) == print(two) && said == saidInTwo && one.rng.copy().next() == two.rng.copy().next()) return null
        val ids = (one.foes + two.foes).map { it.id }.distinct()
        return buildList {
            for (id in ids) if (print(one, setOf(id), emptySet()) != print(two, setOf(id), emptySet())) {
                add("foe $id is ${describe(one.foe(id))} or ${describe(two.foe(id))}")
            }
            for (part in one.parts.keys + two.parts.keys) if (print(one, emptySet(), setOf(part)) != print(two, emptySet(), setOf(part))) {
                add("part $part remembers something else")
            }
            if (said != saidInTwo) {
                val at = said.zip(saidInTwo).count { (a, b) -> a == b }
                add("the events are ${said.getOrNull(at)} or ${saidInTwo.getOrNull(at)}")
            }
            if (one.rng.copy().next() != two.rng.copy().next()) add("chance was asked another number of times")
        }.ifEmpty { listOf("cover, items or civilians differ") }.joinToString("; ")
    }

    private fun describe(foe: Foe?) = foe?.run { "$kind at $pos facing $heading, $posture $stance, aiming $aiming, health $hp" }

    /** What he does and feels himself may differ. */
    private fun told(world: World) = world.events.filter { it !is Event.Step || it.who != world.soldier.id }

    /** Everything in the world except the soldier. */
    private fun print(world: World, foes: Set<Long>? = null, parts: Set<String>? = null) = with(world) {
        World(
            seed, size, Soldier(SOLDIER, Vec2(0.0, 0.0), 1.0), nextId, this.foes.filter { foes == null || it.id in foes }, civilians,
            if (foes == null && parts == null) items else emptyList(), if (foes == null && parts == null) cover else emptyList(),
        ).also { copy -> copy.parts += this.parts.filterKeys { parts == null || it in parts } }.fingerprint()
    }
}
