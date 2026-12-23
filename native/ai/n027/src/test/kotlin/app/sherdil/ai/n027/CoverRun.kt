package app.sherdil.ai.n027

import app.sherdil.ai.pressure.PatchesUp
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.Guard
import app.sherdil.rules.Kit
import app.sherdil.rules.Options
import app.sherdil.rules.Pilot
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Weather
import kotlin.test.Test
import kotlin.test.assertTrue

/** What the sandbags are worth in armour of level 2, and what ducking for a second and a half after each hit costs. */
class CoverRun {
    private class Fight(val won: Boolean, val died: Boolean, val lost: Double, val healed: Int, val ticks: Int, val ducked: Int, val fired: Int, val atHim: Int, val hits: Int)

    private val players = linkedMapOf<String, () -> Pilot>(
        "in the open" to ::stander,
        "sandbags, ducks 1.5 s after a hit" to { sitter() },
        "sandbags, ducks only to reload" to { sitter(rest = 0) },
        "sandbags, ducks at each warning" to { Ducker(weighs = true, stays = true) },
    )

    private fun play(pilot: Pilot, seed: Long, level: Difficulty): Fight {
        val kit = Kit(ArmourLevel.TWO, ArmourLevel.TWO)
        val world = PlayersRun().field(Weather.CLEAR, kit).atLevel(seed, level).world(seed, Options(level))
        val rules = Rules.BASE.withDirector()
        val me = world.soldier.id
        var (ticks, ducked, fired, atHim, hits) = List(5) { 0 }
        var healed = 0
        fun over() = world.foes.all { threatOf(world, it) == Threat.OUT }
        while (ticks < 180 * TICKS_PER_SECOND && world.status == Status.PLAYING && !over()) {
            rules.step(world, pilot(world))
            ticks++
            if (world.soldier.shelter?.guard == Guard.DUCKED) ducked++
            fired += world.events.count { it is Event.Shot && it.who == me }
            atHim += world.events.count { it is Event.Shot && it.who != me }
            healed += world.events.count { it is PatchesUp }
            hits += world.events.count { it is Event.Hit && it.target == me }
        }
        return Fight(world.status == Status.PLAYING && over(), world.status != Status.PLAYING, Player.HP - world.soldier.hp, healed, ticks, ducked, fired, atHim, hits)
    }

    @Test
    fun `Run · what cover is worth in armour`() {
        println("| player | level | won of $SEEDS | died | timed out | health lost | men patched up | seconds | ducked % | he fires a second | rounds at him | hits on him |")
        val won = players.map { (name, pilot) ->
            LEVELS.sumOf { level ->
                val fights = eachSeed(1L..SEEDS) { play(pilot(), it, level) }
                fun sum(of: (Fight) -> Int) = fights.sumOf(of).toDouble()
                val ticks = sum { it.ticks }
                println(
                    "| $name | $level | ${fights.count { it.won }} | ${fights.count { it.died }} | ${fights.count { !it.won && !it.died }} | %.0f | %.1f | %.1f | %.0f | %.2f | %.1f | %.1f |".format(
                        fights.sumOf { it.lost } / SEEDS, sum { it.healed } / SEEDS, ticks / SEEDS / TICKS_PER_SECOND, 100 * sum { it.ducked } / ticks, sum { it.fired } * TICKS_PER_SECOND / ticks, sum { it.atHim } / SEEDS, sum { it.hits } / SEEDS,
                    ),
                )
                fights.count { it.won }
            }
        }
        assertTrue(won[2] > won[0], "cover is worth nothing: $won")
    }

    private companion object {
        const val SEEDS = 100L

        /** Rangroot is easy for everybody, and on Sherdil hardly anybody wins. */
        val LEVELS = listOf(Difficulty.JAWAN, Difficulty.COMMANDO)
    }
}
