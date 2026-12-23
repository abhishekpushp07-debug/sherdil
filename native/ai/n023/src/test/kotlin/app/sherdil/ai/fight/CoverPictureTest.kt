package app.sherdil.ai.fight

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Foe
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
import app.sherdil.rules.coverInReach
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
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
import kotlin.test.Test
import kotlin.test.assertTrue

/** Side of one picture in pixels, and how many of them show a metre. */
private const val SIDE = 760
private const val SCALE = 19.0
private const val ARC_METRES = 3.0

/** One fight seen from above in four pictures, for a person who wants to look. Gradle's build folder keeps them. */
class CoverPictureTest {
    private val colours = listOf(Color(190, 40, 30), Color(20, 120, 60), Color(150, 60, 170), Color(200, 110, 0))

    private val scene = Scenario(
        "cover choices", Size(40.0, 40.0), Vec2(20.0, 9.0),
        listOf(
            ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(18.5, 10.0, 3.0, 0.6)), ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(6.0, 22.0, 3.0, 0.8)),
            ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(13.0, 25.0, 3.0, 0.8)), ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(24.0, 23.0, 2.5, 0.8)),
            ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(31.0, 26.0, 2.0, 1.0)), ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(14.0, 32.0, 4.0, 0.6)),
        ),
        foes = listOf(Vec2(8.0, 34.0), Vec2(15.0, 35.0), Vec2(23.0, 34.0), Vec2(35.0, 34.0)).mapIndexed { index, at -> ScenarioFoe(100L + index, FoeKind.BANDOOKCHI, at) },
    )

    /** Where he still has to go, from where he stands. */
    private fun way(world: World, foe: Foe): List<Vec2> {
        if (fighterOf(world, foe).plan?.step != Step.RUN) return emptyList()
        val route = fighterOf(world, foe).route
        return listOf(foe.pos) + route.path?.points.orEmpty().drop(route.next)
    }

    /** The front of the cover at his claimed place, by the rule that also serves the soldier. */
    private fun front(world: World, foe: Foe) = fighterOf(world, foe).spot?.let { coverInReach(world, it.at) }?.let { headingOf(it.front) }

    @Test
    fun `See · each man's claimed cover, his way and the front of his cover`() {
        val world = scene.world(2)
        val rules = Rules.BASE.withFighting()
        for (foe in world.foes) foe.heading = headingOf(world.soldier.pos - foe.pos)
        val pictures = mutableListOf<BufferedImage>()
        val log = StringBuilder()
        var ways = 0
        var fronts = 0
        val at = listOf(1.2, 1.8, 3.0, 8.0).map { (it * TICKS_PER_SECOND).toLong() }
        while (pictures.size < at.size) {
            world.soldier.hp = 1e6
            for (foe in world.foes) foe.hp = 1e6
            rules.step(world, Input())
            if (world.tick !in at) continue
            pictures += picture(world)
            for (foe in world.foes) {
                val fighter = fighterOf(world, foe)
                log.appendLine("tick ${world.tick} man ${foe.id} at ${foe.pos} ${fighter.plan?.step} claim ${fighter.spot?.at} front ${front(world, foe)} way ${way(world, foe)}")
                if (way(world, foe).size > 1) ways++
                if (front(world, foe) != null) fronts++
                // What is drawn as a way ends at the place that is drawn as his.
                if (way(world, foe).size > 1) assertTrue(distance(way(world, foe).last(), checkNotNull(fighter.spot).at) < 0.05, "${foe.id} in tick ${world.tick}")
            }
        }
        val folder = File("build/see").apply { mkdirs() }
        File(folder, "cover.txt").writeText("$log")
        val page = BufferedImage(2 * SIDE, 2 * SIDE, BufferedImage.TYPE_INT_RGB)
        with(page.createGraphics()) {
            pictures.forEachIndexed { index, picture -> drawImage(picture, index % 2 * SIDE, index / 2 * SIDE, null) }
            dispose()
        }
        ImageIO.write(page, "png", File(folder, "cover.png"))
        assertTrue(ways >= 4 && fronts >= 12, "$ways ways and $fronts fronts")
    }

    private fun picture(world: World) = BufferedImage(SIDE, SIDE, BufferedImage.TYPE_INT_RGB).also { image ->
        with(image.createGraphics()) {
            setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            color = Color(228, 222, 206)
            fillRect(0, 0, SIDE, SIDE)
            world.foes.forEachIndexed { index, foe ->
                val spot = fighterOf(world, foe).spot ?: return@forEachIndexed
                val colour = colours[index]
                front(world, foe)?.let { heading ->
                    color = Color(colour.red, colour.green, colour.blue, 60)
                    fill(Path2D.Double().apply {
                        moveTo(x(spot.at), y(spot.at))
                        for (step in -12..12) (spot.at + forward(heading + step * PI / 36) * ARC_METRES).let { lineTo(x(it), y(it)) }
                        closePath()
                    })
                }
            }
            color = Color(105, 95, 80)
            for (piece in world.cover) (piece.shape as Shape.Box).let { fill(Rectangle2D.Double(it.x * SCALE, it.y * SCALE, it.w * SCALE, it.h * SCALE)) }
            world.foes.forEachIndexed { index, foe ->
                color = colours[index]
                stroke = BasicStroke(3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, floatArrayOf(9f, 6f), 0f)
                for ((from, to) in way(world, foe).zipWithNext()) draw(Line2D.Double(x(from), y(from), x(to), y(to)))
                stroke = BasicStroke(3f)
                fighterOf(world, foe).spot?.let { draw(Ellipse2D.Double(x(it.at) - 11, y(it.at) - 11, 22.0, 22.0)) }
                body(foe.pos, foe.heading, colours[index])
                font = Font(Font.SANS_SERIF, Font.BOLD, 15)
                drawString("${foe.id} ${fighterOf(world, foe).plan?.step ?: "not in the fight"}", x(foe.pos).toFloat() + 14, y(foe.pos).toFloat() + 22)
            }
            body(world.soldier.pos, world.soldier.heading, Color(30, 70, 160))
            color = Color.BLACK
            font = Font(Font.SANS_SERIF, Font.BOLD, 17)
            drawString("%.1f s: soldier blue, ring = claimed place, dashes = way, wedge = front of his cover".format(world.tick / TICKS_PER_SECOND.toDouble()), 8, SIDE - 12)
            drawRect(0, 0, SIDE - 1, SIDE - 1)
            dispose()
        }
    }

    private fun x(at: Vec2) = at.x * SCALE
    private fun y(at: Vec2) = at.y * SCALE

    private fun Graphics2D.body(at: Vec2, heading: Double, colour: Color) {
        color = colour
        fill(Ellipse2D.Double(x(at) - 7, y(at) - 7, 14.0, 14.0))
        val ahead = at + forward(heading) * 1.0
        draw(Line2D.Double(x(at), y(at), x(ahead), y(ahead)))
    }
}
