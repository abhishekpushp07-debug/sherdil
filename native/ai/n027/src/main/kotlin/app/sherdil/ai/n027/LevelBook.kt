package app.sherdil.ai.n027

import app.sherdil.rules.Difficulty

/** A mission he won: how long it took, how many he stopped, and the level he played on. */
data class Best(val ticks: Long, val kills: Int, val level: Difficulty = Difficulty.JAWAN)

/**
 * The level he has chosen and his best win in each mission, by scenario id. It belongs to the player and not to one
 * run. A save from before the levels says nothing about them, and then everything is Jawan.
 */
data class LevelBook(val chosen: Difficulty = Difficulty.JAWAN, val best: Map<String, Best> = emptyMap()) {
    /** Call it after a win. A harder level counts first, then the shorter time, then more kills. */
    fun record(scenario: String, win: Best): LevelBook {
        val before = best[scenario]
        return if (before != null && ORDER.compare(win, before) >= 0) this else copy(best = best + (scenario to win))
    }

    private companion object {
        val ORDER = compareByDescending<Best> { it.level }.thenBy { it.ticks }.thenByDescending { it.kills }
    }
}
