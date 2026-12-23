package app.sherdil.game.night

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import app.sherdil.ai.pressure.Pressure
import app.sherdil.ai.pressure.PressureCodec
import app.sherdil.ai.pressure.suppression
import app.sherdil.rules.World
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

private const val CRITICAL_HEALTH = 30.0
private const val PULSE_TICKS = 48
private const val EDGE_WIDTH = 76f

internal fun healthEdgeAlpha(health: Double, tick: Long, reducedMotion: Boolean): Int {
    if (!health.isFinite() || health <= 0.0 || health >= CRITICAL_HEALTH) return 0
    val pulse = if (reducedMotion) .86 else .86 - .14 * cos(2 * PI * (tick % PULSE_TICKS) / PULSE_TICKS)
    return ((36 + 58 * (1 - health / CRITICAL_HEALTH)) * pulse).roundToInt()
}

internal fun suppressionEdgeAlpha(world: World): Int {
    // The rules' accessor installs its part on demand. A draw must never change a run.
    if (world.parts[PressureCodec.name] !is Pressure) return 0
    return (114 * suppression(world, world.soldier.id).coerceIn(0.0, 1.0)).roundToInt()
}

/** Reuse four short gradients behind the HUD, with matching fades at corner joins. */
internal class FieldVignette {
    private class Side {
        val region = Path()
        val pressure = Paint(Paint.ANTI_ALIAS_FLAG)
        val warning = Paint(Paint.ANTI_ALIAS_FLAG)

        fun gradient(x: Float, y: Float, endX: Float, endY: Float) {
            pressure.shader = LinearGradient(x, y, endX, endY, 0xff09141c.toInt(), 0x0009141c, Shader.TileMode.CLAMP)
            warning.shader = LinearGradient(x, y, endX, endY, 0xffba402a.toInt(), 0x00ba402a, Shader.TileMode.CLAMP)
        }

        fun edge(startX: Float, startY: Float, endX: Float, endY: Float, dx: Float, dy: Float) {
            region.rewind()
            region.moveTo(startX, startY)
            region.lineTo(endX, endY)
            region.lineTo(endX - dy - dx, endY + dx - dy)
            region.lineTo(startX - dy + dx, startY + dx + dy)
            region.close()
            gradient(startX, startY, startX - dy, startY + dx)
        }

        fun draw(canvas: Canvas, strain: Int, low: Int) {
            if (strain > 0) {
                pressure.alpha = strain
                canvas.drawPath(region, pressure)
            }
            if (low > 0) {
                warning.alpha = low
                canvas.drawPath(region, warning)
            }
        }
    }

    private val sides = Array(4) { Side() }

    fun place(w: Float, h: Float) {
        sides[0].edge(0f, 0f, w, 0f, EDGE_WIDTH, 0f)
        sides[1].edge(w, 0f, w, h, 0f, EDGE_WIDTH)
        sides[2].edge(w, h, 0f, h, -EDGE_WIDTH, 0f)
        sides[3].edge(0f, h, 0f, 0f, 0f, -EDGE_WIDTH)
    }

    fun draw(canvas: Canvas, strain: Int, low: Int) {
        if (strain == 0 && low == 0) return
        for (side in sides) side.draw(canvas, strain, low)
    }
}
