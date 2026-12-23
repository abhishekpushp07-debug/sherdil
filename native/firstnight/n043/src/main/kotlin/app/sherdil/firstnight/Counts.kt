package app.sherdil.firstnight

import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND

/** One number of the result screen with its label. */
data class Count(val label: Line, val number: String)

private val HEALTH_LEFT = Line("Bachi jaan", "बची जान", "Health left")
private val Word.line get() = Line(hinglish, hindi, english)

/** Time, defeated opponents and the health he has left, in this order. */
fun NightResult.counts() = listOf(
    Count(Word.TIME.line, minutes(ticks / TICKS_PER_SECOND)),
    Count(Word.KILLS.line, "${kills.values.sum()}"),
    Count(HEALTH_LEFT, "${wholeHealth(health)}"),
)

private fun minutes(seconds: Int) = "${seconds / 60}:${"${seconds % 60}".padStart(2, '0')}"

/** Rounded down, so a scratch shows. But 0 is only for a man who fell. */
private fun wholeHealth(health: Double) = if (health > 0.0) maxOf(1, health.toInt()) else 0

private val LATER_WIN = Line("Izzat sirf pehli jeet par milti hai.", "इज़्ज़त सिर्फ़ पहली जीत पर मिलती है।", "Honour counts for the first win only.")

/** One short line under the counts after a later win, when his izzat stays as it was. counted is the profile's answer for this attempt. */
fun Attempt.izzatLine(counted: Boolean): Line? = LATER_WIN.takeIf { !counted && world.status == Status.WON && slot != SaveSlot.PRACTICE }
