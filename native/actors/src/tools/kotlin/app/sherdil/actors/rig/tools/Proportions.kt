package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.image.BufferedImage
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
    Guide("chest", "jacket", Vec3(0.0, 1.250, 0.0), 0.340, 0.278, 0.0136),
    Guide("waist", "jacket", Vec3(0.0, 1.050, 0.0), 0.345, 0.260, 0.035),
    Guide("hips", "jacket", Vec3(0.0, 0.930, 0.010), 0.375, 0.270, 0.028),
    Guide("upper arm", "jacket", Vec3(0.177, 1.250, 0.015), 0.135, 0.145, 0.018),
    Guide("forearm", "jacket", Vec3(0.177, 1.030, 0.015), 0.123, 0.120, 0.017),
    Guide("thigh", "trousers", Vec3(0.090, 0.790, 0.0), 0.205, 0.215, 0.0082),
    Guide("knee", "trousers", Vec3(0.090, 0.515, 0.0), 0.147, 0.160, 0.018),
    Guide("calf", "trousers", Vec3(0.090, 0.380, 0.020), 0.152, 0.158, 0.0061),
)

/** Landmarks up the body, from the ground. */
val HEIGHTS = listOf("crown" to 1.780, "eye" to 1.612, "chin" to 1.507, "shoulder" to 1.425, "elbow" to 1.105, "navel" to 1.050, "hip" to 0.930, "wrist" to 0.850, "knee" to 0.515, "ankle" to 0.100)

/** Front and profile without perspective, with the wanted height of every landmark and the wanted size of every part drawn over them. */
fun proportions(): File {
    val cells = plans(SOLDIER, AT_EASE, Vec3(0.0, 0.90, 0.0), 1.95) { pen, from ->
        for ((what, y) in HEIGHTS) {
            val far = pen.right * 0.62
            pen.colour(Color(255, 255, 255, 90))
            pen.line(Vec3(0.0, y, 0.0) - far, Vec3(0.0, y, 0.0) + far)
            pen.colour(Color.WHITE)
            pen.write("$what ${(y * 1000).toInt()}", Vec3(0.0, y + 0.004, 0.0) - far)
        }
        pen.colour(Color(255, 210, 60))
        for (guide in GUIDES) if (guide.part != "head") {
            // Guides are given for a man at rest and go with his limbs.
            val bone = when (guide.name) { "upper arm" -> Bone.UPPER_ARM_R; "forearm" -> Bone.FOREARM_R; "thigh" -> Bone.THIGH_R; "knee", "calf" -> Bone.SHIN_R; else -> Bone.PELVIS }
            val at = solve(AT_EASE)[bone] * (solve(Pose())[bone].inverse() * guide.at)
            val half = pen.right * ((if (from == 0.0) guide.width else guide.depth) / 2)
            if (half.length == 0.0) continue
            pen.line(at - half, at + half)
            for (end in listOf(-half, half)) pen.line(at + end - Vec3.UP * 0.012, at + end + Vec3.UP * 0.012)
        }
    }
    val bare = GUIDES.first { it.name == "bare head" }
    val head = plans(listOf(PARTS.getValue("head")), AT_EASE, Vec3(0.0, 1.60, 0.0), 0.40) { pen, from ->
        pen.colour(Color(255, 210, 60))
        val half = pen.right * ((if (from == 0.0) bare.width else bare.depth) / 2)
        pen.line(bare.at - half, bare.at + half)
        for (end in listOf(-half, half)) pen.line(bare.at + end - Vec3.UP * 0.01, bare.at + end + Vec3.UP * 0.01)
        for ((what, y) in listOf("skull 1730" to 1.730, "eye 1612" to 1.612, "chin 1507" to 1.507)) {
            pen.colour(Color(255, 255, 255, 120))
            pen.line(Vec3(0.0, y, 0.0) - pen.right * 0.13, Vec3(0.0, y, 0.0) + pen.right * 0.13)
            pen.write(what, Vec3(0.0, y + 0.002, 0.0) - pen.right * 0.13)
        }
    }
    return sheet("proportions", 4, cells + head)
}

/** Hips, knees and ankles of a man at ease drawn over him, with a plumb line through each hip. */
fun pivots(): File {
    val man = solve(AT_EASE)
    val cells = plans(SOLDIER, AT_EASE, Vec3(0.0, 0.60, 0.0), 1.30) { pen, from ->
        for (side in if (from == 0.0) Side.entries else listOf(Side.RIGHT)) {
            val chain = listOf(thigh(side), shin(side), foot(side), toe(side)).map { man[it].at }
            pen.colour(Color(255, 255, 255, 150))
            pen.line(chain[0], Vec3(chain[0].x, 0.0, chain[0].z))
            pen.colour(Color(255, 210, 60))
            for ((a, b) in chain.zipWithNext()) pen.line(a, b)
            for ((name, at) in listOf("hip", "knee", "ankle", "ball").zip(chain)) pen.dot("$name ${(at.y * 1000).toInt()}", at)
        }
        val spine = listOf(Bone.PELVIS, Bone.WAIST, Bone.SPINE).map { man[it].at }
        for ((a, b) in spine.zipWithNext()) pen.line(a, b)
        pen.dot("pelvis", spine[0])
    }
    return sheet("pivots", 2, cells)
}

/** The right boot from outside, flat and rolling over its toes, with the contact sockets marked. */
fun toes(): File = sheet("toes", 3, listOf(0.0, 25.0, 50.0).map { up ->
    val pose = Pose().apply { pelvis = Vec3(0.0, -0.05, 0.0); plantFoot(Side.RIGHT, Frame(Vec3(0.09, 0.0, 0.0)), heelUp = up) }
    val man = solve(pose)
    val boot = listOf(PARTS.getValue("boot right"), PARTS.getValue("trousers"))
    plans(boot, pose, Vec3(0.09, 0.15, -0.05), 0.66, listOf("Heel up %.0f°".format(up) to 90.0)) { pen, _ ->
        pen.colour(Color(255, 255, 255, 150))
        pen.line(Vec3(0.09, 0.0, -0.25), Vec3(0.09, 0.0, 0.17))
        pen.colour(Color(255, 210, 60))
        pen.dot("heel", man[Socket.HEEL_R].at)
        pen.dot("toe", man[Socket.TOE_R].at)
        pen.dot("ball", man[Bone.TOE_R].at)
    }.single()
})

/** Draws over a picture at places in the scene. */
private class Overlay(private val pen: Graphics2D, private val camera: Camera, private val image: BufferedImage) {
    val right = camera.right
    fun colour(c: Color) { pen.color = c }
    private fun spot(p: Vec3) = camera.pixel(p, image.width, image.height).let { (x, y) -> x.toInt() to y.toInt() }
    fun line(a: Vec3, b: Vec3) = spot(a).let { (x, y) -> spot(b).let { (u, v) -> pen.drawLine(x, y, u, v) } }
    fun write(text: String, at: Vec3) = spot(at).let { (x, y) -> pen.drawString(text, x, y) }
    fun dot(text: String, at: Vec3) = spot(at).let { (x, y) -> pen.fillOval(x - 5, y - 5, 11, 11); pen.drawString(text, x + 10, y - 6) }
}

/** He or a part of him from the front and from his right without perspective, each with something drawn over him. */
private fun plans(meshes: List<Mesh>, pose: Pose, target: Vec3, height: Double, views: List<Pair<String, Double>> = listOf("Front" to 0.0, "Profile" to 90.0), over: (Overlay, Double) -> Unit) = views.map { (name, from) ->
    val camera = Camera.around(target, from, height, 0.0, flat = true)
    val image = draw(meshes.posed(pose), camera, 640, 1000)
    val pen = image.createGraphics()
    pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    pen.font = Font(Font.SANS_SERIF, Font.PLAIN, 14)
    pen.stroke = BasicStroke(2f)
    over(Overlay(pen, camera, image), from)
    pen.dispose()
    Cell(name, image)
}
