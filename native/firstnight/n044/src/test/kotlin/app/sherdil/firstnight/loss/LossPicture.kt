package app.sherdil.firstnight.loss

import app.sherdil.save.Language
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.font.FontRenderContext
import java.awt.font.LineBreakMeasurer
import java.awt.font.TextAttribute
import java.awt.font.TextLayout
import java.awt.geom.Path2D
import java.awt.geom.Point2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.File
import java.text.AttributedString
import javax.imageio.ImageIO

/**
 * Draws the loss screen on the JVM to check that its words fit. It is not the native frame.
 * Sizes are in dp for a small phone held sideways, with Android's largest text, twice the normal size.
 */
internal object LossPicture {
    const val WIDTH = 568
    const val HEIGHT = 320
    private const val TEXT_SCALE = 2.0f
    const val PIXELS = 2.0
    private const val MARGIN = 16.0
    const val ARROW = 72.0
    private const val BUTTONS = 56.0

    /** How much room the words take. */
    class Layout(val bottom: Double, val widest: Double, val left: Double, val adviceLines: Int)

    /** The middle of the dial the arrow turns in. */
    val dial = Point2D.Double(MARGIN + ARROW / 2, HEIGHT / 2.0 - 24)
    val yellow = Color(0xffc861)

    val textBottom = HEIGHT - BUTTONS - MARGIN
    val textRight = WIDTH - MARGIN

    private fun font(size: Float, bold: Boolean) = Font("FreeSans", if (bold) Font.BOLD else Font.PLAIN, 1).deriveFont(size * TEXT_SCALE)

    private fun lines(text: String, font: Font, width: Double): List<TextLayout> {
        val styled = AttributedString(text).apply { addAttribute(TextAttribute.FONT, font) }.iterator
        val measurer = LineBreakMeasurer(styled, FontRenderContext(null, true, true))
        return buildList { while (measurer.position < styled.endIndex) add(measurer.nextLayout(width.toFloat())) }
    }

    /** Lays the words out, and draws them when there is something to draw on. */
    fun layout(report: LossReport, language: Language, g: Graphics2D? = null): Layout {
        val text = report.text(language)
        val left = if (report.shooter?.bearing == null) MARGIN else MARGIN * 2 + ARROW
        var y = MARGIN / 2
        var widest = 0.0
        fun put(words: String, size: Float, bold: Boolean, colour: Color): Int {
            val lines = lines(words, font(size, bold), textRight - left)
            for (line in lines) {
                y += line.ascent
                g?.color = colour
                line.takeIf { g != null }?.draw(g, left.toFloat(), y.toFloat())
                y += line.descent + 2
                widest = maxOf(widest, line.visibleAdvance.toDouble())
            }
            y += 4
            return lines.size
        }
        put(text.title, 16f, bold = true, Color(0xf4ead2))
        for (fact in text.facts) put(fact, 14f, bold = false, Color(0xd5dbe2))
        val adviceLines = text.advice?.let { put(it, 15f, bold = true, yellow) } ?: 0
        return Layout(y, widest, left, adviceLines)
    }

    fun draw(report: LossReport, language: Language): BufferedImage {
        val image = BufferedImage((WIDTH * PIXELS).toInt(), (HEIGHT * PIXELS).toInt(), BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.scale(PIXELS, PIXELS)
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.color = Color(0x17212b)
        g.fillRect(0, 0, WIDTH, HEIGHT)
        layout(report, language, g)
        report.shooter?.bearing?.let { arrow(g, it) }
        val retry = when (language) { Language.HINGLISH -> "Phir se"; Language.HINDI -> "फिर से"; Language.ENGLISH -> "Try again" }
        g.color = Color(0x2f6b4f)
        g.fill(RoundRectangle2D.Double(textRight - 220, HEIGHT - BUTTONS - 8, 220.0, BUTTONS, 16.0, 16.0))
        g.color = Color.WHITE
        lines(retry, font(15f, true), 220.0).single().let {
            it.draw(g, (textRight - 110 - it.advance / 2).toFloat(), (HEIGHT - 8 - BUTTONS / 2 + it.ascent / 3).toFloat())
        }
        g.dispose()
        return image
    }

    fun save(name: String, report: LossReport, language: Language) {
        val folder = File(System.getProperty("repo"), "native/firstnight/n044/build/pictures").apply { mkdirs() }
        ImageIO.write(draw(report, language), "png", File(folder, "$name.png"))
    }

    /** Straight up means ahead in the last view. */
    private fun arrow(g: Graphics2D, bearing: Double) {
        val before = g.transform
        g.translate(dial.x, dial.y)
        g.color = Color(0x3c4c5b)
        g.stroke = BasicStroke(2f)
        g.drawOval((-ARROW / 2).toInt(), (-ARROW / 2).toInt(), ARROW.toInt(), ARROW.toInt())
        g.rotate(bearing)
        g.color = yellow
        g.fill(Path2D.Double().apply { moveTo(0.0, -34.0); lineTo(16.0, 10.0); lineTo(0.0, 2.0); lineTo(-16.0, 10.0); closePath() })
        g.transform = before
    }
}
