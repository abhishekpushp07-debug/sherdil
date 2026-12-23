package app.sherdil.ai.n027

import app.sherdil.ai.squads.Entry
import app.sherdil.ai.squads.fairPoint
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.tan

/**
 * The camera that turns with the player, as the guide orders it. Nobody has built it yet, so this is a stand-in.
 * The place and the tilt are from N029.01 and the angles of view, from top to bottom, from N013.16.
 */
enum class PlannedCamera(width: Int, height: Int, degrees: Int) {
    PHONE(2400, 1080, 46), OPEN_FOLD(2176, 1812, 54);

    private val up = tan(degrees * PI / 360)
    private val side = up * width / height

    /** Whether the top of a man's head at this place is in the picture, and nothing stands before it. */
    fun sees(world: World, look: Double, point: Vec2, head: Double = MAN): Boolean {
        val soldier = world.soldier.pos
        val ahead = forward(look)
        val eye = Vec2(soldier.x - ahead.x * BEHIND, soldier.y - ahead.y * BEHIND)
        val ground = world.terrain.height(eye)
        val height = world.terrain.height(soldier) + world.soldier.raised + ABOVE
        val way = point - eye
        val far = way.x * ahead.x + way.y * ahead.y
        val fall = height - world.terrain.height(point) - head
        val deep = far * StrictMath.cos(TILT) + fall * StrictMath.sin(TILT)
        val low = fall * StrictMath.cos(TILT) - far * StrictMath.sin(TILT)
        return deep > 0.0 && abs(way.y * ahead.x - way.x * ahead.y) <= side * deep && abs(low) <= up * deep &&
            lineOfSight(world, eye, height - ground, point, head)
    }

    /** How tall the part of him is that shows, on a screen whose short side is 720. */
    fun pixels(world: World, look: Double, point: Vec2): Double {
        val lowest = (0..17).map { it / 10.0 }.firstOrNull { sees(world, look, point, maxOf(it, 0.01)) } ?: return 0.0
        return (MAN - lowest) / distance(world.soldier.pos, point) * 360 / up
    }

    companion object {
        const val BEHIND = 10.1
        const val ABOVE = 4.65
        const val TILT = PI / 19
        const val MAN = 1.8

        /** Every way he can turn the camera, one degree apart. */
        val LOOKS = List(360) { it * PI / 180 }
    }
}

/** Fair places within 150 m on a grid, and those of them that each camera sees from some side. */
class Gap(val world: World, step: Double) {
    val fair = buildList {
        var y = step / 2
        while (y < world.size.h) {
            var x = step / 2
            while (x < world.size.w) {
                val at = Vec2(x, y)
                if (distance(world.soldier.pos, at) <= Entry.SIGHT_METRES && fairPoint(world, at)) add(at)
                x += step
            }
            y += step
        }
    }
    val seen = PlannedCamera.entries.associateWith { camera ->
        fair.filter { at -> PlannedCamera.LOOKS.any { camera.sees(world, it, at) } }
    }

    /** The place where most of a man shows, with the look that shows it, in pixels. */
    fun worst(camera: PlannedCamera) = seen.getValue(camera)
        .map { at -> at to PlannedCamera.LOOKS.maxOf { camera.pixels(world, it, at) } }.maxByOrNull { it.second }

    /** Seen from above. Grey is refused, green is fair and hidden, red is fair and in the picture, white lies beyond 150 m. */
    fun draw(file: File) {
        val image = BufferedImage((world.size.w * SCALE).toInt(), (world.size.h * SCALE).toInt(), BufferedImage.TYPE_INT_RGB)
        val fairOnes = fair.toSet()
        val seenOnes = seen.values.flatten().toSet()
        for (py in 0 until image.height) for (px in 0 until image.width) {
            val at = Vec2((px + 0.5) / SCALE, (py + 0.5) / SCALE)
            val cell = Vec2(at.x.toInt() + 0.5, at.y.toInt() + 0.5)
            val away = distance(world.soldier.pos, at)
            val colour = when {
                world.cover.any { at in it.shape } -> if (world.cover.first { at in it.shape }.kind.height.metres > MAN_EYES) Color.BLACK else Color(120, 90, 50)
                away <= 1.5 -> Color.BLUE
                abs(away - PlannedCamera.BEHIND) < 0.3 -> Color(90, 90, 255)
                abs(away - Entry.MIN_METRES) < 0.3 -> Color.DARK_GRAY
                cell in seenOnes -> Color(225, 60, 50)
                cell in fairOnes -> Color(70, 170, 80)
                away > Entry.SIGHT_METRES -> Color.WHITE
                else -> Color(205, 205, 205)
            }
            image.setRGB(px, py, colour.rgb)
        }
        file.parentFile.mkdirs()
        check(ImageIO.write(image, "png", file))
    }

    private companion object {
        const val SCALE = 4
        const val MAN_EYES = Entry.EYES
    }
}
