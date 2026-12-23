package app.sherdil.ai.n026.tools

import app.sherdil.ai.n026.Escaped
import app.sherdil.ai.n026.NerveLevel
import app.sherdil.ai.n026.NerveLost
import app.sherdil.ai.n026.Surrendered
import app.sherdil.ai.n026.breakOff
import app.sherdil.ai.pressure.Exploded
import app.sherdil.ai.pressure.throwGrenade
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.raise
import app.sherdil.ai.squads.EntryKind
import app.sherdil.ai.squads.EntryPoint
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.ai.squads.arrive
import app.sherdil.ai.squads.expectSquad
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.applyHit
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import kotlin.math.abs

/** Ticks to wait for something that must happen. */
private const val PATIENCE = 900

private const val STORIES = 20L

/** The only way out of a ledger's scene, shut in by four walls. */
private val SHUT = Vec2(80.0, 80.0)
private val HUT = listOf(Shape.Box(77.0, 77.0, 6.0, 0.5), Shape.Box(77.0, 82.5, 6.0, 0.5), Shape.Box(77.0, 77.0, 0.5, 6.0), Shape.Box(82.5, 77.0, 0.5, 6.0))

/** Eight men or fewer, and what each blow leaves of their morale. They fight the soldier, unless they know nothing of him. */
private class Ledger(val name: String, leader: FoeKind, fights: Boolean = true, size: Long = 8, shut: Boolean = false) {
    val men = (1L..size).toList()
    val scene: Scene
    val world get() = scene.world

    init {
        val foes = men.map { ScenarioFoe(it, if (it == 1L) leader else FoeKind.BANDOOKCHI, Vec2(45.0 + it, 35.0)) }
        val at = if (fights) Vec2(50.0, 50.0) else Vec2(99.0, 99.0)
        val scenario = Scenario(
            "morale", Size(100.0, 100.0), soldier = at, foes = foes,
            cover = if (shut) HUT.map { ScenarioCover(CoverKind.BRICK_WALL, it) } else emptyList(),
            setups = listOf(SquadPlan(listOf(PlannedSquad(1, men)), if (shut) listOf(EntryPoint(1, SHUT, EntryKind.DOOR)) else emptyList())),
        )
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

    /** He is told to go, finds no way out and stands fifteen metres from the soldier, so he gives up. */
    fun surrender(man: Long) {
        breakOff(world, world.foe(man)!!, SHUT)
        scene.step()
        check(Surrendered(man) in world.events) { "$name: man $man did not give up" }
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
        blow("one gets away", 25.0, waits = false) { until("a man leaving") { it is Escaped } }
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
    // Of four men each is worth twice as much, so a share cannot be taken for a fixed amount.
    val four = Ledger("four men", FoeKind.BANDOOKCHI, size = 4, shut = true)
    with(four) {
        blow("a man falls", 80.0) { death(4) }
        blow("one of them gives up", 70.0) { surrender(3) }
    }
    val given = Ledger("led, four men", FoeKind.SARDAR, size = 4, shut = true)
    given.blow("the leader gives up", 60.0) { given.surrender(1) }
    val quiet = Ledger("left in peace", FoeKind.BANDOOKCHI, fights = false)
    with(quiet) {
        blow("a silent death", 90.0) { scene.step { applyHit(world, Hit(8, 1000.0, Cause.FALL, world.foe(8)!!.pos, by = null)) } }
        blow("ten quiet seconds in all", 90.0, waits = false) { repeat(270) { scene.step() } }
        blow("one second later", 91.0, waits = false) { repeat(30) { scene.step() } }
    }
    val blows = listOf(plain, leaving, led, headless, four, given, quiet).sumOf { it.blows.size }
    check(blows >= 20) { "Only $blows blows" }

    // Balance decides these fights, so they are only counted. What may never happen still fails.
    val stories = (1..STORIES).map { Story(it) }
    val faults = stories.flatMap { it.faults }
    check(faults.isEmpty()) { "The shared scene: ${faults.joinToString("; ")}" }
    val (lives, breaks, givesUp) = listOf(stories.count { it.lives }, stories.count { it.breaks }, stories.count { it.gaveUpAfter != null })
    println("The shared scene on $STORIES seeds. The soldier lives: $lives. The squad breaks: $breaks. The man near him gives up: $givesUp.")

    var underFire = 0
    for (seed in 1..STORIES) {
        val nerve = mutableListOf<Event>()
        var shotAt = false
        playStaged(seed) { world ->
            nerve += world.events.filter { it is NerveLost || it is Escaped || it is Surrendered }
            shotAt = shotAt || world.events.any { it is Event.Shot && it.who != world.soldier.id }
        }
        val expected = listOf(NerveLost(1, NerveLevel.SHAKEN), Escaped(RUNNER), NerveLost(1, NerveLevel.BROKEN), Surrendered(LAST_MAN))
        check(nerve == expected) { "The staged scene on seed $seed: $nerve" }
        if (shotAt) underFire++
    }
    println("The staged scene on $STORIES seeds. The squad breaks and the last man gives up: $STORIES. Somebody fires at the soldier: $underFire.")
    return "checked $blows blows, $STORIES stories and $STORIES staged fights"
}
