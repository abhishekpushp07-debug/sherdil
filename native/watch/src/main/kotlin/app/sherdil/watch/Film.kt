package app.sherdil.watch

import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.DT
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import java.io.IOException
import javax.imageio.ImageIO
import kotlin.system.exitProcess

const val WIDTH = 1280
const val HEIGHT = 720

/** Night, but light enough to judge how the men move. The game's own light belongs to its renderer. */
private val NIGHT = Lighting(
    sun = Vec3(-0.5, 0.7, 0.65).unit(), sunColour = Vec3(0.75, 0.75, 0.8),
    sky = Vec3(0.28, 0.33, 0.42), bounce = Vec3(0.14, 0.13, 0.12), backdrop = Vec3(0.02, 0.03, 0.05),
)
private val DAY = Lighting(
    sun = Vec3(0.55, 0.75, 0.6).unit(), sunColour = Vec3(1.8, 1.7, 1.5),
    sky = Vec3(0.55, 0.65, 0.85), bounce = Vec3(0.3, 0.28, 0.25), backdrop = Vec3(0.30, 0.36, 0.44),
)

/** Plays the take and hands over every tick, with a picture for some of those between the two seconds. The world is only read. */
fun film(take: Take, view: View, from: Double, until: Double, show: (World, List<Note>, BufferedImage?) -> Unit) {
    val world = take.world
    val men = mutableMapOf<Long, Man>()
    val watcher = Watcher()
    val ground = ground(world)
    var down = 0
    // The soldier is never shown lying dead, so a film ends just after his fall.
    while (world.tick < until * TICKS_PER_SECOND && down < TICKS_PER_SECOND / 2) {
        take.step()
        val bodies = listOf(world.soldier) + world.foes
        for (body in bodies) men.getOrPut(body.id) { Man(body.id) }.observe(world)
        if (world.status != Status.PLAYING) down++
        val notes = watcher.observe(world)
        val camera = view.follow(world, men) ?: return
        if (world.tick <= from * TICKS_PER_SECOND || world.tick % view.every != 0L) {
            show(world, notes, null)
            continue
        }
        val blocks = blocks(world)
        val dressed = bodies.filter { (world.place(it.pos) - camera.eye).length >= view.nearest }.map { men.getValue(it.id).items(it) to world.terrain.height(it.pos) + it.raised }
        val image = Canvas(camera, WIDTH, HEIGHT, if (world.weather == Weather.NIGHT) NIGHT else DAY).run {
            paint(ground)
            shade(blocks + dressed.flatMap { (items, height) -> items.map { it to height } })
            paint(blocks.map { it.first } + dressed.flatMap { it.first })
            image()
        }
        image.createGraphics().run {
            setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
            font = Font(Font.SANS_SERIF, Font.BOLD, 13)
            view.mark(world, notes, camera, this)
            font = Font(Font.SANS_SERIF, Font.BOLD, 20)
            text("${take.name}, seed ${take.seed}   %.2f s   tick ${world.tick}   health %.0f   foes dead ${notes.count { it.dead }} of ${notes.size}".format(world.tick * DT, world.soldier.hp), 8, 22, Color.WHITE)
            dispose()
        }
        show(world, notes, image)
    }
}

fun Graphics2D.text(text: String, x: Int, y: Int, ink: Color) {
    color = Color(0, 0, 0, 140)
    fillRect(x - 3, y - fontMetrics.ascent, fontMetrics.stringWidth(text) + 6, fontMetrics.height)
    color = ink
    drawString(text, x, y)
}

/** Twelve pictures spread evenly over the film, on one page. */
private fun contactSheet(frames: List<File>, to: File) {
    val columns = 3
    val w = WIDTH / 2
    val h = HEIGHT / 2
    val shown = List(12) { frames[it * (frames.size - 1) / 11] }
    val page = BufferedImage(columns * w, 12 / columns * h, BufferedImage.TYPE_INT_RGB)
    page.createGraphics().run {
        setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        shown.forEachIndexed { i, file -> drawImage(ImageIO.read(file), i % columns * w, i / columns * h, w, h, null) }
        dispose()
    }
    ImageIO.write(page, "jpg", to)
}

/** False when this computer has no ffmpeg. The pictures and the sheet are there all the same. */
private fun join(frames: File, rate: Int, to: File) = try {
    val command = listOf("ffmpeg", "-y", "-loglevel", "error", "-framerate", "$rate", "-i", "$frames/%05d.png", "-pix_fmt", "yuv420p", "$to")
    ProcessBuilder(command).inheritIO().start().waitFor() == 0
} catch (missing: IOException) {
    false
}

/** The views that a word on the command line asks for, or none when it means nothing. */
private fun viewsOf(word: String, take: Take): List<View> = when {
    word == "close" -> listOf(Shoulder())
    word == "player" -> listOf(Player())
    word == "high" -> listOf(take.high())
    word.startsWith("follow") -> word.removePrefix("follow").split(",").map { Follow(it.toLongOrNull() ?: return emptyList()) }
    else -> emptyList()
}

fun main(args: Array<String>) {
    val start = TAKES[args.getOrNull(0)]
    val views = if (start == null || args.size != 5) emptyList() else viewsOf(args[1], start())
    if (start == null || views.isEmpty()) {
        System.err.println("Use: film <${TAKES.keys.joinToString("|")}> <close|player|high|follow1,2,3> <from> <until> <folder>, in seconds")
        exitProcess(2)
    }
    for (view in views) save(start(), view, args[2].toDouble(), args[3].toDouble(), File(args[4]))
}

/** Writes the log, the pictures, the contact sheet and the film. */
private fun save(take: Take, view: View, from: Double, until: Double, to: File) {
    val name = "${take.name}-${view.name}"
    val folder = File(to, name).apply { deleteRecursively(); mkdirs() }
    val frames = mutableListOf<File>()
    val begun = System.nanoTime()
    File(to, "$name.txt").bufferedWriter().use { log ->
        film(take, view, from, until) { world, notes, image ->
            log.write(tickLog(world, notes))
            if (image != null) {
                val file = File(folder, "%05d.png".format(frames.size + 1))
                ImageIO.write(image, "png", file)
                frames += file
            }
        }
    }
    if (frames.isEmpty()) return println("Only the log: $to/$name.txt")
    println("${frames.size} frames in $folder, %.0f ms each".format((System.nanoTime() - begun) / 1e6 / frames.size))
    contactSheet(frames, File(to, "WATCH-$name.jpg"))
    if (!join(folder, TICKS_PER_SECOND / view.every, File(to, "$name.mp4"))) println("No film: ffmpeg did not run.")
}
