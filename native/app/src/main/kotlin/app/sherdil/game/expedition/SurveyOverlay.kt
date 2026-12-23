package app.sherdil.game.expedition

import android.content.Context
import android.graphics.*
import android.view.View
import app.sherdil.game.layout.TurnLanguage
import kotlin.math.*

internal class SurveyOverlay(context: Context, private val walk: Walk) : View(context) {
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val ticks = Array(72) { i ->
        if (i % 9 == 0) arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")[i/9] else (i*5).toString()
    }
    private val plate = RectF()
    private val arrow = Path()
    private val shade = Paint()
    private var upright = false
    private var first = true
    private var u = 1f
    private var mx = 0f
    private var my = 0f
    private var radius = 0f
    private var dx = 0f
    private var dy = 0f

    fun turnCard(show: Boolean) {
        upright = show
        contentDescription = if (show) TurnLanguage.HINGLISH.label else "Chowki 7. Drag left to walk, right to look."
        invalidate()
    }

    fun stick(x: Float, y: Float, r: Float, dx: Float, dy: Float) {
        first = false
        mx = x
        my = y
        radius = r
        val scale = min(1f, r / hypot(dx, dy).coerceAtLeast(1f))
        this.dx = dx * scale
        this.dy = dy * scale
        invalidate()
    }

    fun heading() {
        first = false
        invalidate()
    }

    fun hideStick() {
        radius = 0f
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        u = min(w,h) / 720f
        if (u == 0f) return
        shade.shader = LinearGradient(0f,0f,0f,96*u,
            0xA000141F.toInt(), Color.TRANSPARENT, Shader.TileMode.CLAMP)
    }

    override fun onDraw(canvas: Canvas) {
        val mid = width / 2f
        if (upright) {
            canvas.drawColor(0xff0c1d22.toInt())
            canvas.save()
            canvas.translate(mid, height * 0.43f)
            ink.style = Paint.Style.STROKE
            ink.strokeWidth = 5 * u
            ink.color = 0xffe0ba7c.toInt()
            plate.set(-67*u, -36*u, 67*u, 36*u)
            canvas.drawRoundRect(plate, 9*u, 9*u, ink)
            canvas.drawLine(48*u, -10*u, 48*u, 10*u, ink)
            plate.set(-94*u, -94*u, 94*u, 94*u)
            canvas.drawArc(plate, 180f, 90f, false, ink)
            arrow.reset()
            arrow.moveTo(-16*u, -110*u)
            arrow.lineTo(0f, -94*u)
            arrow.lineTo(-16*u, -78*u)
            canvas.drawPath(arrow, ink)
            canvas.restore()
            ink.style = Paint.Style.FILL
            ink.color = Color.WHITE
            ink.textSize = 54*u
            canvas.drawText(TurnLanguage.HINGLISH.label, mid, height * 0.58f, ink)
            return
        }
        canvas.drawRect(0f,0f,width.toFloat(),96*u,shade)
        ink.style = Paint.Style.FILL
        ink.textSize = 17 * u
        ink.strokeWidth = 1.5f * u
        ink.color = 0xfff5f2e7.toInt()
        val heading = walk.yaw.toFloat() / 5f
        val center = heading.roundToInt()
        for (slot in center - 9..center + 9) {
            val index = (slot + 72) % 72
            val x = mid + (slot - heading) * 31*u
            ink.alpha = (255 - 2.7f * (slot - heading).pow(2)).toInt().coerceIn(0,255)
            canvas.drawLine(x, 14*u, x, (if (index % 3 == 0) 26 else 20)*u, ink)
            if (index % 3 == 0) canvas.drawText(ticks[index], x, 49*u, ink)
        }
        ink.color = 0xffffca6e.toInt()
        canvas.drawCircle(mid, 58*u, 3*u, ink)
        if (radius > 0) {
            ink.color = 0x50ffffff
            ink.style = Paint.Style.STROKE
            canvas.drawCircle(mx,my,radius,ink)
            ink.style = Paint.Style.FILL
            canvas.drawCircle(mx+dx,my+dy,radius*0.32f,ink)
        }
        if (first) {
            ink.textSize = 21f*u
            ink.color = 0xA008171b.toInt()
            plate.set(mid - 214*u, height - 78*u, mid + 214*u, height - 28*u)
            canvas.drawRoundRect(plate, 25*u, 25*u, ink)
            ink.color = 0xfff7efd9.toInt()
            canvas.drawText("Left to walk     ·     Right to look", mid, height - 46*u, ink)
        }
    }
}
