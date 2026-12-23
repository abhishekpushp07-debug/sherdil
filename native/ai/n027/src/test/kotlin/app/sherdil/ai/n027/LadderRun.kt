package app.sherdil.ai.n027

import app.sherdil.ai.pressure.careful
import app.sherdil.rules.Action
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Options
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import kotlin.test.Test
import kotlin.test.assertTrue

/** With forty fights chance alone can turn round the two hardest levels. */
private const val SEEDS = 120L

/** The same fight on every level: six riflemen in the camp against the test player. */
class LadderRun {
    /** The hunter, but he does not stand in the open while he reloads. */
    private val player = careful { world ->
        val soldier = world.soldier
        val empty = soldier.gun?.rounds == 0 || soldier.action is Action.Reload
        if (empty) hunter(world).copy(mx = 0.0, my = 0.0, aad = true) else hunter(world)
    }

    /** He wins once nobody is left in the fight. A fight that is still on after three minutes is not won. */
    private class Fight(val men: Int, val won: Boolean, val lost: Double, val died: Boolean)

    @Test
    fun `Run · the test player wins less often and loses more health on a harder level`() {
        val levels = Difficulty.entries.map { level -> eachSeed(1L..SEEDS) { play(it, level) } }
        val wins = levels.map { fights -> fights.count { it.won } }
        val lost = levels.map { fights -> fights.sumOf { it.lost } / fights.size }
        for ((level, fights) in Difficulty.entries.zip(levels)) {
            println("$level: men ${fights[0].men}, won ${wins[level.ordinal]} of ${fights.size}, died ${fights.count { it.died }}, health lost %.1f on average".format(lost[level.ordinal]))
        }
        val sound = wins[0] >= 0.7 * SEEDS && wins.zipWithNext().all { (easier, harder) -> harder < easier } &&
            lost.zipWithNext().all { (easier, harder) -> harder > easier }
        println("arena ladder: ${if (sound) "OK" else "FAIL"} checked ${levels.sumOf { it.size }}")
        assertTrue(sound)
    }

    private fun play(seed: Long, level: Difficulty): Fight {
        val world = camp(men = 6).atLevel(seed, level).world(seed, Options(level))
        val rules = Rules.BASE.withDirector()
        val men = world.foes.size
        for (tick in 0 until 180 * TICKS_PER_SECOND) {
            rules.step(world, player(world))
            if (world.status != Status.PLAYING || world.foes.all { threatOf(world, it) == Threat.OUT }) break
        }
        val died = world.status != Status.PLAYING
        return Fight(men, won = !died && world.foes.all { threatOf(world, it) == Threat.OUT }, lost = Player.HP - world.soldier.hp, died)
    }
}
