package app.sherdil.ai.pressure

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.geom.Path2D
import java.awt.geom.Rectangle2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Side of one picture in pixels, and how many of them show a metre. The corner is at the top left. */
private const val SIDE = 420
private const val SCALE = 10.0
private val CORNER = Vec2(24.0, 29.0)

/** One run in twelve pictures seen from above, for a person who wants to look. Gradle's build folder keeps them. */
class WatchTest {
    private val scene = Scenario(
        id = "watch a flank",
        size = Size(100.0, 100.0),
        soldier = Vec2(48.0, 40.0),
        cover = listOf(
            ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(45.0, 40.7, 10.0, 0.6)),
            ScenarioCover(CoverKind.ROCK, Shape.Box(44.0, 53.0, 3.0, 1.2)),
            ScenarioCover(CoverKind.ROCK, Shape.Box(55.0, 55.0, 3.0, 1.2)),
        ),
        foes = listOf(ScenarioFoe(10, FoeKind.DHAAVA, Vec2(50.0, 64.0))),
    )

    @Test
    fun `Watch · a rusher leaves the front and arrives from the side`() {
        val world = scene.world(1)
        val rules = Rules.BASE.withPressure()
        val man = world.foes[0]
        val way = mutableListOf(man.pos)
        val pictures = mutableListOf<BufferedImage>()
        val log = StringBuilder()
        var ran: Long? = null
        var left: Long? = null
        var yelled: Long? = null
        var fired: Long? = null
        while (world.tick < 480 && fired == null) {
            rules.step(world, Input(aad = world.tick >= 60, holdFire = true))
            way += man.pos
            val soldier = world.soldier
            val inFront = inFrontArc(soldier.pos, soldier.heading, man.pos)
            if (ran == null && Pressure.of(world).flanks[man.id]?.runs == true) ran = world.tick
            if (left == null && !inFront) left = world.tick
            if (world.events.any { it is Yell }) yelled = world.tick
            if (yelled != null && world.events.any { it is Event.Shot && it.who == man.id }) fired = world.tick
            val title = "%.2f s  tick %d  %.1f m  %.0f degrees off his front%s".format(
                world.tick / TICKS_PER_SECOND.toDouble(), world.tick, distance(man.pos, soldier.pos),
                abs(turn(soldier.heading, headingOf(man.pos - soldier.pos))) * 180 / PI, if (yelled != null) "  he yelled" else "",
            )
            log.appendLine("$title  man ${man.pos}  soldier ${soldier.pos} ${soldier.heading}  ${world.events.filter { it !is Event.Noise }}")
            if (world.tick % 5 == 0L || fired != null) pictures += picture(world, way, title)
        }
        val folder = File("build/watch").apply { mkdirs() }
        File(folder, "flank.txt").writeText("$log")
        val page = BufferedImage(4 * SIDE, 3 * SIDE, BufferedImage.TYPE_INT_RGB)
        val graphics = page.createGraphics()
        for (i in 0 until 12) graphics.drawImage(pictures[i * (pictures.size - 1) / 11], i % 4 * SIDE, i / 4 * SIDE, null)
        graphics.dispose()
        ImageIO.write(page, "png", File(folder, "flank.png"))
        assertTrue(assertNotNull(ran, "He runs") < assertNotNull(left, "He leaves the front"))
        assertTrue(left <= assertNotNull(yelled, "He yells"))
        assertNotNull(fired, "He fires from the side")
        assertTrue(!inFrontArc(world.soldier.pos, world.soldier.heading, man.pos))
        assertTrue(distance(man.pos, world.soldier.pos) < 12)
    }

    private fun picture(world: World, way: List<Vec2>, title: String) = BufferedImage(SIDE, SIDE, BufferedImage.TYPE_INT_RGB).also { image ->
        with(image.createGraphics()) {
            setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            color = Color(222, 216, 200)
            fillRect(0, 0, SIDE, SIDE)
            val soldier = world.soldier
            // What lies before the soldier.
            color = Color(120, 150, 210, 70)
            fill(Path2D.Double().apply {
                moveTo(x(soldier.pos), y(soldier.pos))
                for (step in -12..12) (soldier.pos + forward(soldier.heading + step * PI / 36) * 40.0).let { lineTo(x(it), y(it)) }
                closePath()
            })
            color = Color(105, 95, 80)
            for (piece in world.cover) (piece.shape as Shape.Box).let { fill(Rectangle2D.Double(x(Vec2(it.x, it.y)), y(Vec2(it.x, it.y)), it.w * SCALE, it.h * SCALE)) }
            color = Color(200, 90, 40)
            stroke = BasicStroke(2f)
            for ((from, to) in way.zipWithNext()) draw(Line2D.Double(x(from), y(from), x(to), y(to)))
            body(soldier.pos, soldier.heading, Color(30, 70, 160))
            for (foe in world.foes) body(foe.pos, foe.heading, Color(170, 40, 20))
            color = Color.BLACK
            font = Font(Font.SANS_SERIF, Font.BOLD, 12)
            drawString(title, 6, 14)
            drawRect(0, 0, SIDE - 1, SIDE - 1)
            dispose()
        }
    }

    private fun x(at: Vec2) = (at.x - CORNER.x) * SCALE
    private fun y(at: Vec2) = (at.y - CORNER.y) * SCALE

    private fun Graphics2D.body(at: Vec2, heading: Double, colour: Color) {
        color = colour
        fill(Ellipse2D.Double(x(at) - 5, y(at) - 5, 10.0, 10.0))
        val ahead = at + forward(heading) * 1.4
        draw(Line2D.Double(x(at), y(at), x(ahead), y(ahead)))
    }
}
