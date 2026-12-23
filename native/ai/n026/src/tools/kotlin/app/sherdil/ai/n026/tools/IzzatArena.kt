package app.sherdil.ai.n026.tools

import app.sherdil.ai.n026.Deed
import app.sherdil.ai.n026.DeedKind
import app.sherdil.ai.n026.Harmed
import app.sherdil.ai.n026.Izzat
import app.sherdil.ai.n026.Morale
import app.sherdil.ai.n026.Surrendered
import app.sherdil.ai.n026.izzatAfter
import app.sherdil.ai.pressure.Exploded
import app.sherdil.ai.pressure.throwGrenade
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Guard
import app.sherdil.rules.Hit
import app.sherdil.rules.Holding
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.distance
import app.sherdil.rules.distanceToLine
import app.sherdil.rules.guard
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus

private const val SEEDS = 30L
private const val BURST_TICKS = 200

private const val PRISONER = 5L
private const val BESIDE = 6L
private const val BEHIND = 7L
private val SOLDIER_AT = Vec2(50.0, 50.0)

/** The lines to the men beside and behind him pass the prisoner at 1.25 and 0.9 metres. Within one metre the soldier holds his fire. */
private val PLACES = mapOf(PRISONER to Vec2(51.25, 45.0), BESIDE to Vec2(50.0, 44.0), BEHIND to Vec2(54.2, 40.6))

/** A round this near to the prisoner counts. */
private const val CLOSE = 1.5

/** The launchers are no part of this. They never fire by themselves, and their blast is no aimed round. */
private val GUNS = Weapon.entries.filter { it.firstMode != null && it.rpm > 0.0 }

/** What the player's finger does while the gun fires by itself. For blind fire he ducks behind sandbags. */
private enum class Finger(val on: Long?) { NONE(null), BLIND(null), ON_THE_PRISONER(PRISONER), ON_THE_MAN_BEHIND_HIM(BEHIND) }

/** The soldier's guns and his blade never hurt a man who gave up. His grenade does, and it costs him. */
internal fun izzatArena(): String {
    val close = sortedMapOf<String, Int>()
    var held = 0
    for (seed in 1..SEEDS) {
        for (gun in GUNS) for (finger in Finger.entries) {
            val burst = burst(seed, gun, finger)
            val name = "Seed $seed, ${gun.id}, finger $finger"
            if (finger == Finger.ON_THE_MAN_BEHIND_HIM) check(burst.held > 0) { "$name: he never held his fire for the prisoner" }
            else close.merge("${gun.id} $finger", burst.close, Int::plus)
            held += burst.held
        }
        sentStraightAtHim(seed)
        grenade(seed)
    }
    println("Rounds that flew past him within $CLOSE m: " + close.entries.joinToString { (how, rounds) -> "$how: $rounds" })
    check(close.values.all { it > 0 }) { "Not every gun sent a round near the prisoner, so this proves nothing" }
    println("Ticks in which the soldier held his fire for him: $held")
    println("Grenades that hurt him: $SEEDS, and izzat 75 after each")
    return "checked $SEEDS"
}

/** His squad falls and he gives up five metres from the soldier. Two others stand their ground beside and behind him. */
private fun prisonerScene(seed: Long): Scene {
    val men = listOf(
        ScenarioFoe(1, FoeKind.SARDAR, Vec2(35.0, 30.0)), ScenarioFoe(2, FoeKind.BANDOOKCHI, Vec2(38.0, 28.0)),
        ScenarioFoe(3, FoeKind.BANDOOKCHI, Vec2(62.0, 28.0)), ScenarioFoe(4, FoeKind.BANDOOKCHI, Vec2(65.0, 30.0)),
        ScenarioFoe(PRISONER, FoeKind.BANDOOKCHI, PLACES.getValue(PRISONER)),
        ScenarioFoe(BESIDE, FoeKind.BHAARI, PLACES.getValue(BESIDE)), ScenarioFoe(BEHIND, FoeKind.BHAARI, PLACES.getValue(BEHIND)),
    )
    val plan = SquadPlan(listOf(PlannedSquad(1, (1L..5L).toList()), PlannedSquad(2, listOf(BESIDE, BEHIND))))
    val scenario = Scenario("izzat", Size(100.0, 100.0), soldier = SOLDIER_AT, foes = men, setups = listOf(plan))
    val scene = Scene(scenario.world(seed, Options(autoReload = true)), ::standStill)
    // They all have to outlast every gun.
    for (man in listOf(BESIDE, BEHIND)) scene.world.foe(man)!!.hp = 1e6
    scene.world.soldier.hp = 1e6
    for (foe in scene.world.foes) foe.heading = headingOf(SOLDIER_AT - foe.pos)
    var ticks = 0
    while (Surrendered(PRISONER) !in scene.world.events) {
        check(ticks++ < 60) { "Seed $seed: nobody gave up at morale ${scene.morale}" }
        // The player's finger is on him while he can still fight.
        scene.step(Input(tap = PRISONER, holdFire = true)) {
            // First they have to know of him.
            if (ticks == 30) for (man in 1L..4L) scene.kill(man)
        }
    }
    return scene
}

/** Nobody leaves his place, so every line stays as it was drawn. */
private fun standStill(world: World) {
    for ((man, place) in PLACES) world.foe(man)?.run {
        pos = place
        velocity = Vec2(0.0, 0.0)
    }
}

private class Burst(val close: Int, val held: Int)

/**
 * The gun fires by itself for some seconds. The men stand where even the shotgun does so: at six metres its chance is 0.92, and it
 * fires from 0.45 on.
 */
private fun burst(seed: Long, gun: Weapon, finger: Finger): Burst {
    val scene = prisonerScene(seed)
    val world = scene.world
    with(world.soldier) {
        for (slot in listOf(Slot.LONG0, Slot.LONG1, Slot.SIDE)) this[slot] = null
        hand = if (gun == Weapon.PISTOL) Slot.SIDE else Slot.LONG0
        this[hand] = world.newGun(gun)
        gun.calibre?.let { ammo.add(it, it.carry) }
    }
    // Two gunmen who aim by turns keep a slow gun turning between them: the sniper's rifle needs 1.6 s to settle, and never fired in 6 s
    // at a chance of 0.9. So the second one is there only when the finger is on him.
    if (finger != Finger.ON_THE_MAN_BEHIND_HIM) world.foes.removeAll { it.id == BEHIND }
    val blind = finger == Finger.BLIND
    if (blind) world.addCover(CoverKind.SANDBAG_WALL, Shape.Box(48.0, 49.0, 4.0, 0.4))
    val hp = world.foe(PRISONER)!!.hp
    var close = 0
    var held = 0
    repeat(BURST_TICKS) { now ->
        scene.step(Input(tap = finger.on.takeIf { now % 2 == 0 }, aad = blind, blind = blind))
        for (shot in world.events.filterIsInstance<Event.Shot>().filter { it.who == world.soldier.id }) {
            check((world.soldier.guard == Guard.DUCKED) == blind) { "Seed $seed, ${gun.id}, finger $finger: he fired while ${world.soldier.guard}" }
            check(shot.target == BESIDE) { "Seed $seed, ${gun.id}, finger $finger: he fired at man ${shot.target}" }
            // Where the rounds of this tick really ended, and not where he aimed.
            val ends = world.events.mapNotNull {
                when (it) {
                    is Event.Miss -> if (it.who == shot.who) it.at else null
                    is Event.Hit -> if (it.who == shot.who) it.at else null
                    else -> null
                }
            }
            check(ends.isNotEmpty()) { "Seed $seed, ${gun.id}, finger $finger: a round ended nowhere" }
            if (ends.any { distanceToLine(PLACES.getValue(PRISONER), shot.from, it) <= CLOSE }) close++
        }
        check(world.soldier.aim.target != PRISONER) { "Seed $seed, ${gun.id}, finger $finger: he aims at the prisoner" }
        if (world.soldier.holding == Holding.PRISONER) held++
        spared(seed, "${gun.id}, finger $finger", scene, hp)
    }
    return Burst(close, held)
}

/** Even a round or a blade that is sent straight at him does nothing. The same one hurts the man beside him. */
private fun sentStraightAtHim(seed: Long) {
    val scene = prisonerScene(seed)
    val world = scene.world
    val hp = world.foe(PRISONER)!!.hp
    fun both(what: String, deed: (Long) -> Unit) {
        val before = world.foe(BESIDE)!!.hp
        scene.step(Input(holdFire = true)) { for (man in listOf(PRISONER, BESIDE)) deed(man) }
        check(world.foe(BESIDE)!!.hp < before) { "Seed $seed: the $what did not even hurt a standing man" }
        spared(seed, "$what straight at him", scene, hp)
    }
    for (gun in GUNS) both(gun.id) { scene.shoot(it, gun) }
    both("blade") { applyHit(world, Hit(it, Weapon.KHUKRI.damage, Cause.BLADE, world.soldier.pos, by = world.soldier.id, weapon = Weapon.KHUKRI)) }
}

private fun spared(seed: Long, by: String, scene: Scene, hp: Double) {
    val man = scene.world.foe(PRISONER)
    check(man?.hp == hp && man.surrendered) { "Seed $seed, $by: the prisoner went from $hp to ${man?.hp}, hands up ${man?.surrendered}" }
    check(scene.world.events.none { it is Event.Hit && it.target == PRISONER }) { "Seed $seed, $by: a hit on the prisoner" }
    check(Morale.of(scene.world).deeds.isEmpty() && Harmed(PRISONER) !in scene.world.events) { "Seed $seed, $by: ${Morale.of(scene.world).deeds}" }
}

private fun grenade(seed: Long) {
    val scene = prisonerScene(seed)
    val world = scene.world
    val hp = world.foe(PRISONER)!!.hp
    scene.step(Input(holdFire = true)) { throwGrenade(world, world.soldier.id, world.soldier.pos, PLACES.getValue(PRISONER)) }
    var ticks = 0
    while (world.events.none { it is Exploded }) {
        check(ticks++ < 300) { "Seed $seed: the grenade never went off" }
        scene.step(Input(holdFire = true))
    }
    check(world.foe(PRISONER)!!.hp < hp) { "Seed $seed: the grenade landed ${distance(world.events.filterIsInstance<Exploded>().single().at, PLACES.getValue(PRISONER))} m away and did not hurt him" }
    val deeds = Morale.of(world).deeds
    val izzat = izzatAfter(Izzat.START, deeds)
    check(deeds == listOf(Deed(PRISONER, DeedKind.HARM)) && izzat == 75) { "Seed $seed: izzat $izzat after $deeds" }
    check(Harmed(PRISONER) in world.events) { "Seed $seed: the grenade hurt him, and nobody was told" }
}
