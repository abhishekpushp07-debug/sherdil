package app.sherdil.watch

import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.tools.Camera
import app.sherdil.actors.rig.tools.Light
import app.sherdil.actors.rig.tools.draw
import app.sherdil.rules.DT
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import java.io.IOException
import javax.imageio.ImageIO
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan
import kotlin.system.exitProcess

private const val WIDTH = 640
private const val HEIGHT = 360

/** The angle of view from top to bottom, in degrees. */
private const val LENS = 36.0

/** Only what stands this near the soldier is drawn. */
private const val VIEW_METRES = 60.0

/** Night, but light enough to judge how the men move. The game's own light belongs to its renderer. */
private val NIGHT = Light(
    sun = Vec3(-0.5, 0.7, 0.65).unit(),
    sunColour = Vec3(1.5, 1.55, 1.7), sky = Vec3(0.30, 0.36, 0.48), bounce = Vec3(0.16, 0.15, 0.14),
    ground = Vec3(0.13, 0.12, 0.10), backdrop = Vec3(0.05, 0.07, 0.11),
)
private val DAY = Light(ground = Vec3(0.20, 0.18, 0.14))

/** Follows the soldier's gun from behind his right shoulder. It swings a little late, as a hand on the screen does. */
private class Shoulder {
    private var heading: Double? = null

    fun follow(world: World, aim: Double): Camera {
        val old = heading ?: aim
        val now = old + Math.IEEEremainder(aim - old, 360.0) * 0.15
        heading = now
        val turn = Math.toRadians(now)
        val ahead = Vec3(sin(turn), 0.0, -cos(turn))
        val right = Vec3(cos(turn), 0.0, sin(turn))
        val soldier = world.soldier
        val feet = Vec3(soldier.pos.x, world.terrain.height(soldier.pos), soldier.pos.y)
        val eye = feet + right * 0.6 - ahead * 2.8 + Vec3.UP * 2.0
        val target = feet + right * 0.6 + ahead * 12.0 + Vec3.UP * 0.9
        return Camera(eye, target, height = 2 * (target - eye).length * tan(Math.toRadians(LENS / 2)))
    }
}

/** Plays the take and hands over every tick, with a picture between the two seconds. The world is only read. */
fun film(take: Take, from: Double, until: Double, show: (World, BufferedImage?) -> Unit) {
    val world = take.world
    val men = mutableMapOf<Long, Man>()
    val shoulder = Shoulder()
    var down = 0
    while (world.tick < until * TICKS_PER_SECOND && down < TICKS_PER_SECOND / 2) {
        take.step()
        val bodies = listOf(world.soldier) + world.foes
        for (body in bodies) men.getOrPut(body.id) { Man(body.id) }.observe(world)
        if (world.status != Status.PLAYING) down++
        val camera = shoulder.follow(world, men.getValue(world.soldier.id).heading(world.soldier))
        if (world.tick <= from * TICKS_PER_SECOND) {
            show(world, null)
            continue
        }
        val items = stage(world, world.soldier.pos, VIEW_METRES) + bodies.flatMap { men.getValue(it.id).items(it) }
        val image = draw(items, camera, WIDTH, HEIGHT, if (world.weather == Weather.NIGHT) NIGHT else DAY)
        image.write("${take.name}, seed ${take.seed}   %.2f s   tick ${world.tick}   health %.0f   foes dead ${world.foes.count { it.hp <= 0 }} of ${world.foes.size}".format(world.tick * DT, world.soldier.hp))
        show(world, image)
    }
}

private fun BufferedImage.write(text: String) = createGraphics().run {
    setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    font = Font(Font.SANS_SERIF, Font.BOLD, 13)
    color = Color(0, 0, 0, 150)
    fillRect(0, 0, fontMetrics.stringWidth(text) + 12, 20)
    color = Color.WHITE
    drawString(text, 6, 14)
    dispose()
}

/** Twelve pictures spread evenly over the film, on one page. */
private fun contactSheet(frames: List<File>, to: File) {
    val columns = 3
    val shown = List(12) { frames[it * (frames.size - 1) / 11] }
    val page = BufferedImage(columns * WIDTH, 12 / columns * HEIGHT, BufferedImage.TYPE_INT_RGB)
    page.createGraphics().run {
        shown.forEachIndexed { i, file -> drawImage(ImageIO.read(file), i % columns * WIDTH, i / columns * HEIGHT, null) }
        dispose()
    }
    ImageIO.write(page, "jpg", to)
}

/** False when this computer has no ffmpeg. The pictures and the sheet are there all the same. */
private fun join(frames: File, to: File) = try {
    val command = listOf("ffmpeg", "-y", "-loglevel", "error", "-framerate", "$TICKS_PER_SECOND", "-i", "$frames/%05d.png", "-pix_fmt", "yuv420p", "$to")
    ProcessBuilder(command).inheritIO().start().waitFor() == 0
} catch (missing: IOException) {
    false
}

fun main(args: Array<String>) {
    if (args.size != 5 || args[0] !in TAKES || args[1] != "close") {
        System.err.println("Use: film <${TAKES.keys.joinToString("|")}> close <from> <until> <folder>, in seconds")
        exitProcess(2)
    }
    val name = "${args[0]}-${args[1]}"
    val folder = File(args[4], name).apply { deleteRecursively(); mkdirs() }
    val frames = mutableListOf<File>()
    val begun = System.nanoTime()
    File(args[4], "$name.txt").bufferedWriter().use { log ->
        film(TAKES.getValue(args[0])(), args[2].toDouble(), args[3].toDouble()) { world, image ->
            log.write(tickLog(world))
            if (image != null) {
                val file = File(folder, "%05d.png".format(frames.size + 1))
                ImageIO.write(image, "png", file)
                frames += file
            }
        }
    }
    if (frames.isEmpty()) return println("Only the log: ${args[4]}/$name.txt")
    println("${frames.size} frames in $folder, %.0f ms each".format((System.nanoTime() - begun) / 1e6 / frames.size))
    contactSheet(frames, File(args[4], "WATCH-$name.jpg"))
    if (!join(folder, File(args[4], "$name.mp4"))) println("No film: ffmpeg did not run.")
}
