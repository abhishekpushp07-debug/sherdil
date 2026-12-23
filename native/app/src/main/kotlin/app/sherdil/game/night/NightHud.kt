package app.sherdil.game.night

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.util.SparseArray
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Action
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.ArmourPiece
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Player
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.hostile
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

internal enum class Control { MOVE, LOOK, SPRINT, STANCE, ROLL, RELOAD, HEAL, FIRE, USE, COVER, SWAP, RETRY, WARNING }

/** A marker on a free side can still become a normal drag. A second pointer may only tap it. */
internal fun pressControl(area: Control, busy: Boolean, warning: Long?): Control? = when {
    !busy -> area
    warning != null && (area == Control.MOVE || area == Control.LOOK) -> Control.WARNING
    else -> null
}

internal fun Control.releasesOn(area: Control?): Boolean =
    this == area || this == Control.WARNING && (area == Control.MOVE || area == Control.LOOK)

internal class FieldTouch(
    val control: Control, val x: Float, val y: Float, val actor: Foe?, val scale: Float = 1f,
    val edge: Boolean = false,
) {
    var lastX = x
    var lastY = y
    var dragged = false
        private set

    // Look uses display pixels. Buttons and the floating stick retain their logical tolerance.
    private fun pastTap(distance: Float) =
        if (control == Control.LOOK) distance * scale >= 10f else distance > 12f

    fun travel(px: Float, py: Float): Float {
        val distance = hypot(px - x, py - y)
        if (pastTap(distance)) dragged = true
        return distance
    }

    fun finishHeld(game: NightSession, pointer: Int, uptime: Long, inStance: Boolean, cancelled: Boolean): Boolean {
        if (control == Control.STANCE) game.releaseStance(pointer, uptime, inStance && !cancelled)
        if (control == Control.USE) {
            if (cancelled) game.cancelUse() else game.use(false)
        }
        if (control == Control.COVER) game.cover(false)
        return !cancelled
    }

    fun releasesOn(area: Control?, px: Float, py: Float): Boolean {
        if (!control.releasesOn(area)) return false
        return when (control) {
            Control.ROLL, Control.RELOAD, Control.HEAL, Control.SWAP, Control.FIRE, Control.MOVE, Control.LOOK, Control.WARNING ->
                !dragged && !pastTap(hypot(px - x, py - y))
            else -> true
        }
    }
}

/** One overlay and one hit map. Positions below use a 720-unit short side in either orientation. */
internal class NightHud(
    context: Context,
    private val patrol: PatrolStart,
    val camera: ChaseCamera,
    private val wake: () -> Unit,
) : View(context) {
    private val cream = FieldLabel.text
    private val gold = 0xffffca68.toInt()
    private val danger = 0xffff806c.toInt()
    private val green = 0xff9cd8ac.toInt()
    private val dark = 0xff101d23.toInt()
    private val panel = FieldLabel.backing
    private val rim = 0x7dd6e7dd
    // Opaque text keeps 6.35:1 contrast even with white snow behind the panel.
    private val ammoDetail = 0xffd6e7dd.toInt()
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val lettering = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setShadowLayer(3f, 0f, 1f, 0xaa000000.toInt())
    }
    private val warningCount = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = lettering.typeface
        textAlign = Paint.Align.CENTER
        textSize = AmmoText.roundsSize
        color = AmmoText.warningInk
    }
    private val wash = Paint()
    private val path = Path()
    private val insas = Path()
    private val insasScale = with(lettering) {
        textSize = AmmoText.titleSize
        InsasBadge.titleScale(measureText(InsasBadge.title))
    }
    private val touches = SparseArray<FieldTouch>()
    private var buttons = FieldControls(720f, 720f)
    private val health = HealthBar()
    private val helmet = ArmourPanel(ArmourPiece.HELMET)
    private val vest = ArmourPanel(ArmourPiece.VEST)
    private val headings = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    private val edges = EdgeWarnings()
    private val map = FieldMap()
    private val vignette = FieldVignette()
    private val settle = SettleArc()
    private val kinds = FoeKind.entries.map { it.id.replaceFirstChar(Char::uppercaseChar) }
    private val warningSpan = with(lettering) {
        textSize = EdgeWarnings.TEXT_SIZE
        val range = measureText("888 m")
        FloatArray(kinds.size) { EdgeWarnings.halfWidth(measureText(kinds[it]), range) }
    }
    private val session get() = patrol.session
    private val world get() = session.world
    private val man get() = world.soldier
    private val mission get() = session.view
    private var scale = 1f
    private var w = 720f
    private var h = 720f
    private var thumbX = 0f
    private var thumbY = 0f
    private var moved = false

    init {
        isClickable = true
        contentDescription = "Chowki 7. Drag left to move, right to look. Tap a threat to face it."
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        if (oldWidth > 0 && oldHeight > 0) cancelTouch()
        if (width <= 0 || height <= 0) return
        scale = min(width, height) / 720f
        w = width / scale
        h = height / scale
        vignette.place(w, h)
        helmet.place(w)
        vest.place(w)
        buttons = FieldControls(w, h)
        val fire = buttons.fire
        insas.rewind()
        var started = false
        InsasBadge.outline { x, y ->
            if (started) insas.lineTo(fire.left + x, fire.top + y)
            else insas.moveTo(fire.left + x, fire.top + y)
            started = true
        }
        insas.close()
        wash.shader = LinearGradient(0f, 0f, 0f, 159f, 0xcd07121b.toInt(), Color.TRANSPARENT, Shader.TileMode.CLAMP)
    }

    fun refresh() {
        // Consume even when muted. Android honours the global preference with no override flags.
        val pulse = session.takePulse()
        if (pulse != FieldPulse.NONE && hasWindowFocus() && isHapticFeedbackEnabled) {
            val effect = when (pulse) {
                FieldPulse.HURT -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT
                    else HapticFeedbackConstants.CONTEXT_CLICK
                FieldPulse.BOOM -> HapticFeedbackConstants.LONG_PRESS
                else -> HapticFeedbackConstants.CLOCK_TICK
            }
            performHapticFeedback(effect)
        }
        if (thumbX != 0f || thumbY != 0f) steer(moved = false)
        invalidate()
    }

    private fun steer(moved: Boolean) {
        session.steer(thumbX / STICK.toDouble(), -thumbY / STICK.toDouble(), camera, moved)
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        // A system overlay can take focus without pausing the activity.
        if (!hasWindowFocus) cancelTouch() else session.takePulse()
    }

    fun cancelTouch() {
        camera.assistance.cancel()
        touches.clear()
        edges.clear()
        session.pause()
        patrol.confirmations.clear()
        thumbX = 0f
        thumbY = 0f
        invalidate()
    }

    private fun ink(color: Int, stroke: Float = 0f): Paint {
        pen.color = color
        pen.style = if (stroke > 0f) Paint.Style.STROKE else Paint.Style.FILL
        pen.strokeWidth = stroke
        return pen
    }

    private fun Canvas.label(
        text: String, x: Float, y: Float, size: Float, color: Int = cream, align: Paint.Align = Paint.Align.CENTER,
    ) {
        lettering.textAlign = align
        lettering.textSize = size
        lettering.color = color
        drawText(text, x, y, lettering)
    }

    private fun Canvas.fittedLabel(text: String, x: Float, y: Float, size: Float, color: Int) {
        lettering.textSize = size
        lettering.textScaleX = AmmoText.fit(lettering.measureText(text))
        label(text, x, y, size, color)
        lettering.textScaleX = 1f
    }

    private fun Canvas.fieldLabel(text: String, x: Float, baseline: Float, size: Float) {
        lettering.textSize = size
        val half = FieldLabel.halfWidth(lettering.measureText(text))
        drawRoundRect(x - half, baseline - FieldLabel.above, x + half, baseline + FieldLabel.below,
            8f, 8f, ink(panel))
        label(text, x, baseline, size)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.save()
        canvas.scale(scale, scale)
        if (world.status == Status.PLAYING) {
            vignette.draw(canvas, suppressionEdgeAlpha(world),
                healthEdgeAlpha(man.hp, world.tick, camera.assistance.reducedMotion))
            canvas.drawRect(0f, 0f, w, 159f, wash)
            val objective = session.currentObjective()
            placeWarnings()
            map.draw(canvas, session, camera, edges, objective?.at, w, h, scale)
            if (objective != null) navigation(canvas, objective)
            combat(canvas)
            confirmations(canvas)
            controls(canvas)
        } else {
            ending(canvas)
        }
        canvas.restore()
    }

    private fun navigation(c: Canvas, objective: FieldObjective) = with(c) {
        drawRect(24f, 25f, 29f, 88f, ink(gold))
        label(HeaderText.progress(objective.number), HeaderText.progressX, 44f, HeaderText.progressSize, gold, Paint.Align.LEFT)
        label(objective.title, 43f, 82f, 30f, cream, Paint.Align.LEFT)
        val clock = mission.secondsLeft
        val hut = mission.hutHealth
        if (clock != null) {
            val detail = if (hut == null) "Carrying  ${mission.devices}" else "Hut  ${hut.roundToInt()}%"
            val time = "${clock}s    ·    $detail"
            val baseline = HeaderText.clockY
            lettering.textSize = HeaderText.clockSize
            drawRoundRect(36f, baseline - FieldLabel.above, 50f + lettering.measureText(time),
                baseline + FieldLabel.below, 8f, 8f, ink(panel))
            label(time, 43f, baseline, HeaderText.clockSize,
                if (clock < 10) EdgeWarnings.rangeInk else cream, Paint.Align.LEFT)
        }
        val mid = w / 2
        if (w >= HeaderText.compassFrom) {
            val yaw = camera.yawDegrees
            val center = (yaw / 15.0).roundToInt()
            for (slot in center - 4..center + 4) {
                val x = HeaderText.compassX(w, slot, yaw)
                val i = (slot % 24 + 24) % 24
                if (i % 3 == 0) label(headings[i / 3], x, 43f, HeaderText.compassSize)
                else drawLine(x, 28f, x, 39f, ink(rim, 2f))
            }
            drawLine(mid, 51f, mid, 61f, ink(gold, 4f))
        }
        health.read(man, w)
        val x = health.left
        val hpInk = if (health.points < 30) danger else green
        val cross = x + StatusHeader.crossCentre
        val arm = StatusHeader.crossRadius
        drawLine(cross - arm, 39f, cross + arm, 39f, ink(hpInk, 6f))
        drawLine(cross, 39f - arm, cross, 39f + arm, ink(hpInk, 6f))
        label(health.points.toString(), x + StatusHeader.numberX, 50f, 30f, cream, Paint.Align.LEFT)
        val icon = world.stanceIcon
        stance(icon, x)
        label(icon.title, x + StatusHeader.captionRight, 48f, StatusHeader.captionSize, cream, Paint.Align.RIGHT)
        with(health) {
            drawRoundRect(left, top, right, bottom, 5f, 5f, ink(panel))
            drawRoundRect(left, top, fill, bottom, 5f, 5f, ink(hpInk))
            drawRect(mark - 3.5f, top, mark + 3.5f, bottom, ink(outline))
            drawRect(mark - 1.5f, top, mark + 1.5f, bottom, ink(markInk))
        }
        val stamina = (man.stamina / Player.STAMINA).toFloat().coerceIn(0f, 1f)
        drawRect(x, 83f, x + AwarenessEye.staminaWidth, 87f, ink(panel))
        drawRect(x, 83f, x + AwarenessEye.staminaWidth * stamina, 87f, ink(gold))
        awareness()
        armour(helmet)
        armour(vest)

        val target = objective.at ?: return@with
        val metres = objective.metresFrom(man.pos) ?: return@with
        val point = camera.project(target.x, snowHeight(target.y) + objective.raised + 1.7, target.y)
        val sx = point.x / scale
        val sy = point.y / scale
        val here = point.depth > 0 && sx in 53f..w - 53f && sy in 147f..h - 170f
        val markerX = if (here) sx else mid
        val markerY = if (here) sy else if (w >= HeaderText.compassFrom) 97f else 160f
        save()
        translate(markerX, markerY)
        if (!here) rotate(bearing(target))
        path.rewind()
        path.moveTo(0f, -18f)
        path.lineTo(14f, if (here) 0f else 13f)
        path.lineTo(0f, if (here) 18f else 6f)
        path.lineTo(-14f, if (here) 0f else 13f)
        path.close()
        drawPath(path, ink(panel))
        drawPath(path, ink(gold, 3.5f))
        restore()
        fieldLabel("$metres m", markerX,
            FieldLabel.distanceBaseline(markerX, markerY, w), FieldLabel.distanceSize)
    }

    /** The lid opens in three distinct shapes. The track below it shows the exact share. */
    private fun Canvas.awareness() {
        val eye = session.eye
        save()
        translate(AwarenessEye.left(w), AwarenessEye.top)
        drawRoundRect(0f, 0f, AwarenessEye.width, AwarenessEye.height, 9f, 9f, ink(panel))
        path.rewind()
        val state = eye.state
        if (state == AwarenessEye.State.HIDDEN) {
            val lash = ink(cream, 3.5f)
            path.moveTo(4f, 13f)
            path.quadTo(24.5f, 35f, 45f, 13f)
            drawPath(path, lash)
            drawLine(10f, 19f, 6f, 24f, lash)
            drawLine(24.5f, 24f, 24.5f, 30f, lash)
            drawLine(39f, 19f, 43f, 24f, lash)
        } else {
            val seen = state == AwarenessEye.State.SEEN
            val color = if (seen) EdgeWarnings.rangeInk else gold
            val opening = if (seen) 23f else 13f
            path.moveTo(4f, 17f)
            path.quadTo(24.5f, 17f - opening, 45f, 17f)
            path.quadTo(24.5f, 17f + opening, 4f, 17f)
            path.close()
            drawPath(path, ink(color, 3.5f))
            drawCircle(24.5f, 17f, if (seen) 7f else 4f, ink(color))
            drawRect(4f, 33f, 45f, 38f, ink(dark))
            drawRect(4f, 33f, 4f + 41f * eye.fill.toFloat(), 38f, ink(color))
        }
        restore()
    }

    /** The status silhouette shows the resolved pose, independent of the action available below. */
    private fun Canvas.stance(icon: StanceIcon, barX: Float) {
        save()
        translate(barX + StatusHeader.iconLeft, StatusHeader.iconTop)
        val pad = StatusHeader.iconPad
        val end = StatusHeader.iconSize + pad
        drawRoundRect(-pad, -pad, end, end, 8f, 8f, ink(StatusHeader.iconBacking))
        silhouette(icon, cream)
        restore()
    }

    private fun Canvas.silhouette(icon: StanceIcon, color: Int) {
        val limb = ink(color, 4f)
        when (icon) {
            StanceIcon.STANDING -> {
                drawLine(20f, 13f, 17f, 25f, limb)
                drawLine(20f, 14f, 11f, 22f, limb)
                drawLine(20f, 14f, 26f, 21f, limb)
                drawLine(26f, 21f, 34f, 18f, limb)
                drawLine(17f, 25f, 10f, 38f, limb)
                drawLine(17f, 25f, 29f, 38f, limb)
                drawCircle(22f, 6f, 5f, ink(color))
            }
            StanceIcon.CROUCHED -> {
                drawLine(22f, 18f, 12f, 28f, limb)
                drawLine(20f, 21f, 34f, 21f, limb)
                drawLine(12f, 28f, 29f, 28f, limb)
                drawLine(29f, 28f, 32f, 37f, limb)
                drawLine(12f, 28f, 16f, 36f, limb)
                drawLine(5f, 36f, 16f, 36f, limb)
                drawCircle(25f, 11f, 5f, ink(color))
            }
            StanceIcon.PRONE -> {
                drawLine(3f, 32f, 15f, 29f, limb)
                drawLine(15f, 29f, 26f, 26f, limb)
                drawLine(26f, 26f, 31f, 32f, limb)
                drawLine(31f, 32f, 38f, 32f, limb)
                drawCircle(31f, 20f, 5f, ink(color))
            }
            StanceIcon.ROLLING -> {
                drawArc(3f, 3f, 38f, 38f, -34f, 270f, false, limb)
                drawLine(4f, 6f, 12f, 6f, limb)
                drawLine(12f, 6f, 12f, 14f, limb)
                drawArc(13f, 15f, 28f, 29f, 10f, 245f, false, limb)
                drawCircle(26f, 16f, 4f, ink(color))
            }
            StanceIcon.DUCKED, StanceIcon.PEEKING -> {
                if (icon == StanceIcon.PEEKING) {
                    drawLine(23f, 13f, 16f, 26f, limb)
                    drawLine(21f, 17f, 36f, 17f, limb)
                    drawCircle(26f, 6f, 5f, ink(color))
                } else {
                    drawCircle(18f, 19f, 5f, ink(color))
                }
                drawRoundRect(2f, 25f, 39f, 39f, 3f, 3f, ink(color))
                drawLine(8f, 32f, 32f, 32f, ink(dark, 2f))
            }
        }
    }

    private fun Canvas.armour(badge: ArmourPanel) {
        if (!badge.read(man)) return
        save()
        translate(badge.left, badge.top)
        drawRoundRect(0f, 0f, badge.width, badge.height, 10f, 10f, ink(panel))
        path.rewind()
        if (badge.piece == ArmourPiece.HELMET) {
            path.moveTo(7f, 25f)
            path.cubicTo(7f, -4f, 47f, -4f, 47f, 25f)
            path.lineTo(43f, 34f)
            path.lineTo(38f, 34f)
            path.lineTo(37f, 27f)
            path.lineTo(17f, 27f)
            path.lineTo(16f, 34f)
            path.lineTo(11f, 34f)
            path.close()
            drawPath(path, ink(cream))
            drawLine(6f, 25f, 48f, 25f, ink(cream, 3f))
            drawLine(9f, 21f, 45f, 21f, ink(dark, 3f))
            path.rewind()
            path.moveTo(14f, 32f)
            path.quadTo(27f, 53f, 40f, 32f)
            drawPath(path, ink(cream, 3f))
        } else {
            path.moveTo(7f, 5f)
            path.lineTo(17f, 3f)
            path.lineTo(27f, 13f)
            path.lineTo(37f, 3f)
            path.lineTo(47f, 5f)
            path.quadTo(40f, 19f, 48f, 22f)
            path.lineTo(45f, 44f)
            path.lineTo(9f, 44f)
            path.lineTo(6f, 22f)
            path.quadTo(14f, 19f, 7f, 5f)
            path.close()
            drawPath(path, ink(cream))
            drawLine(27f, 13f, 27f, 42f, ink(dark, 2.5f))
            drawLine(10f, 28f, 44f, 28f, ink(dark, 3f))
        }
        label(ARMOUR_LEVELS[badge.level], 63f, 33f, 26f)
        drawRoundRect(7f, 46f, 73f, 51f, 2f, 2f, ink(0xff4b5c61.toInt()))
        drawRoundRect(7f, 46f, 7f + 66f * badge.share, 51f, 2f, 2f, ink(if (badge.share <= .25f) gold else green))
        restore()
    }

    private fun bearing(pos: Vec2) =
        (Math.toDegrees(atan2(pos.x - man.pos.x, man.pos.y - pos.y)) - camera.yawDegrees).toFloat()

    private fun Canvas.reticle(x: Float, y: Float, sight: FieldReticle) {
        val r = sight.radius
        settle.read(world, session.autoFire)
        val blocked = sight == FieldReticle.BLOCKED
        val color = if (blocked) danger else gold
        drawCircle(x, y, r, ink(panel, 5.5f))
        drawCircle(x, y, r, ink(color, 2.5f))
        if (blocked) {
            val d = r * .7071f
            drawLine(x - d, y + d, x + d, y - d, ink(panel, 5.5f))
            drawLine(x - d, y + d, x + d, y - d, ink(color, 2.5f))
        } else if (settle.held) {
            drawLine(x - r, y, x + r, y, ink(panel, 6f))
            drawLine(x - r, y, x + r, y, ink(gold, 3f))
        } else if (settle.progress > 0f) {
            val outer = r + 6f
            val sweep = settle.progress * 360f
            drawArc(x - outer, y - outer, x + outer, y + outer, -90f, sweep, false, ink(panel, 6f))
            drawArc(x - outer, y - outer, x + outer, y + outer, -90f, sweep, false, ink(cream, 3f))
        }
    }

    private fun ScreenPoint.inField() = depth > 0 && x / scale in 24f..w - 24f && y / scale in 94f..h - 84f

    private fun placeWarnings() {
        edges.clear()
        for (id in session.warnings) {
            val foe = world.foe(id) ?: continue
            if (foe.hostile && (id !in world.visible || !camera.projectFigure(foe).inField())) {
                edges.offer(foe, man.pos, warningSpan[foe.kind.ordinal])
            }
        }
        edges.place(man.pos, camera.yawDegrees, w, h)
    }

    private fun combat(c: Canvas) {
        for (foe in world.foes) {
            if (!foe.hostile || foe.id !in world.visible) continue
            val warns = foe.id in session.warnings
            val point = camera.projectFigure(foe)
            val x = point.x / scale
            val y = point.y / scale
            val onScreen = point.inField()
            val mark = threatMark(onScreen, warns) { camera.figureHeight(foe, scale) }
            if (onScreen) {
                if (man.aim.target == foe.id && man.gun != null) {
                    c.reticle(x, y, world.reticleFor(foe) ?: continue)
                } else {
                    c.drawLine(x - 10f, y - 31f, x, y - 24f, ink(danger, 4f))
                    c.drawLine(x + 10f, y - 31f, x, y - 24f, ink(danger, 4f))
                    if (mark == ThreatMark.RING) c.drawCircle(x, y, 19f, ink(danger, 2.5f))
                }
            }
        }
        for (i in 0 until edges.size) {
            val mark = edges[i]
            val left = mark.x < w / 2
            val arrow = if (left) -mark.arrowOffset else mark.arrowOffset
            c.save()
            c.translate(mark.x, mark.y)
            c.drawRoundRect(-mark.halfWidth, -mark.halfHeight, mark.halfWidth, mark.halfHeight, 10f, 10f, ink(panel))
            c.save()
            c.translate(arrow, 0f)
            c.rotate(mark.angle)
            c.drawLine(-8f, 5f, 0f, -7f, ink(danger, 4f))
            c.drawLine(8f, 5f, 0f, -7f, ink(danger, 4f))
            c.restore()
            val name = kinds[mark.foe.kind.ordinal]
            c.label(name, mark.nameX(left), if (mark.stacked) -4f else 7f,
                EdgeWarnings.TEXT_SIZE, cream, Paint.Align.LEFT)
            c.label("${mark.metres.roundToInt()} m", mark.rangeX(left), if (mark.stacked) 18f else 7f,
                EdgeWarnings.TEXT_SIZE, EdgeWarnings.rangeInk, Paint.Align.RIGHT)
            c.restore()
        }
    }

    private fun confirmations(c: Canvas) {
        val effects = patrol.confirmations
        val tick = patrol.presentationTick
        if (!effects.hasPending(world, tick)) return
        val eye = Vec3(camera.eyeX, camera.eyeY, camera.eyeZ)
        effects.forEachVisible(world, tick, eye) { mark, opacity ->
            val point = mark.point
            val projected = confirmationPoint(camera.project(point.x, point.y, point.z), scale, w, h)
                ?: return@forEachVisible
            path.rewind()
            val color = when (mark.kind) {
                ConfirmationKind.HIT -> {
                    for (dx in -1..1 step 2) for (dy in -1..1 step 2) {
                        path.moveTo(4f * dx, 4f * dy)
                        path.lineTo(9f * dx, 9f * dy)
                    }
                    cream
                }
                ConfirmationKind.HEAD -> {
                    path.moveTo(0f, -10f)
                    path.lineTo(10f, 0f)
                    path.lineTo(0f, 10f)
                    path.lineTo(-10f, 0f)
                    path.close()
                    gold
                }
                ConfirmationKind.KILL -> {
                    path.moveTo(-11f, -10f)
                    path.lineTo(0f, -15f)
                    path.lineTo(11f, -10f)
                    path.moveTo(-11f, 10f)
                    path.lineTo(0f, 15f)
                    path.lineTo(11f, 10f)
                    gold
                }
            }
            c.save()
            c.translate(projected.x, projected.y)
            c.drawPath(path, ink(dark, 5f).apply { alpha = (opacity * 190f).roundToInt() })
            c.drawPath(path, ink(color, 2.6f).apply { alpha = (opacity * 255f).roundToInt() })
            c.restore()
        }
    }

    private fun controls(c: Canvas) = with(c) {
        val held = active(Control.MOVE)
        val x = held?.x ?: buttons.stickX
        val y = held?.y ?: buttons.stickY
        drawCircle(x, y, STICK, ink(0x50102227))
        drawCircle(x, y, STICK, ink(rim, 2f))
        for (i in 0..3) {
            drawLine(x, y - STICK + 9f, x, y - STICK + 17f, ink(rim, 4f))
            rotate(90f, x, y)
        }
        drawCircle(x + thumbX, y + thumbY, 31f, ink(if (held != null) gold else 0x80f5f1dd.toInt()))
        if (!moved && held == null) fieldLabel("MOVE", x, y + STICK + 34f, FieldLabel.moveSize)
        control(buttons.sprint, "Sprint", session.sprinting) {
            for (i in -1..0) {
                drawLine(-17f, 6f + 14f * i, 0f, -6f + 14f * i, ink(it, 5f))
                drawLine(17f, 6f + 14f * i, 0f, -6f + 14f * i, ink(it, 5f))
            }
        }
        if (session.showHeal) {
            val progress = session.healProgress
            control(buttons.heal, "Heal", active(Control.HEAL) != null || progress > 0f) { color ->
                val plus = ink(color, 9f)
                drawLine(-15f, 0f, 15f, 0f, plus)
                drawLine(0f, -15f, 0f, 15f, plus)
            }
            if (progress > 0f) with(buttons.heal) {
                drawArc(left + 3f, top + 3f, right - 3f, bottom - 3f, -90f, 360f * progress, false, ink(green, 5f))
            }
        }
        control(buttons.roll, app.sherdil.rules.CoverWord.ROLL.english,
            active(Control.ROLL) != null || man.action is Action.Roll) { color ->
            save()
            translate(-20f, -20f)
            silhouette(StanceIcon.ROLLING, color)
            restore()
        }
        val cover = session.coverCue(active(Control.COVER) != null)
        if (cover != null) {
            val shelter = buttons.shelter
            val blind = cover == CoverCue.HOLDING && world.controls.blind
            val title = if (blind) "Blind" else if (cover == CoverCue.HOLDING) "Holding" else "Cover"
            control(shelter, title, cover != CoverCue.READY) { color ->
                drawRoundRect(-21f, 0f, 21f, 14f, 3f, 3f, ink(color))
                drawCircle(0f, -12f, 6f, ink(color))
                drawLine(0f, -5f, 0f, 0f, ink(color, 5f))
            }
            if (cover == CoverCue.HOLDING && mission.button == null) {
                val hintX = shelter.x - 12f
                if (session.autoFire) {
                    fieldLabel(if (blind) "Lower to stop" else "Slide up to fire",
                        hintX, shelter.top - 54f, FieldLabel.buttonSize)
                }
                fieldLabel("Release to peek", hintX, shelter.top - 16f, FieldLabel.buttonSize)
            }
        }
        val action = session.stanceAction
        control(buttons.crouch, action.title, active(Control.STANCE) != null) { color ->
            save()
            translate(StanceAction.symbolLeft, StanceAction.symbolTop)
            silhouette(action.symbol, color)
            restore()
            val arrow = ink(color, StanceAction.stroke)
            val tip = if (action.rises) StanceAction.arrowTop else StanceAction.arrowBottom
            val wingY = tip + if (action.rises) StanceAction.wing else -StanceAction.wing
            val stem = StanceAction.arrowX
            drawLine(stem, StanceAction.arrowTop, stem, StanceAction.arrowBottom, arrow)
            drawLine(stem - StanceAction.wing, wingY, stem, tip, arrow)
            drawLine(stem + StanceAction.wing, wingY, stem, tip, arrow)
        }
        val loading = man.action is Action.Reload
        control(buttons.reload, if (loading) "Loading" else "Reload", loading) {
            drawArc(-17f, -22f, 17f, 12f, -38f, 284f, false, ink(it, 4f))
            drawLine(-7f, -21f, -17f, -24f, ink(it, 4f))
            drawLine(-7f, -21f, -12f, -10f, ink(it, 4f))
        }
        val fire = buttons.fire
        drawPanel(fire, 16f, ink(panel))
        drawPanel(fire, 16f, ink(rim, 1.5f))
        val gun = man.gun
        val supply = man.readAmmo(world.tick)
        val changing = man.action as? Action.Swap
        val other = (changing?.to ?: session.nextWeapon)?.let { man[it] }
        if (other != null) {
            val swap = buttons.swap
            val accent = if (gun?.rounds == 0 && other.rounds > 0) gold else cream
            drawPanel(swap, 14f, ink(panel))
            drawPanel(swap, 14f, ink(if (changing != null) gold else rim, 1.5f))
            label(if (changing != null) "Drawing" else "Switch", swap.x, swap.top + 25f,
                AmmoText.swapSize, accent)
            fittedLabel(other.weapon.fieldName, swap.x, swap.top + 54f, AmmoText.swapSize, accent)
        }
        val divider = fire.left + AmmoText.divider
        val cx = fire.left + AmmoText.divider / 2
        if (gun == null) {
            label(supply.title, cx, fire.top + 49f, 25f)
        } else {
            if (gun.weapon == Weapon.INSAS) {
                drawPath(insas, ink(gold))
                lettering.textScaleX = insasScale
                label(InsasBadge.title, fire.left + InsasBadge.titleLeft + InsasBadge.titleWidth / 2,
                    fire.top + AmmoText.titleY, AmmoText.titleSize)
                lettering.textScaleX = 1f
            } else {
                val name = gun.weapon.fieldName.removeSuffix(" " + supply.calibre)
                fittedLabel(name, cx, fire.top + AmmoText.titleY, AmmoText.titleSize, cream)
            }
            val strip = supply.warningStrip
            if (strip != 0) {
                drawRoundRect(fire.left + AmmoText.warningInset, fire.top + AmmoText.warningTop,
                    divider - AmmoText.warningInset, fire.top + AmmoText.warningBottom, 5f, 5f, ink(strip))
                drawText(supply.countLabel, cx, fire.top + AmmoText.warningBaseline, warningCount)
            } else {
                label(supply.countLabel, cx, fire.top + AmmoText.roundsY, AmmoText.roundsSize)
            }
            fittedLabel(supply.detail, cx, fire.top + AmmoText.detailY, AmmoText.detailSize, ammoDetail)
        }
        drawLine(divider, fire.top + 14f, divider, fire.bottom - 14f, ink(rim, 1.5f))
        val enabled = session.autoFire
        val color = if (enabled) green else gold
        val modeX = (fire.right + divider) / 2
        label(if (enabled) "AUTO" else "HOLD", modeX, fire.top + 37f, AmmoText.modeSize, color)
        label("FIRE", modeX, fire.top + 62f, AmmoText.modeSize)
        val prompt = session.fieldPrompt()
        if (prompt != null) {
            val use = buttons.use
            drawPanel(use, 16f, ink(gold))
            fittedLabel(prompt, use.x, use.y + 8f, FieldLabel.promptSize, dark)
            val pct = mission.progress.toFloat().coerceIn(0f, 1f)
            if (pct > 0f) drawRect(use.left + 10f, use.bottom - 15f, use.left + 10f + (use.right - use.left - 20f) * pct, use.bottom - 9f, ink(dark))
        }
    }

    private fun Canvas.drawPanel(area: ButtonArea, radius: Float, paint: Paint) =
        drawRoundRect(area.left, area.top, area.right, area.bottom, radius, radius, paint)

    private inline fun Canvas.control(area: ButtonArea, title: String, on: Boolean, symbol: Canvas.(Int) -> Unit) {
        save()
        translate(area.x, area.y)
        val r = area.radius
        drawCircle(0f, 0f, r, ink(if (on) 0xe55a4522.toInt() else panel))
        drawCircle(0f, 0f, r, ink(if (on) gold else rim, 2f))
        translate(0f, FieldLabel.symbolY)
        symbol(if (on) gold else cream)
        label(title, 0f, FieldLabel.buttonBaseline - FieldLabel.symbolY, FieldLabel.buttonSize)
        restore()
    }

    private fun ending(c: Canvas) = with(c) {
        val won = world.status == Status.WON
        drawColor(0xbe091319.toInt())
        confirmations(c)
        label("CHOWKI 7    /    PEHLI RAAT", w / 2, h / 2 - 106f, 24f, gold)
        val line = if (won) "The post held" else if (man.hp <= 0.0) "Soldier down" else "Signal hut lost"
        label(line, w / 2, h / 2 - 36f, 51f)
        label("${session.playerShots} shots    ·    ${session.run} retries", w / 2, h / 2 + 12f, 26f)
        if (!won) {
            val retry = buttons.retry
            drawPanel(retry, 15f, ink(gold))
            label("Try again", retry.x, retry.y + 9f, 30f, dark)
        }
    }

    private fun active(control: Control): FieldTouch? {
        for (i in 0 until touches.size()) if (touches.valueAt(i).control == control) return touches.valueAt(i)
        return null
    }

    private fun controlAt(x: Float, y: Float): Control? = buttons.controlAt(x, y, session)

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val focused = hasWindowFocus()
        if (!focused && event.actionMasked != MotionEvent.ACTION_CANCEL) return true
        val index = event.actionIndex
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                camera.interruptGlance()
                val x = event.getX(index) / scale
                val y = event.getY(index) / scale
                val area = controlAt(x, y) ?: return true
                // A warning can move to a different lane, or into the world, before release.
                val warning = if (area == Control.MOVE || area == Control.LOOK) edges.foeAt(x, y) else null
                val control = pressControl(area, active(area) != null, warning?.id) ?: return true
                touches.put(event.getPointerId(index), session.beginTouch(control, x, y, warning, scale, camera))
                if (control == Control.STANCE) session.pressStance(event.getPointerId(index), event.eventTime, focused)
                if (control == Control.USE) session.use(true)
                if (control == Control.COVER) session.cover(true)
            }
            MotionEvent.ACTION_MOVE -> for (i in 0 until event.pointerCount) {
                val touch = touches.get(event.getPointerId(i)) ?: continue
                val x = event.getX(i) / scale
                val y = event.getY(i) / scale
                if (touch.control == Control.STANCE && !buttons.crouch.hitsRound(x, y)) {
                    session.releaseStance(event.getPointerId(i), event.eventTime, inside = false)
                }
                if (touch.control == Control.LOOK) {
                    buttons.look(touch, x, y, camera)
                    continue
                }
                val dx = x - touch.x
                val dy = y - touch.y
                val travel = touch.travel(x, y)
                if (!touch.dragged) continue
                when (touch.control) {
                    Control.MOVE -> {
                        moved = true
                        val factor = STICK / maxOf(STICK, travel)
                        thumbX = dx * factor
                        thumbY = dy * factor
                        steer(moved = true)
                    }
                    Control.COVER -> session.slideCover(dx, dy)
                    else -> Unit
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val id = event.getPointerId(index)
                val touch = touches.get(id) ?: return true
                touches.remove(id)
                val x = event.getX(index) / scale
                val y = event.getY(index) / scale
                if (touch.control == Control.MOVE) {
                    thumbX = 0f
                    thumbY = 0f
                    session.move(0.0, 0.0, camera.yawDegrees)
                }
                // Palm rejection can cancel this pointer while the other thumb stays down.
                val cancelled = event.flags and MotionEvent.FLAG_CANCELED != 0
                val released = touch.finishHeld(session, id, event.eventTime, buttons.crouch.hitsRound(x, y), cancelled)
                if (released && buttons.release(touch, x, y, session, camera)) when (touch.control) {
                    Control.SPRINT -> session.toggleSprint()
                    Control.ROLL -> session.roll()
                    Control.RELOAD -> session.reload()
                    Control.HEAL -> session.heal()
                    Control.SWAP -> session.switchWeapon()
                    Control.FIRE -> session.toggleAutoFire()
                    Control.RETRY -> {
                        cancelTouch()
                        session.retry()
                        wake()
                    }
                    Control.MOVE, Control.LOOK, Control.WARNING -> session.tapField(touch, camera, x, y)
                    Control.STANCE, Control.USE, Control.COVER -> Unit
                }
            }
            MotionEvent.ACTION_CANCEL -> cancelTouch()
        }
        invalidate()
        return true
    }

    private companion object {
        const val STICK = 80f
        val ARMOUR_LEVELS = Array(ArmourLevel.entries.size + 1) { it.toString() }
    }
}
