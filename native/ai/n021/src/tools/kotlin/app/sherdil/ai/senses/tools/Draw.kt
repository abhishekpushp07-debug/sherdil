package app.sherdil.ai.senses.tools

import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverHeight
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Shape
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.eyes
import app.sherdil.rules.forward
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.plus
import app.sherdil.rules.row
import app.sherdil.rules.times
import app.sherdil.rules.visionRange
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.geom.Path2D
import java.awt.geom.Rectangle2D
import java.awt.image.BufferedImage
import kotlin.math.PI
import kotlin.math.roundToInt

/** Eight points for each metre, at double resolution. */
private const val POINTS = 8.0
private const val RESOLUTION = 2.0

private const val RAYS = 60
private const val RAY_STEP = 0.1

private val GROUND = Color(0x1F2A24)
private val INK = Color(0xF2F2EC)
private val RING = Color(0x6FD3FF)
private val SOLDIER = Color(0x7CE38B)

/** The colour of a foe by how sure he is. */
fun colourOf(aware: Double) = when {
    aware >= Notice.SEEN.aware -> Color(0xFF5A4F)
    aware >= Notice.ALERT.aware -> Color(0xFF9F43)
    aware >= Notice.SUSPICIOUS.aware -> Color(0xFFE066)
    else -> Color(0xA9B4AE)
}

/** The far end of each ray of a foe's view, from left to right. The game's own sight rule says where a standing man disappears. */
fun viewOf(world: World, foe: Foe): List<Vec2> {
    val width = foe.kind.cone * PI / 180
    return List(RAYS) { ray ->
        val way = forward(foe.heading - width / 2 + width * ray / (RAYS - 1))
        val steps = (visionRange(world, foe, foe.pos) / RAY_STEP).roundToInt()
        val seen = (1..steps).takeWhile { lineOfSight(world, foe.pos, foe.eyes, foe.pos + way * (it * RAY_STEP), Stance.STAND.row.eyes) }
        foe.pos + way * ((seen.lastOrNull() ?: 0) * RAY_STEP)
    }
}

/** The map from above, with north at the top: cover, cones, how sure each foe is, and the noises. */
fun draw(world: World, noises: List<Event.Noise>): BufferedImage {
    val scale = POINTS * RESOLUTION
    val image = BufferedImage((world.size.w * scale).toInt(), (world.size.h * scale).toInt(), BufferedImage.TYPE_INT_RGB)
    val pen = image.createGraphics()
    pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    pen.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    pen.color = GROUND
    pen.fillRect(0, 0, image.width, image.height)
    pen.scale(scale, scale)

    for (foe in world.foes) pen.cone(foe, viewOf(world, foe), colourOf(Senses.of(world)[foe].aware))
    for (piece in world.cover) {
        // The higher a piece, the lighter it is.
        pen.color = when (piece.kind.height) {
            CoverHeight.LOW -> Color(0x5B6660)
            CoverHeight.HIGH -> Color(0x8D9993)
            CoverHeight.WALL -> Color(0xC9D2CD)
        }
        pen.fill(when (val shape = piece.shape) {
            is Shape.Circle -> circle(Vec2(shape.x, shape.y), shape.r)
            is Shape.Box -> Rectangle2D.Double(shape.x, shape.y, shape.w, shape.h)
        })
    }
    for (noise in noises) {
        pen.color = RING
        pen.stroke = BasicStroke(0.25f)
        pen.draw(circle(noise.at, noise.radius))
        pen.fill(circle(noise.at, 0.4))
        pen.label("noise ${noise.radius.roundToInt()} m", noise.at + Vec2(0.0, 2.4), 1.6f)
    }
    for (foe in world.foes) {
        val aware = Senses.of(world)[foe].aware
        pen.color = colourOf(aware)
        pen.fill(circle(foe.pos, 0.8))
        pen.label("${aware.roundToInt()}", foe.pos + Vec2(0.0, -1.6), 2.6f)
        pen.label(foe.kind.id, foe.pos + Vec2(0.0, 2.8), 1.6f)
    }
    pen.color = SOLDIER
    pen.fill(circle(world.soldier.pos, 0.8))
    pen.label("soldier", world.soldier.pos + Vec2(0.0, 2.8), 1.6f)
    pen.legend()
    pen.dispose()
    return image
}

private fun circle(at: Vec2, radius: Double) = Ellipse2D.Double(at.x - radius, at.y - radius, radius * 2, radius * 2)

private fun Graphics2D.cone(foe: Foe, ends: List<Vec2>, colour: Color) {
    val shape = Path2D.Double().apply {
        moveTo(foe.pos.x, foe.pos.y)
        for (end in ends) lineTo(end.x, end.y)
        closePath()
    }
    color = Color(colour.red, colour.green, colour.blue, 60)
    fill(shape)
    color = colour
    stroke = BasicStroke(0.12f)
    draw(shape)
}

/** Words in the colour of the pen, centred on this place, on a dark plate so that they read on any ground. */
private fun Graphics2D.label(text: String, at: Vec2, height: Float) {
    font = Font(Font.SANS_SERIF, Font.BOLD, 1).deriveFont(height)
    val box = font.getStringBounds(text, fontRenderContext)
    val colour = color
    color = Color(0, 0, 0, 170)
    fill(Rectangle2D.Double(at.x - box.width / 2 - 0.3, at.y + box.y, box.width + 0.6, box.height))
    color = colour
    drawString(text, (at.x - box.width / 2).toFloat(), at.y.toFloat())
}

private fun Graphics2D.legend() {
    val rows = listOf("unaware" to 0.0) + Notice.entries.map { "${it.name.lowercase()} ${it.aware.roundToInt()}" to it.aware }
    font = Font(Font.SANS_SERIF, Font.PLAIN, 1).deriveFont(1.8f)
    rows.forEachIndexed { row, (words, aware) ->
        val y = 2.5 + row * 2.6
        color = colourOf(aware)
        fill(circle(Vec2(2.5, y), 0.8))
        color = INK
        drawString(words, 4.2f, (y + 0.65).toFloat())
    }
}
