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

/**
 * The same fight on every level against the test player: five riflemen in the camp, scaled by the level, and three more who
 * come in after half a minute, as many on every level. Commando and Sherdil have the same six men at the start and lie apart
 * by damage, reaction and skill alone. This run says that the levels lie in order. LevelRun looks at each of those numbers.
 */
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
        val world = camp(men = 5).atLevel(seed, level).world(seed, Options(level))
        val rules = Rules.BASE.withDirector()
        val men = world.foes.size
        fun over() = world.foes.size == men + LATER && world.foes.all { threatOf(world, it) == Threat.OUT }
        for (tick in 0 until 180 * TICKS_PER_SECOND) {
            if (tick == 30 * TICKS_PER_SECOND) world.expect(world.soldier.pos, CAMP_ENTRIES, men = LATER)
            rules.step(world, player(world))
            if (world.status != Status.PLAYING || over()) break
        }
        val died = world.status != Status.PLAYING
        return Fight(men, won = !died && over(), lost = Player.HP - world.soldier.hp, died)
    }

    private companion object {
        const val SEEDS = 120L
        const val LATER = 3
    }
}
