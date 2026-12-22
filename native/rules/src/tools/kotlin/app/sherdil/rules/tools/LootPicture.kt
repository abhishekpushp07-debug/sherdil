package app.sherdil.rules.tools

import app.sherdil.rules.Calibre
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioItem
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stack
import app.sherdil.rules.Tier
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.carriedWeight
import app.sherdil.rules.itemRow
import app.sherdil.rules.packCapacity
import java.awt.BasicStroke
import java.awt.Color
import java.awt.RenderingHints
import java.awt.Shape
import java.awt.geom.Ellipse2D
import java.awt.geom.Path2D
import java.awt.geom.Rectangle2D
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

/** Half the width of a mark in pixels. */
private const val SIZE = 9.0

val Tier.ink: Color get() = when (this) {
    Tier.AAM -> Color(0x6b7280)
    Tier.ACHHA -> Color(0x15803d)
    Tier.DURLABH -> Color(0x2563eb)
    Tier.KHAAS -> Color(0xca8a04)
}

/** Round, square, diamond and star, so the tier can be read without its colour. */
private fun mark(tier: Tier, x: Double, y: Double): Shape = when (tier) {
    Tier.AAM -> Ellipse2D.Double(x - SIZE, y - SIZE, SIZE * 2, SIZE * 2)
    Tier.ACHHA -> Rectangle2D.Double(x - SIZE, y - SIZE, SIZE * 2, SIZE * 2)
    Tier.DURLABH -> corners(x, y, 4) { SIZE * 1.3 }
    Tier.KHAAS -> corners(x, y, 10) { if (it % 2 == 0) SIZE * 1.6 else SIZE * 0.65 }
}

/** A closed outline with its first corner at the top. */
private fun corners(x: Double, y: Double, count: Int, reach: (Int) -> Double) = Path2D.Double().apply {
    for (corner in 0 until count) {
        val angle = 2 * Math.PI * corner / count
        val px = x + reach(corner) * sin(angle)
        val py = y - reach(corner) * cos(angle)
        if (corner == 0) moveTo(px, py) else lineTo(px, py)
    }
    closePath()
}

fun loadText(soldier: Soldier) = "Jhola: ${points(soldier.carriedWeight)} / ${packCapacity(soldier.pack)}"

private fun points(weight: Double) = if (weight % 1.0 == 0.0) "${weight.toInt()}" else "$weight"

/** Everything on the ground as the shape of its tier, and the load on his back in the bottom left corner. */
fun Picture.loot(world: World) = apply {
    val pen = image.createGraphics()
    pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    for (item in world.items) {
        val row = itemRow(item.itemId) ?: continue
        val shape = mark(row.tier, x(item.pos), y(item.pos))
        pen.color = Color.WHITE
        pen.stroke = BasicStroke(4f)
        pen.draw(shape)
        pen.color = row.tier.ink
        pen.fill(shape)
        label(item.pos, if (item.count > 1) "${item.itemId} x${item.count}" else item.itemId, row.tier.ink)
    }
    pen.dispose()
    label(Vec2(0.0, world.size.h), loadText(world.soldier))
}

/** A small yard with things of every tier, and a soldier who carries 61 of 75 points. */
fun lootGround(): World {
    val things = listOf(
        "bandage", "ammo_5.56_ball", "smoke", "ak", "frag", "shotgun", "helmet2",
        "medkit", "carbine", "vest3", "pack3", "sniper", "designator", "flaregun",
    )
    val items = things.mapIndexed { index, id -> ScenarioItem(1L + index, id, Vec2(3.0 + index % 7 * 3.0, if (index < 7) 4.0 else 12.0)) }
    return Scenario("lootground", Size(24.0, 16.0), Vec2(12.0, 8.0), items = items).world(seed = 1).also {
        it.soldier.ammo.take(Calibre.MM9, 26)
        it.soldier.bag += listOf(Stack("medkit", 1), Stack("smoke", 1))
    }
}

fun main() {
    val world = lootGround()
    println(Picture(world).people().loot(world).write(File("build/lootground.png")))
}
