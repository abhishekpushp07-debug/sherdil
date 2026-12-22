package app.sherdil.ai.n026

/** The one number for how he treats the helpless. */
object Izzat {
    const val START = 100
    const val MOST = 100
    const val HARM = 25
    const val TIE = 2
}

enum class DeedKind { HARM, TIE }

/** One man, one kind of deed. The same deed twice is still one deed. */
data class Deed(val who: Long, val kind: DeedKind)

enum class Grade { S, A, B, C, D }

/** What a run leaves of it, deed by deed in the order they happened. */
fun izzatAfter(before: Int, deeds: List<Deed>): Int = deeds.distinct().fold(before) { izzat, deed ->
    val change = when (deed.kind) {
        DeedKind.HARM -> -Izzat.HARM
        DeedKind.TIE -> Izzat.TIE
    }
    (izzat + change).coerceIn(0, Izzat.MOST)
}

/** Any harm lowers the grade of the run by one letter. */
fun gradeAfter(grade: Grade, deeds: List<Deed>): Grade =
    if (deeds.none { it.kind == DeedKind.HARM }) grade else Grade.entries[minOf(grade.ordinal + 1, Grade.D.ordinal)]

/** What the save keeps of it, and the last run that was counted. */
data class IzzatRecord(val value: Int = Izzat.START, val lastRun: String? = null) {
    /** Each run counts once, even when its end is stored twice. */
    fun after(run: String, deeds: List<Deed>) = if (run == lastRun) this else IzzatRecord(izzatAfter(value, deeds), run)

    companion object {
        /** From a save on disk. An old one has no value yet, and a damaged one is brought back into range. */
        fun read(value: Int?, lastRun: String?) = IzzatRecord((value ?: Izzat.START).coerceIn(0, Izzat.MOST), lastRun)
    }
}
