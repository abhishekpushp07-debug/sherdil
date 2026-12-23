package app.sherdil.ai.n026.tools

import app.sherdil.ai.n026.Escaped
import app.sherdil.ai.n026.Nerve
import app.sherdil.ai.n026.NerveLevel
import app.sherdil.ai.n026.NerveLost
import app.sherdil.ai.n026.Surrendered
import app.sherdil.ai.squads.EntryKind
import app.sherdil.ai.squads.EntryPoint
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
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
import kotlin.math.ceil
import kotlin.math.roundToInt

/** On this seed one man gets away and the last one gives up. The others look the same, because the soldier does what is written here. */
private const val SEED = 1L

private const val LEADER = 1L
private const val TICKS = 20 * TICKS_PER_SECOND

/** Who falls at which second. The leader falls last. */
private val FALLS = mapOf(3 to 4L, 6 to 5L, 9 to LEADER)

private val EXIT = Vec2(47.0, 22.0)

/**
 * From the first place to the second he swings more than sixty degrees round them, so his next shot comes from another side.
 * The places were searched for: everything here happened on seeds 1 to 40, also with his start or his flank a metre away
 * in each direction, and in nine of ten trials with every place moved by up to half a metre.
 */
private val START = Vec2(43.5, 44.5)
private val FLANK = Vec2(58.0, 38.0)
private val WALLS = listOf(Shape.Box(30.0, 21.8, 16.0, 0.4), Shape.Box(48.0, 21.8, 21.0, 0.4))
private val CRATES = listOf(Shape.Box(42.0, 39.5, 1.0, 1.5), Shape.Box(44.5, 32.5, 1.0, 1.5))

private fun squad(): Scenario {
    val men = listOf(50.0 to 40.0, 47.5 to 40.0, 59.5 to 42.0, 50.0 to 44.0, 53.5 to 41.5)
        .mapIndexed { index, (x, y) -> ScenarioFoe(index + 1L, if (index == 0) FoeKind.SARDAR else FoeKind.BANDOOKCHI, Vec2(x, y)) }
    return Scenario(
        "break", Size(100.0, 100.0), soldier = START,
        cover = WALLS.map { ScenarioCover(CoverKind.BRICK_WALL, it) } + CRATES.map { ScenarioCover(CoverKind.CRATE, it) }, foes = men,
        setups = listOf(SquadPlan(listOf(PlannedSquad(1, men.map { it.id })), listOf(EntryPoint(1, EXIT, EntryKind.DOOR)))),
    )
}

private class Man(val id: Long, val at: Vec2, val heading: Double, val fallen: Boolean, val handsUp: Boolean)

/** One tick as the picture needs it, with what has happened in it, in words. */
private class Moment(val tick: Int, val morale: Double, val soldier: Vec2, val heading: Double, val men: List<Man>, val news: List<String>)

/** Plays the twenty seconds. The soldier only fires when somebody has to fall. */
private fun play(seed: Long): List<Moment> {
    val scene = Scene(squad().world(seed))
    val world = scene.world
    // The picture is about them, so he has to live through it.
    world.soldier.hp = 1e6
    for (foe in world.foes) foe.heading = headingOf(world.soldier.pos - foe.pos)
    var before = Nerve.START
    return (1..TICKS).map { tick ->
        val falls = FALLS[tick / TICKS_PER_SECOND].takeIf { tick % TICKS_PER_SECOND == 0 }
        // After the first shot he runs round their flank.
        val flank = FLANK - world.soldier.pos
        val left = distance(FLANK, world.soldier.pos)
        val runs = tick in 92..179 && left > 0.3
        scene.step(if (runs) Input(mx = flank.x / left, my = flank.y / left, holdFire = true) else Input(holdFire = true)) { falls?.let(scene::kill) }
        val news = world.events.mapNotNull { event ->
            when (event) {
                is Event.Kill -> if (event.target == LEADER) "their leader has fallen" else if (before - scene.morale > 20) "a man falls to fire from a second side" else "a man falls"
                is NerveLost -> if (event.level == NerveLevel.SHAKEN) "one man runs" else "the squad breaks"
                is Escaped -> "one gets away"
                is Surrendered -> "the last man gives up"
                else -> null
            }
        }
        Moment(
            tick, scene.morale, world.soldier.pos, world.soldier.heading,
            world.foes.map { Man(it.id, it.pos, it.heading, it.hp <= 0.0, it.surrendered) }, news.distinct(),
        ).also { before = it.morale }
    }
}

/** Draws six moments of the fight. Fails when the picture would not show what it is for. */
internal fun breakPicture(): String {
    val film = play(SEED)
    for (second in FALLS.keys) {
        val (before, after) = listOf(film[second * TICKS_PER_SECOND - 2], film[second * TICKS_PER_SECOND - 1])
        check(after.morale < before.morale) { "Morale did not fall at $second s: ${before.morale}, ${after.morale}" }
    }
    val leaves = film.find { "one gets away" in it.news }
    val givesUp = film.find { "the last man gives up" in it.news }
    println(film.filter { it.news.isNotEmpty() }.joinToString("\n") { "%5.1f s  morale %3.0f  %s".format(it.tick / 30.0, it.morale, it.news) })
    check(leaves != null) { "Nobody ran off" }
    check(givesUp != null) { "Nobody gave up" }
    val prisoner = givesUp.men.single { it.handsUp }
    val end = film.last().men.find { it.id == prisoner.id }
    check(end != null && end.handsUp && end.at == prisoner.at) { "The prisoner did not stay" }

    val running = (FALLS.keys.max() * TICKS_PER_SECOND + leaves.tick) / 2
    val file = File("build/arena/break.png")
    file.parentFile.mkdirs()
    // A moment after each fall, so that everybody has begun to answer it.
    ImageIO.write(sheet(film, listOf(75, 96, 186, running, givesUp.tick + 6, TICKS)), "png", file)
    return "on seed $SEED, see ${file.absolutePath}"
}

private const val COLUMNS = 3
private const val PIXELS = 13
private const val HEAD = 64
private const val GAP = 30
private const val FOOT = 74
private val VIEW = Rectangle2D.Double(35.0, 18.5, 32.0, 33.0)

private val INK = Color(0x1F2622)
private val PAPER = Color(0xF1EFE6)
private val GROUND = Color(0x83917C)
private val WALL = Color(0x4A4A44)
private val CRATE = Color(0x8A6B45)
private val SOLDIER = Color(0x1E5B3A)
private val FOE = Color(0x3A3F6B)
private val FALLEN = Color(0x4B5249)

private fun sheet(film: List<Moment>, ticks: List<Int>): BufferedImage {
    val (w, h) = listOf(VIEW.width, VIEW.height).map { (it * PIXELS).roundToInt() }
    val rows = ceil(ticks.size / COLUMNS.toDouble()).toInt()
    val image = BufferedImage(COLUMNS * (w + GAP) + GAP, rows * (h + HEAD + GAP) + GAP + FOOT, BufferedImage.TYPE_INT_RGB)
    val g = image.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    g.color = PAPER
    g.fillRect(0, 0, image.width, image.height)
    var last = 0
    for ((index, tick) in ticks.withIndex()) {
        val x = GAP + index % COLUMNS * (w + GAP)
        val y = GAP + index / COLUMNS * (h + HEAD + GAP)
        val news = film.subList(last, tick).flatMap { it.news }.distinct()
        g.color = INK
        g.font = Font(Font.SANS_SERIF, Font.BOLD, 20)
        g.drawString("%.1f s".format(tick / TICKS_PER_SECOND.toDouble()), x, y + 20)
        val morale = "Morale: %.0f of 100".format(film[tick - 1].morale)
        g.drawString(morale, x + w - g.fontMetrics.stringWidth(morale), y + 20)
        g.font = Font(Font.SANS_SERIF, Font.PLAIN, 14)
        val words = listOf(news.dropLast(1).joinToString(", "), news.lastOrNull().orEmpty()).filter { it.isNotEmpty() }.joinToString(", and ").ifEmpty { if (index == 0) "five men against one soldier" else "he stays where he is, and nobody touches him" }
        g.drawString(words.replaceFirstChar { it.uppercase() } + ".", x, y + 46)
        val frame = g.create(x, y + HEAD, w, h) as Graphics2D
        frame.scale(PIXELS.toDouble(), PIXELS.toDouble())
        frame.translate(-VIEW.x, -VIEW.y)
        field(frame, film, last, tick)
        frame.dispose()
        last = tick
    }
    legend(g, GAP, image.height - FOOT + 34)
    g.dispose()
    return image
}

private fun field(g: Graphics2D, film: List<Moment>, last: Int, tick: Int) {
    val now = film[tick - 1]
    g.color = GROUND
    g.fill(VIEW)
    g.color = WALL
    for (wall in WALLS) g.fill(Rectangle2D.Double(wall.x, wall.y, wall.w, wall.h))
    g.color = CRATE
    for (crate in CRATES) g.fill(Rectangle2D.Double(crate.x, crate.y, crate.w, crate.h))
    g.color = PAPER
    text(g, "way out", EXIT.x, EXIT.y - 1.2)

    // Whoever gets away in the end is on the run from the moment the leader falls.
    val gone = film.first().men.map { it.id } - film.last().men.map { it.id }.toSet()
    val from = FALLS.keys.max() * TICKS_PER_SECOND
    for (man in gone) if (tick > from) flight(g, film.subList(from - 1, tick).mapNotNull { moment -> moment.men.find { it.id == man }?.at })
    for (man in now.men.sortedBy { !it.fallen }) man(g, man, runs = man.id in gone && tick > from)
    walk(g, film.subList((last - 1).coerceAtLeast(0), tick).map { it.soldier })
    body(g, now.soldier, now.heading, SOLDIER)
}

/** The soldier's own way since the last frame. */
private fun walk(g: Graphics2D, way: List<Vec2>) {
    g.color = SOLDIER
    g.stroke = BasicStroke(0.12f)
    g.draw(path(way))
}

private fun path(way: List<Vec2>) = Path2D.Double().apply {
    moveTo(way.first().x, way.first().y)
    for ((x, y) in way.drop(1)) lineTo(x, y)
}

/** The way he has run so far. */
private fun flight(g: Graphics2D, way: List<Vec2>) {
    g.color = PAPER
    g.stroke = BasicStroke(0.22f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, floatArrayOf(0.8f, 0.55f), 0f)
    g.draw(path(way))
}

private fun man(g: Graphics2D, man: Man, runs: Boolean) {
    val (x, y) = man.at
    when {
        man.fallen -> {
            g.color = FALLEN
            g.stroke = BasicStroke(0.2f)
            g.draw(Ellipse2D.Double(x - 0.6, y - 0.6, 1.2, 1.2))
            g.draw(Line2D.Double(x - 0.42, y + 0.42, x + 0.42, y - 0.42))
        }
        man.handsUp -> handsUp(g, x, y)
        else -> body(g, man.at, man.heading, FOE)
    }
    if (man.id == LEADER) {
        g.color = if (man.fallen) FALLEN else INK
        g.stroke = BasicStroke(0.14f)
        g.draw(Ellipse2D.Double(x - 0.95, y - 0.95, 1.9, 1.9))
        text(g, "leader", x, y - 1.35)
    }
    if (runs) {
        g.color = INK
        text(g, "runs", x + 2.5, y + 0.4)
    }
}

/** A white mark with two raised arms. */
private fun handsUp(g: Graphics2D, x: Double, y: Double) {
    g.color = Color.WHITE
    g.fill(Ellipse2D.Double(x - 0.65, y - 0.65, 1.3, 1.3))
    g.stroke = BasicStroke(0.32f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    for (side in listOf(-1, 1)) g.draw(Line2D.Double(x + side * 0.55, y - 0.2, x + side * 1.05, y - 1.45))
}

/** Someone from above, and the way he looks. */
private fun body(g: Graphics2D, at: Vec2, heading: Double, colour: Color) {
    g.color = colour
    g.fill(Ellipse2D.Double(at.x - 0.6, at.y - 0.6, 1.2, 1.2))
    val look = forward(heading) * 1.25
    g.stroke = BasicStroke(0.26f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
    g.draw(Line2D.Double(at.x, at.y, at.x + look.x, at.y + look.y))
}

private fun text(g: Graphics2D, words: String, x: Double, y: Double) {
    g.font = Font(Font.SANS_SERIF, Font.BOLD, 1).deriveFont(1.15f)
    g.drawString(words, (x - g.fontMetrics.getStringBounds(words, g).width / 2).toFloat(), y.toFloat())
}

private fun legend(g: Graphics2D, left: Int, y: Int) {
    val marks = listOf<Pair<String, (Graphics2D) -> Unit>>(
        "the soldier, and where he looks" to { body(it, Vec2(1.0, 0.0), Math.PI / 2, SOLDIER) },
        "the way he has come" to { walk(it, listOf(Vec2(-0.6, 0.0), Vec2(2.2, 0.0))) },
        "one of the five" to { body(it, Vec2(1.0, 0.0), Math.PI / 2, FOE) },
        "he has fallen" to { man(it, Man(0, Vec2(1.0, 0.0), 0.0, fallen = true, handsUp = false), runs = false) },
        "his way as he runs" to { flight(it, listOf(Vec2(-1.0, 0.0), Vec2(2.4, 0.0))) },
        "hands up: he fights no more" to { handsUp(it, 1.0, 0.4) },
    )
    g.color = GROUND
    g.fillRect(left, y - 24, COLUMNS * ((VIEW.width * PIXELS).roundToInt() + GAP) - GAP, 48)
    var x = left + 26
    for ((words, draw) in marks) {
        val mark = g.create() as Graphics2D
        mark.translate(x, y)
        mark.scale(PIXELS.toDouble(), PIXELS.toDouble())
        draw(mark)
        mark.dispose()
        g.color = INK
        g.font = Font(Font.SANS_SERIF, Font.PLAIN, 14)
        g.drawString(words, x + 38, y + 5)
        x += 38 + g.fontMetrics.stringWidth(words) + 40
    }
}
