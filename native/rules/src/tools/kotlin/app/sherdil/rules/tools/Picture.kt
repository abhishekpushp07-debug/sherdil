package app.sherdil.rules.tools

import app.sherdil.rules.Body
import app.sherdil.rules.CoverHeight
import app.sherdil.rules.Foe
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.bulletPath
import app.sherdil.rules.canSee
import app.sherdil.rules.eyes
import app.sherdil.rules.forward
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.plus
import app.sherdil.rules.randomPilot
import app.sherdil.rules.scenarios.SCENARIOS
import app.sherdil.rules.times
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.font.TextLayout
import java.awt.geom.Arc2D
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.geom.Rectangle2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.min
import kotlin.math.roundToInt

private const val LONG_SIDE = 1400.0
private const val TOP = 44
private const val BOTTOM = 44
private const val DEGREE = Math.PI / 180

/** Colours that later pictures share, so the same thing always looks the same. */
object Ink {
    val CLEAR = Color(0x1b7f3b)
    val BLOCKED = Color(0xc4302b)
    val FAR = Color(0x6b7280)
    val BULLET = Color(0xb45309)
    val SOLDIER = Color(0x1d4ed8)
    val FOE = Color(0x7c2d12)
    val TEXT = Color(0x1f2937)
}

/**
 * A world seen from above, with north at the top. Draw what a reviewer must judge, then write the file:
 * `Picture(world).cones().sightLines().people().write(File("build/fight.png"))`.
 * Later calls paint over earlier ones.
 */
class Picture(private val world: World, private val view: Shape.Box = Shape.Box(0.0, 0.0, world.size.w, world.size.h), title: String = titleOf(world)) {
    private val scale = LONG_SIDE / maxOf(view.w, view.h)
    val image = BufferedImage((view.w * scale).roundToInt(), (view.h * scale).roundToInt() + TOP + BOTTOM, BufferedImage.TYPE_INT_RGB)
    private val pen: Graphics2D = image.createGraphics()
    private val map = Rectangle2D.Double(0.0, TOP.toDouble(), view.w * scale, view.h * scale)

    private val labels = mutableListOf<Rectangle2D>()

    init {
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        pen.color = Color.WHITE
        pen.fillRect(0, 0, image.width, image.height)
        write(title, 12.0, 29.0, 18, Ink.TEXT)
        legend()
        pen.clip = map
        ground()
        cover()
    }

    fun x(at: Vec2) = (at.x - view.x) * scale
    fun y(at: Vec2) = (at.y - view.y) * scale + TOP

    /** How far each foe sees a standing man in the open. A lamp shows its yellow circle from farther away. */
    fun cones(foes: List<Foe> = world.foes) = apply {
        for (foe in foes) {
            val reach = foe.kind.sight * world.weather.sight * scale
            // Java measures from east, anticlockwise.
            val wedge = Arc2D.Double(
                x(foe.pos) - reach, y(foe.pos) - reach, reach * 2, reach * 2,
                90 - foe.heading / DEGREE - foe.kind.cone / 2, foe.kind.cone, Arc2D.PIE,
            )
            pen.color = Color(0xb4, 0x53, 0x09, 26)
            pen.fill(wedge)
            pen.color = Color(0xb4, 0x53, 0x09, 110)
            pen.stroke = BasicStroke(1.2f)
            pen.draw(wedge)
        }
    }

    /** From the soldier to every foe, unless told otherwise. */
    fun sightLines(viewers: List<Body> = listOf(world.soldier), targets: List<Body> = world.foes) = apply {
        for (viewer in viewers) for (target in targets) sightLine(viewer, target)
    }

    /** Solid when seen. Dashed with a cross where something blocks it. Dotted when only distance, light or the view cone hides him. */
    fun sightLine(viewer: Body, target: Body) = apply {
        when {
            canSee(world, viewer, target) -> line(viewer.pos, target.pos, Ink.CLEAR)
            lineOfSight(world, viewer.pos, viewer.eyes, target.pos, target.eyes) -> line(viewer.pos, target.pos, Ink.FAR, 2f, 6f)
            else -> {
                line(viewer.pos, target.pos, Ink.BLOCKED, 10f, 7f)
                // Class 0 passes nothing, so a bullet of that class stops where sight does.
                bulletPath(world, viewer.pos, viewer.eyes, target.pos, target.eyes, penetration = 0).stoppedAt
                    ?.let { cross(between(viewer.pos, target.pos, it), Ink.BLOCKED) }
            }
        }
    }

    /** Solid up to where the round stops, with how many pieces it went through. */
    fun bullet(from: Body, to: Body, penetration: Int) = apply {
        val path = bulletPath(world, from.pos, from.eyes, to.pos, to.eyes, penetration)
        val end = path.stoppedAt?.let { between(from.pos, to.pos, it) } ?: to.pos
        line(from.pos, end, Ink.BULLET)
        if (path.blocked) {
            line(end, to.pos, Ink.BULLET, 2f, 8f)
            cross(end, Ink.BULLET)
        }
        val passed = path.crossed.size - if (path.blocked) 1 else 0
        label(end, "class $penetration, passes $passed, damage x${path.scale}", Ink.BULLET)
    }

    /** Everyone, with facing and a label. A crouched man is a smaller disc and a prone man a small ring. */
    fun people(name: (Body) -> String = ::nameOf) = apply {
        for (body in world.foes + world.soldier) {
            val ink = if (body is Foe) Ink.FOE else Ink.SOLDIER
            line(body.pos, body.pos + forward(body.heading) * (20 / scale), ink)
            val size = if (body.stance == Stance.STAND) 9.0 else 6.5
            val disc = Ellipse2D.Double(x(body.pos) - size, y(body.pos) - size, size * 2, size * 2)
            pen.color = if (body.stance == Stance.PRONE) Color.WHITE else ink
            pen.fill(disc)
            pen.color = if (body.stance == Stance.PRONE) ink else Color.WHITE
            pen.stroke = BasicStroke(2f)
            pen.draw(disc)
            label(body.pos, name(body), ink)
        }
    }

    fun line(from: Vec2, to: Vec2, ink: Color, vararg dash: Float) = apply {
        pen.color = ink
        pen.stroke = if (dash.isEmpty()) BasicStroke(2.4f) else BasicStroke(2.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, dash, 0f)
        pen.draw(Line2D.Double(x(from), y(from), x(to), y(to)))
    }

    fun cross(at: Vec2, ink: Color) = apply {
        pen.color = ink
        pen.stroke = BasicStroke(3.2f)
        for (side in listOf(-7.0, 7.0)) pen.draw(Line2D.Double(x(at) - 7, y(at) - side, x(at) + 7, y(at) + side))
    }

    /** Beside a place, inside the map and clear of earlier labels when there is room. */
    fun label(at: Vec2, text: String, ink: Color = Ink.TEXT) = apply {
        val width = TextLayout(text, font(15), pen.fontRenderContext).advance.toDouble()
        val left = min(x(at) + 13, map.maxX - width - 6)
        val spots = LABEL_ROWS.map { row -> Rectangle2D.Double(left, (y(at) - 26 + row * 19).coerceIn(map.minY + 3, map.maxY - 22), width, 18.0) }
        val spot = spots.firstOrNull { labels.none(it::intersects) } ?: spots.first()
        labels += spot
        write(text, left, spot.y + 15, 15, ink)
    }

    fun write(file: File): File {
        file.absoluteFile.parentFile.mkdirs()
        check(ImageIO.write(image, "png", file)) { "This Java cannot write PNG files" }
        return file
    }

    private fun font(size: Int) = Font(Font.SANS_SERIF, Font.PLAIN, size)

    private fun write(text: String, x: Double, y: Double, size: Int, ink: Color) {
        val layout = TextLayout(text, font(size), pen.fontRenderContext)
        val outline = layout.getOutline(java.awt.geom.AffineTransform.getTranslateInstance(x, y))
        // A pale edge keeps words readable over lines and cover.
        pen.color = Color(255, 255, 255, 220)
        pen.stroke = BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        pen.draw(outline)
        pen.color = ink
        pen.fill(outline)
    }

    private fun outline(shape: Shape): java.awt.Shape = when (shape) {
        is Shape.Circle -> Ellipse2D.Double(x(Vec2(shape.x - shape.r, 0.0)), y(Vec2(0.0, shape.y - shape.r)), shape.r * 2 * scale, shape.r * 2 * scale)
        is Shape.Box -> Rectangle2D.Double(x(Vec2(shape.x, 0.0)), y(Vec2(0.0, shape.y)), shape.w * scale, shape.h * scale)
    }

    private fun ground() {
        pen.color = Color(0xeef0e6)
        pen.fill(map)
        // The first zone that holds a point wins, so it is painted last.
        for (zone in world.zones.asReversed()) {
            pen.color = when (zone.surface) {
                Surface.GROUND -> Color(0xdcd6c3)
                Surface.SNOW -> Color(0xf8fafc)
                Surface.WOOD -> Color(0xe2cfae)
                Surface.GRASS -> Color(0xd3e2c0)
            }
            val outline = outline(zone.shape)
            pen.fill(outline)
            pen.color = Color(0x9ca3af)
            pen.stroke = BasicStroke(1.5f)
            pen.draw(outline)
            val corner = when (val shape = zone.shape) {
                is Shape.Box -> Vec2(shape.x, shape.y + shape.h)
                is Shape.Circle -> Vec2(shape.x, shape.y + shape.r)
            }
            label(corner, "ground ${zone.ground} m", Color(0x6b7280))
        }
        for (lamp in world.lamps) {
            pen.color = Color(0xfa, 0xcc, 0x15, 90)
            pen.fill(outline(Shape.Circle(lamp.x, lamp.y, 10.0)))
            label(lamp, "lamp")
        }
    }

    private fun cover() {
        for (piece in world.cover) {
            // The darker the piece, the taller it is.
            pen.color = when (piece.kind.height) {
                CoverHeight.LOW -> Color(0xa8a29e)
                CoverHeight.HIGH -> Color(0x57534e)
                CoverHeight.WALL -> Color(0x1c1917)
            }
            pen.fill(outline(piece.shape))
            val corner = when (val shape = piece.shape) {
                is Shape.Box -> Vec2(shape.x + shape.w, shape.y + shape.h)
                is Shape.Circle -> Vec2(shape.x + shape.r, shape.y + shape.r)
            }
            if (world.cover.size <= MOST_LABELS) label(corner, "${piece.kind.id}, ${piece.kind.height.name.lowercase()}")
        }
    }

    private fun legend() {
        val y = image.height - 16.0
        val metres = listOf(1, 2, 5, 10, 20, 50, 100).last { it * scale <= image.width / 5.0 || it == 1 }
        pen.color = Ink.TEXT
        pen.stroke = BasicStroke(3f)
        pen.draw(Line2D.Double(12.0, y - 5, 12 + metres * scale, y - 5))
        var x = 12 + metres * scale + 10
        write("$metres m", x, y, 15, Ink.TEXT)
        x += 70
        for ((text, ink) in listOf("seen" to Ink.CLEAR, "blocked at the cross" to Ink.BLOCKED, "out of range or view" to Ink.FAR, "bullet" to Ink.BULLET)) {
            write(text, x, y, 15, ink)
            x += TextLayout(text, font(15), pen.fontRenderContext).advance + 26
        }
    }

    private companion object {
        const val MOST_LABELS = 40
        val LABEL_ROWS = listOf(0, 1, -1, 2, -2)

        fun titleOf(world: World) = "${world.scenarioId ?: "world"}, tick ${world.tick}, ${world.weather.name.lowercase()}, seed ${world.seed}"
        fun nameOf(body: Body) = if (body is Foe) "${body.kind.id} ${body.id}, ${body.stance.name.lowercase()}" else "soldier, ${body.stance.name.lowercase()}"
    }
}

/** Plays a scenario with the random pilot for some ticks, then draws it: picture <scenario> [ticks] [seed]. */
fun main(args: Array<String>) {
    val name = requireNotNull(args.getOrNull(0)) { "Use: picture <scenario> [ticks] [seed]. Scenarios: ${SCENARIOS.keys}" }
    val seed = args.getOrElse(2) { "1" }.toLong()
    val world = requireNotNull(SCENARIOS[name]) { "No scenario $name. Choose from ${SCENARIOS.keys}" }().world(seed)
    val pilot = randomPilot(seed)
    repeat(args.getOrElse(1) { "0" }.toInt()) { Rules.BASE.step(world, pilot(world)) }
    println(Picture(world).cones().sightLines().people().write(File("build/$name.png")))
}
