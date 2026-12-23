package app.sherdil.game.night

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.SparseArray
import android.view.MotionEvent
import android.view.View
import app.sherdil.firstnight.DEVICE
import app.sherdil.firstnight.Floor
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.NightView
import app.sherdil.firstnight.SpotState
import app.sherdil.firstnight.Step
import app.sherdil.rules.Action
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.ArmourPiece
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Item
import app.sherdil.rules.Player
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

internal data class FieldObjective(val title: String, val at: Vec2?, val raised: Double)

/** Draw the next destination on its own surface. Only the mission floor unlocks the signal. */
internal fun fieldObjective(view: NightView, floor: Floor, rise: Double, device: Item? = null): FieldObjective {
    val step = view.step
    if (step is Step.Mark) {
        val roof = floor == Floor.ROOF
        // The mission still names the stair foot on the way up. Guide the eye to the top
        // without changing what the player can interact with on the exterior treads.
        val climbing = floor == Floor.OUTSIDE && rise > 0.0
        return FieldObjective(if (roof) "Light the signal" else "Reach the roof",
            if (roof || climbing) step.at else view.target, if (roof || climbing) 3.0 else 0.0)
    }
    // The nearby action can belong to optional loot. Only a required device can redirect the marker.
    val supply = device?.takeIf { it.itemId == DEVICE && (step is Step.Plant || step is Step.Defend) }
    val title = when (step) {
        is Step.Reach -> "Reach the armoury"
        is Step.Plant -> if (supply != null) "Pick up claymores" else "Plant the claymores"
        is Step.Defend -> when {
            supply != null -> "Find a claymore"
            view.target != null -> "Finish planting"
            else -> "Hold the signal hut"
        }
        is Step.Collect -> "Recover the radio"
        else -> "Chowki 7"
    }
    return FieldObjective(title, supply?.pos ?: view.target, supply?.raised ?: 0.0)
}

internal enum class Control { MOVE, LOOK, SPRINT, STANCE, RELOAD, FIRE, USE, COVER, SWAP, RETRY, WARNING }

/** A marker on a free side can still become a normal drag. A second pointer may only tap it. */
internal fun pressControl(area: Control, busy: Boolean, warning: Long?): Control? = when {
    !busy -> area
    warning != null && (area == Control.MOVE || area == Control.LOOK) -> Control.WARNING
    else -> null
}

internal fun Control.releasesOn(area: Control?): Boolean =
    this == area || this == Control.WARNING && (area == Control.MOVE || area == Control.LOOK)

/** One overlay and one hit map. Positions below use a 720-unit short side in either orientation. */
internal class NightHud(
    context: Context,
    val session: NightSession,
    val camera: ChaseCamera,
    private val wake: () -> Unit,
) : View(context) {
    private class Touch(val control: Control, val x: Float, val y: Float, val warning: Long?) {
        var lastX = x
        var lastY = y
        var dragged = false
    }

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
    private val wash = Paint()
    private val path = Path()
    private val touches = SparseArray<Touch>()
    private val sprint = RectF()
    private val crouch = RectF()
    private val reload = RectF()
    private val shelter = RectF()
    private val swap = RectF()
    private val fire = RectF()
    private val use = RectF()
    private val retry = RectF()
    private val helmet = ArmourPanel(ArmourPiece.HELMET)
    private val vest = ArmourPanel(ArmourPiece.VEST)
    private val headings = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    private val edges = EdgeWarnings()
    private val settle = SettleArc()
    private val kinds = FoeKind.entries.map { it.id.replaceFirstChar(Char::uppercaseChar) }
    private val warningSpan = with(lettering) {
        textSize = EdgeWarnings.TEXT_SIZE
        val range = measureText("888 m")
        FloatArray(kinds.size) { EdgeWarnings.halfWidth(measureText(kinds[it]), range) }
    }
    private val world get() = session.world
    private val man get() = world.soldier
    private val mission get() = session.view
    private var scale = 1f
    private var w = 720f
    private var h = 720f
    private var stickX = 0f
    private var stickY = 0f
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
        helmet.place(w)
        vest.place(w)
        stickX = if (w < 930f) 106f else 143f
        stickY = h - 156f
        val runX = maxOf(stickX, 138f)
        sprint.set(runX - 59f, h - 354f, runX + 59f, h - 252f)
        crouch.set(w - 133f, h - 153f, w - 21f, h - 41f)
        shelter.set(w - 266f, h - 153f, w - 154f, h - 41f)
        reload.set(w - 133f, h - 290f, w - 21f, h - 178f)
        use.set(w - 325f, h - 282f, w - 150f, h - 188f)
        val mid = w * .5f
        val ammo = ammoPanel(w, h)
        fire.set(ammo.left, ammo.top, ammo.left + 256f, ammo.top + 82f)
        swap.set(ammo.swapX, ammo.swapY, ammo.swapX + 155f, ammo.swapY + 70f)
        retry.set(mid - 143f, h * .5f + 54f, mid + 143f, h * .5f + 138f)
        wash.shader = LinearGradient(0f, 0f, 0f, 159f, 0xcd07121b.toInt(), Color.TRANSPARENT, Shader.TileMode.CLAMP)
    }

    fun refresh() = invalidate()

    fun cancelTouch() {
        touches.clear()
        edges.clear()
        session.pause()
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

    private fun Canvas.ammoLine(text: String, x: Float, y: Float, size: Float, color: Int) {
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
            effects(canvas)
            canvas.drawRect(0f, 0f, w, 159f, wash)
            navigation(canvas)
            combat(canvas)
            controls(canvas)
        } else {
            ending(canvas)
        }
        canvas.restore()
    }

    /** Reproject the live flash and the original trajectory on each camera turn. */
    private fun effects(c: Canvas) {
        for (burst in session.bursts.effects) {
            val age = burst.age
            if (age > 1 && burst.kind == BurstKind.FLASH || age > 2 && burst.kind == BurstKind.TRACER) continue
            val origin = burst.displayOrigin ?: continue
            val a = camera.project(origin.x, origin.y, origin.z)
            if (a.depth < .2) continue
            val x = a.x / scale
            val y = a.y / scale
            val size = (72.0 / a.depth).coerceIn(2.5, 13.0).toFloat()
            when (burst.kind) {
                BurstKind.FLASH -> {
                    val r = size * if (age == 0) 1f else .48f
                    c.drawCircle(x, y, r * 1.72f, ink(0x30ff8a31))
                    c.drawCircle(x, y, r * .82f, ink(0x9affaf45.toInt()))
                    c.drawCircle(x, y, r * .42f, ink(0xfffff4c0.toInt()))
                }
                BurstKind.TRACER -> {
                    val end = burst.to
                    val b = camera.project(end.x, end.y, end.z)
                    if (b.depth < .2) continue
                    val dx = b.x / scale - x
                    val dy = b.y / scale - y
                    val tail = age * .34f
                    val head = min(1f, tail + .44f)
                    val color = Color.argb(212 - 52 * age, 255, 217, 147)
                    c.drawLine(x + dx * tail, y + dy * tail, x + dx * head, y + dy * head, ink(color, 1.6f))
                }
                BurstKind.HIT -> {
                    val r = 3f + age * 1.1f
                    val glint = ink(Color.argb(245 - 39 * age, 255, 225, 162), 2f)
                    for (sx in -1..1 step 2) for (sy in -1..1 step 2) {
                        c.drawLine(x + sx * r, y + sy * r, x + sx * (r + 4f), y + sy * (r + 4f), glint)
                    }
                }
                BurstKind.MISS -> {
                    val soft = if (origin.z > 118.5) 0xe2ebee else 0xcbbda6
                    val dust = ink(((147 - 24 * age) shl 24) or soft)
                    val r = size * (.31f + .12f * age)
                    val rise = size * .26f * age
                    val drift = if (burst.ordinal % 2 == 0) rise * .42f else rise * -.42f
                    c.drawCircle(x + drift, y - rise, r, dust)
                    c.drawCircle(x - drift, y - rise * .45f, r * .68f, dust)
                }
            }
        }
    }

    private fun navigation(c: Canvas) = with(c) {
        val step = mission.step
        // A placement marker is unreachable without a device. Guide the soldier
        // to the nearest remaining one first, including an unfinished late placement.
        val device = if ((step is Step.Plant || step is Step.Defend) && mission.devices == 0 &&
            SpotState.EMPTY in mission.spots
        ) {
            world.items.asSequence().filter { it.itemId == DEVICE }.minByOrNull { distance(man.pos, it.pos) }
        } else null
        val objective = fieldObjective(mission, Night.of(world).floor, man.raised, device)
        val progress = when (step) {
            is Step.Reach -> "01"
            is Step.Plant -> "02"
            is Step.Defend -> "03"
            is Step.Collect -> "04"
            else -> "05"
        }
        drawRect(24f, 25f, 29f, 88f, ink(gold))
        label(HeaderText.progress(progress), HeaderText.progressX, 44f, HeaderText.progressSize, gold, Paint.Align.LEFT)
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
        val hp = man.hp.coerceIn(0.0, 100.0).toFloat()
        val x = w - 235f
        val hpInk = if (hp < 30f) danger else green
        val cross = x + StatusHeader.crossCentre
        val arm = StatusHeader.crossRadius
        drawLine(cross - arm, 39f, cross + arm, 39f, ink(hpInk, 6f))
        drawLine(cross, 39f - arm, cross, 39f + arm, ink(hpInk, 6f))
        label("${hp.roundToInt()}", x + StatusHeader.numberX, 50f, 30f, cream, Paint.Align.LEFT)
        stance(man.stanceIcon, x)
        label(man.fieldPosture, x + StatusHeader.captionRight, 48f, StatusHeader.captionSize, cream, Paint.Align.RIGHT)
        drawRoundRect(x, 62f, x + 210f, 76f, 5f, 5f, ink(panel))
        drawRoundRect(x, 62f, x + 2.1f * hp, 76f, 5f, 5f, ink(hpInk))
        drawLine(x + 157.5f, 62f, x + 157.5f, 76f, ink(panel, 3f))
        val stamina = (man.stamina / Player.STAMINA).toFloat().coerceIn(0f, 1f)
        drawRect(x, 83f, x + AwarenessEye.staminaWidth, 87f, ink(panel))
        drawRect(x, 83f, x + AwarenessEye.staminaWidth * stamina, 87f, ink(gold))
        awareness()
        armour(helmet)
        armour(vest)

        val target = objective.at ?: return@with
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
        fieldLabel("${distance(man.pos, target).roundToInt()} m", markerX,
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
        val limb = ink(cream, 4f)
        when (icon) {
            StanceIcon.STANDING -> {
                drawLine(20f, 13f, 17f, 25f, limb)
                drawLine(20f, 14f, 11f, 22f, limb)
                drawLine(20f, 14f, 26f, 21f, limb)
                drawLine(26f, 21f, 34f, 18f, limb)
                drawLine(17f, 25f, 10f, 38f, limb)
                drawLine(17f, 25f, 29f, 38f, limb)
                drawCircle(22f, 6f, 5f, ink(cream))
            }
            StanceIcon.CROUCHED -> {
                drawLine(22f, 18f, 12f, 28f, limb)
                drawLine(20f, 21f, 34f, 21f, limb)
                drawLine(12f, 28f, 29f, 28f, limb)
                drawLine(29f, 28f, 32f, 37f, limb)
                drawLine(12f, 28f, 16f, 36f, limb)
                drawLine(5f, 36f, 16f, 36f, limb)
                drawCircle(25f, 11f, 5f, ink(cream))
            }
            StanceIcon.PRONE -> {
                drawLine(3f, 32f, 15f, 29f, limb)
                drawLine(15f, 29f, 26f, 26f, limb)
                drawLine(26f, 26f, 31f, 32f, limb)
                drawLine(31f, 32f, 38f, 32f, limb)
                drawCircle(31f, 20f, 5f, ink(cream))
            }
            StanceIcon.ROLLING -> {
                drawArc(3f, 3f, 38f, 38f, -34f, 270f, false, limb)
                drawLine(4f, 6f, 12f, 6f, limb)
                drawLine(12f, 6f, 12f, 14f, limb)
                drawArc(13f, 15f, 28f, 29f, 10f, 245f, false, limb)
                drawCircle(26f, 16f, 4f, ink(cream))
            }
            StanceIcon.DUCKED, StanceIcon.PEEKING -> {
                if (icon == StanceIcon.PEEKING) {
                    drawLine(23f, 13f, 16f, 26f, limb)
                    drawLine(21f, 17f, 36f, 17f, limb)
                    drawCircle(26f, 6f, 5f, ink(cream))
                } else {
                    drawCircle(18f, 19f, 5f, ink(cream))
                }
                drawRoundRect(2f, 25f, 39f, 39f, 3f, 3f, ink(cream))
                drawLine(8f, 32f, 32f, 32f, ink(dark, 2f))
            }
        }
        restore()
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

    private fun combat(c: Canvas) {
        edges.clear()
        for (foe in world.foes) {
            if (!foe.hostile) continue
            val seen = foe.id in world.visible
            val warns = foe.id in session.warnings
            if (!seen && !warns) continue
            val point = camera.projectFigure(foe)
            val x = point.x / scale
            val y = point.y / scale
            val onScreen = seen && point.depth > 0 && x in 24f..w - 24f && y in 94f..h - 84f
            val mark = threatMark(onScreen, warns) { camera.figureHeight(foe, scale) }
            if (onScreen) {
                if (man.aim.target == foe.id && man.gun != null) {
                    c.reticle(x, y, world.reticleFor(foe) ?: continue)
                } else {
                    c.drawLine(x - 10f, y - 31f, x, y - 24f, ink(danger, 4f))
                    c.drawLine(x + 10f, y - 31f, x, y - 24f, ink(danger, 4f))
                    if (mark == ThreatMark.RING) c.drawCircle(x, y, 19f, ink(danger, 2.5f))
                }
            } else if (mark == ThreatMark.EDGE) {
                edges.offer(foe, man.pos, warningSpan[foe.kind.ordinal])
            }
        }
        edges.place(man.pos, camera.yawDegrees, w, h)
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
            c.label(name, mark.nameX(left), 7f, EdgeWarnings.TEXT_SIZE, cream, Paint.Align.LEFT)
            c.label("${mark.metres.roundToInt()} m", mark.rangeX(left), 7f,
                EdgeWarnings.TEXT_SIZE, EdgeWarnings.rangeInk, Paint.Align.RIGHT)
            c.restore()
        }
    }

    private fun controls(c: Canvas) = with(c) {
        val held = active(Control.MOVE)
        val x = if (held != null) held.x else stickX
        val y = if (held != null) held.y else stickY
        drawCircle(x, y, STICK, ink(0x50102227))
        drawCircle(x, y, STICK, ink(rim, 2f))
        for (i in 0..3) {
            drawLine(x, y - STICK + 9f, x, y - STICK + 17f, ink(rim, 4f))
            rotate(90f, x, y)
        }
        drawCircle(x + thumbX, y + thumbY, 31f, ink(if (held != null) gold else 0x80f5f1dd.toInt()))
        if (!moved && held == null) fieldLabel("MOVE", x, y + STICK + 34f, FieldLabel.moveSize)
        control(sprint, "Sprint", session.sprinting) {
            for (i in -1..0) {
                drawLine(-17f, 6f + 14f * i, 0f, -6f + 14f * i, ink(it, 5f))
                drawLine(17f, 6f + 14f * i, 0f, -6f + 14f * i, ink(it, 5f))
            }
        }
        val low = man.stance == Stance.CROUCH
        val cover = session.coverCue(active(Control.COVER) != null)
        if (cover != null) {
            val blind = cover == CoverCue.HOLDING && world.controls.blind
            val title = if (blind) "Blind" else if (cover == CoverCue.HOLDING) "Holding" else "Cover"
            control(shelter, title, cover != CoverCue.READY) { color ->
                drawRoundRect(-21f, 0f, 21f, 14f, 3f, 3f, ink(color))
                drawCircle(0f, -12f, 6f, ink(color))
                drawLine(0f, -5f, 0f, 0f, ink(color, 5f))
            }
            if (cover == CoverCue.HOLDING && mission.button == null) {
                val hintX = shelter.centerX() - 12f
                if (session.autoFire) {
                    fieldLabel(if (blind) "Lower to stop" else "Slide up to fire",
                        hintX, shelter.top - 54f, FieldLabel.buttonSize)
                }
                fieldLabel("Release to peek", hintX, shelter.top - 16f, FieldLabel.buttonSize)
            }
        }
        control(crouch, if (low) "Stand" else "Crouch", low) { color ->
            drawCircle(10f, -21f, 7f, ink(color))
            drawLine(4f, -10f, -12f, 6f, ink(color, 8f))
            drawLine(-12f, 6f, 11f, 6f, ink(color, 6f))
            drawLine(11f, 6f, 13f, 17f, ink(color, 6f))
            drawLine(2f, -5f, 20f, -5f, ink(color, 5f))
        }
        val loading = man.action is Action.Reload
        control(reload, if (loading) "Loading" else "Reload", loading) {
            drawArc(-17f, -22f, 17f, 12f, -38f, 284f, false, ink(it, 4f))
            drawLine(-7f, -21f, -17f, -24f, ink(it, 4f))
            drawLine(-7f, -21f, -12f, -10f, ink(it, 4f))
        }
        drawRoundRect(fire, 16f, 16f, ink(panel))
        drawRoundRect(fire, 16f, 16f, ink(rim, 1.5f))
        val gun = man.gun
        val supply = man.readAmmo(world.tick)
        val changing = man.action as? Action.Swap
        val other = (changing?.to ?: session.nextWeapon)?.let { man[it] }
        if (other != null) {
            val accent = if (gun?.rounds == 0 && other.rounds > 0) gold else cream
            drawRoundRect(swap, 14f, 14f, ink(panel))
            drawRoundRect(swap, 14f, 14f, ink(if (changing != null) gold else rim, 1.5f))
            label(if (changing != null) "Drawing" else "Switch", swap.centerX(), swap.top + 25f,
                AmmoText.swapSize, accent)
            ammoLine(other.weapon.fieldName, swap.centerX(), swap.top + 54f, AmmoText.swapSize, accent)
        }
        val divider = fire.left + AmmoText.divider
        val cx = fire.left + AmmoText.divider / 2
        if (gun == null) {
            label(supply.title, cx, fire.top + 49f, 25f)
        } else {
            val name = gun.weapon.fieldName.removeSuffix(" " + supply.calibre)
            ammoLine(name, cx, fire.top + AmmoText.titleY, AmmoText.titleSize, cream)
            label("${supply.rounds} / ${supply.spare}", cx, fire.top + AmmoText.roundsY, AmmoText.roundsSize, when {
                supply.pulse -> EdgeWarnings.rangeInk
                supply.low -> gold
                else -> cream
            })
            ammoLine(supply.detail, cx, fire.top + AmmoText.detailY, AmmoText.detailSize, ammoDetail)
        }
        drawLine(divider, fire.top + 14f, divider, fire.bottom - 14f, ink(rim, 1.5f))
        val enabled = session.autoFire
        val color = if (enabled) green else gold
        val modeX = (fire.right + divider) / 2
        label(if (enabled) "AUTO" else "HOLD", modeX, fire.top + 37f, AmmoText.modeSize, color)
        label("FIRE", modeX, fire.top + 62f, AmmoText.modeSize)
        val prompt = session.fieldPrompt()
        if (prompt != null) {
            drawRoundRect(use, 16f, 16f, ink(gold))
            label(prompt, use.centerX(), use.centerY() + 8f, FieldLabel.promptSize, dark)
            val pct = mission.progress.toFloat().coerceIn(0f, 1f)
            if (pct > 0f) drawRect(use.left + 10f, use.bottom - 15f, use.left + 10f + (use.width() - 20f) * pct, use.bottom - 9f, ink(dark))
        }
    }

    private inline fun Canvas.control(area: RectF, title: String, on: Boolean, symbol: Canvas.(Int) -> Unit) {
        save()
        translate(area.centerX(), area.centerY())
        val r = area.height() / 2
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
        label("CHOWKI 7    /    PEHLI RAAT", w / 2, h / 2 - 106f, 24f, gold)
        val line = if (won) "The post held" else if (man.hp <= 0.0) "Soldier down" else "Signal hut lost"
        label(line, w / 2, h / 2 - 36f, 51f)
        label("${session.playerShots} shots    ·    ${session.run} retries", w / 2, h / 2 + 12f, 26f)
        if (!won) {
            drawRoundRect(retry, 15f, 15f, ink(gold))
            label("Try again", retry.centerX(), retry.centerY() + 9f, 30f, dark)
        }
    }

    private fun active(control: Control): Touch? {
        for (i in 0 until touches.size()) if (touches.valueAt(i).control == control) return touches.valueAt(i)
        return null
    }

    private fun controlAt(x: Float, y: Float): Control? = when {
        world.status == Status.LOST && retry.contains(x, y) -> Control.RETRY
        world.status != Status.PLAYING -> null
        mission.button != null && use.contains(x, y) -> Control.USE
        hitCover(x - shelter.centerX(), y - shelter.centerY(), shelter.height() / 2) && session.canCover -> Control.COVER
        swap.contains(x, y) && session.nextWeapon != null -> Control.SWAP
        sprint.contains(x, y) -> Control.SPRINT
        crouch.contains(x, y) -> Control.STANCE
        reload.contains(x, y) -> Control.RELOAD
        fire.contains(x, y) -> Control.FIRE
        x < w * .46f -> Control.MOVE
        else -> Control.LOOK
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val index = event.actionIndex
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val x = event.getX(index) / scale
                val y = event.getY(index) / scale
                val area = controlAt(x, y) ?: return true
                // A warning can move to a different lane, or into the world, before release.
                val warning = if (area == Control.MOVE || area == Control.LOOK) edges.idAt(x, y) else null
                val control = pressControl(area, active(area) != null, warning) ?: return true
                touches.put(event.getPointerId(index), Touch(control, x, y, warning))
                if (control == Control.USE) session.use(true)
                if (control == Control.COVER) session.cover(true)
            }
            MotionEvent.ACTION_MOVE -> for (i in 0 until event.pointerCount) {
                val touch = touches.get(event.getPointerId(i)) ?: continue
                val x = event.getX(i) / scale
                val y = event.getY(i) / scale
                val dx = x - touch.x
                val dy = y - touch.y
                val travel = hypot(dx, dy)
                if (travel > 12f) touch.dragged = true
                if (!touch.dragged) continue
                when (touch.control) {
                    Control.MOVE -> {
                        moved = true
                        val factor = STICK / maxOf(STICK, travel)
                        thumbX = dx * factor
                        thumbY = dy * factor
                        session.move(thumbX / STICK.toDouble(), -thumbY / STICK.toDouble(), camera.yawDegrees)
                    }
                    Control.LOOK -> camera.turn((x - touch.lastX) * 148.0 / w, (touch.lastY - y) * 78.0 / h)
                    Control.COVER -> session.slideCover(dx, dy)
                    else -> Unit
                }
                touch.lastX = x
                touch.lastY = y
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
                if (touch.control == Control.USE) session.use(false)
                if (touch.control == Control.COVER) session.cover(false)
                if (touch.control.releasesOn(controlAt(x, y))) when (touch.control) {
                    Control.SPRINT -> session.toggleSprint()
                    Control.STANCE -> session.toggleCrouch()
                    Control.RELOAD -> session.reload()
                    Control.SWAP -> session.switchWeapon()
                    Control.FIRE -> session.toggleAutoFire()
                    Control.RETRY -> {
                        cancelTouch()
                        session.retry()
                        wake()
                    }
                    Control.MOVE, Control.LOOK, Control.WARNING -> if (!touch.dragged && hypot(x - touch.x, y - touch.y) <= 12f) {
                        if (touch.warning != null) session.faceWarning(touch.warning, camera)
                        else session.selectFigure(camera, scale, x, y)
                    }
                    Control.USE, Control.COVER -> Unit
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
