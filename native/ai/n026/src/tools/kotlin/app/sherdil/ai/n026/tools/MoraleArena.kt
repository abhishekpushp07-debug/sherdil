package app.sherdil.ai.n026.tools

import app.sherdil.ai.n026.Escaped
import app.sherdil.ai.n026.Surrendered
import app.sherdil.ai.pressure.Exploded
import app.sherdil.ai.pressure.throwGrenade
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.raise
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.ai.squads.arrive
import app.sherdil.ai.squads.expectSquad
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.applyHit
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import kotlin.math.abs

/** Ticks to wait for something that must happen. */
private const val PATIENCE = 900

private const val STORIES = 20L

/** Eight men, and what each blow leaves of their morale. They fight the soldier, unless they know nothing of him. */
private class Ledger(val name: String, leader: FoeKind, fights: Boolean = true) {
    val men = (1L..8L).toList()
    val scene: Scene
    val world get() = scene.world

    init {
        val foes = men.map { ScenarioFoe(it, if (it == 1L) leader else FoeKind.BANDOOKCHI, Vec2(45.0 + it, 35.0)) }
        val at = if (fights) Vec2(50.0, 50.0) else Vec2(99.0, 99.0)
        val scenario = Scenario("morale", Size(100.0, 100.0), soldier = at, foes = foes, setups = listOf(SquadPlan(listOf(PlannedSquad(1, men)))))
        scene = Scene(scenario.world(seed = 1))
        world.soldier.hp = 1e6
        if (fights) for (foe in world.foes) {
            foe.heading = headingOf(world.soldier.pos - foe.pos)
            raise(world, foe, Notice.SEEN, world.soldier.pos)
        }
        repeat(3) { scene.step() }
        check(scene.morale == 100.0) { "$name starts at ${scene.morale}" }
    }

    /** Lands one blow. Then, in a fight, nobody may find his nerve again for a second. */
    fun blow(what: String, expected: Double, waits: Boolean = true, land: () -> Unit) {
        val before = scene.morale
        land()
        val after = scene.morale
        println("%-13s %-28s %6.2f -> %6.2f, expected %6.2f".format(name, what, before, after, expected))
        check(abs(after - expected) < 1e-9) { "$name, $what: $after, not $expected" }
        if (waits) repeat(30) { scene.step() }
        check(scene.morale == after) { "$name went from $after to ${scene.morale} by itself in the middle of the fight" }
        blows += what
    }

    val blows = mutableListOf<String>()

    fun until(what: String, happened: (Event) -> Boolean) {
        var ticks = 0
        do {
            check(ticks++ < PATIENCE) { "$name: $what never happened" }
            scene.step()
        } while (world.events.none(happened))
    }

    /** A real round kills him, however tough the scene had made him. */
    fun death(man: Long) = scene.step {
        with(world.foe(man)!!) { hp = kind.hp }
        scene.kill(man)
    }

    fun grenade() {
        scene.step { throwGrenade(world, world.soldier.id, world.soldier.pos, Vec2(47.0, 35.0)) }
        until("the blast") { it is Exploded }
    }

    /** Real men of a new squad come in close by. */
    fun arrival() = scene.step { arrive(world, expectSquad(world, listOf(FoeKind.BANDOOKCHI), world.soldier.pos, emptyList()), listOf(Vec2(45.0, 20.0))) }
}

internal fun moraleArena(): String {
    val plain = Ledger("eight men", FoeKind.BANDOOKCHI)
    with(plain) {
        blow("a man falls", 90.0) { death(8) }
        // The rest have to live through what follows.
        for (man in men.dropLast(1)) world.foe(man)!!.hp = 1e6
        blow("hit from a second side", 80.0) {
            world.soldier.pos = Vec2(64.0, 35.0)
            scene.step { scene.shoot(7) }
        }
        blow("a grenade among them", 70.0) { grenade() }
        blow("help arrives", 95.0) { arrival() }
    }
    val leaving = Ledger("losing heart", FoeKind.BANDOOKCHI)
    with(leaving) {
        for (fallen in 1..6) blow("man $fallen of eight falls", 100.0 - 10 * fallen) { death(9L - fallen) }
        blow("a grenade beside them", 30.0, waits = false) { grenade() }
        blow("one gets away or gives up", 25.0, waits = false) { until("a man leaving") { it is Escaped || it is Surrendered } }
    }
    val led = Ledger("led", FoeKind.SARDAR)
    with(led) {
        for ((fallen, man) in (8L downTo 2L).withIndex()) {
            blow("man ${fallen + 1} of eight falls", if (fallen < 6) 90.0 - 10 * fallen else 31.0) { death(man) }
        }
        blow("help arrives", 56.0) { arrival() }
        blow("the leader falls", 16.0) { death(1) }
    }
    val headless = Ledger("leaderless", FoeKind.SARDAR)
    headless.blow("the leader falls first", 60.0) { headless.death(1) }
    val quiet = Ledger("left in peace", FoeKind.BANDOOKCHI, fights = false)
    with(quiet) {
        blow("a silent death", 90.0) { scene.step { applyHit(world, Hit(8, 1000.0, Cause.FALL, world.foe(8)!!.pos, by = null)) } }
        blow("ten quiet seconds in all", 90.0, waits = false) { repeat(270) { scene.step() } }
        blow("one second later", 91.0, waits = false) { repeat(30) { scene.step() } }
    }
    val blows = listOf(plain, leaving, led, headless, quiet).sumOf { it.blows.size }
    check(blows >= 20) { "Only $blows blows" }

    val stories = (1..STORIES).map(::Story)
    val faults = stories.flatMap { it.faults }
    check(faults.isEmpty()) { "The shared scene: ${faults.joinToString("; ")}" }
    val (lives, breaks, givesUp) = listOf(stories.count { it.lives }, stories.count { it.breaks }, stories.count { it.gaveUpAfter != null })
    println("The shared scene on $STORIES seeds. The soldier lives: $lives. The squad breaks: $breaks. The man near him gives up: $givesUp.")
    check(breaks > 0 && givesUp > 0) { "Nobody broke, or nobody gave up, so the scene proves nothing" }
    return "checked $blows blows and $STORIES stories"
}
