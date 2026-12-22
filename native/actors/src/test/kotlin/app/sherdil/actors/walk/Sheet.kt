package app.sherdil.actors.walk

import app.sherdil.actors.walk.Joint.*
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** Which way the camera looks. The scene's x points right in SIDE, and FRONT looks west at a man who walks east. */
enum class View { SIDE, FRONT }

private const val WIDE = 150
private const val TALL = 215
private const val SCALE = 100.0

private val LEFT_BLUE = Color(40, 110, 200)
private val RIGHT_ORANGE = Color(215, 110, 30)
private val BODY = Color(70, 75, 70)

private val LIMBS = listOf(
    Triple(LEFT_SHOULDER, LEFT_ELBOW, 9f), Triple(LEFT_ELBOW, LEFT_WRIST, 7f),
    Triple(LEFT_HIP, LEFT_KNEE, 13f), Triple(LEFT_KNEE, LEFT_ANKLE, 10f),
    Triple(LEFT_ANKLE, LEFT_HEEL, 6f), Triple(LEFT_HEEL, LEFT_BALL, 4f), Triple(LEFT_ANKLE, LEFT_BALL, 6f), Triple(LEFT_BALL, LEFT_TOE, 4f),
    Triple(RIGHT_SHOULDER, RIGHT_ELBOW, 9f), Triple(RIGHT_ELBOW, RIGHT_WRIST, 7f),
    Triple(RIGHT_HIP, RIGHT_KNEE, 13f), Triple(RIGHT_KNEE, RIGHT_ANKLE, 10f),
    Triple(RIGHT_ANKLE, RIGHT_HEEL, 6f), Triple(RIGHT_HEEL, RIGHT_BALL, 4f), Triple(RIGHT_ANKLE, RIGHT_BALL, 6f), Triple(RIGHT_BALL, RIGHT_TOE, 4f),
    Triple(LEFT_HIP, RIGHT_HIP, 12f), Triple(PELVIS, CHEST, 20f), Triple(CHEST, NECK, 22f),
    Triple(LEFT_SHOULDER, RIGHT_SHOULDER, 12f), Triple(NECK, HEAD, 8f), Triple(HEAD, CROWN, 19f), Triple(HEAD, FACE, 8f),
)

/**
 * Draws labelled figures in rows and writes them to build/walk. Left limbs are blue and right limbs are orange, the nearer limb on top.
 * Red dots are loaded joints. Marks on the ground stay fixed in the world, a quarter of a metre apart, so a sliding foot shows.
 */
fun sheet(name: String, cells: List<Pair<String, Figure>>, views: List<View> = listOf(View.SIDE), columns: Int = 12, ground: (Double, Double) -> Double = { _, _ -> 0.0 }): File {
    val lines = (cells.size + columns - 1) / columns
    val image = BufferedImage(columns * WIDE, lines * views.size * TALL, BufferedImage.TYPE_INT_RGB)
    val g = image.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.color = Color(238, 236, 230)
    g.fillRect(0, 0, image.width, image.height)
    cells.forEachIndexed { i, (label, figure) ->
        views.forEachIndexed { row, view ->
            val cell = g.create((i % columns) * WIDE, (i / columns * views.size + row) * TALL, WIDE, TALL) as Graphics2D
            draw(cell, label, figure, view, ground)
            cell.dispose()
        }
    }
    g.dispose()
    return File("build/walk/$name.png").also {
        it.parentFile.mkdirs()
        ImageIO.write(image, "png", it)
    }
}

private fun draw(g: Graphics2D, label: String, figure: Figure, view: View, ground: (Double, Double) -> Double) {
    val centre = figure[PELVIS]
    val floor = ground(centre.x, centre.z)
    fun across(p: P3) = if (view == View.SIDE) p.x - centre.x else centre.z - p.z
    fun depth(p: P3) = if (view == View.SIDE) p.z else p.x
    fun x(p: P3) = WIDE / 2 + across(p) * SCALE
    fun y(p: P3) = TALL - 22 - (p.y - floor) * SCALE

    g.color = Color(200, 196, 186)
    g.drawRect(0, 0, WIDE, TALL)
    g.color = Color(120, 110, 95)
    val step = 0.05
    var at = -0.75
    fun spot(s: Double) = (if (view == View.SIDE) P3(centre.x + s, 0.0, centre.z) else P3(centre.x, 0.0, centre.z - s)).let { it.copy(y = ground(it.x, it.z)) }
    while (at < 0.75) {
        g.draw(Line2D.Double(x(spot(at)), y(spot(at)), x(spot(at + step)), y(spot(at + step))))
        at += step
    }
    val origin = if (view == View.SIDE) centre.x else -centre.z
    for (k in Math.floor((origin - 0.75) * 4).toInt()..Math.ceil((origin + 0.75) * 4).toInt()) {
        val p = spot(k / 4.0 - origin)
        g.draw(Line2D.Double(x(p), y(p), x(p), y(p) + if (k % 4 == 0) 10 else 5))
    }
    for ((a, b, thick) in LIMBS.sortedBy { (a, b, _) -> depth(figure[a]) + depth(figure[b]) }) {
        g.color = if (a.name.startsWith("LEFT") && b.name.startsWith("LEFT")) LEFT_BLUE else if (a.name.startsWith("RIGHT")) RIGHT_ORANGE else BODY
        g.stroke = BasicStroke(thick, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.draw(Line2D.Double(x(figure[a]), y(figure[a]), x(figure[b]), y(figure[b])))
    }
    g.color = Color.RED
    for (joint in figure.loaded) g.fill(Ellipse2D.Double(x(figure[joint]) - 3, y(figure[joint]) - 3, 6.0, 6.0))
    g.color = Color.BLACK
    g.drawString(label, 5, 13)
}
