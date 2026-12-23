package app.sherdil.game.night

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import app.sherdil.game.night.MapDial.Companion.RADIUS
import app.sherdil.game.night.MapDial.Companion.RIM
import app.sherdil.game.night.MapDial.Companion.UNITS
import app.sherdil.rules.Vec2
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.tan

/** A lens on observations, never a second source of targets or gestures. */
internal class FieldMap {
    private val dial = MapDial()
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val aperture = Path().apply { addCircle(0f, 0f, RADIUS, Path.Direction.CW) }
    private val arrow = Path().apply {
        moveTo(0f, -11f)
        lineTo(8f, 8f)
        lineTo(0f, 5f)
        lineTo(-8f, 8f)
        close()
    }
    private val diamond = Path().apply {
        moveTo(0f, -8f)
        lineTo(7f, 0f)
        lineTo(0f, 8f)
        lineTo(-7f, 0f)
        close()
    }
    private val dark = 0xff07171e.toInt()
    private val gold = 0xffffd482.toInt()
    private val coral = 0xffff7860.toInt()

    private fun paint(argb: Int, stroke: Float = 0f): Paint {
        ink.style = if (stroke > 0f) Paint.Style.STROKE else Paint.Style.FILL
        ink.strokeWidth = stroke
        ink.color = argb
        return ink
    }

    fun draw(c: Canvas, game: NightSession, camera: ChaseCamera, edges: EdgeWarnings,
             target: Vec2?, w: Float, h: Float, scale: Float) = with(c) {
        if (!dial.place(w, h, edges)) return@with
        val world = game.world
        val man = world.soldier
        val origin = man.pos
        dial.objective(origin, target)
        forEachProtectedFigure(world, camera, scale) { x, y, rx, ry -> dial.protect(x, y, rx, ry) }
        save()
        translate(dial.x, dial.y)
        val dim = dial.opacity < 1f
        if (dim) saveLayerAlpha(-RIM, -RIM, RIM, RIM, (255 * dial.opacity).toInt())
        drawCircle(0f, 0f, RIM, paint(0xc4091721.toInt()))
        save()
        clipPath(aperture)
        drawCircle(0f, 0f, RADIUS, paint(0x92213439.toInt()))
        drawCircle(0f, 0f, RADIUS / 2, paint(0x5094abae, 1.5f))
        drawLine(-RADIUS, 0f, RADIUS, 0f, ink)
        drawLine(0f, -RADIUS, 0f, RADIUS, ink)

        val stone = paint(0xff8a9b98.toInt())
        world.forEachMapCover(
            { x, y, r -> drawCircle(units(x), units(y), units(r), stone) },
            { l, t, r, b -> drawRect(units(l), units(t), units(r), units(b), stone) },
        )
        val half = Math.toDegrees(atan(tan(Math.toRadians(camera.fov / 2)) * w / h)).toFloat()
        drawArc(-RADIUS, -RADIUS, RADIUS, RADIUS, camera.yawDegrees.toFloat() - 90f - half,
            half * 2, true, paint(0x4976dbd6))
        game.mapContacts.forEachRipple { at, age ->
            val radius = if (camera.assistance.reducedMotion) 13f else 5f + 16f * age
            val ring = paint(gold, 2.75f)
            ring.alpha = (240f * (1f - age)).toInt()
            drawCircle(units(at.x - origin.x), units(at.y - origin.y), radius, ring)
        }
        game.mapContacts.forEachFoe { _, at, age, cone ->
            val x = units(at.x - origin.x)
            val y = units(at.y - origin.y)
            if (x * x + y * y > RADIUS * RADIUS) return@forEachFoe
            if (cone != null) {
                val r = units(cone.range)
                val width = cone.width.toFloat()
                drawArc(x - r, y - r, x + r, y + r, Math.toDegrees(cone.heading).toFloat() - 90f - width / 2,
                    width, true, paint(0x59ff6d52))
            }
            drawCircle(x, y, 6.5f, paint(dark))
            drawCircle(x, y, 4.5f, paint(coral, if (age == 0L) 0f else 2f))
        }
        if (dial.hasGoal) {
            save()
            translate(dial.goalX, dial.goalY)
            if (dial.distant) {
                rotate(Math.toDegrees(atan2(dial.goalX, -dial.goalY).toDouble()).toFloat())
                scale(.8f, .8f)
                drawPath(arrow, paint(dark, 5f))
                drawPath(arrow, paint(gold))
            } else {
                drawPath(diamond, paint(dark, 6f))
                drawPath(diamond, paint(gold, 3f))
            }
            restore()
        }
        save()
        rotate(Math.toDegrees(man.heading).toFloat())
        drawPath(arrow, paint(dark, 5f))
        drawPath(arrow, paint(0xfff4fff8.toInt()))
        restore()
        restore()
        drawCircle(0f, 0f, RADIUS, paint(0xbbd6e4de.toInt(), 2f))
        drawArc(-RADIUS, -RADIUS, RADIUS, RADIUS, 263f, 14f, false, paint(gold, 5f))
        if (dim) restore()
        restore()
    }

    private fun units(metres: Double) = (metres * UNITS).toFloat()
}
