package app.sherdil.rules.tools

import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gun
import app.sherdil.rules.Options
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.fireWhen
import app.sherdil.rules.lookAround
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
import java.util.Random
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.system.exitProcess

/** The guns of the rules that fire bullets by themselves. */
private val GUNS = Weapon.entries.filter { it.rpm > 0.0 }.associateBy { it.id }

/** What many duels came to. The seconds are the mean time to kill, from the moment the gun comes up. */
data class Measured(
    val shots: Long, val hits: Long, val seconds: Double, val kills: Int = 0,
    /** Duels that ran out of time, so the seconds would be too few. */
    val timeouts: Int = 0,
    /** Rounds that left the magazine. */
    val spent: Long = 0, val dry: Int = 0, val reloads: Int = 0,
) {
    val hitRate get() = hits.toDouble() / shots
}

/** A longer duel ends here and counts as this long. */
private const val LONGEST = 60 * TICKS_PER_SECOND

/** More than a duel can use, because this measures the gun and not the reload. */
private const val ROUNDS = 10_000

/** Enough to keep chance inside the 10 percent that are allowed. On other seeds the dmr at 145 m moved by 4.8 percent. */
private const val TRIALS = 4_000
private const val EXPECTED_TRIALS = 20_000
private const val ALLOWED = 0.1

/**
 * Shoots one man with 100 health in the open with the real rules of settling, firing and damage. He fires at any chance
 * and beyond the sight of his gun, because at some of these distances he would not choose to fire.
 */
fun measure(weapon: Weapon, metres: Double, trials: Int, vest: ArmourLevel? = null): Measured {
    require(weapon.rpm > 0.0) { "The ${weapon.id} does not fire by itself" }
    require(metres > 0.0 && metres.isFinite() && trials > 0) { "Cannot measure $trials trials at $metres metres" }
    val lane = Scenario(
        id = "lane", size = Size(20.0, metres + 20.0), soldier = Vec2(10.0, metres + 10.0),
        foes = listOf(ScenarioFoe(1, FoeKind.PEHREDAR, Vec2(10.0, 10.0))),
    )
    var shots = 0L
    var hits = 0L
    var ticks = 0L
    var kills = 0
    var spent = 0L
    var dry = 0
    var reloads = 0
    for (seed in 1L..trials) {
        val world = lane.world(seed, Options(autoReload = false))
        val soldier = world.soldier
        val foe = world.foes.single()
        foe.hp = 100.0
        foe.vest = vest?.newVest()
        val gun = Gun(serial = 1000, weapon, ROUNDS)
        soldier.hand = Slot.entries.first { it.fits(weapon) }
        soldier[soldier.hand] = gun
        soldier.aim.target = foe.id
        lookAround(world)
        var tick = 0
        while (foe.hp > 0.0 && tick < LONGEST) {
            tick++
            world.events.clear()
            fireWhen(world, fireAt = 0.0, limit = Double.MAX_VALUE)
            for (event in world.events) when (event) {
                is Event.Shot -> shots++
                is Event.Hit -> hits++
                is Event.Kill -> kills++
                is Event.Dry -> dry++
                is Event.ReloadStarted, is Event.ReloadMid, is Event.ReloadDone, is Event.ReloadCancelled -> reloads++
                else -> Unit
            }
        }
        spent += ROUNDS - gun.rounds
        ticks += tick
    }
    return Measured(shots, hits, ticks * DT / trials, kills, timeouts = trials - kills, spent, dry, reloads)
}

/** One gun as its author wrote it. */
data class GunRow(
    val id: String, val damage: Double, val rpm: Double, val burst: Int, val pause: Double, val accuracy: Double,
    val best: Double, val most: Double, val settle: Double, val bloom: Double, val recover: Double,
    /** For a man who stands still, so it is already doubled for a scoped gun. */
    val head: Double,
) {
    val distances get() = listOf(best / 2, best, (best + most) / 2)
}

/** A vest as its author wrote it. */
data class VestRow(val share: Double, val durability: Double)

/** The authored tables, read here a second time so that a wrong number in the rules shows up as a difference. */
class Tables(folder: File) {
    val guns = read(folder, "weapons").asJsonArray.map { it.asJsonObject }.filter { it.number("rpm") > 0.0 }.map { row ->
        val (burst, pause) = (row["burst"] as JsonArray).map { it.asDouble }
        val scoped = row["cls"].asString in setOf("dmr", "sniper")
        GunRow(
            row["id"].asString, row.number("dmg"), row.number("rpm"), burst.toInt(), pause, row.number("acc"),
            row.number("r_opt"), row.number("r_max"), row.number("settle"), row.number("bloom"), row.number("recover"),
            head = row.number("head") * if (scoped) 2 else 1,
        )
    }

    /** Every gun, or the one named. */
    fun choose(only: String?) = guns.filter { only == null || it.id == only }
        .also { require(it.isNotEmpty()) { "No gun $only. Choose from ${guns.map { gun -> gun.id }}" } }

    /** By level. Level 0 wears nothing. */
    val vests: List<VestRow?> = listOf(null) + (1..3).map { level ->
        val gear = read(folder, "gear").asJsonObject["gear"].asJsonArray.map { it.asJsonObject }
        val effect = gear.single { it["id"].asString == "vest$level" }["effect"].asString
        val (share, durability) = checkNotNull(Regex("""absorbs (\d+)%.*durability (\d+)""").find(effect)) { effect }.destructured
        VestRow(share.toInt() / 100.0, durability.toDouble())
    }

    private fun read(folder: File, name: String) = JsonParser.parseString(folder.resolve("$name.json").readText())
    private fun JsonObject.number(name: String) = get(name).asDouble
}

/**
 * What docs/v2/ACCURACY.md says should happen, played with its own dice from the authored numbers alone.
 * It must never call the rules of aim, fire or damage, or it would agree with their mistakes.
 */
fun expect(gun: GunRow, metres: Double, vest: VestRow? = null, trials: Int = EXPECTED_TRIALS): Measured {
    val dice = Random(1)
    val beyond = (metres - gun.best) / (gun.most - gun.best)
    val range = if (beyond <= 0.0) 1.0 else max(0.35, 1 - 0.65 * beyond)
    val interval = 60 * 30 / gun.rpm
    var shots = 0L
    var hits = 0L
    var ticks = 0L
    repeat(trials) {
        var health = 100.0
        var left = vest?.durability ?: 0.0
        var bloom = 0.0
        var quiet = 0
        var inBurst = 0
        // A tick begins at its number less one, and a round leaves within the tick in which it falls due.
        var due = max(0.0, ceil(gun.settle * 30) - 1)
        var tick = 0
        while (health > 0.0 && tick < LONGEST) {
            tick++
            val chance = min(0.95, max(0.02, gun.accuracy * range * (1 - bloom)))
            quiet++
            if (quiet >= 1.5 * interval - 1e-9) bloom = max(0.0, bloom - gun.recover / 30)
            if (due >= tick - 1e-9) continue

            shots++
            inBurst++
            bloom = min(0.6, bloom + gun.bloom)
            quiet = 0
            due += if (inBurst == gun.burst) gun.pause * 30 else interval
            inBurst %= gun.burst
            if (dice.nextDouble() >= chance) continue
            hits++
            if (dice.nextDouble() < gun.head) health -= gun.damage * range * 2.2
            else {
                val absorbed = min(left, gun.damage * range * (vest?.share ?: 0.0))
                left -= absorbed
                health -= gun.damage * range - absorbed
            }
        }
        ticks += tick
    }
    return Measured(shots, hits, ticks / 30.0 / trials)
}

/** One gun at one distance, as the game plays it and as the design says. */
data class KillTimeRow(val weapon: String, val metres: Double, val vest: Int, val real: Measured, val expected: Measured) {
    val problems get() = listOfNotNull(
        problem("hit rate", real.hitRate, expected.hitRate),
        problem("seconds", real.seconds, expected.seconds, least = DT),
        if (real.timeouts == 0) null else "$label: ${real.timeouts} duels never ended",
        if (real.spent == real.shots) null else "$label: spent ${real.spent} rounds on ${real.shots} shots",
        if (real.dry == 0) null else "$label: ${real.dry} dry events",
        if (real.reloads == 0) null else "$label: ${real.reloads} reload events",
    )

    private val label get() = "$weapon at ${tidy(metres)} m, vest $vest"

    /** Written so that a value that is not a number fails too. */
    private fun problem(what: String, real: Double, expected: Double, least: Double = 0.0) =
        if (abs(real - expected) <= max(ALLOWED * expected, least)) null else "$label: $what $real, expected $expected"

    override fun toString() = "%-8s %6.1f m  vest %d  hits %5.1f%% of %5.1f%%  kills in %6.3f s of %6.3f s  %s".format(
        java.util.Locale.ROOT, weapon, metres, vest, 100 * real.hitRate, 100 * expected.hitRate, real.seconds, expected.seconds,
        if (problems.isEmpty()) "OK" else "WRONG",
    ) + with(real) { "  shots: $shots, hits: $hits, kills: $kills, timeouts: $timeouts, spent: $spent, dry: $dry, reloads: $reloads" }
}

/** The rules and the table must hold the same guns, or a gun left out of the table would never be checked. */
fun tableProblems(guns: List<GunRow>): List<String> {
    val authored = guns.map { it.id }.toSet()
    return (GUNS.keys - authored).map { "$it is missing from the table" } + (authored - GUNS.keys).map { "$it is missing from the rules" }
}

/** What is wrong with these rows. Each gun must have one for each of its distances, and there are no others. */
fun killTimeProblems(guns: List<GunRow>, rows: List<KillTimeRow>): List<String> = guns.flatMap { gun ->
    gun.distances.flatMap { metres ->
        val found = rows.filter { it.weapon == gun.id && it.metres == metres }
        if (found.size == 1) found[0].problems else listOf("${gun.id} at ${tidy(metres)} m: ${found.size} rows, expected 1")
    }
} + rows.filter { row -> guns.none { it.id == row.weapon && row.metres in it.distances } }
    .map { "${it.weapon} at ${tidy(it.metres)} m: not asked for" }

/** Three distances for each gun of the table, or for the one named. */
fun killTimes(tables: Tables, vest: Int, only: String? = null, trials: Int = TRIALS): List<KillTimeRow> {
    require(vest in tables.vests.indices) { "A vest has level 0 to 3, not $vest" }
    val guns = tables.choose(only).filter { it.id in GUNS }
    // Every duel has its own seed, so the rows can be measured side by side and still come out the same.
    return guns.flatMap { gun -> gun.distances.map { gun to it } }.parallelStream().map { (gun, metres) ->
        val weapon = GUNS.getValue(gun.id)
        val worn = if (vest == 0) null else ArmourLevel.entries[vest - 1]
        KillTimeRow(gun.id, metres, vest, measure(weapon, metres, trials, worn), expect(gun, metres, tables.vests[vest]))
    }.toList()
}

fun main(args: Array<String>) {
    try {
        val words = args.toMutableList()
        val check = words.remove("--check")
        val at = words.indexOf("--vest")
        val vest = if (at < 0) 0 else {
            words.removeAt(at)
            requireNotNull(words.getOrNull(at)?.toIntOrNull()) { "--vest needs a level from 0 to 3" }.also { words.removeAt(at) }
        }
        require(words.size <= 1) { "Use: killTime [gun] [--vest 0..3] [--check]" }
        val tables = Tables(File(System.getProperty("repo"), "design2"))
        val rows = killTimes(tables, vest, words.firstOrNull())
        rows.forEach(::println)
        println("Guns: ${rows.map { it.weapon }.toSet().size}, rows: ${rows.size}, passed: ${rows.count { it.problems.isEmpty() }}")
        val problems = tableProblems(tables.guns) + killTimeProblems(tables.choose(words.firstOrNull()), rows)
        problems.forEach(System.err::println)
        if (check && problems.isNotEmpty()) exitProcess(1)
    } catch (problem: IllegalArgumentException) {
        System.err.println(problem.message)
        exitProcess(2)
    }
}
