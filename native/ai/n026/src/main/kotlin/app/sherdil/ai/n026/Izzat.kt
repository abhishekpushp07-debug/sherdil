package app.sherdil.ai.n026

/** The one number for how he treats the helpless. */
object Izzat {
    const val START = 100
    const val HARM = 25
    const val TIE = 2
}

enum class DeedKind { HARM, TIE }

/** One man, one kind of deed. The same deed twice is still one deed. */
data class Deed(val who: Long, val kind: DeedKind)

enum class Grade { S, A, B, C, D }

fun izzatAfter(before: Int, deeds: List<Deed>): Int = TODO()

/** Any harm lowers the grade of the run by one letter. */
fun gradeAfter(grade: Grade, deeds: List<Deed>): Grade = TODO()
