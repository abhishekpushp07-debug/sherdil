package app.sherdil.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View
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

    init {
        contentDescription = name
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
        baseline = h * 0.76f - bounds.exactCenterY()
    }

    override fun onDraw(canvas: Canvas) {
        valley.draw(canvas)
        canvas.drawPaint(shade)
        canvas.drawText(title, width * 0.5f, baseline, lettering)
    }
}
