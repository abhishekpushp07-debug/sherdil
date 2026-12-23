package app.sherdil.save

import app.sherdil.rules.Difficulty

/** A mission he won: how long it took, and the level he played on. */
data class Best(val ticks: Long, val level: Difficulty = Difficulty.JAWAN) {
    init {
        require(ticks > 0) { "Nobody wins in $ticks ticks" }
    }
}

/** The level he has chosen and his best win in each mission, by scenario id. */
data class LevelBook(val chosen: Difficulty = Difficulty.JAWAN, val best: Map<String, Best> = emptyMap()) {
    /** Call it after a win. A harder level counts first, then the shorter time. */
    fun record(scenario: String, win: Best): LevelBook {
        val before = best[scenario]
        return if (before != null && ORDER.compare(win, before) >= 0) this else copy(best = best + (scenario to win))
    }

    private companion object {
        val ORDER = compareByDescending<Best> { it.level }.thenBy { it.ticks }
    }
}
