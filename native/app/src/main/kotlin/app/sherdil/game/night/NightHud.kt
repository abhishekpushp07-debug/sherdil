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
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.DEVICE
import app.sherdil.firstnight.Floor
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.NightView
import app.sherdil.firstnight.SpotState
import app.sherdil.firstnight.Step
import app.sherdil.rules.Action
import app.sherdil.rules.Foe
import app.sherdil.rules.Guard
import app.sherdil.rules.Item
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.guard
import app.sherdil.rules.hostile
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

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
    val title = when (step) {
        is Step.Reach -> "Reach the armoury"
        is Step.Plant -> if (device != null) "Pick up claymores" else "Plant the claymores"
        is Step.Defend -> when {
            device != null -> "Find a claymore"
            view.target != null -> "Finish planting"
            else -> "Hold the signal hut"
        }
        is Step.Collect -> "Recover the radio"
        else -> "Chowki 7"
    }
    return FieldObjective(title, device?.pos ?: view.target, device?.raised ?: 0.0)
}

/** One overlay and one hit map. Positions below use a 720-unit short side in either orientation. */
internal class NightHud(
    context: Context,
    val session: NightSession,
    val camera: ChaseCamera,
    private val wake: () -> Unit,
) : View(context) {
    private enum class Control { MOVE, LOOK, SPRINT, STANCE, RELOAD, FIRE, USE, COVER, SWAP, RETRY }
    private class Touch(val control: Control, val x: Float, val y: Float) {
        var lastX = x
        var lastY = y
        var dragged = false
    }

    private val cream = 0xfff8f4e5.toInt()
    private val gold = 0xffffca68.toInt()
    private val danger = 0xffff806c.toInt()
    private val green = 0xff9cd8ac.toInt()
    private val dark = 0xff101d23.toInt()
    private val panel = 0xc9142228.toInt()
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
    private val headings = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    private val edgeTargets = ArrayList<Foe>(6)
    private val edgeX = FloatArray(6)
    private val edgeY = FloatArray(6)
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

    /** Reproject the original shot on each camera turn. Age follows simulation ticks only. */
    private fun effects(c: Canvas) {
        for (burst in session.bursts.effects) {
            val age = burst.age
            if (age > 1 && burst.kind == BurstKind.FLASH || age > 2 && burst.kind == BurstKind.TRACER) continue
            val origin = burst.from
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
        label("CHOWKI 7    /    $progress   OF   05", 44f, 44f, 21f, gold, Paint.Align.LEFT)
        label(objective.title, 43f, 82f, 30f, cream, Paint.Align.LEFT)
        val clock = mission.secondsLeft
        val hut = mission.hutHealth
        if (clock != null) {
            val detail = if (hut == null) "Carrying  ${mission.devices}" else "Hut  ${hut.roundToInt()}%"
            label("${clock}s    ·    $detail", 43f, 114f, 23f, if (clock < 10) danger else cream, Paint.Align.LEFT)
        }
        val mid = w / 2
        if (w >= 980f) {
            val yaw = camera.yawDegrees / 15.0
            val center = yaw.roundToInt()
            for (slot in center - 4..center + 4) {
                val x = mid + (slot - yaw).toFloat() * 43f
                val i = (slot % 24 + 24) % 24
                if (i % 3 == 0) label(headings[i / 3], x, 43f, 22f)
                else drawLine(x, 28f, x, 39f, ink(rim, 2f))
            }
            drawLine(mid, 51f, mid, 61f, ink(gold, 4f))
        }
        val hp = man.hp.coerceIn(0.0, 100.0).toFloat()
        val x = w - 235f
        val hpInk = if (hp < 30f) danger else green
        drawLine(x, 39f, x + 20f, 39f, ink(hpInk, 6f))
        drawLine(x + 10f, 29f, x + 10f, 49f, ink(hpInk, 6f))
        label("${hp.roundToInt()}", x + 34f, 50f, 30f, cream, Paint.Align.LEFT)
        val posture = when (man.guard) {
            Guard.DUCKED -> "In cover"
            Guard.PEEKING -> "Peeking"
            Guard.OPEN -> if (man.stance == Stance.CROUCH) "Crouched" else "Standing"
        }
        label(posture, w - 25f, 48f, 22f, cream, Paint.Align.RIGHT)
        drawRoundRect(x, 62f, x + 210f, 76f, 5f, 5f, ink(panel))
        drawRoundRect(x, 62f, x + 2.1f * hp, 76f, 5f, 5f, ink(hpInk))
        drawLine(x + 157.5f, 62f, x + 157.5f, 76f, ink(panel, 3f))
        drawRect(x, 83f, x + 2.1f * man.stamina.toFloat(), 87f, ink(gold))

        val target = objective.at ?: return@with
        val point = camera.project(target.x, snowHeight(target.y) + objective.raised + 1.7, target.y)
        val sx = point.x / scale
        val sy = point.y / scale
        val here = point.depth > 0 && sx in 53f..w - 53f && sy in 147f..h - 170f
        val markerX = if (here) sx else mid
        val markerY = if (here) sy else if (w >= 980f) 97f else 160f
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
        label("${distance(man.pos, target).roundToInt()} m", markerX, markerY + 44f, 24f)
    }

    private fun bearing(pos: Vec2) =
        (Math.toDegrees(atan2(pos.x - man.pos.x, man.pos.y - pos.y)) - camera.yawDegrees).toFloat()

    private fun combat(c: Canvas) {
        edgeTargets.clear()
        for (foe in world.foes) {
            if (!foe.hostile) continue
            val seen = foe.id in world.visible
            val warns = foe.id in session.warnings
            if (!seen && !warns) continue
            val point = project(foe)
            val x = point.x / scale
            val y = point.y / scale
            if (seen && point.depth > 0 && x in 24f..w - 24f && y in 94f..h - 84f) {
                val selected = man.aim.target == foe.id
                val color = if (selected) gold else danger
                c.drawLine(x - 10f, y - 31f, x, y - 24f, ink(color, 4f))
                c.drawLine(x + 10f, y - 31f, x, y - 24f, ink(color, 4f))
                if (warns || selected) c.drawCircle(x, y, 19f, ink(color, 2.5f))
            } else if (warns) {
                val d = distance(man.pos, foe.pos)
                var slot = 0
                while (slot < edgeTargets.size) {
                    val other = edgeTargets[slot]
                    val metres = distance(man.pos, other.pos)
                    if (d < metres || d == metres && foe.id < other.id) break
                    slot++
                }
                if (slot < edgeX.size) {
                    if (edgeTargets.size == edgeX.size) edgeTargets.removeAt(edgeTargets.lastIndex)
                    edgeTargets.add(slot, foe)
                }
            }
        }
        // Give the nearer warning first choice of lane. Keep six distinct hit
        // targets even if an entire probe approaches along one screen edge.
        var leftLanes = 0
        var rightLanes = 0
        val spacing = min(68f, (h - 406f) / 5)
        for (i in edgeTargets.indices) {
            val foe = edgeTargets[i]
            val angle = bearing(foe.pos)
            val rad = Math.toRadians(angle.toDouble())
            val dir = if (sin(rad) < 0.0) -1 else 1
            val x = if (dir < 0) 42f else w - 42f
            val taken = if (dir < 0) leftLanes else rightLanes
            val preferred = 2.5f - 2.5f * cos(rad).toFloat()
            var lane = -1
            for (slot in 0 until edgeX.size) {
                if (taken and (1 shl slot) != 0) continue
                if (lane == -1 || abs(preferred - slot) < abs(preferred - lane)) lane = slot
            }
            if (dir < 0) leftLanes = leftLanes or (1 shl lane) else rightLanes = rightLanes or (1 shl lane)
            edgeX[i] = x
            edgeY[i] = 142f + lane * spacing
            c.save()
            c.translate(x, edgeY[i])
            c.drawCircle(0f, 0f, 29f, ink(panel))
            c.rotate(angle)
            c.drawLine(-9f, -14f, 0f, -24f, ink(danger, 4f))
            c.drawLine(9f, -14f, 0f, -24f, ink(danger, 4f))
            c.rotate(-angle)
            c.label(distance(man.pos, foe.pos).roundToInt().toString(), 0f, 9f, 21f)
            c.restore()
        }
    }

    private fun project(foe: Foe) = camera.project(
        foe.pos.x, snowHeight(foe.pos.y) + foe.raised + if (foe.stance == Stance.STAND) 1.0 else .58, foe.pos.y,
    )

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
        if (!moved) label("MOVE", x, y + STICK + 34f, 21f)
        control(sprint, "Sprint", session.sprinting) {
            for (i in -1..0) {
                drawLine(-17f, 6f + 14f * i, 0f, -6f + 14f * i, ink(it, 5f))
                drawLine(17f, 6f + 14f * i, 0f, -6f + 14f * i, ink(it, 5f))
            }
        }
        val low = man.stance == Stance.CROUCH
        val hiding = active(Control.COVER) != null
        if (hiding || session.canCover) {
            control(shelter, if (hiding) "Holding" else "Cover", hiding || man.guard == Guard.DUCKED) { color ->
                drawRoundRect(-21f, 0f, 21f, 14f, 3f, 3f, ink(color))
                drawCircle(0f, -12f, 6f, ink(color))
                drawLine(0f, -5f, 0f, 0f, ink(color, 5f))
            }
            if (hiding && mission.button == null) {
                label("Release to peek", shelter.centerX(), shelter.top - 16f, 21f, gold)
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
            label(if (changing != null) "Drawing" else "Switch", swap.centerX(), swap.top + 25f, 20f, accent)
            label(other.weapon.title, swap.centerX(), swap.top + 54f, 22f, accent)
        }
        val cx = fire.left + 76f
        if (gun == null) {
            label(supply.title, cx, fire.top + 49f, 25f)
        } else {
            val name = supply.title.removeSuffix(" " + supply.calibre)
            lettering.textSize = 20f
            val fit = (20f * 138f / lettering.measureText(name)).coerceAtMost(20f)
            label(name, cx, fire.top + 21f, fit)
            label("${supply.rounds}  /  ${supply.spare}", cx, fire.top + 50f, 28f, when {
                supply.pulse -> danger
                supply.low -> gold
                else -> cream
            })
            val type = "${supply.calibre}   ${supply.kind}"
            lettering.textSize = 18f
            label(type, cx, fire.top + 72f, (18f * 138f / lettering.measureText(type)).coerceAtMost(18f), ammoDetail)
        }
        drawLine(fire.right - 103f, fire.top + 14f, fire.right - 103f, fire.bottom - 14f, ink(rim, 1.5f))
        val enabled = session.autoFire
        val color = if (enabled) green else gold
        label(if (enabled) "AUTO" else "HOLD", fire.right - 51f, fire.top + 37f, 23f, color)
        label("FIRE", fire.right - 51f, fire.top + 62f, 20f)
        if (mission.button != null) {
            drawRoundRect(use, 16f, 16f, ink(gold))
            label(actionTitle(), use.centerX(), use.centerY() + 8f, 23f, dark)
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
        translate(0f, -9f)
        symbol(if (on) gold else cream)
        label(title, 0f, 40f, 21f)
        restore()
    }

    private fun actionTitle(): String = when (val id = mission.button) {
        ChowkiId.SOUTH_SPOT, ChowkiId.EAST_SPOT -> "Hold to plant"
        ChowkiId.FIRE -> "Hold to light"
        ChowkiId.RADIO -> "Take radio"
        else -> when (world.items.find { it.id == id }?.itemId) {
            "claymore" -> "Claymore"
            "bandage" -> "Bandage"
            "firstaid" -> "First aid"
            "vest1" -> "Take vest"
            "helmet1" -> "Helmet"
            "pack1" -> "Take pack"
            "ak" -> "Take AK"
            "pistol" -> "Take pistol"
            else -> "Pick up"
        }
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
        shelter.contains(x, y) && session.canCover -> Control.COVER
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
                val control = controlAt(x, y) ?: return true
                if (active(control) != null) return true
                touches.put(event.getPointerId(index), Touch(control, x, y))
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
                if (touch.control == controlAt(x, y)) when (touch.control) {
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
                    Control.MOVE, Control.LOOK -> if (!touch.dragged) select(x, y)
                    Control.USE, Control.COVER -> Unit
                }
            }
            MotionEvent.ACTION_CANCEL -> cancelTouch()
        }
        invalidate()
        return true
    }

    private fun select(x: Float, y: Float) {
        var selected: Foe? = null
        var closest = 49f
        for (i in edgeTargets.indices) {
            val foe = edgeTargets[i]
            val d = hypot(x - edgeX[i], y - edgeY[i])
            if (d < closest && foe.id in session.warnings && foe.hostile) {
                selected = foe
                closest = d
            }
        }
        for (id in world.visible) {
            val foe = world.foe(id) ?: continue
            if (!foe.hostile) continue
            val p = project(foe)
            val d = hypot(x - p.x / scale, y - p.y / scale)
            if (p.depth > 0 && d < closest) {
                selected = foe
                closest = d
            }
        }
        selected?.let {
            camera.face(it.pos.x, it.pos.y)
            session.target(it.id)
        }
    }

    private companion object {
        const val STICK = 80f
    }
}
