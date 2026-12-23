package app.sherdil.game.campaign

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import app.sherdil.game.R
import kotlin.math.roundToInt

/** A separate chapter picker leaves the original Pehli Raat and survey launches intact. */
internal class ChapterMenu(
    context: Context,
    previous: ChapterRun?,
    record: ChapterRecord,
    select: (Int) -> Unit,
    home: () -> Unit,
) : FrameLayout(context) {
    private val sand = 0xfff0cf92.toInt()
    private val paper = 0xfff5f3e8.toInt()
    private val night = 0xff0d1a20.toInt()
    private fun dp(n: Int) = (n * resources.displayMetrics.density).roundToInt()
    private val column = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(22), dp(16), dp(22), dp(18))
    }

    private fun line(words: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = words
            setTextColor(color)
            textSize = size
            if (bold) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            includeFontPadding = false
        }

    init {
        addView(ImageView(context).apply {
            setImageResource(R.drawable.dawn)
            scaleType = ImageView.ScaleType.CENTER_CROP
        })
        addView(View(context).apply {
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xf306131a.toInt(), 0xba10222a.toInt()))
        })
        addView(ScrollView(context).apply {
            isFillViewport = true
            addView(column)
        })
        val cleared = previous?.chapter?.result == Result.WON
        val priority = when {
            previous == null -> (2..4).firstOrNull { record.bestStars(it) == null } ?: 2
            cleared && previous.operation < 4 -> previous.operation + 1
            else -> previous.operation
        }
        column.addView(line("SHERDIL     /     PHOOLGHATI     •     ACT I", 12f, sand, true).apply {
            letterSpacing = .1f
        })
        if (previous != null) {
            val outcome = if (cleared) "Secured    ·    ${previous.chapter.stars} / 3" else "Try again"
            column.addView(line(operationName(previous.operation) + "    /    " + outcome, 21f, paper, true))
            column.addView(line(previous.chapter.cue, 15f, sand))
        } else {
            column.addView(line("Beyond Chowki 7", 25f, paper, true))
        }
        column.addView(line("Move with the left stick. Hold LOW for cover. Hold the right action to interact.",
            14f, paper).apply { setPadding(0, dp(5), 0, dp(4)) })
        for (id in listOf(priority) + (2..4).filter { it != priority }) {
            val note = when (id) {
                2 -> "Morning fog   /   Slip past the patrols. Get six villagers to the school truck."
                3 -> "River road   /   Keep the column moving. Save at least six of the twelve mules."
                else -> "Last light   /   Watch the glints. Mark three nests and recover the logbook."
            }
            val first = id == priority
            val button = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                isFocusable = true
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(60)
                setPadding(dp(14), dp(7), dp(14), dp(8))
                setBackgroundColor(if (first) sand else 0xe220343d.toInt())
                val best = record.bestStars(id)?.let { "    ·    $it / 3" }.orEmpty()
                addView(line("0$id    /    " + operationName(id) + best, 17f, if (first) night else paper, true))
                addView(line(note, 13f, if (first) night else 0xffccdad7.toInt()))
                setOnClickListener { select(id) }
            }
            column.addView(button, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) })
        }
        for (id in 2..4) {
            val clue = record.clue(id) ?: continue
            column.addView(line("0$id    /    $clue", 14f, paper).apply {
                setPadding(dp(5), dp(10), dp(5), 0)
            })
        }
        column.addView(line("‹   BACK TO CHOWKI 7", 13f, sand, true).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(48)
            isFocusable = true
            setOnClickListener { home() }
        })
    }
}
