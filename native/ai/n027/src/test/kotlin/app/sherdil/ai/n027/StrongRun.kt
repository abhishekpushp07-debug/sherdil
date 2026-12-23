package app.sherdil.ai.n027

import app.sherdil.rules.Cause
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.Kit
import app.sherdil.rules.Options
import app.sherdil.rules.Pilot
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Weather
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import kotlin.test.Test
import kotlin.test.assertTrue

/** Can anybody win? The strong player on the field of [PlayersRun], by day, in every version that was tried. */
class StrongRun {
    private class Fight(val won: Boolean, val died: Boolean, val lost: Double, val shots: Int, val landed: Int, val left: Int, val hits: Int, val blasts: Int, val kills: Int, val near: Double, val seconds: Double)

    private fun play(pilot: Pilot, seed: Long, level: Difficulty, kit: Kit): Fight {
        val world = PlayersRun().field(Weather.CLEAR, kit).atLevel(seed, level).world(seed, Options(level))
        val rules = Rules.BASE.withDirector()
        val me = world.soldier.id
        var (shots, landed, hits, blasts, kills) = List(5) { 0 }
        var near = 0.0
        for (tick in 0 until 180 * TICKS_PER_SECOND) {
            rules.step(world, pilot(world))
            for (event in world.events) when {
                event is Event.Shot && event.who == me -> shots++
                event is Event.Hit && event.who == me -> landed++
                event is Event.Hit && event.target == me -> if (event.cause == Cause.BLAST) blasts++ else hits++
                event is Event.Kill && event.who == me -> kills++
            }
            near += world.foes.filter { it.hostile }.minOfOrNull { distance(it.pos, world.soldier.pos) } ?: 0.0
            if (world.status != Status.PLAYING || world.foes.all { threatOf(world, it) == Threat.OUT }) break
        }
        val died = world.status != Status.PLAYING
        val won = !died && world.foes.all { threatOf(world, it) == Threat.OUT }
        val left = world.soldier.gun?.let { it.rounds + (it.weapon.calibre?.let { calibre -> world.soldier.ammo[calibre] } ?: 0) } ?: 0
        return Fight(won, died, Player.HP - world.soldier.hp, shots, landed, left, hits, blasts, kills, near / world.tick, world.tick / TICKS_PER_SECOND.toDouble())
    }

    private fun table(kit: Kit, seeds: LongRange, levels: List<Difficulty>, only: (String) -> Boolean): Map<Difficulty, Int> {
        val won = mutableMapOf<Difficulty, Int>()
        println("| ${if (kit == Kit()) "no armour" else "armour of level 2"}, ${seeds.count()} seeds | level | won | died | time out | health lost | he fires | he hits | left | bullet hits | blasts | kills | nearest man | seconds")
        for ((name, style) in STRONG) if (only(name)) for (level in levels) {
            val fights = eachSeed(seeds) { play(StrongPlayer(style, it), it, level, kit) }
            won.merge(level, fights.count { it.won }, Int::plus)
            fun mean(of: (Fight) -> Number) = "%.1f".format(fights.sumOf { of(it).toDouble() } / fights.size)
            println(
                "| $name | $level | ${fights.count { it.won }} | ${fights.count { it.died }} | ${fights.count { !it.won && !it.died }} | ${mean { it.lost }} | ${mean { it.shots }} | ${mean { it.landed }} | ${mean { it.left }} | " +
                    "${mean { it.hits }} | ${mean { it.blasts }} | ${mean { it.kills }} | ${mean { it.near }} | ${mean { it.seconds }}",
            )
        }
        return won
    }

    /** The versions that did best. Give another filter to repeat an older one. */
    @Test
    fun `Run · the strong player by day`() {
        val won = table(Kit(), 1L..10L, Difficulty.entries) { it.substringBefore(' ') in setOf("v2", "v10", "v13", "v14") }
        assertTrue(won.getValue(Difficulty.SHERDIL) > 0, "nobody won the hardest level")
    }
}
