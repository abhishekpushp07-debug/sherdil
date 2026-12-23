package app.sherdil.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View
import android.view.MotionEvent
import kotlin.math.ceil

internal class TitleView(context: Context) : View(context) {
    private val valley = requireNotNull(context.getDrawable(R.drawable.dawn))
    private val shade = Paint()
    private val name = context.getString(R.string.app_name)
    private val title = name.uppercase()
    private val lettering = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFF5DF.toInt()
        typeface = Typeface.SERIF
        letterSpacing = 0.18f
        textAlign = Paint.Align.CENTER
    }
    private var baseline = 0f
    private var buttonBaseline = 0f
    private val button = RectF()
    private val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xffebcc98.toInt() }
    private val caption = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        color = 0xff132328.toInt()
        letterSpacing = 0.1f
    }
    private val primary = RectF()
    var mission = true
        private set
    private var action = "PEHLI RAAT"
    private var downOn = -1

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) return true
        val at = when {
            primary.contains(event.x, event.y) -> 0
            button.contains(event.x, event.y) -> 1
            else -> -1
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> downOn = at
            MotionEvent.ACTION_CANCEL -> downOn = -1
            MotionEvent.ACTION_UP -> {
                if (at >= 0 && downOn == at) {
                    mission = at == 0
                    performClick()
                }
                downOn = -1
            }
        }
        return true
    }

    fun loading(chapter: String? = null) {
        isEnabled = false
        update(if (chapter != null) chapter.uppercase() + "…" else if (mission) "LOADING PEHLI RAAT…" else "LOADING VALLEY…")
    }

    fun retry() {
        isEnabled = true
        update("RETRY PEHLI RAAT")
    }

    private fun update(value: String) {
        action = value
        contentDescription = "$name. $action. Explore Chowki 7."
        invalidate()
    }

    init {
        contentDescription = "$name. $action. Explore Chowki 7."
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w == 0 || h == 0) return
        // Keep the high summit and the bend of the river in the portrait crop.
        val scale = maxOf(w.toFloat() / valley.intrinsicWidth, h.toFloat() / valley.intrinsicHeight)
        val width = ceil(valley.intrinsicWidth * scale).toInt()
        val height = ceil(valley.intrinsicHeight * scale).toInt()
        val left = ((w - width) * 0.67f).toInt()
        val top = ((h - height) * 0.02f).toInt()
        valley.setBounds(left, top, left + width, top + height)
        shade.shader = LinearGradient(
            0f, h * 0.32f, 0f, h.toFloat(),
            intArrayOf(0x00091419, 0xA5091419.toInt(), 0xDE091419.toInt()),
            floatArrayOf(0f, 0.65f, 1f), Shader.TileMode.CLAMP,
        )

        val targetWidth = minOf(w * 0.76f, h * 1.04f)
        lettering.textSize = 100f
        lettering.textSize *= targetWidth / lettering.measureText(title)
        val bounds = Rect()
        lettering.getTextBounds(title, 0, title.length, bounds)
        baseline = h * 0.57f - bounds.exactCenterY()
        val u = minOf(w, h) / 720f
        caption.textSize = 18 * u
        val y = h * 0.86f
        button.set(w / 2f - 166*u, y - 35*u, w / 2f + 166*u, y + 35*u)
        primary.set(button)
        primary.offset(0f, -h * .125f)
        buttonBaseline = y - (caption.ascent() + caption.descent()) / 2
    }

    override fun onDraw(canvas: Canvas) {
        valley.draw(canvas)
        canvas.drawPaint(shade)
        canvas.drawText(title, width * 0.5f, baseline, lettering)
        canvas.drawRoundRect(primary, 5f, 5f, gold)
        caption.color = 0xff132328.toInt()
        canvas.drawText(action, width * 0.5f, buttonBaseline - height * .125f, caption)
        if (isEnabled) {
            caption.color = 0xffffefda.toInt()
            canvas.drawText("EXPLORE CHOWKI 7", width * 0.5f, buttonBaseline, caption)
        }
    }
}
