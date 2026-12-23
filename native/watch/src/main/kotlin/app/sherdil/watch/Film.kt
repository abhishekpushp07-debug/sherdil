package app.sherdil.watch

import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.cues.Cues
import app.sherdil.rules.DT
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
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

/** The commit that was filmed, marked when the checkout held changes besides. */
private val COMMIT by lazy {
    ProcessBuilder("git", "describe", "--always", "--exclude=*", "--dirty=+").start().inputStream.bufferedReader().readText().trim()
}

/** Night, but light enough to judge how the men move. The game's own light belongs to its renderer. */
private val NIGHT = Lighting(
    sun = Vec3(-0.5, 0.7, 0.65).unit(), sunColour = Vec3(0.75, 0.75, 0.8),
    sky = Vec3(0.28, 0.33, 0.42), bounce = Vec3(0.14, 0.13, 0.12), backdrop = Vec3(0.02, 0.03, 0.05),
)
private val DAY = Lighting(
    sun = Vec3(0.55, 0.75, 0.6).unit(), sunColour = Vec3(0.9, 0.85, 0.75),
    sky = Vec3(0.36, 0.42, 0.52), bounce = Vec3(0.3, 0.28, 0.25), backdrop = Vec3(0.30, 0.36, 0.44),
)

/** A man falls for about a second, and the film of him ends a second later. */
private const val FALL_TICKS = 2 * TICKS_PER_SECOND

/** Plays the take and hands over every tick and its log, with a picture for some of those between the two seconds. The world is only read. */
fun film(take: Take, view: View, from: Double, until: Double, show: (String, BufferedImage?) -> Unit) {
    val world = take.world
    val men = mutableMapOf<Long, Man>()
    val watcher = Watcher()
    val cues = Cues()
    val ground = ground(world)
    var down = 0
    var lying = 0
    // The soldier is never shown lying dead, so a film ends just after his fall. No camera stays on a dead man either.
    while (world.tick < until * TICKS_PER_SECOND && down < TICKS_PER_SECOND / 2 && lying < FALL_TICKS) {
        take.step()
        cues.observe(world)
        for (id in listOf(world.soldier.id) + world.foes.map { it.id }) men.getOrPut(id) { Man(id) }
        // Also those who have left the world: a man who was tied stays where he is.
        for (man in men.values) man.observe(world, cues)
        if (world.status != Status.PLAYING) down++
        if (view.man?.let(world::foe)?.let { it.hp <= 0 } == true) lying++
        val notes = watcher.observe(world)
        val log = tickLog(world, notes, men.getValue(world.soldier.id).landed)
        val camera = view.follow(world, men)
        // Somebody may come later in the night, but once his film runs it ends when he has gone.
        if (camera == null && world.tick > from * TICKS_PER_SECOND) return
        if (camera == null || world.tick <= from * TICKS_PER_SECOND || world.tick % view.every != 0L) {
            show(log, null)
            continue
        }
        val blocks = blocks(world)
        val dressed = men.values.filter { (it.place(world) - camera.eye).length >= view.nearest }.flatMap { it.items(world) }
        val image = Canvas(camera, WIDTH, HEIGHT, if (world.weather == Weather.NIGHT) NIGHT else DAY).run {
            paint(ground)
            shade(blocks + dressed) { x, z -> world.terrain.height(Vec2(x, z)) }
            paint(blocks + dressed)
            image()
        }
        image.createGraphics().run {
            setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
            font = Font(Font.SANS_SERIF, Font.BOLD, 13)
            view.mark(world, notes, camera, this)
            font = Font(Font.SANS_SERIF, Font.BOLD, 20)
            text("${take.name}, seed ${take.seed}   %.2f s   tick ${world.tick}   health %.0f   foes dead ${notes.count { it.dead }} of ${notes.size}   $COMMIT".format(world.tick * DT, world.soldier.hp), 8, 22, Color.WHITE)
            dispose()
        }
        show(log, image)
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

/** What a word on the command line asks for, or null when it means nothing. "follow4,7" films each man in turn. */
private fun viewsOf(word: String, start: () -> Take, from: Double, until: Double): List<View>? {
    fun ids(after: String): List<Long>? {
        return word.removePrefix(after).split(",").filter { it.isNotEmpty() }.map { it.toLongOrNull() ?: return null }
    }
    return when {
        word == "close" -> listOf(Shoulder())
        word == "player-still" -> listOf(Player(kicks = false))
        word.startsWith("player") -> listOf(Player(word.removePrefix("player").ifEmpty { "$PLAYER_BEHIND" }.toDoubleOrNull() ?: return null))
        word.startsWith("high") -> ids("high")?.let { listOf(high(start(), it.toSet(), from, until)) }
        word.startsWith("fall") -> ids("fall")?.map { fall(start(), it, until) }
        word.startsWith("stand") -> ids("stand")?.map { stand(start(), it, from) }
        word.startsWith("eyes") -> ids("eyes")?.map(::Eyes)
        word.startsWith("follow") -> ids("follow")?.map { Follow(it) }
        word.startsWith("behind") -> ids("behind")?.map { Follow(it, "behind", round = 0.0) }
        word.startsWith("beside") -> ids("beside")?.map { Follow(it, "beside", round = 90.0) }
        // The left hand does the work of a reload, so this one stands on the soldier's left.
        word.startsWith("hands") -> ids("hands")?.map { Follow(it, "hands", round = -90.0, height = 1.1, up = 0.75) }
        word.startsWith("rear") -> ids("rear")?.map { Follow(it, "rear", round = 225.0) }
        word.startsWith("side") -> ids("side")?.map { Follow(it, "side", round = 90.0, lens = 7.4) }
        else -> null
    }
}

fun main(args: Array<String>) {
    val start = TAKES[args.getOrNull(0)]
    if (start == null || args.size != 5) usage()
    val from = args[2].toDouble()
    val until = args[3].toDouble()
    // Several cameras in one run share the time it takes to make the bodies.
    val views = args[1].split("+").flatMap { viewsOf(it, start, from, until) ?: usage() }
    for (view in views) save(start(), view, from, until, File(args[4]))
}

private fun usage(): Nothing {
    System.err.println("Use: film <${TAKES.keys.joinToString("|")}> <cameras> <from> <until> <folder>, in seconds")
    System.err.println("Cameras: close, player, player-still (without the kick of his shots), player7.5 (nearer), high, high104,105 (fitted to these men), follow104,105 (a film for each, beside him), behind0 and beside0 (near), rear104 (a foe's back), side104 (from 20 m), hands0 (his hands from the left), eyes104 (zoomed), fall104 (standing still where he falls), stand104 (standing still before the place where he is at the start). Join several with +")
    exitProcess(2)
}

/** Writes the log, the pictures, the contact sheet and the film. */
private fun save(take: Take, view: View, from: Double, until: Double, to: File) {
    val name = "${take.name}-${view.name}"
    val folder = File(to, name).apply { deleteRecursively(); mkdirs() }
    val frames = mutableListOf<File>()
    val begun = System.nanoTime()
    File(to, "$name.txt").bufferedWriter().use { log ->
        film(take, view, from, until) { text, image ->
            log.write(text)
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
