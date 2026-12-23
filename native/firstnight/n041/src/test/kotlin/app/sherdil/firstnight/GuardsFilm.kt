package app.sherdil.firstnight

import app.sherdil.rules.CoverHeight
import app.sherdil.rules.Player
import app.sherdil.rules.Shape
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.canSee
import app.sherdil.rules.lit
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.geom.Rectangle2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** The part of the map in the picture, in metres, and its size in points. */
private val AREA = Rectangle2D.Double(44.0, 84.0, 48.0, 36.0)
private const val POINTS = 9.0
private const val COLUMNS = 4
private const val ROWS = 4
private const val CELL = 0.5
private val COLOURS = mapOf(101L to Color(0xff9f43), 102L to Color(0x54b8ff))

/**
 * Draws the post from above, one picture a second, in sheets of sixteen. The coloured ground is where that guard would see
 * a standing man, and a guard the soldier does not see is hollow. The game answers both.
 */
class GuardsFilm(private val name: String) {
    private val frames = mutableListOf<BufferedImage>()

    fun shoot(guards: Guards) {
        val image = BufferedImage((AREA.width * POINTS).toInt(), (AREA.height * POINTS).toInt(), BufferedImage.TYPE_INT_RGB)
        val pen = image.createGraphics()
        pen.scale(POINTS, POINTS)
        pen.translate(-AREA.x, -AREA.y)
        pen.draw(guards)
        pen.dispose()
        frames += image
    }

    private fun Graphics2D.draw(guards: Guards) {
        val world = guards.world
        val nobody = Soldier(0, Vec2(0.0, 0.0), Player.HP)
        for (row in 0 until (AREA.height / CELL).toInt()) for (column in 0 until (AREA.width / CELL).toInt()) {
            nobody.pos = Vec2(AREA.x + (column + 0.5) * CELL, AREA.y + (row + 0.5) * CELL)
            val cell = Rectangle2D.Double(nobody.pos.x - CELL / 2, nobody.pos.y - CELL / 2, CELL, CELL)
            color = if (world.lit(nobody.pos)) Color(0x3d4030) else Color(0x1f2a24)
            fill(cell)
            for (guard in world.foes) if (canSee(world, guard, nobody)) {
                val colour = COLOURS.getValue(guard.id)
                color = Color(colour.red, colour.green, colour.blue, 90)
                fill(cell)
            }
        }
        // Smooth edges only from here on, or thin lines would show between the cells.
        setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        for (piece in world.cover) {
            color = if (piece.kind.height == CoverHeight.LOW) Color(0x6f7b74) else Color(0xc9d2cd)
            fill(when (val shape = piece.shape) {
                is Shape.Circle -> circle(Vec2(shape.x, shape.y), shape.r)
                is Shape.Box -> Rectangle2D.Double(shape.x, shape.y, shape.w, shape.h)
            })
        }
        color = Color(0xffe680)
        for (lamp in world.lamps) fill(circle(lamp, 0.35))
        val me = world.soldier.pos
        for (guard in world.foes) {
            color = COLOURS.getValue(guard.id)
            stroke = BasicStroke(0.15f)
            if (guard.id in world.visible) {
                draw(Line2D.Double(me.x, me.y, guard.pos.x, guard.pos.y))
                fill(circle(guard.pos, 0.7))
            } else draw(circle(guard.pos, 0.7))
            words("${guard.id}", guard.pos.x + 1.0, guard.pos.y - 0.6)
        }
        color = Color(0x7ce38b)
        fill(circle(me, 0.7))
        val sight = when (world.visible.size) { 0 -> "none" ; 1 -> "only ${world.visible[0]}"; else -> "both" }
        color = Color.WHITE
        words("${world.tick / 30} s · he sees $sight", AREA.x + 0.8, AREA.y + 2.0)
    }

    private fun circle(at: Vec2, radius: Double) = Ellipse2D.Double(at.x - radius, at.y - radius, radius * 2, radius * 2)

    private fun Graphics2D.words(text: String, x: Double, y: Double) {
        font = Font(Font.SANS_SERIF, Font.BOLD, 1).deriveFont(1.7f)
        drawString(text, x.toFloat(), y.toFloat())
    }

    fun write() = frames.chunked(COLUMNS * ROWS).mapIndexed { number, page ->
        val (wide, high) = page[0].width + 6 to page[0].height + 6
        val sheet = BufferedImage(COLUMNS * wide, (page.size + COLUMNS - 1) / COLUMNS * high, BufferedImage.TYPE_INT_RGB)
        val pen = sheet.createGraphics()
        page.forEachIndexed { index, frame -> pen.drawImage(frame, index % COLUMNS * wide, index / COLUMNS * high, null) }
        pen.dispose()
        File("build/$name-${number + 1}.png").also { ImageIO.write(sheet, "png", it) }
    }
}
