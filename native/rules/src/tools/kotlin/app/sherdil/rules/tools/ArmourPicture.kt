package app.sherdil.rules.tools

import app.sherdil.rules.Armour
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.Cause
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Kit
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.applyHit
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.math.roundToInt

/** One line of the picture. The share is how full the bar is, and null when the piece is broken or was never there. */
data class Bar(val name: String, val numbers: String, val share: Double?)

/** The soldier at one moment of the script. */
data class Panel(val title: String, val bars: List<Bar>)

/** At most one decimal, so 100 stays 100 and 73.4 stays 73.4. */
fun tidy(number: Double): String = String.format(Locale.ROOT, "%.1f", number).removeSuffix(".0")

private fun full(name: String, left: Double, whole: Double) = Bar(name, "${tidy(left)} of ${tidy(whole)}", left / whole)

private fun worn(name: String, piece: Armour?, whole: (ArmourLevel) -> Double) =
    if (piece == null) Bar(name, "broken", null) else full("$name ${piece.level.ordinal + 1}", piece.left, whole(piece.level))

fun barsOf(soldier: Soldier) = listOf(
    full("Health", soldier.hp, Player.HP),
    worn("Vest", soldier.vest) { it.vestDurability },
    worn("Helmet", soldier.helmet) { it.helmetDurability },
)

/** One hit to the body, one to the head, and then a helmet that was nearly gone. Each is too weak to kill him. */
fun armourPanels(): List<Panel> {
    val hits = mapOf(30L to hit(damage = 40.0, head = false), 60L to hit(damage = 20.0, head = true))
    val rules = Rules.BASE.with(Stage.DAMAGE) { world -> hits[world.tick]?.let { applyHit(world, it) } }
    val world = Scenario("armour", Size(20.0, 20.0), Vec2(10.0, 10.0), kit = Kit(ArmourLevel.TWO, ArmourLevel.ONE)).world(seed = 7)
    fun panelAt(tick: Long, what: String): Panel {
        while (world.tick < tick) rules.step(world, Input())
        return Panel("Tick ${world.tick}: $what", barsOf(world.soldier))
    }
    val before = panelAt(30, "before the hits")
    val after = panelAt(90, "after one hit to the body and one to the head")
    world.soldier.helmet = Armour(ArmourLevel.ONE, left = 5.0)
    applyHit(world, hit(damage = 20.0, head = true))
    return listOf(before, after, Panel("The same man after a hit on a helmet with 5 left", barsOf(world.soldier)))
}

private fun hit(damage: Double, head: Boolean) =
    Hit(target = 0, damage = damage, cause = Cause.BULLET, from = Vec2(10.0, 0.0), by = 5, head = head)

private const val WIDTH = 900
private const val PANEL = 210
private const val ROW = 44

private fun drawBar(pen: Graphics2D, bar: Bar, y: Int) {
    val (left, long, high) = Triple(170, 480, 26)
    pen.color = Ink.TEXT
    pen.drawString(bar.name, 24, y + 20)
    pen.drawString(bar.numbers, left + long + 20, y + 20)
    pen.color = Color(0xe5e7eb)
    pen.fillRect(left, y, long, high)
    pen.color = if (bar.name == "Health") Ink.CLEAR else Ink.SOLDIER
    if (bar.share != null) pen.fillRect(left, y, (long * bar.share).roundToInt(), high)
    pen.color = if (bar.share == null) Ink.BLOCKED else Ink.TEXT
    pen.stroke = BasicStroke(2f)
    pen.drawRect(left, y, long, high)
    if (bar.share == null) {
        pen.drawLine(left, y, left + long, y + high)
        pen.drawLine(left, y + high, left + long, y)
    }
}

fun drawPanels(panels: List<Panel>, file: File): File {
    val image = BufferedImage(WIDTH, PANEL * panels.size, BufferedImage.TYPE_INT_RGB)
    val pen = image.createGraphics()
    pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    pen.color = Color.WHITE
    pen.fillRect(0, 0, image.width, image.height)
    panels.forEachIndexed { index, panel ->
        val top = index * PANEL
        pen.font = Font(Font.SANS_SERIF, Font.BOLD, 20)
        pen.color = Ink.TEXT
        pen.drawString(panel.title, 24, top + 36)
        pen.font = Font(Font.SANS_SERIF, Font.PLAIN, 18)
        panel.bars.forEachIndexed { row, bar -> drawBar(pen, bar, top + 58 + row * ROW) }
    }
    file.absoluteFile.parentFile.mkdirs()
    check(ImageIO.write(image, "png", file)) { "This Java cannot write PNG files" }
    return file
}

fun main() = println(drawPanels(armourPanels(), File("build/armour.png")))
