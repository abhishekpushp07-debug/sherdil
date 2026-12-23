package app.sherdil.game.campaign

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import app.sherdil.game.words.GameLanguage
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

/** All coordinates here are screen pixels, including the hit areas. */
internal class ChapterLayout(val width: Float, val height: Float) {
    val unit = min(width, height).coerceAtLeast(1f) / 320f
    val stickX = 57f * unit
    val stickY = height - 55f * unit
    val actionX = width - 43f * unit
    val lowX = width - 109f * unit
    val buttonsY = height - 48f * unit
    val escortX = lowX
    val escortY = height - 111f * unit

    fun stick(x: Float, y: Float) = hypot(x - stickX, y - stickY) <= 46f * unit
    fun action(x: Float, y: Float) = hypot(x - actionX, y - buttonsY) <= 31f * unit
    fun low(x: Float, y: Float) = hypot(x - lowX, y - buttonsY) <= 29f * unit
    fun escort(x: Float, y: Float) = hypot(x - escortX, y - escortY) <= 27f * unit
    fun ground(x: Float, y: Float, escortAvailable: Boolean = false) =
        x in 0f..width && y in 109f * unit..height && !stick(x, y) && !action(x, y) && !low(x, y) &&
            !(escortAvailable && escort(x, y))
}

internal data class ChapterTap(val x: Float, val y: Float)
internal data class GroundAim(val east: Double, val north: Double)

internal fun Chapter.acceptsGroundAim(): Boolean = result == Result.LIVE && when (this) {
    is Baaz -> true
    is Rasad -> canMarkRush
    else -> false
}

/** Each finger keeps its original job until release. Quick action presses survive the next tick. */
internal class ChapterControls(var layout: ChapterLayout) {
    private var stickId: Int? = null
    private var actionId: Int? = null
    private var lowId: Int? = null
    private var escortId: Int? = null
    private var escortAllowed = false
    private var aimId: Int? = null
    private var aimStart: ChapterTap? = null
    private var aimDragged = false
    private var queuedAction = false
    private var queuedLow = false
    private var aimAllowed = true
    var aimMark: GroundAim? = null
        private set
    var east = .0
        private set
    var north = .0
        private set
    val acting get() = actionId != null || queuedAction
    val low get() = lowId != null
    val escortHeld get() = escortId != null

    fun down(id: Int, x: Float, y: Float, hasAction: Boolean) {
        when {
            layout.action(x, y) -> if (actionId == null && hasAction) {
                actionId = id
                queuedAction = true
                queuedLow = low
            }
            layout.low(x, y) -> if (lowId == null) {
                lowId = id
                if (queuedAction) queuedLow = true
            }
            layout.stick(x, y) -> if (stickId == null) {
                stickId = id
                move(id, x, y)
            }
            escortAllowed && layout.escort(x, y) -> if (escortId == null) escortId = id
            layout.ground(x, y, escortAllowed) -> if (aimAllowed && aimId == null) {
                aimId = id
                aimStart = ChapterTap(x, y)
                aimDragged = false
            }
        }
    }

    fun move(id: Int, x: Float, y: Float) {
        when (id) {
            stickId -> {
                val dx = x - layout.stickX
                val dy = layout.stickY - y
                val length = hypot(dx, dy)
                val radius = 32f * layout.unit
                val strength = ((length / radius - .1f) / .9f).coerceIn(0f, 1f)
                val scale = strength / length.coerceAtLeast(1f)
                east = (dx * scale).toDouble()
                north = (dy * scale).toDouble()
            }
            aimId -> aimStart?.let { start ->
                if (hypot(x - start.x, y - start.y) > 9f * layout.unit) aimDragged = true
            }
        }
    }

    fun up(id: Int, x: Float, y: Float): ChapterTap? {
        when (id) {
            stickId -> {
                stickId = null
                east = .0
                north = .0
            }
            actionId -> actionId = null
            lowId -> lowId = null
            escortId -> escortId = null
            aimId -> {
                move(id, x, y)
                aimId = null
                aimStart = null
                if (!aimDragged && layout.ground(x, y, escortAllowed)) return ChapterTap(x, y)
            }
        }
        return null
    }

    fun aim(x: Double, y: Double) {
        if (aimAllowed && x.isFinite() && y.isFinite()) aimMark = GroundAim(x, y)
    }

    fun allowAim(allowed: Boolean) {
        aimAllowed = allowed
        if (!allowed) clearAim()
    }

    fun allowEscort(enabled: Boolean) {
        escortAllowed = enabled
        if (!enabled) escortId = null
    }

    private fun clearAim() {
        aimId = null
        aimStart = null
        aimDragged = false
        aimMark = null
    }

    fun input(): Orders {
        val mark = aimMark
        val sample = Orders(east, north, acting, low || queuedLow, mark?.east, mark?.north, escort = escortHeld)
        queuedAction = false
        queuedLow = false
        return sample
    }

    fun cancel() {
        stickId = null
        actionId = null
        lowId = null
        escortId = null
        clearAim()
        queuedAction = false
        queuedLow = false
        east = .0
        north = .0
    }
}

/** Keep the urgent channel clear. The localized fuse command is itself the warning. */
internal fun Chapter.subtitle(language: GameLanguage): String? {
    if (this is Gaon) return if (risk > 0f) null else radio?.get(language)
    if (this is Baaz) return radio?.get(language)
    if (this !is Rasad) return null
    val message = radio ?: return null
    if (canMarkRush || risk > 0f && message != RasadRadio.FUSE) return null
    return message[language]
}

/** Transparent native overlay over the chapter scene. The host owns the frame clock. */
internal class ChapterHud(
    context: Context,
    val run: ChapterRun,
    private val radioLanguage: GameLanguage = GameLanguage.HINGLISH,
) : View(context) {
    private val controls = ChapterControls(ChapterLayout(1f, 1f))
    private val layout get() = controls.layout
    private val unit get() = layout.unit
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val type = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val path = Path()
    private val rect = RectF()

    init {
        isClickable = true
        contentDescription = "Chapter controls"
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        controls.layout = ChapterLayout(w.toFloat(), h.toFloat())
        cancelTouch()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus) cancelTouch()
    }

    fun cancelTouch() {
        controls.cancel()
        invalidate()
    }

    fun input(): Orders {
        updateAvailability()
        if (run.chapter.result == Result.LIVE) return controls.input()
        controls.cancel()
        return Orders()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (run.chapter.result != Result.LIVE) return false
        updateAvailability()
        val index = event.actionIndex
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> controls.down(
                event.getPointerId(index), event.getX(index), event.getY(index), run.chapter.action.isNotEmpty(),
            )
            MotionEvent.ACTION_MOVE -> for (i in 0 until event.pointerCount) {
                controls.move(event.getPointerId(i), event.getX(i), event.getY(i))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val tap = controls.up(event.getPointerId(index), event.getX(index), event.getY(index))
                if (tap != null) {
                    val lens = run.lens
                    controls.aim(lens.groundX(tap.x, tap.y), lens.groundY(tap.y))
                    performClick()
                }
            }
            MotionEvent.ACTION_CANCEL -> cancelTouch()
        }
        invalidate()
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val chapter = run.chapter
        if (chapter.result != Result.LIVE) return
        updateAvailability()
        if (chapter !is Baaz || !chapter.crossingInView) {
            chapter.scene { kind, x, y, scale -> marker(canvas, kind, x, y, scale) }
            if (chapter is Rasad && chapter.grenadeIn > 0) throwWarning(canvas, chapter)
            else goal(canvas, chapter)
        }
        controls.aimMark?.let { aimMarker(canvas, it) }
        header(canvas, chapter)
        thumbs(canvas, chapter.action)
    }

    private fun updateAvailability() {
        controls.allowAim(run.chapter.acceptsGroundAim())
        controls.allowEscort(run.chapter.result == Result.LIVE && run.canCheckEscort)
    }

    private fun aimMarker(canvas: Canvas, aim: GroundAim) {
        val lens = run.lens
        val x = lens.screenX(aim.east, aim.north)
        val y = lens.screenY(aim.north)
        if (!lens.visible(aim.north) || !layout.ground(x, y, run.canCheckEscort)) return
        val u = unit
        circle(canvas, x, y, 6f * u, PANEL, stroke = 3f * u)
        circle(canvas, x, y, 6f * u, GOLD, stroke = 1.3f * u)
        circle(canvas, x, y, 1.5f * u, CREAM)
        ink(GOLD, u)
        canvas.drawLine(x - 10f * u, y, x - 6f * u, y, pen)
        canvas.drawLine(x + 6f * u, y, x + 10f * u, y, pen)
    }

    private fun header(canvas: Canvas, chapter: Chapter) {
        val u = unit
        val right = layout.width - 12f * u
        val meter = right - 108f * u
        val objectiveEnd = min(meter - 8f * u, 272f * u)
        val left = 21f * u
        val space = objectiveEnd - left - 8f * u
        type.textSize = 13.5f * u
        val tall = type.measureText(chapter.objective) > space
        panel(canvas, 12f * u, 9f * u, objectiveEnd, (if (tall) 65f else 49f) * u)
        panel(canvas, meter, 9f * u, right, 66f * u)
        text(canvas, "0${run.operation}    /    ${operationName(run.operation)}    ·    ${chapter.step + 1}/5",
            left, 24f * u, 10.5f, GOLD)
        wrapped(canvas, chapter.objective, left, 41f * u, space, 13.5f, 15f, CREAM)

        val meterLeft = meter + 10f * u
        val meterRight = right - 10f * u
        text(canvas, "${chapter.hp} HP", meterLeft, 23f * u, 12f, CREAM)
        if (chapter.risk > 0f) text(canvas, "RISK", meterRight, 23f * u, 10f, RED, Paint.Align.RIGHT)
        bar(canvas, meterLeft, meterRight, 30f * u, chapter.hp / 100f, GREEN)
        if (chapter.risk > 0f) bar(canvas, meterLeft, meterRight, 36f * u, chapter.risk, RED)
        wrapped(canvas, chapter.status, meterLeft, 48f * u, meterRight - meterLeft, 10.5f, 11f, MUTED)

        val radio = chapter.subtitle(radioLanguage)
        val message = radio ?: chapter.cue
        if (message.isNotBlank()) {
            type.textSize = 12f * u
            val width = type.measureText(message)
            val cueWidth = min(min(layout.width - 28f * u, 398f * u), width + 22f * u)
            val cueX = (layout.width - cueWidth) / 2f
            val lines = if (width > cueWidth - 20f * u) 2 else 1
            val tint = when {
                chapter.risk > 0f -> RED
                radio != null -> GOLD
                else -> CREAM
            }
            panel(canvas, cueX, 70f * u, cueX + cueWidth, (if (lines == 2) 108f else 95f) * u)
            wrapped(canvas, message, cueX + 10f * u, 86f * u, cueWidth - 20f * u, 12f, 14f, tint)
        }
    }

    private fun thumbs(canvas: Canvas, action: String) {
        val u = unit
        val cx = layout.stickX
        val cy = layout.stickY
        circle(canvas, cx, cy, 34f * u, PANEL)
        circle(canvas, cx, cy, 34f * u, EDGE, stroke = 1f * u)
        circle(canvas, cx + controls.east.toFloat() * 21f * u,
            cy - controls.north.toFloat() * 21f * u, 13f * u, PALE)
        button(canvas, layout.lowX, layout.buttonsY, 24f, "Low", controls.low)
        if (action.isNotEmpty()) button(canvas, layout.actionX, layout.buttonsY, 27f, action, controls.acting)
        if (run.canCheckEscort) {
            val label = if (run.chapter is Rasad) "Convoy" else "Group"
            button(canvas, layout.escortX, layout.escortY, 24f, label, controls.escortHeld, hint = "Hold")
        }
    }

    private fun button(canvas: Canvas, x: Float, y: Float, size: Float, label: String, pressed: Boolean,
                       hint: String? = null) {
        circle(canvas, x, y, size * unit, if (pressed) ACTIVE else PANEL)
        circle(canvas, x, y, size * unit, if (pressed) GOLD else EDGE, stroke = unit)
        text(canvas, label, x, y + (if (hint == null) 4f else -1f) * unit, 12f, CREAM, Paint.Align.CENTER)
        if (hint != null) text(canvas, hint, x, y + 11f * unit, 9f, MUTED, Paint.Align.CENTER)
    }

    private fun goal(canvas: Canvas, chapter: Chapter) {
        val lens = run.lens
        val u = unit
        val x = lens.screenX(chapter.goalX, chapter.goalY)
        val y = lens.screenY(chapter.goalY)
        val distance = hypot(chapter.goalX - chapter.x, chapter.goalY - chapter.y).roundToInt()
        // The soldier stands directly under the old distance badge when the
        // camera backs over the column. Dock it beside the formation instead.
        val onScreen = !lens.overview && lens.visible(chapter.goalY) && x in 18f * u..layout.width - 18f * u &&
            y in 122f * u..layout.height - 20f * u && layout.ground(x, y, run.canCheckEscort)
        if (onScreen) {
            circle(canvas, x, y, 9f * u, PANEL)
            circle(canvas, x, y, 8f * u, GOLD, stroke = 1.5f * u)
            circle(canvas, x, y, 2f * u, GOLD)
            text(canvas, "$distance m", x, y - 13f * u, 10f, CREAM, Paint.Align.CENTER)
        } else {
            val ahead = chapter.goalY >= chapter.y
            val center = layout.width / 2f
            val edgeY = if (ahead || lens.overview) 125f * u else layout.height - 52f * u
            val direction = if (ahead) -1f else 1f
            val px = when {
                lens.overview -> 44f * u
                x.isFinite() && ahead -> x.coerceIn(46f * u, layout.width - 46f * u)
                else -> center
            }
            panel(canvas, px - 31f * u, edgeY - 10f * u, px + 31f * u, edgeY + 10f * u)
            path.reset()
            path.moveTo(px - 19f * u, edgeY - direction * 3f * u)
            path.lineTo(px - 14f * u, edgeY + direction * 3f * u)
            path.lineTo(px - 9f * u, edgeY - direction * 3f * u)
            ink(GOLD, 1.4f * u)
            canvas.drawPath(path, pen)
            text(canvas, "$distance m", px + 5f * u, edgeY + 4f * u, 10f, CREAM, Paint.Align.CENTER)
        }
    }

    private fun throwWarning(canvas: Canvas, game: Rasad) {
        val u = unit
        val tenths = (game.grenadeIn + 2) / 3
        val inside = hypot(game.x - game.grenadeX, game.y - game.grenadeY) < LedgeGrenade.RADIUS
        val label = if (inside) "MOVE" else "CLEAR"
        val color = if (inside) RED else GREEN
        panel(canvas, 12f * u, 114f * u, 107f * u, 137f * u)
        text(canvas, label, 20f * u, 130f * u, 11f, color)
        text(canvas, "${tenths / 10}.${tenths % 10}s", 98f * u, 130f * u, 11f, CREAM, Paint.Align.RIGHT)
    }

    /** Project the physical radius on the ground, even if the player has run
     * past the centre. A screen-space ellipse would overstate the safe area. */
    private fun landing(canvas: Canvas, east: Double, north: Double, radius: Double) {
        val lens = run.lens
        if (north + radius < lens.groundY(layout.height)) return
        path.reset()
        for (i in ringX.indices) {
            val y = north + radius * ringY[i]
            val x = lens.screenX(east + radius * ringX[i], y)
            val py = lens.screenY(y)
            if (i == 0) path.moveTo(x, py) else path.lineTo(x, py)
        }
        path.close()
        ink(0x26f04727)
        canvas.drawPath(path, pen)
        ink(0xd75b2216.toInt(), 3.6f * unit)
        canvas.drawPath(path, pen)
        ink(0xffff9d60.toInt(), 1.65f * unit)
        canvas.drawPath(path, pen)
    }

    private fun marker(canvas: Canvas, kind: Feature, worldX: Double, worldY: Double, scale: Double) {
        val lens = run.lens
        if (kind == Feature.LANDING) return landing(canvas, worldX, worldY, scale)
        if (!lens.visible(worldY)) return
        val x = lens.screenX(worldX, worldY)
        val y = lens.screenY(worldY)
        if (!x.isFinite() || !y.isFinite()) return
        val u = unit
        when (kind) {
            Feature.SAFE, Feature.DANGER -> {
                val radius = kotlin.math.abs(lens.screenX(worldX + scale, worldY) - x).coerceIn(7f * u, 150f * u)
                rect.set(x - radius, y - radius * .32f, x + radius, y + radius * .32f)
                ink(if (kind == Feature.SAFE) SAFE_WASH else ALERT_WASH)
                canvas.drawOval(rect, pen)
                ink(if (kind == Feature.SAFE) GREEN else RED, u)
                canvas.drawOval(rect, pen)
            }
            Feature.GLINT -> {
                val r = 8f * u * scale.toFloat().coerceIn(.55f, 1.5f)
                circle(canvas, x, y, r * 1.5f, ALERT_WASH)
                ink(if (scale < 1.0) MUTED else GOLD, 1.7f * u)
                canvas.drawLine(x - r, y, x + r, y, pen)
                canvas.drawLine(x, y - r, x, y + r, pen)
                circle(canvas, x, y, 2f * u, CREAM)
            }
            Feature.BLAST -> {
                if (run.chapter is Rasad && scale == 2.15) return
                circle(canvas, x, y, 15f * u, ALERT_WASH)
                circle(canvas, x, y, 12f * u, RED, stroke = 2f * u)
                circle(canvas, x, y, 4f * u, GOLD)
            }
            Feature.SIGNAL -> {
                ink(GOLD, 1.4f * u)
                canvas.drawLine(x, y, x, y - 13f * u, pen)
                diamond(canvas, x + 4f * u, y - 11f * u, 4f * u, GOLD)
            }
            Feature.LOOT -> diamond(canvas, x, y - 8f * u, 5f * u, CREAM)
            Feature.CACHE -> {
                rect.set(x - 5f * u, y - 13f * u, x + 5f * u, y - 5f * u)
                ink(GOLD, 1.5f * u)
                canvas.drawRoundRect(rect, u, u, pen)
            }
            Feature.FAMILY, Feature.FAMILY_B, Feature.FAMILY_C, Feature.FAMILY_D, Feature.FAMILY_E, Feature.FAMILY_F -> {
                circle(canvas, x, y - 9f * u, 2.3f * u, GREEN)
            }
            // The mesh is depth tested. A cross-wall marker here would expose concealed guards.
            Feature.GUARD -> Unit
            // A concealed sniper gives away his position only during the timed glint.
            Feature.SNIPER -> Unit
            else -> Unit
        }
    }

    private fun diamond(canvas: Canvas, x: Float, y: Float, r: Float, color: Int) {
        path.reset()
        path.moveTo(x, y - r)
        path.lineTo(x + r, y)
        path.lineTo(x, y + r)
        path.lineTo(x - r, y)
        path.close()
        ink(color)
        canvas.drawPath(path, pen)
    }

    private fun ink(color: Int, stroke: Float = 0f) {
        pen.color = color
        pen.strokeWidth = stroke
        pen.style = if (stroke > 0f) Paint.Style.STROKE else Paint.Style.FILL
    }

    private fun circle(canvas: Canvas, x: Float, y: Float, radius: Float, color: Int, stroke: Float = 0f) {
        ink(color, stroke)
        canvas.drawCircle(x, y, radius, pen)
    }

    private fun panel(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float) {
        rect.set(left, top, right, bottom)
        ink(PANEL)
        canvas.drawRoundRect(rect, 6f * unit, 6f * unit, pen)
        ink(EDGE, .7f * unit)
        canvas.drawRoundRect(rect, 6f * unit, 6f * unit, pen)
    }

    private fun bar(canvas: Canvas, left: Float, right: Float, y: Float, amount: Float, color: Int) {
        ink(EDGE, 3f * unit)
        canvas.drawLine(left, y, right, y, pen)
        if (amount > 0f) {
            ink(color, 3f * unit)
            canvas.drawLine(left, y, left + (right - left) * amount.coerceAtMost(1f), y, pen)
        }
    }

    private fun text(canvas: Canvas, line: String, x: Float, y: Float, size: Float, color: Int,
                     align: Paint.Align = Paint.Align.LEFT) {
        type.textSize = size * unit
        type.color = color
        type.textAlign = align
        canvas.drawText(line, x, y, type)
    }

    private fun fit(canvas: Canvas, line: String, x: Float, y: Float, width: Float, size: Float, color: Int) {
        type.textSize = size * unit
        val ratio = (width / type.measureText(line).coerceAtLeast(1f)).coerceAtMost(1f)
        text(canvas, line, x, y, size * ratio, color)
    }

    private fun wrapped(canvas: Canvas, line: String, x: Float, y: Float, width: Float,
                        size: Float, leading: Float, color: Int) {
        type.textSize = size * unit
        val count = type.breakText(line, true, width, null)
        if (count >= line.length) {
            text(canvas, line, x, y, size, color)
            return
        }
        val split = line.lastIndexOf(' ', count).takeIf { it > 0 } ?: count.coerceAtLeast(1)
        text(canvas, line.substring(0, split), x, y, size, color)
        fit(canvas, line.substring(split).trimStart(), x, y + leading * unit, width, size, color)
    }

    private companion object {
        val ringX = DoubleArray(48) { kotlin.math.cos(it * Math.PI / 24) }
        val ringY = DoubleArray(48) { kotlin.math.sin(it * Math.PI / 24) }
        const val CREAM = 0xfff5f0df.toInt()
        const val MUTED = 0xffc5ccbf.toInt()
        const val GOLD = 0xffe8c17b.toInt()
        const val GREEN = 0xff9cccab.toInt()
        const val RED = 0xffff9b88.toInt()
        const val PANEL = 0xc3111e24.toInt()
        const val ACTIVE = 0xf04e4837.toInt()
        const val EDGE = 0x8c9ca899.toInt()
        const val PALE = 0xcca3ac97.toInt()
        const val SAFE_WASH = 0x259cccab
        const val ALERT_WASH = 0x43ff795e
    }
}
