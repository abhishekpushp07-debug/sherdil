package app.sherdil.firstnight

import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.itemName
import app.sherdil.rules.minus
import app.sherdil.rules.turn
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.geom.Path2D
import java.awt.geom.Rectangle2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.PI
import kotlin.math.tan

private const val WIDTH = 640.0
private const val HEIGHT = 360.0
private const val PIXELS = 2.0
private const val MARGIN = 16.0

/** The camera turns with him, a little above his head. */
private const val WIDE = PI * 80 / 180
private const val EYES = 3.0
private const val HORIZON = 150.0

private val INK = Color(0xf4ead2)
private val YELLOW = Color(0xffc861)
private val GREEN = Color(0x7ce38b)
private val RED = Color(0xff7b6b)

/**
 * Draws the overlap on the JVM to check that it can be read at once. It is not the native frame.
 * Sizes are in dp for a phone held sideways. The rings are where the thumbs lie.
 */
internal class OverlapPicture(private val view: NightView, private val marks: List<Pair<Spot, SpotState>>, private val me: Vec2, private val language: Int) {
    private val image = BufferedImage((WIDTH * PIXELS).toInt(), (HEIGHT * PIXELS).toInt(), BufferedImage.TYPE_INT_RGB)
    private val g: Graphics2D = image.createGraphics()
    private val taken = mutableListOf<Rectangle2D>()

    private fun say(word: Word) = listOf(word.hinglish, word.hindi, word.english)[language]

    fun save(name: String) {
        g.scale(PIXELS, PIXELS)
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.color = Color(0x101922)
        g.fill(Rectangle2D.Double(0.0, 0.0, WIDTH, HORIZON))
        g.color = Color(0x1e2a24)
        g.fill(Rectangle2D.Double(0.0, HORIZON, WIDTH, HEIGHT - HORIZON))
        thumbs()
        view.hutHealth?.let { hut(it) }
        clock()
        for ((row, word) in view.lines().withIndex()) text(say(word), WIDTH / 2, 78.0 + row * 24, if (row == 0) 18f else 16f, if (row == 0) INK else YELLOW, 0.5)
        val device = checkNotNull(itemName(DEVICE))
        text("${listOf(device.hinglish, device.hindi, device.english)[language]}: ${view.devices}", WIDTH / 2, HEIGHT - MARGIN, 16f, INK, 0.5)
        marks.forEach { (spot, state) -> mark(spot, state) }
        g.dispose()
        val file = File(System.getProperty("repo"), "native/firstnight/n041/build/pictures/$name-${listOf("hinglish", "hindi", "english")[language]}.png")
        file.parentFile.mkdirs()
        ImageIO.write(image, "png", file)
    }

    private fun thumbs() {
        g.color = Color(255, 255, 255, 40)
        g.stroke = BasicStroke(2f)
        for ((x, y, r) in listOf(Triple(90.0, 270.0, 52.0), Triple(560.0, 280.0, 40.0), Triple(480.0, 312.0, 26.0))) {
            val ring = Ellipse2D.Double(x - r, y - r, r * 2, r * 2)
            g.draw(ring)
            taken += ring.bounds2D
        }
    }

    private fun hut(health: Double) {
        text("${say(Word.HUT)}: ${health.toInt()}", MARGIN, 30.0, 16f, INK, 0.0)
        g.color = Color(0x3c4c5b)
        g.fill(RoundRectangle2D.Double(MARGIN, 38.0, 160.0, 8.0, 8.0, 8.0))
        g.color = if (health < 50) RED else GREEN
        g.fill(RoundRectangle2D.Double(MARGIN, 38.0, 1.6 * health, 8.0, 8.0, 8.0))
    }

    private fun clock() {
        val seconds = checkNotNull(view.secondsLeft)
        text("%d:%02d".format(seconds / 60, seconds % 60), WIDTH - MARGIN, 34.0, 24f, if (seconds == 0) RED else INK, 1.0)
    }

    /** An empty spot is a hollow yellow diamond with its distance. A filled one is a small green tick. */
    private fun mark(spot: Spot, state: SpotState) {
        // He looks between the two spots.
        val ways = marks.map { headingOf(it.first.at - me) }
        val ahead = ways[0] + turn(ways[0], ways[1]) / 2
        val metres = distance(spot.at, me)
        val lens = WIDTH / 2 / tan(WIDE / 2)
        val x = WIDTH / 2 + tan(turn(ahead, headingOf(spot.at - me))) * lens
        // A mark near the thumbs moves up until it is clear of them.
        var y = HORIZON + EYES / metres * lens
        while (taken.any { it.intersects(Rectangle2D.Double(x - 24, y - 18, 48.0, 58.0)) }) y--
        check(y > 80) { "No room for spot ${spot.id}" }
        check(x in 24.0..WIDTH - 24) { "Spot ${spot.id} is out of the picture" }
        g.stroke = BasicStroke(3f)
        if (state == SpotState.EMPTY) {
            g.color = YELLOW
            g.draw(Path2D.Double().apply { moveTo(x, y - 14); lineTo(x + 12, y); lineTo(x, y + 14); lineTo(x - 12, y); closePath() })
            text("${metres.toInt()} m", x, y + 32, 14f, YELLOW, 0.5)
        } else {
            g.color = GREEN
            g.draw(Path2D.Double().apply { moveTo(x - 8, y); lineTo(x - 2, y + 7); lineTo(x + 9, y - 8) })
        }
    }

    /** Nothing may leave the screen, cover other words or lie under a thumb. */
    private fun text(words: String, x: Double, y: Double, size: Float, colour: Color, align: Double) {
        g.font = Font("FreeSans", Font.BOLD, 1).deriveFont(size)
        check(g.font.canDisplayUpTo(words) == -1) { "No letters for $words" }
        val room = g.fontMetrics.getStringBounds(words, g)
        val box = Rectangle2D.Double(x - room.width * align, y + room.y, room.width, room.height)
        check(Rectangle2D.Double(8.0, 0.0, WIDTH - 16, HEIGHT).contains(box)) { "$words leaves the screen: $box" }
        check(taken.none { it.intersects(box) }) { "$words covers something else" }
        taken += box
        g.color = Color(0, 0, 0, 120)
        g.fill(RoundRectangle2D.Double(box.x - 6, box.y - 1, box.width + 12, box.height + 2, 8.0, 8.0))
        g.color = colour
        g.drawString(words, box.x.toFloat(), y.toFloat())
    }
}
