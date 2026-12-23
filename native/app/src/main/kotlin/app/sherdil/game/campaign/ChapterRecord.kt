package app.sherdil.game.campaign

/** Completed chapter scores. The host owns when and where the encoded record is saved. */
internal class ChapterRecord(encoded: String) {
    private val best = IntArray(CLUES.size) { -1 }

    init {
        val fields = encoded.splitToSequence('|').iterator()
        if (fields.hasNext() && fields.next() == VERSION) {
            for (field in fields) {
                if (field.length != 3 || field[1] != ':' || field[0] !in '2'..'4' || field[2] !in '0'..'3') continue
                update(field[0] - '0', field[2] - '0')
            }
        }
    }

    fun record(run: ChapterRun) {
        if (run.chapter.result == Result.WON) update(run.operation, run.chapter.stars)
    }

    fun encode(): String = buildString {
        append(VERSION)
        for ((index, stars) in best.withIndex()) {
            if (stars >= 0) append('|').append(index + FIRST).append(':').append(stars)
        }
    }

    fun bestStars(operation: Int): Int? = best.getOrNull(operation - FIRST)?.takeIf { it >= 0 }

    fun clue(operation: Int): String? = bestStars(operation)?.let { CLUES[operation - FIRST] }

    private fun update(operation: Int, stars: Int) {
        val index = operation - FIRST
        if (index in best.indices && stars in 0..3) best[index] = maxOf(best[index], stars)
    }

    private companion object {
        const val VERSION = "v1"
        const val FIRST = 2
        val CLUES = listOf(
            "The attackers had a list of homes with phones. The list came from outside.",
            "The ambush leader carried a route card in an army clerk's handwriting.",
            "Baaz's logbook lists a month of patrol times. The last pages are in a different hand.",
        )
    }
}
