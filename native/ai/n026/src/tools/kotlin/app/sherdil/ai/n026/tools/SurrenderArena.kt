package app.sherdil.ai.n026.tools

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.n026.Escaped
import app.sherdil.ai.n026.NerveLevel
import app.sherdil.ai.n026.NerveLost
import app.sherdil.ai.n026.Surrendered
import app.sherdil.ai.n026.TookUpArms
import app.sherdil.ai.pressure.throwGrenade
import app.sherdil.ai.squads.EntryKind
import app.sherdil.ai.squads.EntryPoint
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.rules.Calibre
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Posture
import app.sherdil.rules.Rng
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.hostile
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times

private const val SEEDS = 50L

/**
 * A squad breaks within a minute, and the rest goes on for a minute and a half. Whoever runs has 45 seconds, because a Bhaari walks
 * 1.6 metres in one and may first have to come round the wall.
 */
private const val FIGHT_TICKS = 60 * 30
private const val RUN_TICKS = 45 * 30
private const val AFTER_TICKS = 90 * 30

/** The rules in this arena's own words: metres to give up in, metres to watch from, and ticks alone before he takes up arms. */
private const val NEAR_ENOUGH = 20.0
private const val WATCHED_FROM = 15.0
private const val ALONE = 40 * 30

private val HOME = Vec2(50.0, 60.0)

/** The one thing here that nobody sees over, and the place behind it. */
private val WALL = Shape.Box(53.0, 57.0, 7.0, 0.5)
private val BEHIND_WALL = Vec2(56.5, 58.5)

/** Eight men in the open or behind crates, nine to nineteen metres from the soldier. A high wall stands beside him. */
private fun closeFight(seed: Long): Scenario {
    val rng = Rng(seed)
    val kinds = listOf(FoeKind.SARDAR, FoeKind.BHAARI, FoeKind.GOLABAAZ, FoeKind.PEHREDAR)
    val men = List(8) {
        val at = HOME + forward(rng.between(-1.1, 1.1)) * rng.between(9.0, 19.0)
        ScenarioFoe(it + 1L, kinds.getOrElse(it) { FoeKind.BANDOOKCHI }, at)
    }
    val crates = List(6) { Shape.Box(rng.between(35.0, 64.0), rng.between(42.0, 54.0), 1.5, 1.0) }
        .filter { crate -> men.none { distance(it.pos, Vec2(crate.x + 0.75, crate.y + 0.5)) < 1.8 } }
    val plan = SquadPlan(listOf(PlannedSquad(1, men.map { it.id })), listOf(EntryPoint(1, Vec2(50.0, 14.0), EntryKind.DOOR)))
    return Scenario("surrender", Size(100.0, 100.0), soldier = HOME, 
        cover = crates.map { ScenarioCover(CoverKind.CRATE, it) } + ScenarioCover(CoverKind.BRICK_WALL, WALL),
        foes = men, setups = listOf(plan))
}

/** One fight, what became of everybody, and what was against the rules. */
private class Surrenders(private val seed: Long) {
    private val scene = Scene(closeFight(seed).world(seed, Options(autoReload = true)), ::noteCover)
    private val world = scene.world
    val faults = mutableListOf<String>()
    val fled = mutableListOf<Long>()
    val gaveUp = mutableListOf<Long>()
    val armedAgain = mutableListOf<Long>()

    /**
     * Who was still in cover in this tick, after his own turn. He may stand up now and give up in the next tick. Whoever lays down his
     * gun stands up at once, so afterwards it is too late to ask.
     */
    private val inCover = mutableSetOf<Long>()

    /** Where each prisoner stands, and for how many ticks nobody has watched him. */
    private val places = mutableMapOf<Long, Vec2>()
    private val alone = mutableMapOf<Long, Int>()

    init {
        // He has to live through the fight and never runs out of rounds, because this is about them.
        world.soldier.hp = 1e6
        var brokenAt: Long? = null
        while (brokenAt == null) {
            check(world.tick < FIGHT_TICKS) { "Seed $seed: the squad never broke, at morale ${scene.morale}" }
            world.soldier.ammo.add(Calibre.MM556, Calibre.MM556.carry)
            // He stands and fires by himself, and changes his place for one second in four. After five seconds one heavy round in each
            // second also finds the nearest man he sees. When he sees nobody he goes to look for them. On every other seed he throws a
            // grenade at them.
            val target = world.foes.filter { it.hostile && it.id in world.visible }.minByOrNull { distance(it.pos, world.soldier.pos) }
            step(if (target == null) towardsThem() else Input(mx = when (world.tick / 30 % 8) { 3L -> 1.0; 7L -> -1.0; else -> 0.0 })) {
                if (target != null && world.tick >= 150 && world.tick % 30 == 0L) scene.shoot(target.id, Weapon.DMR)
                if (target != null && world.tick == 90L && seed % 2 == 0L) throwGrenade(world, world.soldier.id, world.soldier.pos, target.pos)
            }
            if (NerveLost(1, NerveLevel.BROKEN) in world.events) brokenAt = world.tick
        }
        repeat(AFTER_TICKS) { now ->
            step(after(now))
            if (now == RUN_TICKS) for (foe in world.foes) if (foe.hostile && foe.id !in armedAgain) fault("Man ${foe.id} neither left nor gave up")
        }
    }

    private fun towardsThem(): Input {
        val man = world.foes.filter { it.hostile }.minByOrNull { distance(it.pos, world.soldier.pos) } ?: return Input()
        return towards(man.pos)
    }

    private fun towards(place: Vec2): Input {
        val here = world.soldier.pos
        val corner = findPath(gridOf(world), here, place)?.points?.find { distance(it, here) > 0.2 } ?: return Input()
        val way = (corner - here) * (1 / distance(corner, here))
        return Input(mx = way.x, my = way.y)
    }

    /**
     * On a quarter of the seeds he stays. On another he goes away at once and does not come back. On the third he goes away, returns
     * after some seconds to look at them, and leaves again. On the last he steps behind the wall, where he is near and sees nobody.
     */
    private fun after(now: Int): Input {
        if (seed % 4 == 3L) return towards(BEHIND_WALL).copy(holdFire = true)
        val y = world.soldier.pos.y
        val away = when (seed % 4) {
            0L -> false
            1L -> true
            else -> now !in 600..1000
        }
        return Input(my = if (away && y < 95.0) 1.0 else if (!away && y > HOME.y) -1.0 else 0.0, holdFire = true)
    }

    private fun noteCover(world: World) {
        inCover.clear()
        for (foe in world.foes) if (foe.hostile && foe.posture != Posture.OPEN) inCover += foe.id
    }

    private fun fault(what: String) {
        faults += "seed $seed, tick ${world.tick}: $what"
    }

    private fun step(input: Input, deed: () -> Unit = {}) {
        scene.step(input, deed)
        for (event in world.events) when (event) {
            is Escaped -> fled += event.who
            is Surrendered -> surrendered(event.who)
            is TookUpArms -> tookUpArms(event.who)
            is Event.Shot -> if (event.who in places) fault("Man ${event.who} fired with his hands up")
            else -> {}
        }
        for ((man, place) in places.toList()) prisoner(man, place)
    }

    private fun surrendered(who: Long) {
        gaveUp += who
        val foe = world.foe(who) ?: return fault("Man $who gave up and is not there")
        val metres = distance(foe.pos, world.soldier.pos)
        if (metres > NEAR_ENOUGH) fault("Man $who gave up $metres m away")
        if (who in inCover) fault("Man $who gave up in cover")
        if (foe.kind == FoeKind.BHAARI) fault("Man $who is a Bhaari and gave up")
        places[who] = foe.pos
        // The tick in which he gives up does not count.
        alone[who] = -1
    }

    private fun tookUpArms(who: Long) {
        armedAgain += who
        // The tick in which he does it is the last one alone.
        val ticks = (alone[who] ?: return fault("Man $who took up arms and was no prisoner")) + 1
        if (isWatched(world.foe(who)!!.pos, who)) fault("Man $who took up arms while the soldier watched him")
        if (ticks < ALONE) fault("Man $who took up arms after $ticks ticks alone")
        places -= who
        alone -= who
    }

    private fun isWatched(at: Vec2, who: Long) = distance(at, world.soldier.pos) <= WATCHED_FROM && lineOfSight(world, world.soldier, world.foe(who)!!)

    private fun prisoner(man: Long, place: Vec2) {
        val foe = world.foe(man)
        if (foe == null || foe.hp <= 0.0) {
            places -= man
            return
        }
        if (foe.pos != place) fault("Man $man walked with his hands up")
        if (foe.aiming || !foe.surrendered) fault("Man $man acts again without a word")
        val ticks = if (isWatched(place, man)) 0 else alone.getValue(man) + 1
        alone[man] = ticks
        // His gun lies where he stands.
        if (ticks > ALONE && world.items.any { it.gun != null && distance(it.pos, place) < 0.01 }) fault("Man $man still waits after $ticks ticks alone")
    }

    override fun toString() = "seed $seed: fell ${world.foes.count { it.hp <= 0.0 }}, fled $fled, gave up $gaveUp, took up arms $armedAgain"
}

internal fun surrenderArena(): String {
    println("Staged: the soldier cannot fall and never runs out, and after five seconds one sure round a second finds the nearest man he sees.")
    val fights = (1..SEEDS).map(::Surrenders)
    println(fights.joinToString("\n"))
    val faults = fights.flatMap { it.faults }
    check(faults.isEmpty()) { "${faults.size} faults. ${faults.take(8).joinToString("; ")}" }
    val both = fights.count { it.gaveUp.isNotEmpty() && it.armedAgain.isNotEmpty() }
    check(both > 0) { "No seed shows both a surrender and a man who takes up arms again" }
    check(fights.any { it.fled.isNotEmpty() }) { "Nobody ever fled" }
    return "checked $SEEDS seeds: ${fights.sumOf { it.fled.size }} fled, ${fights.sumOf { it.gaveUp.size }} gave up, ${fights.sumOf { it.armedAgain.size }} took up arms again, both on $both seeds"
}
