package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.io.File

/**
 * What the outside of the dressed man should measure at one height, in metres, standing at rest.
 * Taken from averages of soldiers scaled to 1.70 m plus the winter cloth over them. [slack] covers both.
 */
class Guide(val name: String, val part: String, val at: Vec3, val width: Double, val depth: Double, val slack: Double)

val GUIDES = listOf(
    Guide("helmet", "helmet", Vec3(0.0, 1.665, 0.010), 0.235, 0.276, 0.020),
    Guide("bare head", "head", Vec3(0.0, 1.640, 0.005), 0.150, 0.193, 0.007),
    Guide("neck", "gaiter", Vec3(0.0, 1.490, 0.005), 0.157, 0.0, 0.018),
    Guide("shoulders", "jacket", Vec3(0.0, 1.360, 0.015), 0.535, 0.0, 0.037),
    Guide("chest", "jacket", Vec3(0.0, 1.280, 0.0), 0.340, 0.278, 0.028),
    Guide("waist", "jacket", Vec3(0.0, 1.050, 0.0), 0.345, 0.260, 0.035),
    Guide("hips", "jacket", Vec3(0.0, 0.930, 0.010), 0.375, 0.270, 0.028),
    Guide("upper arm", "jacket", Vec3(0.177, 1.250, 0.015), 0.135, 0.145, 0.018),
    Guide("forearm", "jacket", Vec3(0.177, 1.030, 0.015), 0.123, 0.120, 0.017),
    Guide("thigh", "trousers", Vec3(0.090, 0.790, 0.0), 0.205, 0.215, 0.022),
    Guide("knee", "trousers", Vec3(0.090, 0.515, 0.0), 0.147, 0.160, 0.018),
    Guide("calf", "trousers", Vec3(0.090, 0.380, 0.020), 0.152, 0.158, 0.018),
)

/** Landmarks up the body, from the ground. */
val HEIGHTS = listOf("crown" to 1.780, "eye" to 1.612, "chin" to 1.507, "shoulder" to 1.425, "elbow" to 1.105, "navel" to 1.050, "hip" to 0.930, "wrist" to 0.850, "knee" to 0.515, "ankle" to 0.100)

/** Front and profile without perspective, with the wanted height of every landmark and the wanted size of every part drawn over them. */
fun proportions(): File {
    val cells = listOf("Front" to 0.0, "Profile" to 90.0).map { (name, from) ->
        val camera = Camera.around(Vec3(0.0, 0.90, 0.0), from, 1.95, 0.0, flat = true)
        val image = draw(SOLDIER.posed(Pose()), camera, 760, 1150)
        val pen = image.createGraphics()
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        pen.font = Font(Font.SANS_SERIF, Font.PLAIN, 14)
        fun line(a: Vec3, b: Vec3) {
            val (ax, ay) = camera.pixel(a, image.width, image.height)
            val (bx, by) = camera.pixel(b, image.width, image.height)
            pen.drawLine(ax.toInt(), ay.toInt(), bx.toInt(), by.toInt())
        }
        for ((what, y) in HEIGHTS) {
            val far = camera.right * 0.62
            pen.color = Color(255, 255, 255, 90)
            line(Vec3(0.0, y, 0.0) - far, Vec3(0.0, y, 0.0) + far)
            val (x, h) = camera.pixel(Vec3(0.0, y, 0.0) - far, image.width, image.height)
            pen.color = Color.WHITE
            pen.drawString("$what ${(y * 1000).toInt()}", x.toInt(), h.toInt() - 3)
        }
        pen.stroke = BasicStroke(2f)
        for (guide in GUIDES) if (guide.part != "head") {
            val half = camera.right * ((if (from == 0.0) guide.width else guide.depth) / 2)
            if (half.length == 0.0) continue
            pen.color = Color(255, 210, 60)
            line(guide.at - half, guide.at + half)
            for (end in listOf(-half, half)) line(guide.at + end - Vec3.UP * 0.012, guide.at + end + Vec3.UP * 0.012)
        }
        pen.dispose()
        Cell(name, image)
    }
    return sheet("proportions", 2, cells)
}
